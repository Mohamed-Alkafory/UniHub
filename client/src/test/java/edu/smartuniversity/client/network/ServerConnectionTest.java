package edu.smartuniversity.client.network;

import edu.smartuniversity.client.network.NetworkException.Kind;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.Codec;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the client transport against a tiny fake server written with plain sockets. */
class ServerConnectionTest {

    private ServerSocket fakeServer;
    private ServerConnection connection;

    @AfterEach
    void cleanUp() throws IOException {
        if (connection != null) {
            connection.close();
        }
        if (fakeServer != null) {
            fakeServer.close();
        }
    }

    @Test
    void sendsARequestAndReturnsTheResponse() throws Exception {
        fakeServer = new ServerSocket(0);
        runFakeServer(Integer.MAX_VALUE); // keeps every connection open
        connection = new ServerConnection("localhost", fakeServer.getLocalPort());

        Response response = connection.send(Request.of(Operation.GET_COURSES));

        assertTrue(response.success());
        assertEquals("echo GET_COURSES", response.message());
        assertTrue(connection.isConnected());
    }

    @Test
    void reportsCannotConnectWhenNoServerIsListening() throws Exception {
        int unusedPort;
        try (ServerSocket probe = new ServerSocket(0)) {
            unusedPort = probe.getLocalPort(); // free the port again so nobody listens on it
        }
        connection = new ServerConnection("localhost", unusedPort);

        NetworkException error = assertThrows(NetworkException.class,
                () -> connection.send(Request.of(Operation.LOGIN)));

        assertEquals(Kind.CANNOT_CONNECT, error.kind());
        assertTrue(error.getMessage().contains("localhost:" + unusedPort), error.getMessage());
        assertFalse(connection.isConnected());
    }

    @Test
    void reportsTimeoutWhenTheServerNeverAnswers() throws Exception {
        fakeServer = new ServerSocket(0);
        CountDownLatch release = new CountDownLatch(1);
        startThread(() -> {
            try (Socket ignored = fakeServer.accept()) {
                release.await(5, TimeUnit.SECONDS); // accept, then stay silent
            } catch (IOException | InterruptedException e) {
                // test is over
            }
        });
        connection = new ServerConnection("localhost", fakeServer.getLocalPort(), 1_000, 300);

        NetworkException error = assertThrows(NetworkException.class,
                () -> connection.send(Request.of(Operation.LOGIN)));
        release.countDown();

        assertEquals(Kind.TIMEOUT, error.kind());
        assertFalse(connection.isConnected()); // a half-read connection is discarded
    }

    @Test
    void reconnectsTransparentlyAfterTheServerClosedAnIdleConnection() throws Exception {
        fakeServer = new ServerSocket(0);
        AtomicInteger connectionsSeen = new AtomicInteger();
        runFakeServer(1, connectionsSeen); // each connection answers ONE request, then hangs up
        connection = new ServerConnection("localhost", fakeServer.getLocalPort());

        assertEquals("echo LOGIN", connection.send(Request.of(Operation.LOGIN)).message());
        // The fake server has now closed that connection. The next call must still succeed.
        assertEquals("echo GET_COURSES", connection.send(Request.of(Operation.GET_COURSES)).message());

        assertEquals(2, connectionsSeen.get());
    }

    @Test
    void reportsConnectionLostWhenTheServerHangsUpOnAFreshConnection() throws Exception {
        fakeServer = new ServerSocket(0);
        startThread(() -> {
            try (Socket socket = fakeServer.accept()) {
                // accept and close immediately without answering
            } catch (IOException e) {
                // test is over
            }
        });
        connection = new ServerConnection("localhost", fakeServer.getLocalPort());

        NetworkException error = assertThrows(NetworkException.class,
                () -> connection.send(Request.of(Operation.LOGIN)));

        assertEquals(Kind.CONNECTION_LOST, error.kind());
    }

    // ----------------------------------------------------------------------- helpers

    private void runFakeServer(int requestsPerConnection) {
        runFakeServer(requestsPerConnection, new AtomicInteger());
    }

    /** Answers every request with {@code "echo <OPERATION>"}; closes a connection after N requests. */
    private void runFakeServer(int requestsPerConnection, AtomicInteger connectionsSeen) {
        startThread(() -> {
            try {
                while (!fakeServer.isClosed()) {
                    Socket socket = fakeServer.accept();
                    connectionsSeen.incrementAndGet();
                    startThread(() -> answer(socket, requestsPerConnection));
                }
            } catch (IOException e) {
                // server socket closed: test is over
            }
        });
    }

    private static void answer(Socket socket, int requestsPerConnection) {
        try (socket) {
            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            for (int i = 0; i < requestsPerConnection; i++) {
                Request request = Codec.readRequest(in);
                Codec.writeResponse(out, Response.ok("echo " + request.operation()));
                out.flush();
            }
        } catch (IOException e) {
            // client went away
        }
    }

    private static void startThread(Runnable runnable) {
        Thread thread = new Thread(runnable, "fake-server");
        thread.setDaemon(true);
        thread.start();
    }
}
