package edu.smartuniversity.client.api;

import edu.smartuniversity.shared.responses.Response;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads typed values out of a {@link Response} data map.
 *
 * <p>The codec decodes lists as {@code List<Object>}, so a screen asks for the type it expects and
 * gets only the entries that really are that type. A missing key or a wrong type yields an empty
 * result instead of a cast failure in the middle of a table fill.</p>
 */
public final class Responses {

    public static final String ERROR_CODE = "errorCode";

    private Responses() {
    }

    public static <T> List<T> list(Response response, String key, Class<T> type) {
        Object value = response == null ? null : response.get(key);
        if (!(value instanceof List<?> raw)) {
            return List.of();
        }
        List<T> typed = new ArrayList<>(raw.size());
        for (Object item : raw) {
            if (type.isInstance(item)) {
                typed.add(type.cast(item));
            }
        }
        return typed;
    }

    public static <T> T object(Response response, String key, Class<T> type) {
        Object value = response == null ? null : response.get(key);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public static String string(Response response, String key) {
        Object value = response == null ? null : response.get(key);
        return value == null ? null : value.toString();
    }

    public static Integer integer(Response response, String key) {
        Object value = response == null ? null : response.get(key);
        return value instanceof Number number ? number.intValue() : null;
    }

    public static String errorCode(Response response) {
        return string(response, ERROR_CODE);
    }

    /** The message to show: the server's own text, or the error code when it sent none. */
    public static String message(Response response) {
        String message = response == null ? null : response.message();
        if (message != null && !message.isBlank()) {
            return message;
        }
        String code = errorCode(response);
        return code == null || code.isBlank() ? "The server returned no message." : code;
    }
}
