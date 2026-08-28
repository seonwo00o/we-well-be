package com.example.wewell.entity;

import com.example.wewell.common.ActivityType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "timeline_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimelineItem {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private String photoUrl;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    @Enumerated(EnumType.STRING)
    private ActivityType activityType; // 1위, null 허용 = 미분류/확인 필요

    private Double confidence; // 1위 확신도. 사용자가 수동으로 지정한 경우 null

    @Enumerated(EnumType.STRING)
    private ActivityType secondaryActivityType; // 2위, 하루 리포트 소프트 집계용

    private Double secondaryConfidence;

    private String description;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
