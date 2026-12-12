package edu.smartuniversity.client.network;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Connection settings for the client. Values come from, in order: system properties, an optional
 * {@code client.properties} on the classpath, then the defaults below.
 */
public record ClientConfig(String host, int port) {

    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5000;

    public static ClientConfig load() {
        Properties properties = new Properties();
        try (InputStream in = ClientConfig.class.getResourceAsStream("/client.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            // Configuration is optional; fall back to defaults.
            System.getLogger(ClientConfig.class.getName())
                    .log(System.Logger.Level.WARNING, "Could not read client.properties", e);
        }

        String host = System.getProperty("smartuni.server.host",
                properties.getProperty("server.host", DEFAULT_HOST));
        int port = Integer.parseInt(System.getProperty("smartuni.server.port",
                properties.getProperty("server.port", String.valueOf(DEFAULT_PORT))));
        return new ClientConfig(host, port);
    }
}
