package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.shared.models.Instructor;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** In-memory {@link InstructorDao} for tests. */
public final class FakeInstructorDao implements InstructorDao {

    private final Map<Integer, Instructor> byId = new LinkedHashMap<>();

    public FakeInstructorDao add(Instructor instructor) {
        byId.put(instructor.instructorId(), instructor);
        return this;
    }

    @Override
    public Optional<Instructor> findById(Connection connection, int instructorId) {
        return Optional.ofNullable(byId.get(instructorId));
    }

    @Override
    public Optional<Instructor> findByUserId(Connection connection, int userId) {
        return byId.values().stream()
                .filter(instructor -> instructor.userId() == userId)
                .findFirst();
    }

    @Override
    public int insert(Connection connection, Instructor instructor) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean update(Connection connection, Instructor instructor) {
        throw new UnsupportedOperationException("not needed by these tests");
    }
}
