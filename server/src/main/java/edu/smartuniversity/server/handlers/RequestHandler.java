package edu.smartuniversity.server.handlers;

import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

/**
 * Handles one operation. Implementations live in the server and call services; they never touch
 * sockets directly.
 *
 * <p>Handlers are invoked on pooled worker threads and must not block the accept loop. Database
 * work belongs in services, which receive a {@link java.sql.Connection} from the DAO layer.</p>
 */
@FunctionalInterface
public interface RequestHandler {

    Response handle(Request request) throws Exception;
}
