package edu.smartuniversity.server;

import edu.smartuniversity.server.concurrency.CourseLockManager;
import edu.smartuniversity.server.connection.ConnectionFactory;
import edu.smartuniversity.server.dao.CourseDao;
import edu.smartuniversity.server.dao.EnrollmentDao;
import edu.smartuniversity.server.dao.GradeDao;
import edu.smartuniversity.server.dao.InstructorDao;
import edu.smartuniversity.server.dao.JdbcCourseDao;
import edu.smartuniversity.server.dao.JdbcEnrollmentDao;
import edu.smartuniversity.server.dao.JdbcGradeDao;
import edu.smartuniversity.server.dao.JdbcInstructorDao;
import edu.smartuniversity.server.dao.JdbcStudentDao;
import edu.smartuniversity.server.dao.JdbcUserDao;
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
import edu.smartuniversity.shared.models.Enrollment;
import edu.smartuniversity.shared.models.EnrollmentStatus;
import edu.smartuniversity.shared.models.Grade;
import edu.smartuniversity.shared.operations.Operation;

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

        // The database owner delivered the JDBC DAOs, so every read and write now goes to MySQL
        // through ConnectionFactory. db.properties must exist on the server classpath (see
        // db.properties.example).
        ConnectionFactory connectionFactory = ConnectionFactory.fromClasspath();
        UserDao userDao = new JdbcUserDao();
        StudentDao studentDao = new JdbcStudentDao();
        CourseDao courseDao = new JdbcCourseDao();
        InstructorDao instructorDao = new JdbcInstructorDao();
        EnrollmentDao enrollmentDao = new JdbcEnrollmentDao();
        GradeDao gradeDao = new JdbcGradeDao();
        ConnectionProvider connections = connectionFactory::openConnection;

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

}
