package com.example.wewell.client;

import com.example.wewell.common.ActivityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpClient;


@Component
public class CustomModelPhotoClassificationClient implements PhotoClassificationClient {

    private static final Logger log = LoggerFactory.getLogger(CustomModelPhotoClassificationClient.class);
    private static final double CONFIDENCE_THRESHOLD = 0.3;

    private final RestClient restClient;

    public CustomModelPhotoClassificationClient(
            @Value("${classification.server.url:http://localhost:8000}") String serverUrl
    ) {
       //HTTP/1.1로 명시 고정해서 방지합니다.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        this.restClient = RestClient.builder()
                .baseUrl(serverUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    @Override
    public ClassificationResult classify(byte[] imageBytes, String mediaType) {
        try {

            MultipartBodyBuilder builder = new MultipartBodyBuilder();
            builder.part("file", imageBytes)
                    .filename("photo.jpg")
                    .contentType(mediaType != null ? MediaType.parseMediaType(mediaType) : MediaType.IMAGE_JPEG);

            MultiValueMap<String, HttpEntity<?>> body = builder.build();

            JsonNode response = restClient.post()
                    .uri("/classify")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            return parseResponse(response);
        } catch (HttpStatusCodeException e) {

            log.warn("자체 모델 분류 서버 호출 실패 (status={}, body={}), 미분류로 처리합니다.",
                    e.getStatusCode(), e.getResponseBodyAsString());
            return ClassificationResult.unclassified();
        } catch (Exception e) {
            log.warn("자체 모델 분류 서버 호출 실패, 미분류로 처리합니다.", e);
            return ClassificationResult.unclassified();
        }
    }

    private ClassificationResult parseResponse(JsonNode response) {
        JsonNode top1 = response.path("top1");
        JsonNode top2 = response.path("top2");

        double primaryConfidence = top1.path("confidence").asDouble(0.0);
        ActivityType primaryType = toActivityType(top1.path("category").asString(null));
        // 1위조차 확신 낮으면 미분류로 처리
        if (primaryConfidence < CONFIDENCE_THRESHOLD) {
            primaryType = null;
        }

        ActivityType secondaryType = toActivityType(top2.path("category").asString(null));
        double secondaryConfidence = top2.path("confidence").asDouble(0.0);

        return new ClassificationResult(primaryType, primaryConfidence, secondaryType, secondaryConfidence);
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
}