package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;

import java.util.List;

/**
 * Administrator account and course management. TODO(logic): implement.
 *
 * <p>Create/update/delete operations that span more than one table (for example a user plus its
 * student/instructor row) must run in a single transaction.</p>
 */
public interface AdminService {

    List<UserSummary> listUsers() throws ServiceException;

    User createUser(String username, String plainPassword, String fullName, String email, Role role)
            throws ServiceException;

    void updateUser(User user) throws ServiceException;

    void deleteUser(int userId) throws ServiceException;

    Course createCourse(String courseName, String description, int capacity, Integer instructorId,
                        String schedule) throws ServiceException;

    void updateCourse(Course course) throws ServiceException;

    void deleteCourse(int courseId) throws ServiceException;

    /** Assigns an instructor, or passes {@code null} to unassign. */
    void assignInstructor(int courseId, Integer instructorId) throws ServiceException;

    /** Per-course registration counts for the reports screen. */
    List<RegistrationSummary> registrationSummary() throws ServiceException;
}
