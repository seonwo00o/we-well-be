package com.example.wewell.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RecommendationStatusRequest(
        @NotBlank
        @Pattern(regexp = "ACCEPT|COMPLETE|SKIP", message = "action은 ACCEPT, COMPLETE, SKIP 중 하나여야 합니다.")
        String action
) {
}