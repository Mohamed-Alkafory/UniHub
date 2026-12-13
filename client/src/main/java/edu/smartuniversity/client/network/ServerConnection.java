package edu.smartuniversity.client.network;

import edu.smartuniversity.client.network.NetworkException.Kind;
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
import java.net.SocketTimeoutException;

/**
 * One connection to the application server, using the shared {@link Codec}.
 *
 * <p>The connection is opened lazily on the first {@link #send} and re-opened automatically after
 * it breaks. {@link #send} is synchronized because one socket carries one request/response exchange
 * at a time. Never call it on the JavaFX application thread; use {@link ClientNetwork#sendAsync}.</p>
 *
 * <p><strong>Stale connections.</strong> The server closes connections that stay idle for a long
 * time. When a request fails on a connection that was opened earlier, it is sent once more on a
 * fresh connection. A timeout is never retried: the server may still be working on the request.</p>
 */
public final class ServerConnection implements Closeable {

    private final String host;
    private final int port;
    private final int connectTimeoutMs;
    private final int readTimeoutMs;

    private volatile Socket socket; // volatile: close() may be called from another thread
    private DataInputStream in;
    private DataOutputStream out;

    public ServerConnection(ClientConfig config) {
        this(config.host(), config.port(), config.connectTimeoutMs(), config.readTimeoutMs());
    }

    public ServerConnection(String host, int port) {
        this(new ClientConfig(host, port));
    }

    public ServerConnection(String host, int port, int connectTimeoutMs, int readTimeoutMs) {
        this.host = host;
        this.port = port;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
    }

    /**
     * Sends one request and blocks until its response arrives.
     *
     * @throws NetworkException when the server cannot be reached, does not answer, or the
     *                          connection breaks
     */
    public synchronized Response send(Request request) throws NetworkException {
        boolean reusedConnection = isConnected();
        try {
            return exchange(request);
        } catch (NetworkException e) {
            if (reusedConnection && e.kind() == Kind.CONNECTION_LOST) {
                return exchange(request); // the old connection was stale: try once on a new one
            }
            throw e;
        }
    }

    public synchronized boolean isConnected() {
        Socket current = socket; // read once: close() can null the field at any moment
        return current != null && current.isConnected() && !current.isClosed();
    }

    private Response exchange(Request request) throws NetworkException {
        ensureConnected();
        try {
            Codec.writeRequest(out, request);
            out.flush();
            return Codec.readResponse(in);
        } catch (SocketTimeoutException e) {
            closeQuietly(); // the stream may be half-read; start fresh next time
            throw new NetworkException(Kind.TIMEOUT, "The server took too long to respond.", e);
        } catch (IOException e) {
            closeQuietly();
            throw new NetworkException(Kind.CONNECTION_LOST, "The connection to the server was lost.", e);
        }
    }

    private void ensureConnected() throws NetworkException {
        if (isConnected()) {
            return;
        }
        Socket fresh = new Socket();
        try {
            fresh.connect(new InetSocketAddress(host, port), connectTimeoutMs);
            fresh.setSoTimeout(readTimeoutMs);
            fresh.setTcpNoDelay(true);
            fresh.setKeepAlive(true);
            this.socket = fresh;
            this.in = new DataInputStream(new BufferedInputStream(fresh.getInputStream()));
            this.out = new DataOutputStream(new BufferedOutputStream(fresh.getOutputStream()));
        } catch (IOException e) {
            try {
                fresh.close();
            } catch (IOException ignored) {
                // Nothing useful to do here.
            }
            String reason = e instanceof SocketTimeoutException ? " (no answer)" : "";
            throw new NetworkException(Kind.CANNOT_CONNECT,
                    "Cannot connect to the server at " + host + ":" + port + reason
                            + ". Make sure the server is running.", e);
        }
    }

    /**
     * Closes the connection. Deliberately not synchronized: when the application exits while a
     * request is still waiting for its answer, closing the socket makes that waiting read fail at
     * once instead of blocking the exit until the read timeout.
     */
    @Override
    public void close() {
        closeQuietly();
    }

    private void closeQuietly() {
        // Closing the socket also closes both streams.
        Socket current = socket;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
                // Best-effort close.
            }
        }
        socket = null;
        in = null;
        out = null;
    }
}
