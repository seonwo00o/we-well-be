package com.example.wewell.dto;

import com.example.wewell.common.ActivityType;
import com.example.wewell.entity.TimelineItem;

import java.time.LocalDateTime;
import java.util.UUID;

public record TimelineItemResponse(
        UUID id,
        Long ownerId,
        String photoUrl,
        LocalDateTime recordedAt,
        ActivityType activityType,   // null이면 프론트가 "확인 필요" UI 표시
        Double confidence,            // activityType의 확신도 (0.0~1.0), 수동 지정 시 null
        String description,
        LocalDateTime createdAt
) {
    public static TimelineItemResponse from(TimelineItem item) {
        return new TimelineItemResponse(
                item.getId(),
                item.getOwnerId(),
                item.getPhotoUrl(),
                item.getRecordedAt(),
                item.getActivityType(),
                item.getConfidence(),
                item.getDescription(),
                item.getCreatedAt()
        );
    }
}