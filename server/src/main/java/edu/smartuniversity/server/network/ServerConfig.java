package edu.smartuniversity.server.network;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * All network settings of the server in one place.
 *
 * <p>Each value is read from the first source that defines it:</p>
 * <ol>
 *   <li>command-line argument (port only) or system property ({@code -Dsmartuni.server.*})</li>
 *   <li>environment variable (port only: {@code SMART_UNI_PORT})</li>
 *   <li>optional {@code server.properties} file on the classpath</li>
 *   <li>the defaults below</li>
 * </ol>
 *
 * <p>A wrong value stops the server at startup with a clear message instead of failing later.</p>
 *
 * @param port               TCP port to listen on ({@code 0} = any free port, used by tests)
 * @param poolSize           number of worker threads = maximum number of connected clients
 * @param idleTimeoutSeconds a client that sends nothing for this long is disconnected
 */
public record ServerConfig(int port, int poolSize, int idleTimeoutSeconds) {

    public static final int DEFAULT_PORT = 5000;
    public static final int DEFAULT_POOL_SIZE = 16;
    public static final int DEFAULT_IDLE_TIMEOUT_SECONDS = 300;

    public ServerConfig {
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535: " + port);
        }
        if (poolSize < 1) {
            throw new IllegalArgumentException("Pool size must be at least 1: " + poolSize);
        }
        if (idleTimeoutSeconds < 1) {
            throw new IllegalArgumentException("Idle timeout must be at least 1 second: " + idleTimeoutSeconds);
        }
    }

    /** Settings used when nothing is configured. */
    public static ServerConfig defaults() {
        return new ServerConfig(DEFAULT_PORT, DEFAULT_POOL_SIZE, DEFAULT_IDLE_TIMEOUT_SECONDS);
    }

    /** Idle timeout in milliseconds, the unit {@code Socket#setSoTimeout} expects. */
    public int idleTimeoutMillis() {
        return idleTimeoutSeconds * 1000;
    }

    /**
     * Builds the configuration for a real server start.
     *
     * @param args command-line arguments; the first one, when present, is the port
     * @throws IllegalArgumentException when a configured value is not a valid number or is out of range
     */
    public static ServerConfig load(String[] args) {
        Properties file = loadFile();

        String portText = args.length > 0
                ? args[0]
                : firstNonBlank(System.getenv("SMART_UNI_PORT"),
                        System.getProperty("smartuni.server.port"),
                        file.getProperty("server.port"));
        String poolText = firstNonBlank(System.getProperty("smartuni.server.poolSize"),
                file.getProperty("server.poolSize"));
        String idleText = firstNonBlank(System.getProperty("smartuni.server.idleTimeoutSeconds"),
                file.getProperty("server.idleTimeoutSeconds"));

        return new ServerConfig(
                parse("port", portText, DEFAULT_PORT),
                parse("poolSize", poolText, DEFAULT_POOL_SIZE),
                parse("idleTimeoutSeconds", idleText, DEFAULT_IDLE_TIMEOUT_SECONDS));
    }

    private static Properties loadFile() {
        Properties properties = new Properties();
        try (InputStream in = ServerConfig.class.getResourceAsStream("/server.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read server.properties: " + e.getMessage(), e);
        }
        return properties;
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate.trim();
            }
        }
        return null;
    }

    private static int parse(String name, String text, int defaultValue) {
        if (text == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid value for " + name + ": '" + text + "'");
        }
    }
}
