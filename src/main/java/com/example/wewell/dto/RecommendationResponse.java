package com.example.wewell.dto;

import com.example.wewell.common.RecommendationStatus;
import com.example.wewell.entity.Recommendation;

import java.time.LocalDate;

public record RecommendationResponse(
        LocalDate date,
        String actionName,
        Integer estimatedMinutes,
        String reason,
        String expectedEffect,
        String expectedEffectDetail,
        RecommendationStatus status
) {
    public static RecommendationResponse from(Recommendation r) {
        return new RecommendationResponse(
                r.getDate(), r.getActionName(), r.getEstimatedMinutes(), r.getReason(),
                r.getExpectedEffect(), r.getExpectedEffectDetail(), r.getStatus()
        );
    }
}