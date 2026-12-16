package edu.smartuniversity.server.services;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.server.security.PasswordHasher;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.models.UserSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminServiceImplTest {

    private static final int ADMIN_USER = 1;
    private static final int STUDENT_USER = 5;
    private static final int STUDENT_ID = 11;
    private static final int INSTRUCTOR_USER = 7;
    private static final int INSTRUCTOR_ID = 3;

    private FakeUserDao userDao;
    private FakeStudentDao studentDao;
    private FakeInstructorDao instructorDao;
    private FakeCourseDao courseDao;
    private SessionStore sessions;
    private RecordingConnection connection;
    private AdminServiceImpl service;

    @BeforeEach
    void setUp() {
        userDao = new FakeUserDao()
                .add(new User(ADMIN_USER, "admin", "hash", "Admin User", "admin@uni.edu",
                        Role.ADMIN))
                .add(new User(STUDENT_USER, "sara", "hash", "Sara Ali", "sara@uni.edu",
                        Role.STUDENT))
                .add(new User(INSTRUCTOR_USER, "mona", "hash", "Dr. Mona", "mona@uni.edu",
                        Role.INSTRUCTOR));
        studentDao = new FakeStudentDao()
                .add(new Student(STUDENT_ID, STUDENT_USER, "CS", 2));
        instructorDao = new FakeInstructorDao()
                .add(new Instructor(INSTRUCTOR_ID, INSTRUCTOR_USER, "CS"));
        courseDao = new FakeCourseDao()
                .add(new Course(1, "Data Structures", "Lists", 10, INSTRUCTOR_ID, "Mon 10:00"))
                .add(new Course(2, "Linear Algebra", null, 20, null, "Tue 12:00"))
                .enrolled(1, 4);
        sessions = new SessionStore();
        connection = new RecordingConnection();
        CourseService courseService =
                new CourseServiceImpl(courseDao, instructorDao, userDao, connection::connection);
        service = new AdminServiceImpl(userDao, studentDao, instructorDao, courseDao,
                courseService, new CourseLockManager(), sessions, connection::connection);
    }

    @Test
    void listUsersReturnsSummariesAndFiltersByRole() throws Exception {
        List<UserSummary> all = service.listUsers(null);
        List<UserSummary> students = service.listUsers(Role.STUDENT);

        assertEquals(3, all.size());
        assertEquals(1, students.size());
        assertEquals(new UserSummary(STUDENT_USER, "sara", "Sara Ali", "sara@uni.edu",
                Role.STUDENT), students.get(0));
    }

    @Test
    void listInstructorsReturnsProfilesAndHonorsTheRoleFilter() throws Exception {
        Instructor expected = new Instructor(INSTRUCTOR_ID, INSTRUCTOR_USER, "CS");

        assertEquals(List.of(expected), service.listInstructors(null));
        assertEquals(List.of(expected), service.listInstructors(Role.INSTRUCTOR));
        assertTrue(service.listInstructors(Role.STUDENT).isEmpty());
        assertTrue(service.listInstructors(Role.ADMIN).isEmpty());
    }

    @Test
    void createStudentHashesThePasswordAndInsertsBothRows() throws Exception {
        UserSummary created = service.createUser("new.student", "secret1", "New Student",
                "new@uni.edu", Role.STUDENT, "IS", 1);

        assertTrue(created.userId() > 0);
        User stored = userDao.findById(null, created.userId()).orElseThrow();
        assertEquals(PasswordHasher.sha256Hex("secret1"), stored.passwordHash());
        assertNotEquals("secret1", stored.passwordHash());
        assertFalse(stored.passwordHash().isBlank());
        Student student = studentDao.findByUserId(null, created.userId()).orElseThrow();
        assertEquals("IS", student.department());
        assertEquals(1, student.academicYear());
        assertTrue(connection.committed());
        assertFalse(connection.rolledBack());
    }

    @Test
    void createInstructorNeedsDepartmentButNoAcademicYear() throws Exception {
        UserSummary created = service.createUser("new.lecturer", "secret1", "New Lecturer",
                "lecturer@uni.edu", Role.INSTRUCTOR, "Math", null);

        Instructor instructor = instructorDao.findByUserId(null, created.userId()).orElseThrow();
        assertEquals("Math", instructor.department());
        assertTrue(studentDao.findByUserId(null, created.userId()).isEmpty());
        assertTrue(connection.committed());
    }

    @Test
    void createUserRejectsAdminAccounts() {
        int before = userDao.findAll(null).size();

        assertInvalid(() -> service.createUser("new.admin", "secret1", "New Admin",
                "newadmin@uni.edu", Role.ADMIN, null, null));

        assertEquals(before, userDao.findAll(null).size());
        assertFalse(connection.committed());
    }

    @Test
    void createUserRejectsDuplicateUsernameAndEmail() {
        ServiceException username = assertThrows(ServiceException.class,
                () -> service.createUser("sara", "secret1", "Another Sara", "other@uni.edu",
                        Role.STUDENT, "CS", 1));
        ServiceException email = assertThrows(ServiceException.class,
                () -> service.createUser("other.sara", "secret1", "Another Sara", "SARA@UNI.EDU",
                        Role.STUDENT, "CS", 1));

        assertEquals("DUPLICATE", username.errorCode());
        assertEquals("DUPLICATE", email.errorCode());
    }

    @Test
    void createUserValidatesRoleSpecificFieldsAndFormats() {
        assertInvalid(() -> service.createUser("student2", "secret1", "Student Two",
                "student2@uni.edu", Role.STUDENT, "CS", null));
        assertInvalid(() -> service.createUser("teacher2", "secret1", "Teacher Two",
                "teacher2@uni.edu", Role.INSTRUCTOR, null, null));
        assertInvalid(() -> service.createUser("ab", "secret1", "Short Name",
                "short@uni.edu", Role.STUDENT, "CS", 1));
        assertInvalid(() -> service.createUser("student3", "123", "Short Password",
                "password@uni.edu", Role.STUDENT, "CS", 1));
        assertInvalid(() -> service.createUser("student4", "secret1", "Bad Email",
                "not-an-email", Role.INSTRUCTOR, "CS", null));
        assertInvalid(() -> service.createUser("student5", "secret1", "No Role",
                "norole@uni.edu", null, null, null));
    }

    @Test
    void createUserRollsBackWhenTheProfileRowFails() {
        studentDao.failingInsert();

        assertThrows(RuntimeException.class,
                () -> service.createUser("new.student", "secret1", "New Student",
                        "new@uni.edu", Role.STUDENT, "CS", 1));

        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    @Test
    void updateStudentChangesBothRowsAndKeepsRoleUsernameAndPassword() throws Exception {
        UserSummary updated = service.updateUser(STUDENT_USER, "Sara Updated", "sara.new@uni.edu",
                "IS", 3);

        assertEquals("Sara Updated", updated.fullName());
        assertEquals("sara.new@uni.edu", updated.email());
        assertEquals(Role.STUDENT, updated.role());
        User stored = userDao.findById(null, STUDENT_USER).orElseThrow();
        assertEquals("sara", stored.username());
        assertEquals("hash", stored.passwordHash());
        Student student = studentDao.findByUserId(null, STUDENT_USER).orElseThrow();
        assertEquals("IS", student.department());
        assertEquals(3, student.academicYear());
        assertTrue(connection.committed());
    }

    @Test
    void updateInstructorChangesOnlyTheDepartment() throws Exception {
        service.updateUser(INSTRUCTOR_USER, "Dr. Mona", "mona@uni.edu", "Math", 6);

        Instructor instructor = instructorDao.findByUserId(null, INSTRUCTOR_USER).orElseThrow();
        assertEquals("Math", instructor.department());
        assertTrue(connection.committed());
    }

    @Test
    void updateUserRejectsADuplicateEmailAndRollsBack() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateUser(STUDENT_USER, "Sara Ali", "mona@uni.edu", "CS", 2));

        assertEquals("DUPLICATE", error.errorCode());
        assertTrue(connection.rolledBack());
        assertEquals("sara@uni.edu", userDao.findById(null, STUDENT_USER).orElseThrow().email());
    }

    @Test
    void updateUnknownUserIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateUser(404, "Nobody", "nobody@uni.edu", null, null));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void deleteUserCommitsAndDropsTheUsersSessions() throws Exception {
        User user = userDao.findById(null, STUDENT_USER).orElseThrow();
        Session session = sessions.create(user);
        assertEquals(1, sessions.size());

        service.deleteUser(STUDENT_USER);

        assertTrue(userDao.findById(null, STUDENT_USER).isEmpty());
        assertFalse(sessions.find(session.token()).isPresent());
        assertEquals(0, sessions.size());
        assertTrue(connection.committed());
    }

    @Test
    void deleteUserKeepsOtherSessions() throws Exception {
        User student = userDao.findById(null, STUDENT_USER).orElseThrow();
        User admin = userDao.findById(null, ADMIN_USER).orElseThrow();
        Session studentSession = sessions.create(student);
        Session adminSession = sessions.create(admin);

        service.deleteUser(STUDENT_USER);

        assertFalse(sessions.find(studentSession.token()).isPresent());
        assertTrue(sessions.find(adminSession.token()).isPresent());
    }

    @Test
    void deleteAdminAccountIsForbiddenAndRollsBack() throws Exception {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.deleteUser(ADMIN_USER));

        assertEquals("FORBIDDEN", error.errorCode());
        assertTrue(userDao.findById(null, ADMIN_USER).isPresent());
        assertTrue(connection.rolledBack());
        assertFalse(connection.committed());
    }

    @Test
    void deleteUnknownUserIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.deleteUser(404));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void createCourseInsertsWithOrWithoutAnInstructor() throws Exception {
        Course withInstructor = service.createCourse("Databases", "SQL", 25, INSTRUCTOR_ID,
                "Wed 09:00");
        Course without = service.createCourse("Networks", null, 0, null, "Thu 11:00");

        assertTrue(withInstructor.courseId() > 0);
        assertEquals(INSTRUCTOR_ID, withInstructor.instructorId());
        assertNull(without.instructorId());
        assertEquals(0, without.capacity());
        assertTrue(courseDao.findById(null, withInstructor.courseId()).isPresent());
        assertTrue(connection.committed());
    }

    @Test
    void createCourseRejectsUnknownInstructorsAndInvalidFields() {
        ServiceException missing = assertThrows(ServiceException.class,
                () -> service.createCourse("Databases", null, 25, 99, "Wed 09:00"));
        assertEquals("NOT_FOUND", missing.errorCode());
        assertTrue(connection.rolledBack());

        assertInvalid(() -> service.createCourse("", null, 25, null, "Wed 09:00"));
        assertInvalid(() -> service.createCourse("Databases", null, -1, null, "Wed 09:00"));
        assertInvalid(() -> service.createCourse("Databases", null, 25, null, " "));
    }

    @Test
    void updateCourseRejectsACapacityBelowTheActiveEnrollment() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateCourse(1, "Data Structures", "Lists", 3, "Mon 10:00"));

        assertEquals("CAPACITY_EXCEEDED", error.errorCode());
        assertTrue(connection.rolledBack());
        assertEquals(10, courseDao.findById(null, 1).orElseThrow().capacity());
    }

    @Test
    void updateCoursePreservesTheInstructorAndCommits() throws Exception {
        Course updated = service.updateCourse(1, "Advanced Structures", "Trees", 15,
                "Mon 14:00");

        assertEquals(INSTRUCTOR_ID, updated.instructorId());
        assertEquals("Advanced Structures", updated.courseName());
        assertEquals(15, updated.capacity());
        assertEquals(INSTRUCTOR_ID, courseDao.findById(null, 1).orElseThrow().instructorId());
        assertTrue(connection.committed());
    }

    @Test
    void updateUnknownCourseIsNotFound() {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.updateCourse(404, "Missing", null, 10, "Mon 10:00"));

        assertEquals("NOT_FOUND", error.errorCode());
        assertTrue(connection.rolledBack());
    }

    @Test
    void deleteCourseRemovesItAndUnknownCourseIsNotFound() throws Exception {
        service.deleteCourse(2);

        assertTrue(courseDao.findById(null, 2).isEmpty());
        assertTrue(connection.committed());

        ServiceException error = assertThrows(ServiceException.class,
                () -> service.deleteCourse(404));
        assertEquals("NOT_FOUND", error.errorCode());
    }

    @Test
    void assignInstructorCanSetAndClearTheOwner() throws Exception {
        service.assignInstructor(2, INSTRUCTOR_ID);
        assertEquals(INSTRUCTOR_ID, courseDao.findById(null, 2).orElseThrow().instructorId());

        service.assignInstructor(2, null);
        assertNull(courseDao.findById(null, 2).orElseThrow().instructorId());
        assertTrue(connection.committed());
    }

    @Test
    void assignInstructorRejectsUnknownCoursesAndInstructors() {
        ServiceException course = assertThrows(ServiceException.class,
                () -> service.assignInstructor(404, INSTRUCTOR_ID));
        ServiceException instructor = assertThrows(ServiceException.class,
                () -> service.assignInstructor(1, 99));

        assertEquals("NOT_FOUND", course.errorCode());
        assertEquals("NOT_FOUND", instructor.errorCode());
    }

    @Test
    void registrationSummaryReportsCapacityAndSeats() throws Exception {
        List<RegistrationSummary> summaries = service.registrationSummary();

        assertEquals(2, summaries.size());
        RegistrationSummary first = summaries.stream()
                .filter(summary -> summary.courseId() == 1)
                .findFirst()
                .orElseThrow();
        assertEquals("Data Structures", first.courseName());
        assertEquals("Dr. Mona", first.instructorName());
        assertEquals(10, first.capacity());
        assertEquals(4, first.enrolledCount());
        assertEquals(6, first.availableSeats());

        RegistrationSummary second = summaries.stream()
                .filter(summary -> summary.courseId() == 2)
                .findFirst()
                .orElseThrow();
        assertNull(second.instructorName());
        assertEquals(20, second.availableSeats());
    }

    private static void assertInvalid(Executable executable) {
        ServiceException error = assertThrows(ServiceException.class, executable::run);
        assertEquals("INVALID_REQUEST", error.errorCode());
    }

    @FunctionalInterface
    private interface Executable {
        void run() throws Exception;
    }
}
