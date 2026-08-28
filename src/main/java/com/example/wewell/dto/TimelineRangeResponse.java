package com.example.wewell.dto;

import java.time.LocalDate;
import java.util.List;

public record TimelineRangeResponse(LocalDate from, LocalDate to, List<TimelineItemResponse> items) {
}