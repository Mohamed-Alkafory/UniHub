package edu.smartuniversity.server.services;

import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileServiceImplTest {

    private static final int USER_ID = 5;

    private FakeUserDao userDao;
    private FakeStudentDao studentDao;
    private RecordingConnection connection;
    private ProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        userDao = new FakeUserDao()
                .add(new User(USER_ID, "sara", "hash", "Sara Ali", "sara@uni.edu", Role.STUDENT))
                .add(new User(9, "omar", "hash", "Omar Hassan", "omar@uni.edu", Role.STUDENT));
        studentDao = new FakeStudentDao().add(new Student(11, USER_ID, "CS", 2));
        connection = new RecordingConnection();
        service = new ProfileServiceImpl(userDao, studentDao, () -> connection.connection());
    }

    @Test
    void getProfileReturnsTheUserAndStudent() throws Exception {
        ProfileService.Profile profile = service.getProfile(USER_ID);

        assertEquals(USER_ID, profile.user().userId());
        assertEquals("Sara Ali", profile.user().fullName());
        assertEquals("sara@uni.edu", profile.user().email());
        assertEquals(11, profile.student().studentId());
        assertEquals("CS", profile.student().department());
    }

    @Test
    void getProfileWithoutAStudentRowIsNotFound() {
        ProfileServiceImpl withoutStudent = new ProfileServiceImpl(
                userDao, new FakeStudentDao(), () -> null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> withoutStudent.getProfile(USER_ID));

        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void updateProfileSavesBothRowsInOneTransaction() throws Exception {
        ProfileService.Profile profile = service.updateProfile(
                USER_ID, "Sara Ahmed", "sara.ahmed@uni.edu", "IS", 3);

        assertEquals("Sara Ahmed", profile.user().fullName());
        assertEquals("sara.ahmed@uni.edu", profile.user().email());
        assertEquals("IS", profile.student().department());
        assertEquals(3, profile.student().academicYear());
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
        assertTrue(connection.closed());

        assertEquals("Sara Ahmed", userDao.findById(null, USER_ID).orElseThrow().fullName());
        assertEquals("IS", studentDao.findByUserId(null, USER_ID).orElseThrow().department());
    }

    @Test
    void keepingTheSameEmailIsAllowed() throws Exception {
        service.updateProfile(USER_ID, "Sara Ali", "sara@uni.edu", "CS", 2);

        assertTrue(connection.committed());
    }

    @Test
    void anEmailOwnedByAnotherAccountIsDuplicateAndRolledBack() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateProfile(USER_ID, "Sara Ali", "omar@uni.edu", "CS", 2));

        assertEquals("DUPLICATE", error.errorCode());
        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
        assertEquals("sara@uni.edu", userDao.findById(null, USER_ID).orElseThrow().email());
    }

    @Test
    void blankFullNameIsRejected() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateProfile(USER_ID, "  ", "sara@uni.edu", "CS", 2));

        assertEquals("INVALID_REQUEST", error.errorCode());
    }

    @Test
    void invalidEmailIsRejected() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateProfile(USER_ID, "Sara Ali", "not-an-email", "CS", 2));

        assertEquals("INVALID_REQUEST", error.errorCode());
    }

    @Test
    void academicYearBelowOneIsRejected() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateProfile(USER_ID, "Sara Ali", "sara@uni.edu", "CS", 0));

        assertEquals("INVALID_REQUEST", error.errorCode());
    }

    @Test
    void missingStudentRowRollsBack() {
        ProfileServiceImpl withoutStudent = new ProfileServiceImpl(
                userDao, new FakeStudentDao(), () -> connection.connection());

        ServiceException error = assertThrows(ServiceException.class,
                () -> withoutStudent.updateProfile(USER_ID, "Sara Ali", "sara@uni.edu", "CS", 2));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void aFailedUpdateRollsBackAndReportsAnInternalError() {
        studentDao.updateFails();

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateProfile(USER_ID, "Sara Ali", "sara@uni.edu", "CS", 2));

        assertEquals("INTERNAL_ERROR", error.errorCode());
        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    @Test
    void connectionFailureIsReportedSafely() {
        ProfileServiceImpl failing = new ProfileServiceImpl(userDao, studentDao, () -> {
            throw new SQLException("Communications link failure: localhost:3306");
        });

        ServiceException error = assertThrows(ServiceException.class,
                () -> failing.updateProfile(USER_ID, "Sara Ali", "sara@uni.edu", "CS", 2));

        assertEquals("INTERNAL_ERROR", error.errorCode());
        assertFalse(error.getMessage().contains("3306"));
    }
}
