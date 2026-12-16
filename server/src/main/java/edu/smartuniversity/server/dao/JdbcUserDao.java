package edu.smartuniversity.server.dao;

import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link UserDao} against the {@code users} table.
 *
 * <p>Every method uses a {@link PreparedStatement} and works on the {@link Connection} the caller
 * passes in, so the service layer still owns the transaction.</p>
 */
public final class JdbcUserDao implements UserDao {

    private static final String COLUMNS =
            "user_id, username, password_hash, full_name, email, role";

    @Override
    public Optional<User> findById(Connection connection, int userId) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readUser(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading user " + userId, e);
        }
    }

    @Override
    public Optional<User> findByUsername(Connection connection, String username) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE username = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(readUser(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("reading user by username", e);
        }
    }

    @Override
    public List<User> findAll(Connection connection) {
        String sql = "SELECT " + COLUMNS + " FROM users ORDER BY user_id";
        List<User> users = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                users.add(readUser(rows));
            }
            return users;
        } catch (SQLException e) {
            throw DataAccessException.wrap("listing users", e);
        }
    }

    @Override
    public int insert(Connection connection, User user) {
        String sql = "INSERT INTO users (username, password_hash, full_name, email, role) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.fullName());
            statement.setString(4, user.email());
            statement.setString(5, user.role().name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("The insert returned no generated key.");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw DataAccessException.wrap("creating user '" + user.username() + "'", e);
        }
    }

    @Override
    public boolean update(Connection connection, User user) {
        String sql = "UPDATE users SET username = ?, password_hash = ?, full_name = ?, "
                + "email = ?, role = ? WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.username());
            statement.setString(2, user.passwordHash());
            statement.setString(3, user.fullName());
            statement.setString(4, user.email());
            statement.setString(5, user.role().name());
            statement.setInt(6, user.userId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("updating user " + user.userId(), e);
        }
    }

    @Override
    public boolean delete(Connection connection, int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DataAccessException.wrap("deleting user " + userId, e);
        }
    }

    private static User readUser(ResultSet rows) throws SQLException {
        return new User(
                rows.getInt("user_id"),
                rows.getString("username"),
                rows.getString("password_hash"),
                rows.getString("full_name"),
                rows.getString("email"),
                Role.valueOf(rows.getString("role")));
    }
}
