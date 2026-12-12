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
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serves one connected client: reads framed requests, dispatches them, writes framed responses,
 * and cleans up on disconnect.
 *
 * <p>TODO(network): enforce an idle/read timeout and refine the disconnect policy for half-open or
 * abusive clients (owner: networking).</p>
 */
public final class ClientHandler implements Runnable {

    private static final Logger LOG = Logger.getLogger(ClientHandler.class.getName());

    private final Socket socket;
    private final RequestDispatcher dispatcher;

    public ClientHandler(Socket socket, RequestDispatcher dispatcher) {
        this.socket = socket;
        this.dispatcher = dispatcher;
    }

    @Override
    public void run() {
        String peer = String.valueOf(socket.getRemoteSocketAddress());
        LOG.info(() -> "Client connected: " + peer);

        try (Socket client = socket;
             DataInputStream in = new DataInputStream(new BufferedInputStream(client.getInputStream()));
             DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()))) {

            while (!client.isClosed()) {
                Request request;
                try {
                    request = Codec.readRequest(in);
                } catch (EOFException e) {
                    LOG.info(() -> "Client closed the connection: " + peer);
                    break;
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Malformed request from " + peer + "; closing", e);
                    break;
                }

                Response response;
                try {
                    response = dispatcher.handle(request);
                } catch (RuntimeException e) {
                    LOG.log(Level.SEVERE, "Unhandled error for operation " + request.operation(), e);
                    response = Response.error("Internal server error");
                }

                try {
                    Codec.writeResponse(out, response);
                    out.flush();
                } catch (IOException e) {
                    LOG.log(Level.WARNING, "Failed to send response to " + peer + "; closing", e);
                    break;
                }
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Connection error with " + peer, e);
        } finally {
            LOG.info(() -> "Client disconnected: " + peer);
        }
    }
}
