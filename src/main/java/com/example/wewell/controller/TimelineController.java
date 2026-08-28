package com.example.wewell.controller;

import com.example.wewell.dto.TimelineItemResponse;
import com.example.wewell.dto.TimelineItemUpdateRequest;
import com.example.wewell.dto.TimelineListResponse;
import com.example.wewell.dto.TimelineRangeResponse;
import com.example.wewell.service.TimelineService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;
@RestController
public class TimelineController {
    private final TimelineService timelineService;

    public TimelineController(TimelineService timelineService) {
        this.timelineService = timelineService;
    }

    // GET /timeline?range=today|yesterday
    @GetMapping("/timeline")
    public TimelineListResponse getTimeline(
            @RequestHeader("X-User-Id") Long ownerId,
            @RequestParam(defaultValue = "today") String range
    ) {
        return timelineService.getTimeline(ownerId, range);
    }

    // GET /timeline/range?from=2026-08-07&to=2026-08-20 (최근 N일 패턴/주간 비교 등 프론트 계산용)
    @GetMapping("/timeline/range")
    public TimelineRangeResponse getRange(
            @RequestHeader("X-User-Id") Long ownerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return timelineService.getRange(ownerId, from, to);
    }

    @GetMapping("/timeline/items/{itemId}")
    public TimelineItemResponse getItem(@PathVariable UUID itemId) {
        return timelineService.getItem(itemId);
    }

    @PatchMapping("/timeline/items/{itemId}")
    public TimelineItemResponse updateItem(
            @RequestHeader("X-User-Id") Long ownerId,
            @PathVariable UUID itemId,
            @RequestBody TimelineItemUpdateRequest request
    ) {
        return timelineService.updateItem(itemId, ownerId, request);
    }

    @DeleteMapping("/timeline/items/{itemId}")
    public ResponseEntity<Void> deleteItem(
            @RequestHeader("X-User-Id") Long ownerId,
            @PathVariable UUID itemId
    ) {
        timelineService.deleteItem(itemId, ownerId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}