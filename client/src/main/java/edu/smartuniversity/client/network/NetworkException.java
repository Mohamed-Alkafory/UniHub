package edu.smartuniversity.client.network;

import java.io.IOException;

/**
 * A network failure on the client, described in words a user can understand.
 *
 * <p>{@link #getMessage()} is always safe to show in the UI; {@link #kind()} lets the code decide
 * what to do (for example, offer "Retry" for a timeout).</p>
 */
public final class NetworkException extends IOException {

    private static final long serialVersionUID = 1L;

    /** What went wrong. */
    public enum Kind {
        /** The server could not be reached: not running, wrong host/port, or no network. */
        CANNOT_CONNECT,
        /** The server did not answer in time. */
        TIMEOUT,
        /** The connection broke while talking to the server. */
        CONNECTION_LOST
    }

    private final Kind kind;

    public NetworkException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
