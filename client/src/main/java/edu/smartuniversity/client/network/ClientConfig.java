package edu.smartuniversity.client.network;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Connection settings for the client.
 *
 * <p>Values come from, in order: system properties ({@code -Dsmartuni.server.host=...}), an optional
 * {@code client.properties} on the classpath, then the defaults below. A bad number in a file is
 * ignored (with a warning) so the login screen can still open and show a useful error.</p>
 *
 * @param host             server host name or IP address
 * @param port             server TCP port
 * @param connectTimeoutMs how long to wait while opening the connection
 * @param readTimeoutMs    how long to wait for the server's answer
 */
public record ClientConfig(String host, int port, int connectTimeoutMs, int readTimeoutMs) {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5000;
    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 5_000;
    public static final int DEFAULT_READ_TIMEOUT_MS = 15_000;

    private static final System.Logger LOG = System.getLogger(ClientConfig.class.getName());

    public ClientConfig {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Server host must not be empty");
        }
        if (port < 1 || port > 65_535) {
            throw new IllegalArgumentException("Server port must be between 1 and 65535: " + port);
        }
        if (connectTimeoutMs < 1 || readTimeoutMs < 1) {
            throw new IllegalArgumentException("Timeouts must be positive");
        }
    }

    /** Settings with the default timeouts. */
    public ClientConfig(String host, int port) {
        this(host, port, DEFAULT_CONNECT_TIMEOUT_MS, DEFAULT_READ_TIMEOUT_MS);
    }

    public static ClientConfig load() {
        Properties file = loadFile();
        String host = setting(file, "host", DEFAULT_HOST);
        try {
            return new ClientConfig(host,
                    number(file, "port", DEFAULT_PORT),
                    number(file, "connectTimeoutMs", DEFAULT_CONNECT_TIMEOUT_MS),
                    number(file, "readTimeoutMs", DEFAULT_READ_TIMEOUT_MS));
        } catch (IllegalArgumentException e) {
            LOG.log(System.Logger.Level.WARNING, "Invalid client settings ({0}); using defaults", e.getMessage());
            return new ClientConfig(DEFAULT_HOST, DEFAULT_PORT);
        }
    }

    private static Properties loadFile() {
        Properties properties = new Properties();
        try (InputStream in = ClientConfig.class.getResourceAsStream("/client.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Could not read client.properties", e);
        }
        return properties;
    }

    /** System property {@code smartuni.server.<name>} wins over file key {@code server.<name>}. */
    private static String setting(Properties file, String name, String defaultValue) {
        return System.getProperty("smartuni.server." + name, file.getProperty("server." + name, defaultValue));
    }

    private static int number(Properties file, String name, int defaultValue) {
        String text = setting(file, name, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + text + "' is not a number for server." + name);
        }
    }
}
