package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.shared.models.Grade;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Thread-safe in-memory {@link GradeDao} for tests, with one grade per enrollment. */
public final class FakeGradeDao implements GradeDao {

    private final Map<Integer, Grade> byEnrollmentId = new LinkedHashMap<>();
    private int nextId = 1;
    private boolean failInsert;
    private boolean failUpdate;

    public synchronized FakeGradeDao add(Grade grade) {
        byEnrollmentId.put(grade.enrollmentId(), grade);
        nextId = Math.max(nextId, grade.gradeId() + 1);
        return this;
    }

    public synchronized FakeGradeDao failingInsert() {
        this.failInsert = true;
        return this;
    }

    public synchronized FakeGradeDao failingUpdate() {
        this.failUpdate = true;
        return this;
    }

    @Override
    public synchronized Optional<Grade> findByEnrollment(Connection connection, int enrollmentId) {
        return Optional.ofNullable(byEnrollmentId.get(enrollmentId));
    }

    @Override
    public synchronized List<Grade> findByStudent(Connection connection, int studentId) {
        return List.of();
    }

    @Override
    public synchronized int insert(Connection connection, Grade grade) {
        if (failInsert) {
            throw new IllegalStateException("insert failed");
        }
        int id = nextId++;
        byEnrollmentId.put(grade.enrollmentId(), new Grade(
                id, grade.enrollmentId(), grade.grade(), grade.remarks()));
        return id;
    }

    @Override
    public synchronized boolean update(Connection connection, Grade grade) {
        if (failUpdate) {
            return false;
        }
        Grade existing = byEnrollmentId.get(grade.enrollmentId());
        if (existing == null || existing.gradeId() != grade.gradeId()) {
            return false;
        }
        byEnrollmentId.put(grade.enrollmentId(), grade);
        return true;
    }

    /** Visible for assertions in tests. */
    public synchronized List<Grade> all() {
        return new ArrayList<>(byEnrollmentId.values());
    }
}
