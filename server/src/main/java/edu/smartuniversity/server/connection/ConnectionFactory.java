package edu.smartuniversity.server.connection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Creates JDBC connections for the server. Only the server module may use this class; the client
 * has no JDBC dependency at all.
 *
 * <p>The server owns transactions: services call {@link Connection#setAutoCommit(boolean)} and
 * commit/rollback around multi-statement operations.</p>
 */
public final class ConnectionFactory {

    private final DatabaseConfig config;

    public ConnectionFactory(DatabaseConfig config) {
        this.config = config;
    }

    /** Loads the configuration from the classpath and creates a factory. */
    public static ConnectionFactory fromClasspath() {
        return new ConnectionFactory(DatabaseConfig.load());
    }

    /**
     * Opens a new connection. Callers must close it (try-with-resources) and are responsible for
     * transaction boundaries.
     */
    public Connection openConnection() throws SQLException {
        // TODO(db): consider a small connection pool instead of DriverManager per request.
        return DriverManager.getConnection(config.url(), config.username(), config.password());
    }
}
