package com.example.wewell.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DailySummaryResponse(
        LocalDate date,
        boolean belowThreshold,
        Integer wellnessScore,
        Map<String, Double> activityDistribution,
        List<String> positiveHabits,
        String topImprovementAction
) {
}
