package edu.smartuniversity.server;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.StudentDao;
import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.handlers.AssignInstructorHandler;
import edu.smartuniversity.server.handlers.CreateCourseHandler;
import edu.smartuniversity.server.handlers.CreateUserHandler;
import edu.smartuniversity.server.handlers.DeleteCourseHandler;
import edu.smartuniversity.server.handlers.DeleteUserHandler;
import edu.smartuniversity.server.handlers.DropCourseHandler;
import edu.smartuniversity.server.handlers.GetAssignedCoursesHandler;
import edu.smartuniversity.server.handlers.GetClassListHandler;
import edu.smartuniversity.server.handlers.GetCourseDetailsHandler;
import edu.smartuniversity.server.handlers.GetCourseEnrollmentHandler;
import edu.smartuniversity.server.handlers.GetCoursesHandler;
import edu.smartuniversity.server.handlers.GetMyCoursesHandler;
import edu.smartuniversity.server.handlers.GetProfileHandler;
import edu.smartuniversity.server.handlers.GetRegistrationSummaryHandler;
import edu.smartuniversity.server.handlers.GetUsersHandler;
import edu.smartuniversity.server.handlers.LoginHandler;
import edu.smartuniversity.server.handlers.LogoutHandler;
import edu.smartuniversity.server.handlers.RegisterCourseHandler;
import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.server.handlers.UpdateCourseHandler;
import edu.smartuniversity.server.handlers.UpdateGradeHandler;
import edu.smartuniversity.server.handlers.UpdateProfileHandler;
import edu.smartuniversity.server.handlers.UpdateUserHandler;
import edu.smartuniversity.server.handlers.ViewGradesHandler;
import edu.smartuniversity.server.network.UniversityServer;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.AdminServiceImpl;
import edu.smartuniversity.server.services.AuthService;
import edu.smartuniversity.server.services.AuthServiceImpl;
import edu.smartuniversity.server.services.ConnectionProvider;
import edu.smartuniversity.server.services.CourseService;
import edu.smartuniversity.server.services.CourseServiceImpl;
import edu.smartuniversity.server.services.EnrollmentService;
import edu.smartuniversity.server.services.EnrollmentServiceImpl;
import edu.smartuniversity.server.services.GradeService;
import edu.smartuniversity.server.services.GradeServiceImpl;
import edu.smartuniversity.server.services.InstructorService;
import edu.smartuniversity.server.services.InstructorServiceImpl;
import edu.smartuniversity.server.services.ProfileService;
import edu.smartuniversity.server.services.ProfileServiceImpl;
import edu.smartuniversity.shared.models.Course;
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.models.Instructor;
import edu.smartuniversity.shared.models.Student;
import edu.smartuniversity.shared.models.User;
import edu.smartuniversity.shared.operations.Operation;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point of the application server.
 *
 * <p>Usage: {@code java edu.smartuniversity.server.ServerMain [port]}. The port defaults to
 * 5000, or the value of the {@code SMART_UNI_PORT} environment variable.</p>
 */
public final class ServerMain {

    private static final int DEFAULT_PORT = 5000;
    private static final int DEFAULT_POOL_SIZE = 16;

    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        int poolSize = Integer.parseInt(
                System.getProperty("smartuni.server.poolSize", String.valueOf(DEFAULT_POOL_SIZE)));

        SessionStore sessions = new SessionStore();

        // TODO(db): replace the Pending*Dao classes and the null connection supplier with the real
        // JDBC DAOs and ConnectionFactory::openConnection once the database owner delivers them.
        UserDao userDao = new PendingUserDao();
        StudentDao studentDao = new PendingStudentDao();
        CourseDao courseDao = new PendingCourseDao();
        InstructorDao instructorDao = new PendingInstructorDao();
        EnrollmentDao enrollmentDao = new PendingEnrollmentDao();
        GradeDao gradeDao = new PendingGradeDao();
        ConnectionProvider connections = () -> null;

