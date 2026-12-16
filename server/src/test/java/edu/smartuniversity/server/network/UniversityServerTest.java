package edu.smartuniversity.server.network;

import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.Codec;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starts a real server on a free port and talks to it through real sockets. */
class UniversityServerTest {

    private UniversityServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.shutdown();
        }
    }

    private UniversityServer startServer(ServerConfig config, RequestDispatcher dispatcher) throws IOException {
        server = new UniversityServer(config, dispatcher);
        server.startInBackground();
        return server;
    }

    private static RequestDispatcher greetingDispatcher() {
        return new RequestDispatcher().with(Operation.LOGIN,
                (request, session) -> Response.ok("hello " + request.requiredString("username")));
    }

    @Test
    void answersARequestOverARealSocket() throws Exception {
        startServer(new ServerConfig(0, 4, 30), greetingDispatcher());

        try (TestClient client = new TestClient(server.port())) {
            Response response = client.call(Request.request(Operation.LOGIN, "username", "sara"));

            assertTrue(response.success());
            assertEquals("hello sara", response.message());
        }
    }

    @Test
    void oneConnectionCanCarryManyRequests() throws Exception {
        startServer(new ServerConfig(0, 4, 30), greetingDispatcher());

        try (TestClient client = new TestClient(server.port())) {
            for (int i = 0; i < 5; i++) {
                assertEquals("hello user" + i,
                        client.call(Request.request(Operation.LOGIN, "username", "user" + i)).message());
            }
        }
    }

    @Test
    void servesSeveralClientsAtTheSameTime() throws Exception {
        int clients = 8;
        CountDownLatch allInsideHandler = new CountDownLatch(clients);
        // Each handler waits for all the others. This can only succeed if the server really runs
        // them in parallel; a one-client-at-a-time server would hit the timeout.
        RequestDispatcher dispatcher = new RequestDispatcher().with(Operation.LOGOUT, (request, session) -> {
            allInsideHandler.countDown();
            boolean together = allInsideHandler.await(5, TimeUnit.SECONDS);
            return together ? Response.ok("together") : Response.error("served one at a time");
        });
        startServer(new ServerConfig(0, clients, 30), dispatcher);

        ExecutorService pool = Executors.newFixedThreadPool(clients);
        try {
            List<Future<Response>> results = new ArrayList<>();
            for (int i = 0; i < clients; i++) {
                results.add(pool.submit(() -> {
                    try (TestClient client = new TestClient(server.port())) {
                        return client.call(Request.of(Operation.LOGOUT));
                    }
                }));
            }
            for (Future<Response> result : results) {
                assertEquals("together", result.get(10, TimeUnit.SECONDS).message());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void connectionSurvivesAFailingHandler() throws Exception {
        RequestDispatcher dispatcher = greetingDispatcher().with(Operation.LOGOUT, (request, session) -> {
            throw new IllegalStateException("boom");
        });
        startServer(new ServerConfig(0, 4, 30), dispatcher);

        try (TestClient client = new TestClient(server.port())) {
            assertFalse(client.call(Request.of(Operation.LOGOUT)).success());
            assertEquals("hello sara", client.call(Request.request(Operation.LOGIN, "username", "sara")).message());
        }
    }

    @Test
    void disconnectsAClientThatStaysSilent() throws Exception {
        startServer(new ServerConfig(0, 4, 1), greetingDispatcher()); // 1 second idle timeout

        try (TestClient client = new TestClient(server.port())) {
            long start = System.nanoTime();
            assertThrows(IOException.class, client::readResponse); // the server hangs up on us
            long seconds = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - start);
            assertTrue(seconds < 4, "idle client should be dropped after about 1 second but took " + seconds);
        }
        assertTrue(waitFor(() -> server.activeClients() == 0));
    }

    @Test
    void shutdownDisconnectsConnectedClients() throws Exception {
        startServer(new ServerConfig(0, 4, 30), greetingDispatcher());

        try (TestClient client = new TestClient(server.port())) {
            client.call(Request.request(Operation.LOGIN, "username", "sara")); // make sure it is registered
            server.shutdown();

            assertFalse(server.isRunning());
            assertThrows(IOException.class, client::readResponse);
        }
        assertEquals(0, server.activeClients());
    }

    @Test
    void tellsExtraClientsThatTheServerIsBusy() throws Exception {
        startServer(new ServerConfig(0, 1, 30), greetingDispatcher()); // room for one client only

        try (TestClient first = new TestClient(server.port())) {
            first.call(Request.request(Operation.LOGIN, "username", "sara")); // now it holds the only slot

            try (TestClient second = new TestClient(server.port())) {
                Response busy = second.call(Request.request(Operation.LOGIN, "username", "omar"));
                assertFalse(busy.success());
                assertTrue(busy.message().toLowerCase().contains("busy"), busy.message());
            }

            // The first client is unaffected.
            assertEquals("hello sara", first.call(Request.request(Operation.LOGIN, "username", "sara")).message());
        }
    }

    @Test
    void countsConnectedClients() throws Exception {
        startServer(new ServerConfig(0, 4, 30), greetingDispatcher());

        TestClient first = new TestClient(server.port());
        TestClient second = new TestClient(server.port());
        assertTrue(waitFor(() -> server.activeClients() == 2));

        first.close();
        assertTrue(waitFor(() -> server.activeClients() == 1));
        second.close();
        assertTrue(waitFor(() -> server.activeClients() == 0));
    }

    @Test
    void canBeRestartedAfterShutdown() throws Exception {
        startServer(new ServerConfig(0, 2, 30), greetingDispatcher());
        server.shutdown();

        server.startInBackground();
        try (TestClient client = new TestClient(server.port())) {
            assertEquals("hello sara", client.call(Request.request(Operation.LOGIN, "username", "sara")).message());
        }
    }

    // ----------------------------------------------------------------- configuration

    @Test
    void configRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(70_000, 4, 30));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(5000, 0, 30));
        assertThrows(IllegalArgumentException.class, () -> new ServerConfig(5000, 4, 0));
    }

    @Test
    void configReadsThePortFromTheFirstArgument() {
        assertEquals(6001, ServerConfig.load(new String[] {"6001"}).port());
        assertThrows(IllegalArgumentException.class, () -> ServerConfig.load(new String[] {"abc"}));
    }

    // ----------------------------------------------------------------------- helpers

    private static boolean waitFor(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(20);
        }
        return condition.getAsBoolean();
    }

    /** A bare-bones client built only from the JDK and the shared codec. */
    private static final class TestClient implements Closeable {
        private final Socket socket;
        private final DataInputStream in;
        private final DataOutputStream out;

        TestClient(int port) throws IOException {
            socket = new Socket("localhost", port);
            socket.setSoTimeout(10_000);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        }

        Response call(Request request) throws IOException {
            Codec.writeRequest(out, request);
            out.flush();
            return readResponse();
        }

        Response readResponse() throws IOException {
            return Codec.readResponse(in);
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}
