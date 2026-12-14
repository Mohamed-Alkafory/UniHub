package edu.smartuniversity.server.dao;

/**
 * Unchecked wrapper for {@link java.sql.SQLException}.
 *
 * <p>The DAO interfaces do not declare {@code throws SQLException}, so the JDBC implementations
 * wrap the checked exception here. Services can catch {@code SQLException} for connection
 * problems and this type for statement problems, and the SQL text never reaches the client.</p>
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Wraps a {@link java.sql.SQLException} with a short description of the failed operation. */
    public static DataAccessException wrap(String operation, java.sql.SQLException cause) {
        return new DataAccessException("Database error while " + operation + ".", cause);
    }
}
