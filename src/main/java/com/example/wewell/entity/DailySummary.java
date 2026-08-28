package com.example.wewell.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "daily_summaries", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailySummary {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDate date;

    private boolean belowThreshold;

    private Integer wellnessScore; // belowThreshold=true면 null

    @Column(columnDefinition = "TEXT")
    private String activityDistributionJson; // 예: {"MEAL":0.2,"WORK":0.3,...}

    @Column(columnDefinition = "TEXT")
    private String positiveHabitsJson; // 예: ["규칙적인 기상 시간"]

    @Column(columnDefinition = "TEXT")
    private String topImprovementAction;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
