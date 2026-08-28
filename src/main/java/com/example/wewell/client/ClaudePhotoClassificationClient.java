package com.example.wewell.client;

import com.example.wewell.common.ActivityType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Base64;
import java.util.List;
import java.util.Map;

public class ClaudePhotoClassificationClient implements PhotoClassificationClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudePhotoClassificationClient.class);
    private static final String ANTHROPIC_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final double CONFIDENCE_THRESHOLD = 0.5;

    private static final String PROMPT = """
            이 사진을 보고 아래 6가지 활동 유형 중 가장 가능성 높은 순서로 2개를 골라줘.

            - EXERCISE: 걷기, 달리기, 헬스장 등 운동 관련 장면
            - MEAL: 밥, 식사 장면
            - BEVERAGE: 커피/음료 등 마시는 것 (식사가 아닌 음료 위주)
            - WORK: 컴퓨터, 사무실, 업무 관련 장면
            - SOCIAL: 친구/지인과 함께 있는 모임 장면
            - REST: 집에서 혼자 쉬는 장면 (침대, 소파, TV/넷플릭스 등)

            반드시 아래 JSON 형식으로만 답하고, 다른 텍스트나 설명, 코드블록 표시(```)는 절대 붙이지 마.
            confidence는 0.0~1.0 사이 숫자이고 category1이 category2보다 확신도가 높아야 한다.

            {"category1": "...", "confidence1": 0.0, "category2": "...", "confidence2": 0.0}
            """;

    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String apiKey;
    private final String model;

    public ClaudePhotoClassificationClient(
            @Value("${anthropic.api.key}") String apiKey,
            @Value("${anthropic.api.classification-model:claude-haiku-4-5-20251001}") String model
    ) {
        this.apiKey = apiKey;
        this.model = model;
        this.restClient = RestClient.builder().baseUrl(ANTHROPIC_API_URL).build();
        this.jsonMapper = JsonMapper.builder().build();
    }

    @Override
    public ClassificationResult classify(byte[] imageBytes, String mediaType) {
        try {
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            Map<String, Object> requestBody = buildRequestBody(base64Image, mediaType);

            JsonNode response = restClient.post()
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .header("content-type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            return parseResponse(response);
        } catch (Exception e) {
            log.warn("사진 AI 분류 실패, 미분류로 처리합니다.", e);
            return ClassificationResult.unclassified();
        }
    }

    private Map<String, Object> buildRequestBody(String base64Image, String mediaType) {
        return Map.of(
                "model", model,
                "max_tokens", 150,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", List.of(
                                        Map.of(
                                                "type", "image",
                                                "source", Map.of(
                                                        "type", "base64",
                                                        "media_type", mediaType,
                                                        "data", base64Image
                                                )
                                        ),
                                        Map.of("type", "text", "text", PROMPT)
                                )
                        )
                )
        );
    }

    private ClassificationResult parseResponse(JsonNode response) {
        String rawText = response.path("content").get(0).path("text").asString();
        JsonNode parsed = jsonMapper.readTree(stripCodeFence(rawText));

        double confidence1 = parsed.path("confidence1").asDouble(0.0);
        ActivityType primaryType = toActivityType(parsed.path("category1").asString(null));
        if (confidence1 < CONFIDENCE_THRESHOLD) {
            primaryType = null;
        }

        ActivityType secondaryType = toActivityType(parsed.path("category2").asString(null));
        double confidence2 = parsed.path("confidence2").asDouble(0.0);

        return new ClassificationResult(primaryType, confidence1, secondaryType, confidence2);
    }

    private ActivityType toActivityType(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        try {
            return ActivityType.valueOf(name);
        } catch (IllegalArgumentException e) {
            log.warn("알 수 없는 카테고리 응답: {}", name);
            return null;
        }
    }

    private String stripCodeFence(String text) {
        return text.trim()
                .replaceAll("^```json\\s*", "")
                .replaceAll("^```\\s*", "")
                .replaceAll("```$", "")
                .trim();
    }
}
