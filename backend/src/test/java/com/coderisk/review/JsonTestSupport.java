package com.coderisk.review;

import com.jayway.jsonpath.JsonPath;

import java.util.List;

final class JsonTestSupport {
    private JsonTestSupport() {
    }

    static String readString(String json, String path) {
        Object value = JsonPath.read(json, path);
        if (value instanceof List<?> values) {
            if (values.isEmpty()) {
                throw new IllegalArgumentException("No JSON value matched path: " + path);
            }
            return String.valueOf(values.getFirst());
        }
        return String.valueOf(value);
    }
}
