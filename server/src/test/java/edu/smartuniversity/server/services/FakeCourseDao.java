package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.shared.models.Course;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;

/** In-memory {@link CourseDao} for tests, with configurable active-enrollment counts. */
public final class FakeCourseDao implements CourseDao {

    private final Map<Integer, Course> courses = new HashMap<>();
    private final Map<Integer, Integer> enrolled = new HashMap<>();
    private ToIntFunction<Integer> activeCounter;

    public FakeCourseDao add(Course course) {
        courses.put(course.courseId(), course);
        return this;
    }

    public FakeCourseDao enrolled(int courseId, int count) {
        enrolled.put(courseId, count);
        return this;
    }

    /** Uses a live count, so concurrency tests see rows inserted by the service. */
    public FakeCourseDao countingActive(ToIntFunction<Integer> activeCounter) {
        this.activeCounter = activeCounter;
        return this;
    }

    @Override
    public List<Course> findAll(Connection connection) {
        return new ArrayList<>(courses.values());
    }

    @Override
    public Optional<Course> findById(Connection connection, int courseId) {
        return Optional.ofNullable(courses.get(courseId));
    }

    @Override
    public int insert(Connection connection, Course course) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean update(Connection connection, Course course) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean delete(Connection connection, int courseId) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public boolean assignInstructor(Connection connection, int courseId, Integer instructorId) {
        throw new UnsupportedOperationException("not needed by these tests");
    }

    @Override
    public int countActiveEnrollments(Connection connection, int courseId) {
        if (activeCounter != null) {
            return activeCounter.applyAsInt(courseId);
        }
        return enrolled.getOrDefault(courseId, 0);
    }
}
