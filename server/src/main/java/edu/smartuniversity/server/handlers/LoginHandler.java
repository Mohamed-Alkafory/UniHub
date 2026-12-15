package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.services.AuthServiceImpl;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.HashMap;
import java.util.Map;

public final class LoginHandler implements RequestHandler {

    private final AuthServiceImpl authService;

    public LoginHandler(AuthServiceImpl authService) {
        this.authService = authService;
    }

    @Override
    public Response handle(Request request) {
        try {
            String username = request.string(ProtocolKeys.USERNAME);
            String password = request.string(ProtocolKeys.PASSWORD);
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                return Response.error("Missing username or password", errorData("INVALID_REQUEST"));
            }
            String token = authService.loginAndCreateSession(username, password);
            var session = authService.getSessionManager().getSession(token).orElseThrow();
            Map<String, Object> data = new HashMap<>();
            data.put(ProtocolKeys.SESSION_TOKEN, token);
            data.put(ProtocolKeys.USER_SUMMARY, session.userSummary());
            return Response.ok("Login successful", data);
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), errorData(e.getErrorCode()));
        } catch (Exception e) {
            return Response.error("Internal server error");
        }
    }

    private Map<String, Object> errorData(String code) {
        Map<String, Object> d = new HashMap<>();
        d.put("errorCode", code);
        return d;
    }
}
