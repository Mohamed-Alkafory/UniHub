package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Thread-safe in-memory {@link EnrollmentDao} for tests. */
public final class FakeEnrollmentDao implements EnrollmentDao {

    private final Map<Integer, Enrollment> byId = new LinkedHashMap<>();
    private int nextId = 1;
    private boolean failInserts;

    public synchronized FakeEnrollmentDao add(Enrollment enrollment) {
        byId.put(enrollment.enrollmentId(), enrollment);
        nextId = Math.max(nextId, enrollment.enrollmentId() + 1);
        return this;
    }

    public synchronized FakeEnrollmentDao failingInserts() {
        this.failInserts = true;
        return this;
    }

    public synchronized void clear() {
        byId.clear();
        nextId = 1;
    }

    public synchronized int activeCount(int courseId) {
        return (int) byId.values().stream()
                .filter(enrollment -> enrollment.courseId() == courseId)
                .filter(enrollment -> enrollment.status() == EnrollmentStatus.ENROLLED)
                .count();
    }

    @Override
    public synchronized boolean existsActive(Connection connection, int studentId, int courseId) {
        return findActive(connection, studentId, courseId).isPresent();
    }

    @Override
    public synchronized Optional<Enrollment> findById(Connection connection, int enrollmentId) {
        return Optional.ofNullable(byId.get(enrollmentId));
    }

    @Override
    public synchronized Optional<Enrollment> findActive(Connection connection, int studentId,
                                                        int courseId) {
        return byId.values().stream()
                .filter(enrollment -> enrollment.studentId() == studentId)
                .filter(enrollment -> enrollment.courseId() == courseId)
                .filter(enrollment -> enrollment.status() == EnrollmentStatus.ENROLLED)
                .findFirst();
    }

    @Override
    public synchronized List<Enrollment> findByStudent(Connection connection, int studentId) {
        return byId.values().stream()
                .filter(enrollment -> enrollment.studentId() == studentId)
                .toList();
    }

    @Override
    public synchronized List<Enrollment> findByCourse(Connection connection, int courseId) {
        return byId.values().stream()
                .filter(enrollment -> enrollment.courseId() == courseId)
                .toList();
    }

    @Override
    public synchronized int insert(Connection connection, Enrollment enrollment) {
        if (failInserts) {
            throw new IllegalStateException("insert failed");
        }
        int id = nextId++;
        byId.put(id, new Enrollment(id, enrollment.studentId(), enrollment.courseId(),
                enrollment.enrollmentDate(), enrollment.status()));
        return id;
    }

    @Override
    public synchronized boolean updateStatus(Connection connection, int enrollmentId,
                                             EnrollmentStatus status) {
        Enrollment existing = byId.get(enrollmentId);
        if (existing == null) {
            return false;
        }
        byId.put(enrollmentId, new Enrollment(existing.enrollmentId(), existing.studentId(),
                existing.courseId(), existing.enrollmentDate(), status));
        return true;
    }

    /** Visible for assertions in tests. */
    public synchronized List<Enrollment> all() {
        return new ArrayList<>(byId.values());
    }
}
