package edu.smartuniversity.server.handlers;

import edu.smartuniversity.shared.operations.Operation;
import edu.smartuniversity.shared.requests.Request;
import edu.smartuniversity.shared.responses.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RequestDispatcherTest {

    @Test
    void everyOperationIsNotImplementedYet() {
        RequestDispatcher dispatcher = new RequestDispatcher();

        for (Operation operation : Operation.values()) {
            Response response = dispatcher.handle(Request.of(operation));
            assertFalse(response.success(), operation + " should not be implemented yet");
            assertEquals("Not implemented: " + operation, response.message());
        }
    }
}
