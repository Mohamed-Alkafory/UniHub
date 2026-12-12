package edu.smartuniversity.server;

import edu.smartuniversity.server.network.UniversityServer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point of the application server.
 *
 * <p>Usage: {@code java edu.smartuniversity.server.ServerMain [port]}. The port defaults to
 * 5000, or the value of the {@code SMART_UNI_PORT} environment variable.</p>
 */
public final class ServerMain {

    private static final int DEFAULT_PORT = 5000;
    private static final int DEFAULT_POOL_SIZE = 16;

    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        int poolSize = Integer.parseInt(
                System.getProperty("smartuni.server.poolSize", String.valueOf(DEFAULT_POOL_SIZE)));

        UniversityServer server = new UniversityServer(port, poolSize);
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown, "server-shutdown"));

        // TODO(network): load TLS/socket timeouts and configuration from a server.properties file.
        server.start();
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            return Integer.parseInt(args[0]);
        }
        String fromEnv = System.getenv("SMART_UNI_PORT");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return Integer.parseInt(fromEnv);
        }
        return DEFAULT_PORT;
    }

    /**
     * Kept as a reminder of the intended threading model: one bounded pool serves all clients,
     * so a slow client cannot exhaust the JVM.
     */
    static ExecutorService newPool(int poolSize) {
        return Executors.newFixedThreadPool(poolSize);
    }
}
