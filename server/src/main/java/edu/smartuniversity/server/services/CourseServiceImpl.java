package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the course list and course details read models: the course row plus the instructor's name
 * and the live seat counts.
 */
public final class CourseServiceImpl implements CourseService {

    private final CourseDao courseDao;
    private final InstructorDao instructorDao;
    private final UserDao userDao;
    private final ConnectionProvider connections;

    public CourseServiceImpl(CourseDao courseDao, InstructorDao instructorDao, UserDao userDao,
                             ConnectionProvider connections) {
        this.courseDao = courseDao;
        this.instructorDao = instructorDao;
        this.userDao = userDao;
        this.connections = connections;
    }

    @Override
    public List<CourseDetails> listCourses(String search) throws ServiceException {
        try (Connection connection = connections.open()) {
            List<CourseDetails> result = new ArrayList<>();
            for (Course course : courseDao.findAll(connection)) {
                if (matches(course, search)) {
                    result.add(toDetails(connection, course));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new ServiceException("Could not load courses.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public CourseDetails getCourseDetails(int courseId) throws ServiceException {
        try (Connection connection = connections.open()) {
            Course course = courseDao.findById(connection, courseId)
                    .orElseThrow(() -> new ServiceException("Course not found.", "NOT_FOUND"));
            return toDetails(connection, course);
        } catch (SQLException e) {
            throw new ServiceException("Could not load the course.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    private static boolean matches(Course course, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }
        return course.courseName() != null
                && course.courseName().toLowerCase(Locale.ROOT)
                .contains(search.toLowerCase(Locale.ROOT));
    }

    private CourseDetails toDetails(Connection connection, Course course) {
        int enrolled = courseDao.countActiveEnrollments(connection, course.courseId());
        String instructorName = null;
        if (course.instructorId() != null) {
            instructorName = instructorDao.findById(connection, course.instructorId())
                    .flatMap(instructor -> userDao.findById(connection, instructor.userId()))
                    .map(User::fullName)
                    .orElse(null);
        }
        return new CourseDetails(
                course.courseId(),
                course.courseName(),
                course.description(),
                course.capacity(),
                course.instructorId(),
                instructorName,
                course.schedule(),
                enrolled,
                Math.max(0, course.capacity() - enrolled));
    }
}
