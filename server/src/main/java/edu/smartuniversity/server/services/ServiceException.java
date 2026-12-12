package edu.smartuniversity.server.services;

/**
 * Checked failure raised by a service when a business rule rejects an operation. The message is
 * safe to return to the client.
 */
public class ServiceException extends Exception {

    public ServiceException(String message) {
        super(message);
    }

    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
