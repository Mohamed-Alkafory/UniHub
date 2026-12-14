package edu.smartuniversity.server.services;

import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Pattern;

/**
 * Reads and updates the signed-in student's profile using {@link UserDao} and {@link StudentDao}.
 */
public final class ProfileServiceImpl implements ProfileService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserDao userDao;
    private final StudentDao studentDao;
    private final ConnectionProvider connections;

    public ProfileServiceImpl(UserDao userDao, StudentDao studentDao, ConnectionProvider connections) {
        this.userDao = userDao;
        this.studentDao = studentDao;
        this.connections = connections;
    }

    @Override
    public Profile getProfile(int userId) throws ServiceException {
        try (Connection connection = connections.open()) {
            User user = userDao.findById(connection, userId)
                    .orElseThrow(() -> new ServiceException("Profile not found.", "NOT_FOUND"));
            Student student = studentDao.findByUserId(connection, userId)
                    .orElseThrow(() -> new ServiceException("Profile not found.", "NOT_FOUND"));
            return new Profile(summary(user), student);
        } catch (SQLException e) {
            throw new ServiceException("Could not load the profile.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    @Override
    public Profile updateProfile(int userId, String fullName, String email, String department,
                                 int academicYear) throws ServiceException {
        validate(fullName, email, department, academicYear);

        try (Connection connection = connections.open()) {
            connection.setAutoCommit(false);
            try {
                User user = userDao.findById(connection, userId)
                        .orElseThrow(() -> new ServiceException("Profile not found.", "NOT_FOUND"));
                Student student = studentDao.findByUserId(connection, userId)
                        .orElseThrow(() -> new ServiceException("Profile not found.", "NOT_FOUND"));
                ensureEmailIsFree(connection, email, userId);

                User updatedUser = new User(user.userId(), user.username(), user.passwordHash(),
                        fullName, email, user.role());
                Student updatedStudent = new Student(student.studentId(), student.userId(),
                        department, academicYear);

                if (!userDao.update(connection, updatedUser)
                        || !studentDao.update(connection, updatedStudent)) {
                    throw new ServiceException(
                            "Could not update the profile.", ServiceException.INTERNAL_ERROR);
                }

                connection.commit();
                return new Profile(summary(updatedUser), updatedStudent);
            } catch (ServiceException e) {
                rollback(connection);
                throw e;
            } catch (SQLException e) {
                rollback(connection);
                throw new ServiceException(
                        "Could not update the profile.", ServiceException.INTERNAL_ERROR, e);
            } catch (RuntimeException e) {
                rollback(connection);
                throw e;
            }
        } catch (SQLException e) {
            throw new ServiceException(
                    "Could not update the profile.", ServiceException.INTERNAL_ERROR, e);
        }
    }

    private void ensureEmailIsFree(Connection connection, String email, int userId)
            throws ServiceException {
        for (User other : userDao.findAll(connection)) {
            if (other.userId() != userId
                    && other.email() != null
                    && other.email().equalsIgnoreCase(email)) {
                throw new ServiceException("That email is already in use.", "DUPLICATE");
            }
        }
    }

    private static void validate(String fullName, String email, String department, int academicYear)
            throws ServiceException {
        if (fullName == null || fullName.isBlank()
                || department == null || department.isBlank()) {
            throw new ServiceException(
                    "Full name and department are required.", "INVALID_REQUEST");
        }
        if (email == null || !EMAIL.matcher(email).matches()) {
            throw new ServiceException("Enter a valid email address.", "INVALID_REQUEST");
        }
        if (academicYear < 1) {
            throw new ServiceException("Academic year must be at least 1.", "INVALID_REQUEST");
        }
    }

    private static UserSummary summary(User user) {
        return new UserSummary(user.userId(), user.username(), user.fullName(), user.email(),
                user.role());
    }

    private static void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // The original failure is more useful; the connection is closed by try-with-resources.
        }
    }
}
