package edu.smartuniversity.server.services;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Student;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * Registration, dropping and the "my courses" list, backed by {@link EnrollmentDao},
 * {@link CourseDao} and {@link StudentDao}.
 */
public final class EnrollmentServiceImpl implements EnrollmentService {

    private final StudentDao studentDao;
    private final CourseDao courseDao;
    private final EnrollmentDao enrollmentDao;
    private final CourseService courseService;
    private final CourseLockManager lockManager;
    private final ConnectionProvider connections;

    public EnrollmentServiceImpl(StudentDao studentDao, CourseDao courseDao,
                                 EnrollmentDao enrollmentDao, CourseService courseService,
                                 CourseLockManager lockManager, ConnectionProvider connections) {
        this.studentDao = studentDao;
        this.courseDao = courseDao;
        this.enrollmentDao = enrollmentDao;
        this.courseService = courseService;
        this.lockManager = lockManager;
        this.connections = connections;
    }

    @Override
    public Enrollment registerCourse(int userId, int courseId) throws ServiceException {
        ReentrantLock lock = lockManager.lockFor(courseId);
        lock.lock();
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                Student student = student(connection, userId);
                Course course = courseDao.findById(connection, courseId)
                        .orElseThrow(() -> new ServiceException("Course not found.", "NOT_FOUND"));

                if (enrollmentDao.findActive(connection, student.studentId(), courseId).isPresent()) {
                    throw alreadyRegistered();
                }
                Optional<Enrollment> existing = findAny(connection, student.studentId(), courseId);
                if (existing.isPresent()
                        && existing.get().status() != EnrollmentStatus.DROPPED) {
                    throw alreadyRegistered();
                }

                if (courseDao.countActiveEnrollments(connection, courseId) >= course.capacity()) {
                    throw new ServiceException("Course is full.", "COURSE_FULL");
                }

                Enrollment saved;
                if (existing.isPresent()) {
                    // Reuse the dropped row: the unique (student_id, course_id) key forbids a
                    // second insert for the same pair.
                    Enrollment dropped = existing.get();
                    if (!enrollmentDao.updateStatus(
                            connection, dropped.enrollmentId(), EnrollmentStatus.ENROLLED)) {
                        throw couldNotRegister();
                    }
                    saved = new Enrollment(dropped.enrollmentId(), student.studentId(),
                            courseId, dropped.enrollmentDate(), EnrollmentStatus.ENROLLED);
                } else {
                    LocalDate today = LocalDate.now();
                    int enrollmentId = enrollmentDao.insert(connection, new Enrollment(
                            0, student.studentId(), courseId, today, EnrollmentStatus.ENROLLED));
                    saved = new Enrollment(enrollmentId, student.studentId(), courseId, today,
                            EnrollmentStatus.ENROLLED);
                }

                connection.commit();
                return saved;
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw couldNotRegister(e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw couldNotRegister(e);
        } finally {
            // The lock is held until after commit/rollback and is never removed: removing a lock
            // that another thread is about to enter could hand out two different locks for the
            // same course. One lock per course stays in memory.
            lock.unlock();
        }
    }

    @Override
    public void dropCourse(int userId, int courseId) throws ServiceException {
        ReentrantLock lock = lockManager.lockFor(courseId);
        lock.lock();
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                Student student = studentDao.findByUserId(connection, userId).orElse(null);
                Enrollment active = student == null
                        ? null
                        : enrollmentDao.findActive(connection, student.studentId(), courseId)
                        .orElse(null);
                if (active == null) {
                    throw notRegistered();
                }

                if (!enrollmentDao.updateStatus(
                        connection, active.enrollmentId(), EnrollmentStatus.DROPPED)) {
                    throw new ServiceException(
                            "Could not drop the course.", ServiceException.INTERNAL_ERROR);
                }

                connection.commit();
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not drop the course.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not drop the course.", ServiceException.INTERNAL_ERROR, e);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public List<CourseDetails> listRegisteredCourses(int userId) throws ServiceException {
        try (Connection connection = connections.open()) {
            Student student = student(connection, userId);
            Set<Integer> courseIds = enrollmentDao.findByStudent(connection, student.studentId())
                    .stream()
                    .filter(enrollment -> enrollment.status() == EnrollmentStatus.ENROLLED)
                    .map(Enrollment::courseId)
                    .collect(Collectors.toSet());
            return courseService.listCourses(null).stream()
                    .filter(course -> courseIds.contains(course.courseId()))
                    .toList();
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load your courses.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    private Student student(Connection connection, int userId) throws ServiceException {
        return studentDao.findByUserId(connection, userId)
                .orElseThrow(() -> new ServiceException("Student not found.", "NOT_FOUND"));
    }

    private Optional<Enrollment> findAny(Connection connection, int studentId, int courseId) {
        return enrollmentDao.findByStudent(connection, studentId).stream()
                .filter(enrollment -> enrollment.courseId() == courseId)
                .findFirst();
    }

    private static ServiceException alreadyRegistered() {
        return new ServiceException(
                "You are already registered in this course.", "ALREADY_REGISTERED");
    }

    private static ServiceException notRegistered() {
        return new ServiceException("You are not registered in this course.", "NOT_REGISTERED");
    }

    private static ServiceException couldNotRegister() {
        return new ServiceException(
                "Could not register for the course.", ServiceException.INTERNAL_ERROR);
    }

    private static ServiceException couldNotRegister(SQLException cause) {
        return new ServiceException(
                "Could not register for the course.", ServiceException.INTERNAL_ERROR, cause);
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // The original failure is more useful; the connection is closed by try-with-resources.
        }
    }
}
