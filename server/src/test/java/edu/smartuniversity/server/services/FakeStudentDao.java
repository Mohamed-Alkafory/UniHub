package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** In-memory {@link StudentDao} for tests, keyed by user id like the real unique key. */
public final class FakeStudentDao implements StudentDao {

    private final Map<Integer, Student> byUserId = new LinkedHashMap<>();
    private boolean updateFails;

    public FakeStudentDao add(Student student) {
        byUserId.put(student.userId(), student);
        return this;
    }

    public FakeStudentDao updateFails() {
        this.updateFails = true;
        return this;
    }

    @Override
    public Optional<Student> findById(Connection connection, int studentId) {
        return byUserId.values().stream()
                .filter(student -> student.studentId() == studentId)
                .findFirst();
    }

    @Override
    public Optional<Student> findByUserId(Connection connection, int userId) {
        return Optional.ofNullable(byUserId.get(userId));
    }

    @Override
    public int insert(Connection connection, Student student) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean update(Connection connection, Student student) {
        if (updateFails || !byUserId.containsKey(student.userId())) {
            return false;
        }
        byUserId.put(student.userId(), student);
        return true;
    }
}
