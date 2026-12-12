package edu.smartuniversity.server.connection;

import java.util.Objects;
import java.util.Properties;

/**
 * JDBC connection settings loaded from {@code db.properties} on the server classpath.
 *
 * <p>Copy {@code src/main/resources/db.properties.example} to
 * {@code src/main/resources/db.properties} and fill in your local values. The real
 * {@code db.properties} file is git-ignored and must never be committed.</p>
 */
public record DatabaseConfig(String url, String username, String password) {

    public DatabaseConfig {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
    }

    /**
     * Loads {@code /db.properties} from the server classpath.
     *
     * @throws IllegalStateException when the file is missing or incomplete
     */
    public static DatabaseConfig load() {
        try (var in = DatabaseConfig.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "db.properties not found on the server classpath. Copy "
                                + "server/src/main/resources/db.properties.example to "
                                + "server/src/main/resources/db.properties and edit it.");
            }
            Properties properties = new Properties();
            properties.load(in);
            return new DatabaseConfig(
                    required(properties, "db.url"),
                    required(properties, "db.username"),
                    required(properties, "db.password"));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not read db.properties", e);
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required database property: " + key);
        }
        return value;
    }
}
