package com.example.wewell.controller;

import com.example.wewell.dto.DailySummaryResponse;
import com.example.wewell.service.DailySummaryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
@RestController
public class DailySummaryController {
    private final DailySummaryService dailySummaryService;

    public DailySummaryController(DailySummaryService dailySummaryService) {
        this.dailySummaryService = dailySummaryService;
    }

    // GET /summary/daily?date=2026-08-14 (생략 시 오늘)
    @GetMapping("/summary/daily")
    public DailySummaryResponse getDailySummary(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return dailySummaryService.getDailySummary(userId, date != null ? date : LocalDate.now());
    }
}
