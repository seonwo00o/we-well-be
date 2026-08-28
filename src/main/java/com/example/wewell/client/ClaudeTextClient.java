package com.example.wewell.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

@Component
public class ClaudeTextClient {
    private static final Logger log = LoggerFactory.getLogger(ClaudeTextClient.class);
    private static final String ANTHROPIC_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public ClaudeTextClient(
            @Value("${anthropic.api.key}") String apiKey,
            @Value("${anthropic.api.model:claude-sonnet-5}") String model
    ) {
        this.apiKey = apiKey;
        this.model = model;
        this.restClient = RestClient.builder().baseUrl(ANTHROPIC_API_URL).build();
    }

    public String complete(String prompt, int maxTokens) {
        try {
            Map<String, Object> requestBody = Map.of(
                    "model", model,
                    "max_tokens", maxTokens,
                    // 이 작업(간단한 JSON 생성)은 깊은 추론이 필요 없어서
                    // 확장 사고(thinking)를 꺼서 토큰 낭비 없이 바로 답변만 받는다.
                    "thinking", Map.of("type", "disabled"),
                    "messages", List.of(
                            Map.of("role", "user", "content", prompt)
                    )
            );

            tools.jackson.databind.JsonNode response = restClient.post()
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .header("content-type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            // thinking을 꺼도 응답 형식은 항상 배열이라, 안전하게 type이 "text"인
            // 블록을 찾아서 꺼낸다 (혹시 나중에 thinking을 다시 켜더라도 안전함).
            JsonNode contentArray = response.path("content");
            for (JsonNode block : contentArray) {
                if ("text".equals(block.path("type").asText(""))) {
                    return block.path("text").asText("");
                }
            }

            log.warn("Claude 응답에 text 블록이 없습니다. raw response={}", response);
            return "";
        } catch (Exception e) {
            log.warn("Claude 텍스트 API 호출 실패", e);
            return "";
        }
    }


    public static String stripCodeFence(String text) {
        return text.trim()
                .replaceAll("^```json\\s*", "")
                .replaceAll("^```\\s*", "")
                .replaceAll("```$", "")
                .trim();
    }
}