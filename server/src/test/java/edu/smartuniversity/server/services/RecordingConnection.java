package edu.smartuniversity.server.services;

import java.lang.reflect.Proxy;
import java.sql.Connection;

/**
 * A {@link Connection} test double created with a dynamic proxy. It records {@code commit} and
 * {@code rollback} so a test can prove that both rows are saved together or not at all.
 *
 * <p>Only the methods the services use are supported; anything else fails loudly.</p>
 */
final class RecordingConnection {

    private boolean autoCommit = true;
    private boolean committed;
    private boolean rolledBack;
    private boolean closed;

    Connection connection() {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setAutoCommit" -> {
                        autoCommit = (Boolean) args[0];
                        yield null;
                    }
                    case "getAutoCommit" -> autoCommit;
                    case "commit" -> {
                        committed = true;
                        yield null;
                    }
                    case "rollback" -> {
                        rolledBack = true;
                        yield null;
                    }
                    case "close" -> {
                        closed = true;
                        yield null;
                    }
                    case "isClosed" -> closed;
                    case "toString" -> "RecordingConnection";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    boolean committed() {
        return committed;
    }

    boolean rolledBack() {
        return rolledBack;
    }

    boolean closed() {
        return closed;
    }
}
