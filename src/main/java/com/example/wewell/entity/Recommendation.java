package com.example.wewell.entity;

import com.example.wewell.common.RecommendationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "recommendations", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "date"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recommendation {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String actionName;

    private Integer estimatedMinutes;

    @Column(columnDefinition = "TEXT")
    private String reason;

    private String expectedEffect; // "기대효과" 배지 라벨 (예: "혈액 순환")

    @Column(columnDefinition = "TEXT")
    private String expectedEffectDetail; // 기대효과 설명 문장

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecommendationStatus status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}