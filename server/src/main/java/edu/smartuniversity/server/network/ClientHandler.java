package edu.smartuniversity.server.network;

import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.shared.protocol.Codec;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serves one connected client for as long as it stays connected.
 *
 * <p>The loop is simple: read one request, ask the {@link RequestDispatcher} for the answer, write
 * one response. The connection ends when the client disconnects, stays silent for longer than the
 * idle timeout, or sends something the server cannot understand.</p>
 *
 * <p>Passwords travel inside requests, so request contents are never logged.</p>
 */
public final class ClientHandler implements Runnable {

    private static final Logger LOG = Logger.getLogger(ClientHandler.class.getName());

    private final Socket socket;
    private final RequestDispatcher dispatcher;
    private final int idleTimeoutMillis;

    public ClientHandler(Socket socket, RequestDispatcher dispatcher, int idleTimeoutMillis) {
        this.socket = socket;
        this.dispatcher = dispatcher;
        this.idleTimeoutMillis = idleTimeoutMillis;
    }

    @Override
    public void run() {
        String peer = String.valueOf(socket.getRemoteSocketAddress());
        LOG.info(() -> "Client connected: " + peer);

        try (Socket client = socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(client.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()))) {

            client.setSoTimeout(idleTimeoutMillis); // a silent client is disconnected after this long
            client.setTcpNoDelay(true);             // small messages: send them immediately
            client.setKeepAlive(true);              // let the OS detect dead peers
            serveRequests(in, out, peer);

        } catch (IOException e) {
            LOG.log(Level.WARNING, "Connection error with " + peer, e);
        } finally {
            LOG.info(() -> "Client disconnected: " + peer);
        }
    }

    private void serveRequests(DataInputStream in, DataOutputStream out, String peer) {
        while (!socket.isClosed()) {
            Request request;
            try {
                request = Codec.readRequest(in);
            } catch (EOFException e) {
                LOG.info(() -> "Client closed the connection: " + peer);
                return;
            } catch (SocketTimeoutException e) {
                LOG.info(() -> "Closing idle connection: " + peer);
                return;
            } catch (SocketException e) {
                LOG.info(() -> "Connection with " + peer + " ended: " + e.getMessage());
                return;
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Malformed request from " + peer + "; closing", e);
                return;
            }

            Response response = process(request);

            try {
                Codec.writeResponse(out, response);
                out.flush();
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to send response to " + peer + "; closing", e);
                return;
            }
        }
    }

    /** Runs one request; a bug in a handler must never kill the connection or leak a stack trace. */
    private Response process(Request request) {
        try {
            return dispatcher.handle(request);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Unhandled error for operation " + request.operation(), e);
            return Response.error("Internal server error");
        }
    }
}
