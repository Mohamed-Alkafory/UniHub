package edu.smartuniversity.server;

import edu.smartuniversity.server.connection.ConnectionFactory;
import edu.smartuniversity.server.handlers.GetCoursesHandler;
import edu.smartuniversity.server.handlers.LoginHandler;
import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.server.network.ServerConfig;
import edu.smartuniversity.server.network.UniversityServer;
import edu.smartuniversity.server.services.AuthServiceImpl;
import edu.smartuniversity.server.services.CourseServiceImpl;
import edu.smartuniversity.server.services.SessionManager;
import edu.smartuniversity.shared.operations.Operation;

import java.net.BindException;

/**
 * Entry point of the application server.
 *
 * <p>Usage: {@code java edu.smartuniversity.server.ServerMain [port]}. Every setting (port, number
 * of workers, idle timeout) and where it can come from is described in {@link ServerConfig}.</p>
 */
public final class ServerMain {

    private ServerMain() {
    }

    public static void main(String[] args) {
        ServerConfig config;
        try {
            config = ServerConfig.load(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration error: " + e.getMessage());
            System.exit(2);
            return;
        }

        SessionManager sessionManager = new SessionManager();
        ConnectionFactory connectionFactory = ConnectionFactory.fromClasspath();
        AuthServiceImpl authService = new AuthServiceImpl(connectionFactory, sessionManager);
        CourseServiceImpl courseService = new CourseServiceImpl(connectionFactory);

        RequestDispatcher dispatcher = new RequestDispatcher()
                .with(Operation.LOGIN, new LoginHandler(authService))
                .with(Operation.GET_COURSES, new GetCoursesHandler(authService, courseService));

        UniversityServer server = new UniversityServer(config, dispatcher);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.shutdown();
            System.out.println("UniHub server stopped.");
        }, "server-shutdown"));

        try {
            server.start();
        } catch (BindException e) {
            System.err.println("Port " + config.port() + " is already in use. "
                    + "Stop the other server or choose another port.");
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Server failed to start: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
