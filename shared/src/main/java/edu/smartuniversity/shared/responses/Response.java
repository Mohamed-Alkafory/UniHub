package edu.smartuniversity.shared.responses;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A server-to-client response.
 *
 * <p>{@code success} tells the client whether the operation completed; {@code message} is always
 * safe to show to the user; {@code data} carries the operation's result (see
 * {@code docs/protocol.md}).</p>
 */
public record Response(boolean success, String message, Map<String, Object> data) {

    public Response {
        data = Collections.unmodifiableMap(new LinkedHashMap<>(data == null ? Map.of() : data));
    }

    public static Response ok(String message) {
        return new Response(true, message, Map.of());
    }

    public static Response ok(String message, Map<String, Object> data) {
        return new Response(true, message, data);
    }

    public static Response error(String message) {
        return new Response(false, message, Map.of());
    }

    public static Response error(String message, Map<String, Object> data) {
        return new Response(false, message, data);
    }

    /** Returns a raw data value, or {@code null}. */
    public Object get(String key) {
        return data.get(key);
    }

    /** Returns a data value as a string, or {@code null}. */
    public String string(String key) {
        Object value = data.get(key);
        return value == null ? null : value.toString();
    }

    /** Returns a data value as an integer, or {@code null}. */
    public Integer integer(String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.valueOf(value.toString());
    }

    /** Returns a data value as a list, or an empty list. */
    @SuppressWarnings("unchecked")
    public <T> List<T> list(String key) {
        Object value = data.get(key);
        if (value instanceof List<?> list) {
            return (List<T>) list;
        }
        return List.of();
    }
}