        AuthService authService = new AuthServiceImpl(userDao, connections, sessions);
        ProfileService profileService = new ProfileServiceImpl(userDao, studentDao, connections);
        CourseService courseService =
                new CourseServiceImpl(courseDao, instructorDao, userDao, connections);
        CourseLockManager lockManager = new CourseLockManager();
        EnrollmentService enrollmentService = new EnrollmentServiceImpl(
                studentDao, courseDao, enrollmentDao, courseService,
                lockManager, connections);
        GradeService gradeService = new GradeServiceImpl(
                studentDao, courseDao, enrollmentDao, gradeDao, instructorDao, connections);
        InstructorService instructorService = new InstructorServiceImpl(
                instructorDao, courseDao, studentDao, userDao, enrollmentDao, gradeDao,
                courseService, connections);
        AdminService adminService = new AdminServiceImpl(
                userDao, studentDao, instructorDao, courseDao, courseService,
                lockManager, sessions, connections);

        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.LOGIN, new LoginHandler(authService))
                .with(Operation.LOGOUT, new LogoutHandler(authService))
                .with(Operation.GET_PROFILE, new GetProfileHandler(profileService))
                .with(Operation.UPDATE_PROFILE, new UpdateProfileHandler(profileService))
                .with(Operation.GET_COURSES, new GetCoursesHandler(courseService))
                .with(Operation.GET_COURSE_DETAILS, new GetCourseDetailsHandler(courseService))
                .with(Operation.REGISTER_COURSE, new RegisterCourseHandler(enrollmentService))
                .with(Operation.DROP_COURSE, new DropCourseHandler(enrollmentService))
                .with(Operation.GET_MY_COURSES, new GetMyCoursesHandler(enrollmentService))
                .with(Operation.VIEW_GRADES, new ViewGradesHandler(gradeService))
                .with(Operation.GET_ASSIGNED_COURSES,
                        new GetAssignedCoursesHandler(instructorService))
                .with(Operation.GET_CLASS_LIST, new GetClassListHandler(instructorService))
                .with(Operation.GET_COURSE_ENROLLMENT,
                        new GetCourseEnrollmentHandler(instructorService))
                .with(Operation.UPDATE_GRADE, new UpdateGradeHandler(gradeService))
                .with(Operation.GET_USERS, new GetUsersHandler(adminService))
                .with(Operation.CREATE_USER, new CreateUserHandler(adminService))
                .with(Operation.UPDATE_USER, new UpdateUserHandler(adminService))
                .with(Operation.DELETE_USER, new DeleteUserHandler(adminService))
                .with(Operation.CREATE_COURSE, new CreateCourseHandler(adminService))
                .with(Operation.UPDATE_COURSE, new UpdateCourseHandler(adminService))
                .with(Operation.DELETE_COURSE, new DeleteCourseHandler(adminService))
                .with(Operation.ASSIGN_INSTRUCTOR,
                        new AssignInstructorHandler(adminService))
                .with(Operation.GET_REGISTRATION_SUMMARY,
                        new GetRegistrationSummaryHandler(adminService));

        UniversityServer server = new UniversityServer(port, poolSize, dispatcher);
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdown, "server-shutdown"));

        // TODO(network): load TLS/socket timeouts and configuration from a server.properties file.
        server.start();
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            return Integer.parseInt(args[0]);
        }
        String fromEnv = System.getenv("SMART_UNI_PORT");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return Integer.parseInt(fromEnv);
        }
        return DEFAULT_PORT;
    }

    /**
     * Kept as a reminder of the intended threading model: one bounded pool serves all clients,
     * so a slow client cannot exhaust the JVM.
     */
    static ExecutorService newPool(int poolSize) {
        return Executors.newFixedThreadPool(poolSize);
    }

    /*
     * Temporary wiring until the database owner delivers the JDBC implementations of the DAO
     * interfaces. The services and handlers above are real; only the DAOs are empty, so reads
     * return empty results and updates report NOT_FOUND.
     */

    private static final class PendingUserDao implements UserDao {

        @Override
        public Optional<User> findById(Connection connection, int userId) {
            return Optional.empty();
        }

        @Override
        public Optional<User> findByUsername(Connection connection, String username) {
            return Optional.empty();
        }

        @Override
        public List<User> findAll(Connection connection) {
            return List.of();
        }

        @Override
        public int insert(Connection connection, User user) {
            throw new UnsupportedOperationException("UserDao is not implemented yet");
        }

        @Override
        public boolean update(Connection connection, User user) {
            throw new UnsupportedOperationException("UserDao is not implemented yet");
        }

        @Override
        public boolean delete(Connection connection, int userId) {
            throw new UnsupportedOperationException("UserDao is not implemented yet");
        }
    }

    private static final class PendingStudentDao implements StudentDao {

        @Override
        public Optional<Student> findById(Connection connection, int studentId) {
            return Optional.empty();
        }

        @Override
        public Optional<Student> findByUserId(Connection connection, int userId) {
            return Optional.empty();
        }

        @Override
        public int insert(Connection connection, Student student) {
            throw new UnsupportedOperationException("StudentDao is not implemented yet");
        }

        @Override
        public boolean update(Connection connection, Student student) {
            throw new UnsupportedOperationException("StudentDao is not implemented yet");
        }
    }

    private static final class PendingCourseDao implements CourseDao {

        @Override
        public List<Course> findAll(Connection connection) {
            return List.of();
        }

        @Override
        public Optional<Course> findById(Connection connection, int courseId) {
            return Optional.empty();
        }

        @Override
        public int insert(Connection connection, Course course) {
            throw new UnsupportedOperationException("CourseDao is not implemented yet");
        }

        @Override
        public boolean update(Connection connection, Course course) {
            throw new UnsupportedOperationException("CourseDao is not implemented yet");
        }

        @Override
        public boolean delete(Connection connection, int courseId) {
            throw new UnsupportedOperationException("CourseDao is not implemented yet");
        }

        @Override
        public boolean assignInstructor(Connection connection, int courseId, Integer instructorId) {
            throw new UnsupportedOperationException("CourseDao is not implemented yet");
        }

        @Override
        public int countActiveEnrollments(Connection connection, int courseId) {
            return 0;
        }
    }

    private static final class PendingInstructorDao implements InstructorDao {

        @Override
        public Optional<Instructor> findById(Connection connection, int instructorId) {
            return Optional.empty();
        }

        @Override
        public Optional<Instructor> findByUserId(Connection connection, int userId) {
            return Optional.empty();
        }

        @Override
        public int insert(Connection connection, Instructor instructor) {
            throw new UnsupportedOperationException("InstructorDao is not implemented yet");
        }

        @Override
        public boolean update(Connection connection, Instructor instructor) {
            throw new UnsupportedOperationException("InstructorDao is not implemented yet");
        }
    }

    private static final class PendingEnrollmentDao implements EnrollmentDao {

        @Override
        public boolean existsActive(Connection connection, int studentId, int courseId) {
            return false;
        }

        @Override
        public Optional<Enrollment> findById(Connection connection, int enrollmentId) {
            return Optional.empty();
        }

        @Override
        public Optional<Enrollment> findActive(Connection connection, int studentId, int courseId) {
            return Optional.empty();
        }

        @Override
        public List<Enrollment> findByStudent(Connection connection, int studentId) {
            return List.of();
        }

        @Override
        public List<Enrollment> findByCourse(Connection connection, int courseId) {
            return List.of();
        }

        @Override
        public int insert(Connection connection, Enrollment enrollment) {
            throw new UnsupportedOperationException("EnrollmentDao is not implemented yet");
        }

        @Override
        public boolean updateStatus(Connection connection, int enrollmentId,
                                    EnrollmentStatus status) {
            throw new UnsupportedOperationException("EnrollmentDao is not implemented yet");
        }
    }

    private static final class PendingGradeDao implements GradeDao {

        @Override
        public Optional<Grade> findByEnrollment(Connection connection, int enrollmentId) {
            return Optional.empty();
        }

        @Override
        public List<Grade> findByStudent(Connection connection, int studentId) {
            return List.of();
        }

        @Override
        public int insert(Connection connection, Grade grade) {
            throw new UnsupportedOperationException("GradeDao is not implemented yet");
        }

        @Override
        public boolean update(Connection connection, Grade grade) {
            throw new UnsupportedOperationException("GradeDao is not implemented yet");
        }
    }
}
