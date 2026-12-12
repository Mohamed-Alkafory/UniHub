package edu.smartuniversity.server.network;

import edu.smartuniversity.server.handlers.RequestDispatcher;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Accepts TCP connections and serves every client on a pooled worker thread.
 *
 * <p>The accept loop runs on the calling thread; each connection is handed to a bounded
 * {@link ExecutorService}. This satisfies the requirement that multiple clients are served
 * concurrently without spawning one unbounded thread per connection.</p>
 */
public final class UniversityServer implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(UniversityServer.class.getName());

    private final int port;
    private final int poolSize;
    private final RequestDispatcher dispatcher;
    private final Object lifecycleLock = new Object();

    private volatile boolean running;
    private ServerSocket serverSocket;
    private ExecutorService executor;

    public UniversityServer(int port, int poolSize) {
        this(port, poolSize, new RequestDispatcher());
    }

    public UniversityServer(int port, int poolSize, RequestDispatcher dispatcher) {
        this.port = port;
        this.poolSize = poolSize;
        this.dispatcher = dispatcher;
    }

    /**
     * Binds the port and runs the accept loop until {@link #shutdown()} is called.
     */
    public void start() throws IOException {
        synchronized (lifecycleLock) {
            if (running) {
                throw new IllegalStateException("Server is already running");
            }
            serverSocket = new ServerSocket(port);
            // TODO(logic): ExecutorService sizing, backpressure and graceful drain are owned by
            // server logic & integration; the accept loop and socket lifecycle are networking.
            executor = Executors.newFixedThreadPool(poolSize, new NamedThreadFactory());
            running = true;
        }

        LOG.info(() -> "Smart University server listening on port " + port
                + " (worker pool: " + poolSize + ")");

        while (running) {
            try {
                Socket socket = serverSocket.accept();
                executor.submit(new ClientHandler(socket, dispatcher));
            } catch (SocketException e) {
                if (running) {
                    LOG.log(Level.WARNING, "Socket error while accepting a connection", e);
                }
            } catch (IOException e) {
                if (running) {
                    LOG.log(Level.WARNING, "Failed to accept a connection", e);
                }
            }
        }
    }

    /** Stops accepting connections and interrupts workers. Safe to call more than once. */
    public void shutdown() {
        synchronized (lifecycleLock) {
            if (!running) {
                return;
            }
            running = false;
            closeQuietly(serverSocket);
            serverSocket = null;
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
        }
        LOG.info("Smart University server stopped");
    }

    @Override
    public void close() {
        shutdown();
    }

    public boolean isRunning() {
        return running;
    }

    public int port() {
        return port;
    }

    private static void closeQuietly(ServerSocket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                LOG.log(Level.FINE, "Ignoring error while closing server socket", e);
            }
        }
    }

    private static final class NamedThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "university-worker-" + counter.incrementAndGet());
            thread.setDaemon(false);
            return thread;
        }
    }
}
