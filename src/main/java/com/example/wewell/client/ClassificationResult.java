package com.example.wewell.client;

import com.example.wewell.common.ActivityType;

public record ClassificationResult(
        ActivityType primaryType,
        double primaryConfidence,
        ActivityType secondaryType,
        double secondaryConfidence
) {
    public static ClassificationResult unclassified() {
        return new ClassificationResult(null, 0.0, null, 0.0);
    }
}