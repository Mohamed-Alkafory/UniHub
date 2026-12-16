package edu.smartuniversity.client.network;

import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

/**
 * Client-side networking facade used by every controller.
 *
 * <p>Each call runs on one dedicated background thread, so the UI never waits for the network. The
 * result (or the error) is delivered back on the JavaFX application thread, where it is safe to
 * update the screen.</p>
 */
public final class ClientNetwork implements AutoCloseable {

    private static final ClientNetwork INSTANCE = new ClientNetwork(ClientConfig.load(), Platform::runLater);

    private final ServerConnection connection;
    private final ExecutorService networkThread;
    private final Executor uiThread;

    /**
     * @param uiThread runs callbacks on the thread that owns the UI ({@code Platform::runLater} in
     *                 the app, a direct executor in tests)
     */
    ClientNetwork(ClientConfig config, Executor uiThread) {
        this.connection = new ServerConnection(config);
        this.uiThread = uiThread;
        this.networkThread = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "client-network");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static ClientNetwork getInstance() {
        return INSTANCE;
    }

    /**
     * Sends a request off the UI thread. Exactly one of the callbacks runs, on the UI thread.
     * The error passed to {@code onError} is a {@link NetworkException} whose message can be shown
     * to the user as is.
     */
    public void sendAsync(Request request, Consumer<Response> onSuccess, Consumer<Throwable> onError) {
        CompletableFuture<Response> future;
        try {
            future = CompletableFuture.supplyAsync(() -> {
                try {
                    return connection.send(request);
                } catch (NetworkException e) {
                    throw new CompletionException(e);
                }
            }, networkThread);
        } catch (RejectedExecutionException e) { // the client is closing
            uiThread.execute(() -> onError.accept(e));
            return;
        }

        future.whenComplete((response, error) -> {
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause()
                        : error;
                uiThread.execute(() -> onError.accept(cause));
            } else {
                uiThread.execute(() -> onSuccess.accept(response));
            }
        });
    }

    /** Convenience wrapper for the login operation. */
    public void login(String username, String password,
                      Consumer<Response> onSuccess, Consumer<Throwable> onError) {
        sendAsync(Request.request(Operation.LOGIN,
                ProtocolKeys.USERNAME, username,
                ProtocolKeys.PASSWORD, password), onSuccess, onError);
    }

    public void getCourses(String sessionToken, Consumer<Response> onSuccess, Consumer<Throwable> onError) {
        sendAsync(Request.request(Operation.GET_COURSES,
                ProtocolKeys.SESSION_TOKEN, sessionToken), onSuccess, onError);
    }

    @Override
    public void close() {
        connection.close();
        networkThread.shutdownNow();
    }
}
