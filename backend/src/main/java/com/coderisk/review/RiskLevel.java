package com.coderisk.review;

public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static RiskLevel fromScore(int score) {
        if (score >= 9) {
            return CRITICAL;
        }
        if (score >= 6) {
            return HIGH;
        }
        if (score >= 3) {
            return MEDIUM;
        }
        return LOW;
    }
}
