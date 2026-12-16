package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.ProfileService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code GET_PROFILE}. The student is resolved from the session, so a client-sent
 * {@code studentId} is ignored.
 */
public final class GetProfileHandler implements RequestHandler {

    private final ProfileService profileService;

    public GetProfileHandler(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            ProfileService.Profile profile = profileService.getProfile(session.userId());
            return Response.ok("Profile loaded.", Map.of(
                    ProtocolKeys.USER_SUMMARY, profile.user(),
                    ProtocolKeys.STUDENT, profile.student()));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
