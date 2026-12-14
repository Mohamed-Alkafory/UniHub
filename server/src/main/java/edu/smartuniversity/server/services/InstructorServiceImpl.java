package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.EnrolledStudent;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Instructor course lists and class lists. Every course lookup checks that the course is assigned
 * to the signed-in instructor.
 */
public final class InstructorServiceImpl implements InstructorService {

    private final InstructorDao instructorDao;
    private final CourseDao courseDao;
    private final StudentDao studentDao;
    private final UserDao userDao;
    private final EnrollmentDao enrollmentDao;
    private final GradeDao gradeDao;
    private final CourseService courseService;
    private final ConnectionProvider connections;

    public InstructorServiceImpl(InstructorDao instructorDao, CourseDao courseDao,
                                 StudentDao studentDao, UserDao userDao,
                                 EnrollmentDao enrollmentDao, GradeDao gradeDao,
                                 CourseService courseService, ConnectionProvider connections) {
        this.instructorDao = instructorDao;
        this.courseDao = courseDao;
        this.studentDao = studentDao;
        this.userDao = userDao;
        this.enrollmentDao = enrollmentDao;
        this.gradeDao = gradeDao;
        this.courseService = courseService;
        this.connections = connections;
    }

    @Override
    public List<CourseDetails> listAssignedCourses(int userId) throws ServiceException {
        Instructor instructor;
        try (Connection connection = connections.open()) {
            instructor = instructor(connection, userId);
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load your courses.", ServiceException.INTERNAL_ERROR, e);
        }

        return courseService.listCourses(null).stream()
                .filter(course -> Objects.equals(
                        course.instructorId(), instructor.instructorId()))
                .toList();
    }

    @Override
    public List<EnrolledStudent> listClassList(int userId, int courseId)
            throws ServiceException {
        try (Connection connection = connections.open()) {
            Course course = assignedCourse(connection, userId, courseId);
            return classList(connection, course.courseId());
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load the class list.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public CourseEnrollment getCourseEnrollment(int userId, int courseId)
            throws ServiceException {
        List<EnrolledStudent> students = listClassList(userId, courseId);
        CourseDetails details = courseService.getCourseDetails(courseId);
        return new CourseEnrollment(details, students);
    }

    private List<EnrolledStudent> classList(Connection connection, int courseId) {
        List<EnrolledStudent> students = new ArrayList<>();
        for (Enrollment enrollment : enrollmentDao.findByCourse(connection, courseId)) {
            if (enrollment.status() != EnrollmentStatus.ENROLLED) {
                continue;
            }
            Student student = studentDao.findById(connection, enrollment.studentId())
                    .orElse(null);
            String fullName = student == null ? null
                    : userDao.findById(connection, student.userId())
                    .map(User::fullName)
                    .orElse(null);
            Grade grade = gradeDao.findByEnrollment(connection, enrollment.enrollmentId())
                    .orElse(null);
            students.add(new EnrolledStudent(
                    enrollment.studentId(),
                    fullName,
                    student == null ? null : student.department(),
                    student == null ? 0 : student.academicYear(),
                    enrollment.enrollmentId(),
                    enrollment.status(),
                    grade == null ? null : grade.grade(),
                    grade == null ? null : grade.remarks()));
        }
        return students;
    }

    private Course assignedCourse(Connection connection, int userId, int courseId)
            throws ServiceException {
        Instructor instructor = instructor(connection, userId);
        Course course = courseDao.findById(connection, courseId)
                .orElseThrow(() -> new ServiceException("Course not found.", "NOT_FOUND"));
        if (!Objects.equals(course.instructorId(), instructor.instructorId())) {
            throw new ServiceException(
                    "That course is not assigned to you.", "FORBIDDEN");
        }
        return course;
    }

    private Instructor instructor(Connection connection, int userId) throws ServiceException {
        return instructorDao.findByUserId(connection, userId)
                .orElseThrow(() -> new ServiceException("Instructor not found.", "NOT_FOUND"));
    }
}
