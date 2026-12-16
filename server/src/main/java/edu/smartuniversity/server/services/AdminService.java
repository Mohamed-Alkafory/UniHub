package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;

import java.util.List;

/**
 * Administrator account and course management.
 *
 * <p>Create/update/delete operations that span more than one table (for example a user plus its
 * student/instructor row) must run in a single transaction. Deletes rely on the foreign-key
 * cascades declared in {@code database/schema.sql}.</p>
 */
public interface AdminService {

    /** Accounts, optionally filtered by role. Password hashes are never returned. */
    List<UserSummary> listUsers(Role role) throws ServiceException;

    /**
     * Instructor profiles matching the same role filter as {@link #listUsers(Role)}: every
     * instructor when {@code role} is {@code null} or {@code INSTRUCTOR}, otherwise empty.
     */
    List<Instructor> listInstructors(Role role) throws ServiceException;

    /**
     * Creates the account and its student/instructor row in one transaction. Only {@code STUDENT}
     * and {@code INSTRUCTOR} accounts can be created. The plain password is hashed with
     * {@code PasswordHasher} before it is stored.
     *
     * @throws ServiceException {@code INVALID_REQUEST}, {@code DUPLICATE}
     */
    UserSummary createUser(String username, String plainPassword, String fullName, String email,
                           Role role, String department, Integer academicYear)
            throws ServiceException;

    /**
     * Updates the account and its student/instructor row in one transaction. Role, username and
     * password are not part of {@code UPDATE_USER} and stay unchanged.
     *
     * @throws ServiceException {@code INVALID_REQUEST}, {@code DUPLICATE}, {@code NOT_FOUND}
     */
    UserSummary updateUser(int userId, String fullName, String email, String department,
                           Integer academicYear) throws ServiceException;

    /**
     * Deletes the account; the student/instructor row and its enrollments/grades are removed by
     * the schema's cascades. Administrator accounts cannot be deleted. The user's sessions are
     * dropped after the commit.
     *
     * @throws ServiceException {@code NOT_FOUND}, {@code FORBIDDEN}
     */
    void deleteUser(int userId) throws ServiceException;

    /**
     * @throws ServiceException {@code INVALID_REQUEST}, {@code NOT_FOUND} (instructor)
     */
    Course createCourse(String courseName, String description, int capacity, Integer instructorId,
                        String schedule) throws ServiceException;

    /**
     * Updates a course while holding the same per-course lock as enrollment, so capacity cannot
     * drop below the active enrollment count.
     *
     * @throws ServiceException {@code INVALID_REQUEST}, {@code NOT_FOUND}, {@code CAPACITY_EXCEEDED}
     */
    Course updateCourse(int courseId, String courseName, String description, int capacity,
                        String schedule) throws ServiceException;

    /**
     * Deletes a course under the enrollment lock; enrollments and grades cascade.
     *
     * @throws ServiceException {@code NOT_FOUND}
     */
    void deleteCourse(int courseId) throws ServiceException;

    /**
     * Assigns an instructor, or passes {@code null} to unassign.
     *
     * @throws ServiceException {@code NOT_FOUND}
     */
    void assignInstructor(int courseId, Integer instructorId) throws ServiceException;

    /** Per-course registration counts for the reports screen. */
    List<RegistrationSummary> registrationSummary() throws ServiceException;
}
