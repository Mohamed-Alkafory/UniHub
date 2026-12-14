package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.ProfileService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileHandlersTest {

    private static final UserSummary SUMMARY =
            new UserSummary(5, "sara", "Sara Ali", "sara@uni.edu", Role.STUDENT);
    private static final Student STUDENT = new Student(11, 5, "CS", 2);
    private static final ProfileService.Profile PROFILE =
            new ProfileService.Profile(SUMMARY, STUDENT);
    private static final Session SESSION = new Session("token", SUMMARY);

    @Test
    void getProfileReturnsTheSummaryAndStudent() throws Exception {
        StubProfileService service = new StubProfileService();
        GetProfileHandler handler = new GetProfileHandler(service);

        Response response = handler.handle(Request.of(Operation.GET_PROFILE), SESSION);

        assertTrue(response.success());
        assertEquals(SUMMARY, response.get(ProtocolKeys.USER_SUMMARY));
        assertEquals(STUDENT, response.get(ProtocolKeys.STUDENT));
        assertEquals(5, service.lastUserId);
    }

    @Test
    void getProfileMapsNotFound() throws Exception {
        StubProfileService service = new StubProfileService();
        service.failure = new ServiceException("Profile not found.", "NOT_FOUND");
        GetProfileHandler handler = new GetProfileHandler(service);

        Response response = handler.handle(Request.of(Operation.GET_PROFILE), SESSION);

        assertFalse(response.success());
        assertEquals("NOT_FOUND", response.string("errorCode"));
    }

    @Test
    void updateProfileUsesTheSessionUserAndIgnoresStudentId() throws Exception {
        StubProfileService service = new StubProfileService();
        UpdateProfileHandler handler = new UpdateProfileHandler(service);

        Response response = handler.handle(Request.request(
                Operation.UPDATE_PROFILE,
                ProtocolKeys.STUDENT_ID, 999,
                ProtocolKeys.FULL_NAME, "Sara Ali",
                ProtocolKeys.EMAIL, "sara@uni.edu",
                ProtocolKeys.DEPARTMENT, "CS",
                ProtocolKeys.ACADEMIC_YEAR, 2), SESSION);

        assertTrue(response.success());
        assertEquals(5, service.lastUserId);
        assertEquals("Sara Ali", service.lastFullName);
        assertEquals("CS", service.lastDepartment);
        assertEquals(2, service.lastAcademicYear);
        assertEquals(STUDENT, response.get(ProtocolKeys.STUDENT));
    }

    @Test
    void updateProfileWithoutAFieldIsAnInvalidRequest() throws Exception {
        StubProfileService service = new StubProfileService();
        UpdateProfileHandler handler = new UpdateProfileHandler(service);

        Response response = handler.handle(Request.request(
                Operation.UPDATE_PROFILE,
                ProtocolKeys.FULL_NAME, "Sara Ali",
                ProtocolKeys.EMAIL, "sara@uni.edu",
                ProtocolKeys.ACADEMIC_YEAR, 2), SESSION);

        assertFalse(response.success());
        assertEquals("INVALID_REQUEST", response.string("errorCode"));
        assertEquals(-1, service.lastUserId);
    }

    @Test
    void updateProfilePassesTheDuplicateErrorCode() throws Exception {
        StubProfileService service = new StubProfileService();
        service.failure = new ServiceException("That email is already in use.", "DUPLICATE");
        UpdateProfileHandler handler = new UpdateProfileHandler(service);

        Response response = handler.handle(Request.request(
                Operation.UPDATE_PROFILE,
                ProtocolKeys.FULL_NAME, "Sara Ali",
                ProtocolKeys.EMAIL, "omar@uni.edu",
                ProtocolKeys.DEPARTMENT, "CS",
                ProtocolKeys.ACADEMIC_YEAR, 2), SESSION);

        assertFalse(response.success());
        assertEquals("DUPLICATE", response.string("errorCode"));
    }

    private static final class StubProfileService implements ProfileService {

        private ServiceException failure;
        private int lastUserId = -1;
        private String lastFullName;
        private String lastDepartment;
        private int lastAcademicYear;

        @Override
        public Profile getProfile(int userId) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastUserId = userId;
            return PROFILE;
        }

        @Override
        public Profile updateProfile(int userId, String fullName, String email, String department,
                                     int academicYear) throws ServiceException {
            if (failure != null) {
                throw failure;
            }
            lastUserId = userId;
            lastFullName = fullName;
            lastDepartment = department;
            lastAcademicYear = academicYear;
            return PROFILE;
        }
    }
}
