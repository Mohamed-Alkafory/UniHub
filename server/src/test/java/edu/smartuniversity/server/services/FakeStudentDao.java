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
    private int nextId = 1;
    private boolean updateFails;
    private boolean insertFails;

    public FakeStudentDao add(Student student) {
        byUserId.put(student.userId(), student);
        nextId = Math.max(nextId, student.studentId() + 1);
        return this;
    }

    public FakeStudentDao updateFails() {
        this.updateFails = true;
        return this;
    }

    public FakeStudentDao failingInsert() {
        this.insertFails = true;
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
        if (insertFails) {
            throw new IllegalStateException("insert failed");
        }
        int id = student.studentId() > 0 ? student.studentId() : nextId++;
        byUserId.put(student.userId(), new Student(
                id, student.userId(), student.department(), student.academicYear()));
        nextId = Math.max(nextId, id + 1);
        return id;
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
