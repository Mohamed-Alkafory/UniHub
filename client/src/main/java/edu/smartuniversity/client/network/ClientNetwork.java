package edu.smartuniversity.client.network;

import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Client-side networking facade. Every call runs on a dedicated background thread and delivers
 * its result back on the JavaFX application thread, so the UI never blocks on I/O.
 */
public final class ClientNetwork implements AutoCloseable {

    private static final ClientNetwork INSTANCE = new ClientNetwork(ClientConfig.load());

    private final ServerConnection connection;
    private final ExecutorService executor;

    ClientNetwork(ClientConfig config) {
        this.connection = new ServerConnection(config.host(), config.port());
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "client-network");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static ClientNetwork getInstance() {
        return INSTANCE;
    }

    /**
     * Sends a request off the JavaFX thread. Exactly one of the callbacks runs, on the JavaFX
     * application thread.
     */
    public void sendAsync(Request request, Consumer<Response> onSuccess, Consumer<Throwable> onError) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return connection.send(request);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, executor).whenComplete((response, error) -> {
            if (error != null) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause()
                        : error;
                Platform.runLater(() -> onError.accept(cause));
            } else {
                Platform.runLater(() -> onSuccess.accept(response));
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

    @Override
    public void close() {
        connection.close();
        executor.shutdownNow();
    }
}
