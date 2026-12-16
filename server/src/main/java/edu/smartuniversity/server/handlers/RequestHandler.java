package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

/**
 * Handles one operation. Implementations live in the server and call services; they never touch
 * sockets directly.
 *
 * <p>Handlers are invoked on pooled worker threads and must not block the accept loop. The
 * dispatcher has already checked the session and the role, and passes the {@link Session} so the
 * handler can read the caller's identity. {@code LOGIN} is the only operation that receives
 * {@code null}, because the caller is not signed in yet.</p>
 */
@FunctionalInterface
public interface RequestHandler {

    Response handle(Request request, Session session) throws Exception;
}
