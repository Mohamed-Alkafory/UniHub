package edu.smartuniversity.server.services;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Supplies a new database connection to a service.
 *
 * <p>DAOs receive a {@link Connection} from the caller, so services need a way to open one. In
 * production this is {@code ConnectionFactory::openConnection}; in unit tests it can return
 * {@code null} because the fake DAO does not use it.</p>
 */
@FunctionalInterface
public interface ConnectionProvider {

    Connection open() throws SQLException;
}
