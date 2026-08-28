package com.example.wewell.service;

import com.example.wewell.client.ClaudeTextClient;

import com.example.wewell.dto.DailySummaryResponse;
import com.example.wewell.entity.DailySummary;
import com.example.wewell.entity.TimelineItem;
import com.example.wewell.repository.DailySummaryRepository;
import com.example.wewell.repository.TimelineItemRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Service
public class DailySummaryService {

    private static final Logger log = LoggerFactory.getLogger(DailySummaryService.class);
    private static final int MIN_RECORDS_THRESHOLD = 3;
    private static final double SECONDARY_WEIGHT = 0.5;

    private final TimelineItemRepository timelineItemRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final ClaudeTextClient claudeTextClient;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public DailySummaryService(
            TimelineItemRepository timelineItemRepository,
            DailySummaryRepository dailySummaryRepository,
            ClaudeTextClient claudeTextClient
    ) {
        this.timelineItemRepository = timelineItemRepository;
        this.dailySummaryRepository = dailySummaryRepository;
        this.claudeTextClient = claudeTextClient;
    }

    public DailySummaryResponse getDailySummary(Long userId, LocalDate date) {
        List<TimelineItem> items = timelineItemRepository.findByOwnerIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                userId,
                LocalDateTime.of(date, LocalTime.MIN),
                LocalDateTime.of(date, LocalTime.MAX)
        );

        if (items.size() < MIN_RECORDS_THRESHOLD) {
            return belowThresholdResponse(date);
        }

        Map<String, Double> distribution = calculateSoftDistribution(items);
        JsonNode insight = generateInsight(distribution, items.size());

        Integer wellnessScore = insight.path("wellnessScore").isMissingNode()
                ? null : insight.path("wellnessScore").asInt();
        List<String> positiveHabits = toStringList(insight.path("positiveHabits"));
        String topImprovementAction = insight.path("topImprovementAction").asString(null);

        persist(userId, date, false, wellnessScore, distribution, positiveHabits, topImprovementAction);

        return new DailySummaryResponse(date, false, wellnessScore, distribution, positiveHabits, topImprovementAction);
    }

    /**
     * 1위: confidence 가중치, 2위: confidence * 0.5 가중치로 소프트 집계 후 정규화.
     */
    private Map<String, Double> calculateSoftDistribution(List<TimelineItem> items) {
        Map<String, Double> weighted = new LinkedHashMap<>();
        double totalWeight = 0.0;

        for (TimelineItem item : items) {
            if (item.getActivityType() != null) {
                double w1 = item.getConfidence() != null ? item.getConfidence() : 1.0;
                weighted.merge(item.getActivityType().name(), w1, Double::sum);
                totalWeight += w1;
            }
            if (item.getSecondaryActivityType() != null && item.getSecondaryConfidence() != null) {
                double w2 = SECONDARY_WEIGHT * item.getSecondaryConfidence();
                weighted.merge(item.getSecondaryActivityType().name(), w2, Double::sum);
                totalWeight += w2;
            }
        }

        if (totalWeight == 0.0) {
            return Map.of();
        }

        Map<String, Double> distribution = new LinkedHashMap<>();
        for (var entry : weighted.entrySet()) {
            distribution.put(entry.getKey(), Math.round((entry.getValue() / totalWeight) * 1000) / 1000.0);
        }
        return distribution;
    }

    private JsonNode generateInsight(Map<String, Double> distribution, int totalRecords) {
        String prompt = """
                아래는 한 사용자가 오늘 기록한 %d건의 사진을 활동 유형별로 분류한 비중이다.
                %s

                이 데이터를 보고 웰니스 코치처럼 분석해줘. 의료적 진단이 아니라 일반적인 생활 습관 참고 정보여야 해.
                반드시 아래 JSON 형식으로만 답하고 다른 텍스트나 설명, 코드블록 표시(```)는 붙이지 마.

                {
                  "wellnessScore": 0~100 사이 정수 (활동 균형 정도),
                  "positiveHabits": ["오늘 기록에서 발견되는 긍정적인 습관 1~2개, 한국어 짧은 문장"],
                  "topImprovementAction": "가장 우선적으로 개선하면 좋을 점 한 문장"
                }
                """.formatted(totalRecords, distribution);

        String raw = claudeTextClient.complete(prompt, 500);
        try {
            return jsonMapper.readTree(ClaudeTextClient.stripCodeFence(raw));
        } catch (Exception e) {
            log.warn("하루 요약 LLM 응답 파싱 실패, 기본값으로 대체합니다. raw={}", raw, e);
            return jsonMapper.createObjectNode();
        }
    }

    private List<String> toStringList(JsonNode arrayNode) {
        List<String> result = new ArrayList<>();
        if (arrayNode.isArray()) {
            arrayNode.forEach(n -> result.add(n.asString()));
        }
        return result;
    }

    private DailySummaryResponse belowThresholdResponse(LocalDate date) {
        return new DailySummaryResponse(date, true, null, Map.of(), List.of(), null);
    }

    private void persist(
            Long userId, LocalDate date, boolean belowThreshold, Integer wellnessScore,
            Map<String, Double> distribution, List<String> positiveHabits, String topImprovementAction
    ) {
        try {
            DailySummary summary = dailySummaryRepository.findByUserIdAndDate(userId, date)
                    .orElseGet(() -> DailySummary.builder().userId(userId).date(date).build());

            summary.setBelowThreshold(belowThreshold);
            summary.setWellnessScore(wellnessScore);
            summary.setActivityDistributionJson(jsonMapper.writeValueAsString(distribution));
            summary.setPositiveHabitsJson(jsonMapper.writeValueAsString(positiveHabits));
            summary.setTopImprovementAction(topImprovementAction);

            dailySummaryRepository.save(summary);
        } catch (Exception e) {
            log.warn("DailySummary 저장 실패", e);
        }
    }
}