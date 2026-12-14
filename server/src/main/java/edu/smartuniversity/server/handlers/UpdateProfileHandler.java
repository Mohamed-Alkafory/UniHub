package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.ProfileService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/**
 * Handles {@code UPDATE_PROFILE}: reads the four permitted fields, ignores any client-sent
 * {@code studentId}, and lets {@link ProfileService} validate and update them in one transaction.
 */
public final class UpdateProfileHandler implements RequestHandler {

    private final ProfileService profileService;

    public UpdateProfileHandler(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    public Response handle(Request request, Session session) {
        String fullName;
        String email;
        String department;
        int academicYear;
        try {
            fullName = request.requiredString(ProtocolKeys.FULL_NAME);
            email = request.requiredString(ProtocolKeys.EMAIL);
            department = request.requiredString(ProtocolKeys.DEPARTMENT);
            academicYear = request.requiredInt(ProtocolKeys.ACADEMIC_YEAR);
        } catch (IllegalArgumentException e) {
            return Response.error(
                    "Full name, email, department and academic year are required.",
                    Map.of("errorCode", "INVALID_REQUEST"));
        }

        try {
            ProfileService.Profile profile = profileService.updateProfile(
                    session.userId(), fullName, email, department, academicYear);
            return Response.ok("Profile updated.", Map.of(
                    ProtocolKeys.USER_SUMMARY, profile.user(),
                    ProtocolKeys.STUDENT, profile.student()));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }
}
