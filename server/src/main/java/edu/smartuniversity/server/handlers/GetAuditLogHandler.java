package edu.smartuniversity.server.handlers;

import edu.smartuniversity.server.audit.AuditLog;
import edu.smartuniversity.server.security.Session;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.Map;

/** Handles {@code GET_AUDIT_LOG}: the optional audit trail, newest entry first. */
public final class GetAuditLogHandler implements RequestHandler {

    @Override
    public Response handle(Request request, Session session) {
        return Response.ok("Audit log loaded.", Map.of(
                ProtocolKeys.AUDIT_ENTRIES, AuditLog.get().entries()));
    }
}
