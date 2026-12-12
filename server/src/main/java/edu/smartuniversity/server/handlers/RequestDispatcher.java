package edu.smartuniversity.server.handlers;

import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Routes an incoming request to its handler.
 *
 * <p>Scaffolding state: no operation has a handler yet, so every request receives a clear
 * "Not implemented" response. As features are built, register handlers in one place
 * (see {@code TODO(logic)}) instead of adding conditionals here.</p>
 */
public final class RequestDispatcher {

    private final Map<Operation, RequestHandler> handlers;

    public RequestDispatcher() {
        this(Map.of());
    }

    public RequestDispatcher(Map<Operation, RequestHandler> handlers) {
        this.handlers = Map.copyOf(Objects.requireNonNull(handlers, "handlers"));
    }

    /** Returns a dispatcher with one additional handler registered. */
    public RequestDispatcher with(Operation operation, RequestHandler handler) {
        Map<Operation, RequestHandler> copy = new EnumMap<>(Operation.class);
        copy.putAll(handlers);
        copy.put(operation, handler);
        return new RequestDispatcher(copy);
    }

    public Response handle(Request request) {
        Objects.requireNonNull(request, "request");

        RequestHandler handler = handlers.get(request.operation());
        if (handler == null) {
            // TODO(logic): replace with real handlers wired to the services layer.
            return Response.error("Not implemented: " + request.operation());
        }
        try {
            return handler.handle(request);
        } catch (Exception e) {
            return Response.error("Operation failed: " + e.getMessage());
        }
    }

    /** Visible for tests. */
    public boolean supports(Operation operation) {
        return handlers.containsKey(operation);
    }
}
