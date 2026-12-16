package edu.smartuniversity.client.network;

import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the callback contract of {@link ClientNetwork}; the "UI thread" here is a plain thread. */
class ClientNetworkTest {

    @Test
    void deliversNetworkErrorsToTheErrorCallbackOnTheUiThread() throws Exception {
        int unusedPort;
        try (ServerSocket probe = new ServerSocket(0)) {
            unusedPort = probe.getLocalPort();
        }
        AtomicReference<Thread> callbackThread = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<Response> success = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        try (ClientNetwork network = new ClientNetwork(new ClientConfig("localhost", unusedPort),
                task -> {
                    // Pretend to be Platform.runLater: run the callback on a different, named thread.
                    Thread thread = new Thread(task, "fake-ui");
                    thread.start();
                })) {
            network.sendAsync(Request.of(Operation.LOGIN),
                    response -> {
                        success.set(response);
                        done.countDown();
                    },
                    failure -> {
                        callbackThread.set(Thread.currentThread());
                        error.set(failure);
                        done.countDown();
                    });

            assertTrue(done.await(10, TimeUnit.SECONDS));
        }

        assertNull(success.get());
        assertInstanceOf(NetworkException.class, error.get());
        assertEquals(NetworkException.Kind.CANNOT_CONNECT, ((NetworkException) error.get()).kind());
        assertEquals("fake-ui", callbackThread.get().getName());
    }

    @Test
    void reportsAnErrorInsteadOfThrowingAfterClose() throws IOException {
        ClientNetwork network = new ClientNetwork(new ClientConfig("localhost", 5000), Runnable::run);
        network.close();
        AtomicReference<Throwable> error = new AtomicReference<>();

        network.sendAsync(Request.of(Operation.LOGIN), response -> { }, error::set);

        assertTrue(error.get() != null, "a closed client must report an error through the callback");
    }
}
