package com.coderisk.finding;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum FindingCategory {
    SECURITY,
    TEST,
    CORRECTNESS,
    PERFORMANCE,
    MAINTAINABILITY,
    DOCUMENTATION;

    @JsonValue
    public String toJson() {
        return name().toLowerCase(Locale.ROOT);
    }
}
