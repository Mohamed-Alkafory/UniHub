package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory {@link UserDao} for tests, keyed by user id like the real primary key. It can simulate
 * a failing lookup.
 */
public final class FakeUserDao implements UserDao {

    private final Map<Integer, User> users = new LinkedHashMap<>();
    private int nextId = 1;
    private RuntimeException failure;
    private boolean insertFails;

    public FakeUserDao add(User user) {
        users.put(user.userId(), user);
        nextId = Math.max(nextId, user.userId() + 1);
        return this;
    }

    public FakeUserDao failingWith(String message) {
        this.failure = new RuntimeException(message);
        return this;
    }

    public FakeUserDao failingInsert() {
        this.insertFails = true;
        return this;
    }

    @Override
    public Optional<User> findByUsername(Connection connection, String username) {
        if (failure != null) {
            throw failure;
        }
        return users.values().stream()
                .filter(user -> user.username().equals(username))
                .findFirst();
    }

    @Override
    public Optional<User> findById(Connection connection, int userId) {
        if (failure != null) {
            throw failure;
        }
        return Optional.ofNullable(users.get(userId));
    }

    @Override
    public List<User> findAll(Connection connection) {
        if (failure != null) {
            throw failure;
        }
        return new ArrayList<>(users.values());
    }

    @Override
    public int insert(Connection connection, User user) {
        if (insertFails) {
            throw new IllegalStateException("insert failed");
        }
        int id = user.userId() > 0 ? user.userId() : nextId++;
        users.put(id, new User(id, user.username(), user.passwordHash(), user.fullName(),
                user.email(), user.role()));
        nextId = Math.max(nextId, id + 1);
        return id;
    }

    @Override
    public boolean update(Connection connection, User user) {
        if (!users.containsKey(user.userId())) {
            return false;
        }
        users.put(user.userId(), user);
        return true;
    }

    @Override
    public boolean delete(Connection connection, int userId) {
        return users.remove(userId) != null;
    }
}
