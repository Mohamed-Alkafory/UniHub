package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.server.services.AdminService;
import edu.smartuniversity.server.services.ServiceException;
import edu.smartuniversity.shared.models.RegistrationSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.List;
import java.util.Map;

/**
 * Handles {@code EXPORT_REGISTRATION_REPORT}: the optional "exportable reports" feature. Returns the
 * registration summary as CSV text the client can save to a file.
 */
public final class ExportReportHandler implements RequestHandler {

    private final AdminService adminService;

    public ExportReportHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public Response handle(Request request, Session session) {
        try {
            List<RegistrationSummary> rows = adminService.registrationSummary();
            StringBuilder csv = new StringBuilder(
                    "courseId,courseName,instructor,capacity,enrolled,availableSeats\n");
            for (RegistrationSummary row : rows) {
                csv.append(row.courseId()).append(',')
                        .append(quote(row.courseName())).append(',')
                        .append(quote(row.instructorName())).append(',')
                        .append(row.capacity()).append(',')
                        .append(row.enrolledCount()).append(',')
                        .append(row.availableSeats()).append('\n');
            }
            return Response.ok("Report generated.", Map.of(ProtocolKeys.REPORT, csv.toString()));
        } catch (ServiceException e) {
            return Response.error(e.getMessage(), Map.of("errorCode", e.errorCode()));
        }
    }

    private static String quote(String value) {
        if (value == null) {
            return "";
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
