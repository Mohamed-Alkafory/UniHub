package edu.smartuniversity.server.services;

/**
 * Checked failure raised by a service when a business rule rejects an operation. The message is
 * safe to return to the client.
 */
public class ServiceException extends Exception {

    private final String errorCode;

    public ServiceException(String message) {
        super(message);
        this.errorCode = "INTERNAL_ERROR";
    }

    public ServiceException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "INTERNAL_ERROR";
    }

    public ServiceException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
