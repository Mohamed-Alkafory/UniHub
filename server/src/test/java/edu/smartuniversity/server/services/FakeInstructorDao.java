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
    private int nextId = 1;
    private boolean updateFails;

    public FakeInstructorDao add(Instructor instructor) {
        byId.put(instructor.instructorId(), instructor);
        nextId = Math.max(nextId, instructor.instructorId() + 1);
        return this;
    }

    public FakeInstructorDao updateFails() {
        this.updateFails = true;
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
        int id = instructor.instructorId() > 0 ? instructor.instructorId() : nextId++;
        byId.put(id, new Instructor(id, instructor.userId(), instructor.department()));
        nextId = Math.max(nextId, id + 1);
        return id;
    }

    @Override
    public boolean update(Connection connection, Instructor instructor) {
        if (updateFails || !byId.containsKey(instructor.instructorId())) {
            return false;
        }
        byId.put(instructor.instructorId(), instructor);
        return true;
    }
}
