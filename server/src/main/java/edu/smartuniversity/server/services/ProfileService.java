package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.UserSummary;

/**
 * The signed-in student's profile. The user id always comes from the session, never from the
 * request parameters.
 */
public interface ProfileService {

    /** @throws ServiceException with {@code NOT_FOUND} when the user or student row is missing */
    Profile getProfile(int userId) throws ServiceException;

    /**
     * Updates only the fields the protocol permits: full name, email, department and academic year.
     * The user row and the student row are updated in one transaction.
     *
     * @throws ServiceException {@code INVALID_REQUEST}, {@code DUPLICATE}, {@code NOT_FOUND}
     */
    Profile updateProfile(int userId, String fullName, String email, String department,
                          int academicYear) throws ServiceException;

    /** Response payload used by {@code GET_PROFILE} and {@code UPDATE_PROFILE}. */
    record Profile(UserSummary user, Student student) {
    }
}
