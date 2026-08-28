package com.example.wewell.controller;

import com.example.wewell.dto.RecommendationResponse;
import com.example.wewell.dto.RecommendationStatusRequest;
import com.example.wewell.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/recommendations")
public class RecommendationController {
    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/today")
    public RecommendationResponse getToday(@RequestHeader("X-User-Id") Long userId) {
        return recommendationService.getTodayRecommendation(userId);
    }

    @PostMapping("/today/status")
    public RecommendationResponse updateStatus(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody RecommendationStatusRequest request
    ) {
        return recommendationService.updateStatus(userId, request.action());
    }
}
