package com.coderisk.rag;

import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class VectorMath {
    private VectorMath() {
    }

    public static float[] normalize(float[] vector) {
        double sumSquares = 0;
        for (float value : vector) {
            sumSquares += value * value;
        }
        if (sumSquares == 0) {
            return vector;
        }
        float magnitude = (float) Math.sqrt(sumSquares);
        float[] normalized = new float[vector.length];
        for (int index = 0; index < vector.length; index++) {
            normalized[index] = vector[index] / magnitude;
        }
        return normalized;
    }

    public static double cosineSimilarity(float[] left, float[] right) {
        if (left.length != right.length) {
            throw new IllegalArgumentException("Embedding dimensions do not match.");
        }
        double dot = 0;
        for (int index = 0; index < left.length; index++) {
            dot += left[index] * right[index];
        }
        return dot;
    }

    public static String toPgVectorLiteral(float[] vector) {
        String values = IntStream.range(0, vector.length)
                .mapToObj(index -> String.format(Locale.US, "%.8f", vector[index]))
                .collect(Collectors.joining(","));
        return "[" + values + "]";
    }
}
