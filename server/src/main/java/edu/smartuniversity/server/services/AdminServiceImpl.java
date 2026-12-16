package edu.smartuniversity.server.services;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.CourseDetails;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

/**
 * Administrator account and course management backed by the DAOs, the shared
 * {@link CourseLockManager} and {@link SessionStore}.
 */
public final class AdminServiceImpl implements AdminService {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,32}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao userDao;
    private final StudentDao studentDao;
    private final InstructorDao instructorDao;
    private final CourseDao courseDao;
    private final CourseService courseService;
    private final CourseLockManager lockManager;
    private final SessionStore sessions;
    private final ConnectionProvider connections;

    public AdminServiceImpl(UserDao userDao, StudentDao studentDao, InstructorDao instructorDao,
                            CourseDao courseDao, CourseService courseService,
                            CourseLockManager lockManager, SessionStore sessions,
                            ConnectionProvider connections) {
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.instructorDao = instructorDao;
        this.courseDao = courseDao;
        this.courseService = courseService;
        this.lockManager = lockManager;
        this.sessions = sessions;
        this.connections = connections;
    }

    @Override
    public List<UserSummary> listUsers(Role role) throws ServiceException {
        try (Connection connection = connections.open()) {
            List<UserSummary> users = new ArrayList<>();
            for (User user : userDao.findAll(connection)) {
                if (role == null || user.role() == role) {
                    users.add(summary(user));
                }
            }
            return users;
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load the users.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public List<Instructor> listInstructors(Role role) throws ServiceException {
        if (role != null && role != Role.INSTRUCTOR) {
            return List.of();
        }
        try (Connection connection = connections.open()) {
            List<Instructor> instructors = new ArrayList<>();
            for (User user : userDao.findAll(connection)) {
                if (user.role() == Role.INSTRUCTOR) {
                    instructorDao.findByUserId(connection, user.userId())
                            .ifPresent(instructors::add);
                }
            }
            return instructors;
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not load the instructors.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public UserSummary createUser(String username, String plainPassword, String fullName,
                                  String email, Role role, String department, Integer academicYear)
            throws ServiceException {
        String cleanUsername = trimToNull(username);
        String cleanFullName = trimToNull(fullName);
        String cleanEmail = trimToNull(email);
        String cleanDepartment = trimToNull(department);
        if (role == Role.ADMIN) {
            throw invalidRequest("Only student and instructor accounts can be created.");
        }
        validateAccount(cleanUsername, cleanFullName, cleanEmail, role, cleanDepartment,
                academicYear);
        if (plainPassword == null || plainPassword.isBlank()) {
            throw invalidRequest("Password is required.");
        }
        if (plainPassword.length() < MIN_PASSWORD_LENGTH) {
            throw invalidRequest(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }

        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                if (userDao.findByUsername(connection, cleanUsername).isPresent()) {
                    throw new ServiceException(
                            "That username is already in use.", "DUPLICATE");
                }
                ensureEmailIsFree(connection, cleanEmail, 0);

                User user = new User(0, cleanUsername, PasswordHasher.sha256Hex(plainPassword),
                        cleanFullName, cleanEmail, role);
                int userId = userDao.insert(connection, user);
                if (role == Role.STUDENT) {
                    studentDao.insert(connection, new Student(
                            0, userId, cleanDepartment, academicYear));
                } else if (role == Role.INSTRUCTOR) {
                    instructorDao.insert(connection, new Instructor(
                            0, userId, cleanDepartment));
                }

                connection.commit();
                return new UserSummary(userId, cleanUsername, cleanFullName, cleanEmail, role);
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not create the user.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not create the user.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public UserSummary updateUser(int userId, String fullName, String email, String department,
                                  Integer academicYear) throws ServiceException {
        String cleanFullName = trimToNull(fullName);
        String cleanEmail = trimToNull(email);
        String cleanDepartment = trimToNull(department);

        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                User user = userDao.findById(connection, userId)
                        .orElseThrow(() -> new ServiceException(
                                "User not found.", "NOT_FOUND"));
                validateAccount(user.username(), cleanFullName, cleanEmail, user.role(),
                        cleanDepartment, academicYear);
                ensureEmailIsFree(connection, cleanEmail, userId);

                User updatedUser = new User(user.userId(), user.username(),
                        user.passwordHash(), cleanFullName, cleanEmail, user.role());
                if (!userDao.update(connection, updatedUser)) {
                    throw new ServiceException("User not found.", "NOT_FOUND");
                }

                if (user.role() == Role.STUDENT) {
                    Student student = studentDao.findByUserId(connection, userId)
                            .orElseThrow(() -> new ServiceException(
                                    "Student profile not found.", "NOT_FOUND"));
                    if (!studentDao.update(connection, new Student(
                            student.studentId(), userId, cleanDepartment, academicYear))) {
                        throw new ServiceException(
                                "Could not update the user.", ServiceException.INTERNAL_ERROR);
                    }
                } else if (user.role() == Role.INSTRUCTOR) {
                    Instructor instructor = instructorDao.findByUserId(connection, userId)
                            .orElseThrow(() -> new ServiceException(
                                    "Instructor profile not found.", "NOT_FOUND"));
                    if (!instructorDao.update(connection, new Instructor(
                            instructor.instructorId(), userId, cleanDepartment))) {
                        throw new ServiceException(
                                "Could not update the user.", ServiceException.INTERNAL_ERROR);
                    }
                }

                connection.commit();
                return summary(updatedUser);
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not update the user.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not update the user.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public void deleteUser(int userId) throws ServiceException {
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                User user = userDao.findById(connection, userId)
                        .orElseThrow(() -> new ServiceException(
                                "User not found.", "NOT_FOUND"));
                if (user.role() == Role.ADMIN) {
                    throw new ServiceException(
                            "Administrator accounts cannot be deleted.", "FORBIDDEN");
                }
                if (!userDao.delete(connection, userId)) {
                    throw new ServiceException("User not found.", "NOT_FOUND");
                }
                connection.commit();
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not delete the user.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not delete the user.", ServiceException.INTERNAL_ERROR, e);
        }
        sessions.removeByUserId(userId);
    }

    @Override
    public Course createCourse(String courseName, String description, int capacity,
                               Integer instructorId, String schedule) throws ServiceException {
        String cleanName = trimToNull(courseName);
        String cleanSchedule = trimToNull(schedule);
        validateCourse(cleanName, capacity, cleanSchedule);

        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                if (instructorId != null) {
                    ensureInstructorExists(connection, instructorId);
                }
                Course course = new Course(0, cleanName, blankToNull(description), capacity,
                        instructorId, cleanSchedule);
                int courseId = courseDao.insert(connection, course);
                connection.commit();
                return new Course(courseId, course.courseName(), course.description(),
                        course.capacity(), course.instructorId(), course.schedule());
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not create the course.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not create the course.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public Course updateCourse(int courseId, String courseName, String description, int capacity,
                               String schedule) throws ServiceException {
        String cleanName = trimToNull(courseName);
        String cleanSchedule = trimToNull(schedule);
        validateCourse(cleanName, capacity, cleanSchedule);

        ReentrantLock lock = lockManager.lockFor(courseId);
        lock.lock();
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                Course course = courseDao.findById(connection, courseId)
                        .orElseThrow(() -> new ServiceException(
                                "Course not found.", "NOT_FOUND"));
                int enrolled = courseDao.countActiveEnrollments(connection, courseId);
                if (capacity < enrolled) {
                    throw new ServiceException(
                            "Capacity cannot be lower than the current enrollment ("
                                    + enrolled + ").",
                            "CAPACITY_EXCEEDED");
                }

                Course updated = new Course(course.courseId(), cleanName,
                        blankToNull(description), capacity, course.instructorId(), cleanSchedule);
                if (!courseDao.update(connection, updated)) {
                    throw new ServiceException("Course not found.", "NOT_FOUND");
                }

                connection.commit();
                return updated;
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not update the course.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not update the course.", ServiceException.INTERNAL_ERROR, e);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void deleteCourse(int courseId) throws ServiceException {
        ReentrantLock lock = lockManager.lockFor(courseId);
        lock.lock();
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                if (!courseDao.delete(connection, courseId)) {
                    throw new ServiceException("Course not found.", "NOT_FOUND");
                }
                connection.commit();
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not delete the course.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not delete the course.", ServiceException.INTERNAL_ERROR, e);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void assignInstructor(int courseId, Integer instructorId) throws ServiceException {
        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                courseDao.findById(connection, courseId)
                        .orElseThrow(() -> new ServiceException(
                                "Course not found.", "NOT_FOUND"));
                if (instructorId != null) {
                    ensureInstructorExists(connection, instructorId);
                }
                if (!courseDao.assignInstructor(connection, courseId, instructorId)) {
                    throw new ServiceException("Course not found.", "NOT_FOUND");
                }
                connection.commit();
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not assign the instructor.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not assign the instructor.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public List<RegistrationSummary> registrationSummary() throws ServiceException {
        List<RegistrationSummary> summaries = new ArrayList<>();
        for (CourseDetails course : courseService.listCourses(null)) {
            summaries.add(new RegistrationSummary(
                    course.courseId(),
                    course.courseName(),
                    course.instructorName(),
                    course.capacity(),
                    course.enrolledCount(),
                    course.availableSeats()));
        }
        return summaries;
    }

    private void ensureInstructorExists(Connection connection, int instructorId)
            throws ServiceException {
        if (instructorDao.findById(connection, instructorId).isEmpty()) {
            throw new ServiceException("Instructor not found.", "NOT_FOUND");
        }
    }

    private void ensureEmailIsFree(Connection connection, String email, int excludeUserId)
            throws ServiceException {
        for (User other : userDao.findAll(connection)) {
            if (other.userId() != excludeUserId
                    && other.email() != null
                    && other.email().equalsIgnoreCase(email)) {
                throw new ServiceException("That email is already in use.", "DUPLICATE");
            }
        }
    }

    private static void validateAccount(String username, String fullName, String email, Role role,
                                        String department, Integer academicYear)
            throws ServiceException {
        if (role == null) {
            throw invalidRequest("Role is required.");
        }
        if (username == null) {
            throw invalidRequest("Username is required.");
        }
        if (!USERNAME.matcher(username).matches()) {
            throw invalidRequest(
                    "Username must be 3-32 characters: letters, digits, dot, dash or underscore.");
        }
        if (fullName == null) {
            throw invalidRequest("Full name is required.");
        }
        if (email == null || !EMAIL.matcher(email).matches()) {
            throw invalidRequest("Enter a valid email address.");
        }
        if (role == Role.STUDENT || role == Role.INSTRUCTOR) {
            if (department == null) {
                throw invalidRequest("Department is required for students and instructors.");
            }
        }
        if (role == Role.STUDENT) {
            if (academicYear == null) {
                throw invalidRequest("Academic year is required for students.");
            }
            if (academicYear < 1) {
                throw invalidRequest("Academic year must be at least 1.");
            }
        }
    }

    private static void validateCourse(String courseName, int capacity, String schedule)
            throws ServiceException {
        if (courseName == null || schedule == null) {
            throw invalidRequest("Course name and schedule are required.");
        }
        if (capacity < 0) {
            throw invalidRequest("Capacity cannot be negative.");
        }
    }

    private static UserSummary summary(User user) {
        return new UserSummary(user.userId(), user.username(), user.fullName(), user.email(),
                user.role());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String blankToNull(String value) {
        return trimToNull(value);
    }

    private static ServiceException invalidRequest(String message) {
        return new ServiceException(message, "INVALID_REQUEST");
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // The original failure is more useful; the connection is closed by try-with-resources.
        }
    }
}
