package com.example.wewell.dto;

import com.example.wewell.common.ActivityType;

import java.time.LocalDateTime;

public record TimelineItemUpdateRequest(
        ActivityType activityType,
        LocalDateTime recordedAt,
        String description
) {
}
