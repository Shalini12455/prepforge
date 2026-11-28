package com.prepforge.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Safe conversions for loosely typed documents (Firestore returns Long and Double). */
public final class Values {
    private Values() {}

    public static long asLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    public static int asInt(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }

    public static String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> asMap(Object value) {
        return value instanceof Map<?, ?> m ? new LinkedHashMap<>((Map<String, Object>) m) : new LinkedHashMap<>();
    }

    public static List<Object> asList(Object value) {
        return value instanceof List<?> l ? new ArrayList<>(l) : new ArrayList<>();
    }

    public static List<String> asStrings(Object value) {
        return asList(value).stream().map(String::valueOf).toList();
    }
}
