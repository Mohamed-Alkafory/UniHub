package edu.smartuniversity.server;

import edu.smartuniversity.server.dao.UserDao;
import edu.smartuniversity.server.handlers.LoginHandler;
import edu.smartuniversity.server.handlers.LogoutHandler;
import edu.smartuniversity.server.handlers.RequestDispatcher;
import edu.smartuniversity.server.network.UniversityServer;
import edu.smartuniversity.server.security.SessionStore;
import edu.smartuniversity.server.services.AuthService;
import edu.smartuniversity.server.services.AuthServiceImpl;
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
        // TODO(db): replace PendingUserDao and the null connection supplier with the real JDBC
        // user DAO and ConnectionFactory::openConnection once the database owner delivers it.
        AuthService authService = new AuthServiceImpl(new PendingUserDao(), () -> null, sessions);
        RequestDispatcher dispatcher = new RequestDispatcher(sessions)
                .with(Operation.LOGIN, new LoginHandler(authService))
                .with(Operation.LOGOUT, new LogoutHandler(authService));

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

    /**
     * Temporary wiring until the database owner delivers the JDBC implementation of
     * {@link UserDao}.
     *
     * <p>TODO(db): replace with {@code new JdbcUserDao(...)} (or the class the database owner
     * provides) and delete this class. Until then every login is rejected with
     * {@code INVALID_CREDENTIALS}, which is safe but not functional.</p>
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
}
