package edu.smartuniversity.server.network;

import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.shared.protocol.Codec;
import edu.smartuniversity.shared.responses.Response;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Accepts TCP connections and serves every client on a pooled worker thread.
 *
 * <p>How it works, step by step:</p>
 * <ol>
 *   <li>{@link #bind()} opens the {@link ServerSocket} and creates the worker pool.</li>
 *   <li>The accept loop waits for a client. For each one it hands a {@link ClientHandler} to the pool.</li>
 *   <li>A client keeps its worker thread until it disconnects, so the pool size is also the maximum
 *       number of connected clients. Extra clients get a polite "server is busy" reply.</li>
 *   <li>{@link #shutdown()} stops accepting, closes every open connection and waits briefly for the
 *       workers to finish.</li>
 * </ol>
 */
public final class UniversityServer implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(UniversityServer.class.getName());

    private static final int REJECT_TIMEOUT_MS = 2_000;
    private static final int SHUTDOWN_WAIT_SECONDS = 3;
    private static final int ACCEPT_ERROR_PAUSE_MS = 100;

    private final ServerConfig config;
    private final RequestDispatcher dispatcher;
    private final Object lifecycleLock = new Object();
    private final AtomicInteger activeClients = new AtomicInteger();
    private final Set<Socket> openSockets = ConcurrentHashMap.newKeySet();

    private volatile boolean running;
    private ServerSocket serverSocket;
    private ExecutorService executor;

    public UniversityServer(ServerConfig config, RequestDispatcher dispatcher) {
        this.config = config;
        this.dispatcher = dispatcher;
    }

    public UniversityServer(ServerConfig config) {
        this(config, new RequestDispatcher());
    }

    public UniversityServer(int port, int poolSize) {
        this(port, poolSize, new RequestDispatcher());
    }

    public UniversityServer(int port, int poolSize, RequestDispatcher dispatcher) {
        this(new ServerConfig(port, poolSize, ServerConfig.DEFAULT_IDLE_TIMEOUT_SECONDS), dispatcher);
    }

    /** Binds the port and runs the accept loop on the calling thread until {@link #shutdown()}. */
    public void start() throws IOException {
        ServerSocket listener = bind();
        acceptLoop(listener);
    }

    /** Binds the port, then runs the accept loop on a background thread and returns at once. */
    public void startInBackground() throws IOException {
        ServerSocket listener = bind();
        Thread acceptor = new Thread(() -> acceptLoop(listener), "university-acceptor");
        acceptor.setDaemon(true);
        acceptor.start();
    }

    private ServerSocket bind() throws IOException {
        synchronized (lifecycleLock) {
            if (running) {
                throw new IllegalStateException("Server is already running");
            }
            ServerSocket listener = new ServerSocket();
            try {
                listener.setReuseAddress(true); // allows a quick restart on the same port
                listener.bind(new InetSocketAddress(config.port()));
            } catch (IOException e) {
                closeQuietly(listener);
                throw e;
            }
            serverSocket = listener;
            // TODO(logic): ExecutorService sizing, backpressure and graceful drain are owned by
            // server logic & integration; the accept loop and socket lifecycle are networking.
            executor = Executors.newFixedThreadPool(config.poolSize(), new NamedThreadFactory());
            running = true;
            LOG.info(() -> "UniHub server listening on port " + listener.getLocalPort()
                    + " (max clients: " + config.poolSize()
                    + ", idle timeout: " + config.idleTimeoutSeconds() + "s)");
            return listener;
        }
    }

    private void acceptLoop(ServerSocket listener) {
        while (running) {
            try {
                Socket socket = listener.accept();
                dispatch(socket);
            } catch (IOException e) {
                if (!running) {
                    break; // shutdown() closed the listener on purpose
                }
                LOG.log(Level.WARNING, "Failed to accept a connection", e);
                pause(ACCEPT_ERROR_PAUSE_MS); // avoid a tight error loop (e.g. too many open files)
            }
        }
    }

    /** Gives the new connection to a worker, or turns it away when every worker is busy. */
    private void dispatch(Socket socket) {
        if (activeClients.incrementAndGet() > config.poolSize()) {
            activeClients.decrementAndGet();
            rejectBusy(socket);
            return;
        }
        openSockets.add(socket);
        try {
            executor.execute(() -> serve(socket));
        } catch (RejectedExecutionException e) { // the server is shutting down
            release(socket);
        }
    }

    private void serve(Socket socket) {
        try {
            new ClientHandler(socket, dispatcher, config.idleTimeoutMillis()).run();
        } finally {
            release(socket);
        }
    }

    private void release(Socket socket) {
        openSockets.remove(socket);
        activeClients.decrementAndGet();
        closeQuietly(socket);
    }

    /**
     * Answers the client's first request with "server busy" and closes the connection.
     *
     * <p>It reads the request first so the close is clean; closing a socket that still has unread
     * data can reset the connection and the client would never see the message. This runs on its own
     * short-lived thread so a slow client cannot block the accept loop.</p>
     */
    private void rejectBusy(Socket socket) {
        LOG.warning(() -> "Server is full; rejecting " + socket.getRemoteSocketAddress());
        Thread thread = new Thread(() -> {
            try (Socket client = socket) {
                client.setSoTimeout(REJECT_TIMEOUT_MS);
                DataInputStream in = new DataInputStream(new BufferedInputStream(client.getInputStream()));
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(client.getOutputStream()));
                Codec.readRequest(in);
                Codec.writeResponse(out, Response.error("Server is busy, please try again in a moment"));
                out.flush();
            } catch (IOException e) {
                LOG.log(Level.FINE, "Could not deliver the busy reply", e);
            }
        }, "university-reject");
        thread.setDaemon(true);
        thread.start();
    }

    /** Stops accepting, disconnects every client and waits briefly for workers. Safe to call twice. */
    public void shutdown() {
        ExecutorService pool;
        synchronized (lifecycleLock) {
            if (!running) {
                return;
            }
            running = false;
            LOG.info("Stopping UniHub server...");
            closeQuietly(serverSocket);
            pool = executor;
        }
        // Workers sit in a blocking read(); closing their sockets is what wakes them up.
        openSockets.forEach(UniversityServer::closeQuietly);
        pool.shutdown();
        try {
            if (!pool.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        LOG.info("UniHub server stopped");
    }

    @Override
    public void close() {
        shutdown();
    }

    public boolean isRunning() {
        return running;
    }

    /** The port actually in use (useful when the configured port is 0). */
    public int port() {
        synchronized (lifecycleLock) {
            return serverSocket != null && running ? serverSocket.getLocalPort() : config.port();
        }
    }

    /** Number of clients currently connected. */
    public int activeClients() {
        return activeClients.get();
    }

    private static void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException e) {
                LOG.log(Level.FINE, "Ignoring error while closing a resource", e);
            }
        }
    }

    private static final class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "university-worker-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}
