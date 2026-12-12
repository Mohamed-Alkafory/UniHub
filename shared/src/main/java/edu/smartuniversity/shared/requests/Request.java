package edu.smartuniversity.shared.requests;

import edu.smartuniversity.shared.operations.Operation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A client-to-server request: the operation to perform plus its named parameters.
 *
 * <p>Parameter values may be {@code null}, {@code String}, {@code Integer}, {@code Long},
 * {@code Boolean}, {@code Double}, {@code LocalDate}, a {@code List} of those, or one of the
 * shared models/enums. The {@code Codec} defines the wire format.</p>
 */
public record Request(Operation operation, Map<String, Object> parameters) {

    public Request {
        Objects.requireNonNull(operation, "operation");
        parameters = Collections.unmodifiableMap(new LinkedHashMap<>(
                parameters == null ? Map.of() : parameters));
    }

    /** Creates a request with no parameters. */
    public static Request of(Operation operation) {
        return new Request(operation, Map.of());
    }

    /** Creates a request from alternating key/value pairs, e.g. {@code request(LOGIN, "username", name)}. */
    public static Request request(Operation operation, Object... keyValuePairs) {
        if (keyValuePairs.length % 2 != 0) {
            throw new IllegalArgumentException("Expected an even number of key/value arguments");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValuePairs.length; i += 2) {
            map.put((String) keyValuePairs[i], keyValuePairs[i + 1]);
        }
        return new Request(operation, map);
    }

    /** Returns the raw value of a parameter, or {@code null}. */
    public Object get(String name) {
        return parameters.get(name);
    }

    /** Returns a required string parameter. */
    public String requiredString(String name) {
        Object value = parameters.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + name);
        }
        return value.toString();
    }

    /** Returns a string parameter, or {@code null}. */
    public String string(String name) {
        Object value = parameters.get(name);
        return value == null ? null : value.toString();
    }

    /** Returns a required integer parameter. */
    public int requiredInt(String name) {
        Object value = parameters.get(name);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + name);
        }
        return toInt(name, value);
    }

    /** Returns an optional integer parameter, or {@code null}. */
    public Integer optionalInt(String name) {
        Object value = parameters.get(name);
        return value == null ? null : toInt(name, value);
    }

    private static int toInt(String name, Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Parameter '" + name + "' is not an integer: " + value);
        }
    }
}
