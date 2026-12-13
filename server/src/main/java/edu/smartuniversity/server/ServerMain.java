package edu.smartuniversity.server;

import edu.smartuniversity.server.network.ServerConfig;
import edu.smartuniversity.server.network.UniversityServer;

import java.net.BindException;

/**
 * Entry point of the application server.
 *
 * <p>Usage: {@code java edu.smartuniversity.server.ServerMain [port]}. Every setting (port, number
 * of workers, idle timeout) and where it can come from is described in {@link ServerConfig}.</p>
 */
public final class ServerMain {

    private ServerMain() {
    }

    public static void main(String[] args) {
        ServerConfig config;
        try {
            config = ServerConfig.load(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.exit(2);
            return;
        }

        UniversityServer server = new UniversityServer(config);
        // Ctrl+C / SIGTERM: disconnect clients cleanly before the JVM exits. The message is printed
        // directly because the logging framework may already be closed during JVM shutdown.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
            System.out.println("UniHub server stopped.");
        }, "server-shutdown"));

        try {
            server.start(); // blocks until the server is shut down
        } catch (BindException e) {
            System.err.println("Port " + config.port() + " is already in use. "
                    + "Stop the other server or choose another port.");
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Server failed to start: " + e.getMessage());
            System.exit(1);
        }
    }
}
