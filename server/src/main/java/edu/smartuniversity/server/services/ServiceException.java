package edu.smartuniversity.server.services;

/**
 * Checked failure raised by a service when a business rule rejects an operation. The message is
 * safe to return to the client.
 *
 * <p>Every failure also carries one of the error codes listed in {@code docs/protocol.md}
 * ({@code INVALID_REQUEST}, {@code INVALID_CREDENTIALS}, {@code COURSE_FULL}, ...), so a handler can
 * send it to the client without matching on the message text.</p>
 */
public class ServiceException extends Exception {

    /** Error code used when a service fails for an unexpected reason. */
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private final String errorCode;

    public ServiceException(String message) {
        this(message, INTERNAL_ERROR);
    }

    public ServiceException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public ServiceException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
