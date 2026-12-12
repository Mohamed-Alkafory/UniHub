package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Data access for the {@code users} table.
 *
 * <p>Every method takes a {@link Connection} so the service layer owns the transaction; DAOs
 * never open or close connections. TODO(db): implement with {@code PreparedStatement}.</p>
 */
public interface UserDao {

    Optional<User> findById(Connection connection, int userId);

    Optional<User> findByUsername(Connection connection, String username);

    List<User> findAll(Connection connection);

    /** Inserts and returns the generated user id. */
    int insert(Connection connection, User user);

    boolean update(Connection connection, User user);

    boolean delete(Connection connection, int userId);
}
