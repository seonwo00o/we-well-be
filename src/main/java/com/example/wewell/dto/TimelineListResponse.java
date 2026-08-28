package com.example.wewell.dto;

import java.time.LocalDate;
import java.util.List;

public record TimelineListResponse(LocalDate date, List<TimelineItemResponse> items) {
}

