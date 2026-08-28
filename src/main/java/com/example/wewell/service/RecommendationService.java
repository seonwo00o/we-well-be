package com.example.wewell.service;

import com.example.wewell.client.ClaudeTextClient;
import com.example.wewell.common.RecommendationStatus;
import com.example.wewell.dto.RecommendationResponse;
import com.example.wewell.entity.Recommendation;
import com.example.wewell.entity.TimelineItem;
import com.example.wewell.repository.RecommendationRepository;
import com.example.wewell.repository.TimelineItemRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecommendationService {
    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);
    private static final int LOOKBACK_DAYS = 3;

    private final RecommendationRepository recommendationRepository;
    private final TimelineItemRepository timelineItemRepository;
    private final ClaudeTextClient claudeTextClient;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public RecommendationService(
            RecommendationRepository recommendationRepository,
            TimelineItemRepository timelineItemRepository,
            ClaudeTextClient claudeTextClient
    ) {
        this.recommendationRepository = recommendationRepository;
        this.timelineItemRepository = timelineItemRepository;
        this.claudeTextClient = claudeTextClient;
    }

    public RecommendationResponse getTodayRecommendation(Long userId) {
        LocalDate today = LocalDate.now();

        return recommendationRepository.findByUserIdAndDate(userId, today)
                .map(RecommendationResponse::from)
                .orElseGet(() -> RecommendationResponse.from(generateAndSave(userId, today)));
    }

    public RecommendationResponse updateStatus(Long userId, String action) {
        Recommendation recommendation = recommendationRepository.findByUserIdAndDate(userId, LocalDate.now())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "오늘 생성된 추천이 없습니다."));

        RecommendationStatus newStatus = switch (action) {
            case "ACCEPT" -> RecommendationStatus.ACCEPTED;
            case "COMPLETE" -> RecommendationStatus.COMPLETED;
            case "SKIP" -> RecommendationStatus.SKIPPED;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "알 수 없는 action입니다.");
        };

        if (newStatus == RecommendationStatus.COMPLETED && recommendation.getStatus() == RecommendationStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 완료 처리된 추천입니다.");
        }

        recommendation.setStatus(newStatus);
        return RecommendationResponse.from(recommendationRepository.save(recommendation));
    }

    private Recommendation generateAndSave(Long userId, LocalDate today) {
        Map<String, Long> recentCounts = getRecentActivityCounts(userId, today);
        tools.jackson.databind.JsonNode suggestion = generateSuggestion(recentCounts);

        Recommendation recommendation = Recommendation.builder()
                .userId(userId)
                .date(today)
                .actionName(suggestion.path("actionName").asString("10분 산책하기"))
                .estimatedMinutes(suggestion.path("estimatedMinutes").asInt(10))
                .reason(suggestion.path("reason").asString("가볍게 몸을 움직이는 것은 대부분의 하루에 도움이 됩니다."))
                .expectedEffect(suggestion.path("expectedEffect").asString("컨디션 관리"))
                .expectedEffectDetail(suggestion.path("expectedEffectDetail").asString("작은 행동 하나가 하루의 흐름을 바꿀 수 있어요."))
                .status(RecommendationStatus.PROPOSED)
                .build();

        return recommendationRepository.save(recommendation);
    }

    private Map<String, Long> getRecentActivityCounts(Long userId, LocalDate today) {
        LocalDateTime start = LocalDateTime.of(today.minusDays(LOOKBACK_DAYS - 1L), LocalTime.MIN);
        LocalDateTime end = LocalDateTime.of(today, LocalTime.MAX);

        List<TimelineItem> items = timelineItemRepository
                .findByOwnerIdAndRecordedAtBetweenOrderByRecordedAtAsc(userId, start, end);

        return items.stream()
                .filter(i -> i.getActivityType() != null)
                .collect(Collectors.groupingBy(i -> i.getActivityType().name(), Collectors.counting()));
    }

    private JsonNode generateSuggestion(Map<String, Long> recentCounts) {
        boolean hasData = !recentCounts.isEmpty();

        String context = hasData
                ? "최근 %d일간 활동 기록 분포: %s".formatted(LOOKBACK_DAYS, recentCounts)
                : "아직 기록이 충분하지 않아 활동 데이터가 없다.";

        String prompt = """
                너는 웰니스 코치야. %s

                이 사용자에게 오늘 하루 실천할 수 있는 아주 작고 구체적인 웰니스 행동 1개를 추천해줘.
                - 5~20분 안에 끝낼 수 있는 것
                - 기록이 부족하면 누구에게나 무난하고 부담 없는 행동을 추천
                - 의료적 지시가 아니라 일반적인 생활 습관 제안이어야 함

                반드시 아래 JSON 형식으로만 답하고 다른 텍스트, 설명, 코드블록 표시(```)는 붙이지 마.

                {
                  "actionName": "한국어로 짧고 구체적인 행동 이름 (예: 10분 산책하기)",
                  "estimatedMinutes": 5~20 사이 정수,
                  "reason": "이 행동을 추천하는 이유, 한 문장",
                  "expectedEffect": "기대효과를 나타내는 아주 짧은 한국어 키워드 (예: 혈액 순환, 스트레스 완화)",
                  "expectedEffectDetail": "기대효과를 설명하는 한 문장"
                }
                """.formatted(context);

        String raw = claudeTextClient.complete(prompt, 300);
        try {
            return jsonMapper.readTree(ClaudeTextClient.stripCodeFence(raw));
        } catch (Exception e) {
            log.warn("추천 LLM 응답 파싱 실패, 기본 추천으로 대체합니다. raw={}", raw, e);
            return jsonMapper.createObjectNode();
        }
    }
}