package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory {@link UserDao} for tests. It stores users by username, like the real table's unique
 * key, and can simulate a failing lookup.
 *
 * <p>The real interface does not declare checked exceptions, so a failing JDBC driver would be
 * wrapped in a runtime exception by the database implementation; this fake does the same.</p>
 */
public final class FakeUserDao implements UserDao {

    private final Map<String, User> users = new HashMap<>();
    private RuntimeException failure;

    public FakeUserDao add(User user) {
        users.put(user.username(), user);
        return this;
    }

    public FakeUserDao failingWith(String message) {
        this.failure = new RuntimeException(message);
        return this;
    }

    @Override
    public Optional<User> findByUsername(Connection connection, String username) {
        if (failure != null) {
            throw failure;
        }
        return Optional.ofNullable(users.get(username));
    }

    @Override
    public Optional<User> findById(Connection connection, int userId) {
        return users.values().stream().filter(user -> user.userId() == userId).findFirst();
    }

    @Override
    public List<User> findAll(Connection connection) {
        return new ArrayList<>(users.values());
    }

    @Override
    public int insert(Connection connection, User user) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean update(Connection connection, User user) {
        Optional<User> existing = findById(connection, user.userId());
        if (existing.isEmpty()) {
            return false;
        }
        users.remove(existing.get().username());
        users.put(user.username(), user);
        return true;
    }

    @Override
    public boolean delete(Connection connection, int userId) {
        throw new UnsupportedOperationException("not needed by these tests");
    }
}
