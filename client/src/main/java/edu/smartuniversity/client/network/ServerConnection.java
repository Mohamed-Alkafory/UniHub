package edu.smartuniversity.client.network;

import edu.smartuniversity.shared.protocol.Codec;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * One transport connection to the application server, using the shared {@link Codec}.
 *
 * <p>{@link #send(Request)} is synchronized because a single socket can only carry one
 * request/response exchange at a time. Callers must never invoke it on the JavaFX application
 * thread; use {@link ClientNetwork#sendAsync} instead.</p>
 *
 * <p>TODO(network): distinguish timeout/disconnect failures and define a reconnect/backoff policy
 * (owner: networking).</p>
 */
public final class ServerConnection implements Closeable {

    private static final int CONNECT_TIMEOUT_MS = 5_000;
    private static final int READ_TIMEOUT_MS = 15_000;

    private final String host;
    private final int port;

    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;

    public ServerConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /**
     * Sends one request and blocks until its response arrives.
     *
     * @throws IOException when the connection cannot be established or is lost
     */
    public synchronized Response send(Request request) throws IOException {
        try {
            ensureConnected();
            Codec.writeRequest(out, request);
            out.flush();
            return Codec.readResponse(in);
        } catch (IOException e) {
            // The stream may be half-consumed after a failure; force a fresh connection next time.
            closeQuietly();
            throw e;
        }
    }

    public synchronized boolean isConnected() {
        return socket != null && socket.isConnected() && !socket.isClosed();
    }

    private void ensureConnected() throws IOException {
        if (isConnected()) {
            return;
        }
        Socket fresh = new Socket();
        try {
            fresh.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            fresh.setSoTimeout(READ_TIMEOUT_MS);
            this.socket = fresh;
            this.in = new DataInputStream(new BufferedInputStream(fresh.getInputStream()));
            this.out = new DataOutputStream(new BufferedOutputStream(fresh.getOutputStream()));
        } catch (IOException e) {
            try {
                fresh.close();
            } catch (IOException ignored) {
                // Nothing useful to do here.
            }
            throw new IOException("Cannot connect to server at " + host + ":" + port, e);
        }
    }

    @Override
    public synchronized void close() {
        closeQuietly();
    }

    private void closeQuietly() {
        // Closing the socket is enough; it also closes both streams.
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Best-effort close.
            }
        }
        socket = null;
        in = null;
        out = null;
    }
}
