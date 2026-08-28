package com.example.wewell.service;

import com.example.wewell.dto.TimelineItemResponse;
import com.example.wewell.dto.TimelineItemUpdateRequest;
import com.example.wewell.dto.TimelineListResponse;
import com.example.wewell.dto.TimelineRangeResponse;
import com.example.wewell.entity.TimelineItem;
import com.example.wewell.repository.TimelineItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
@Service
public class TimelineService {

    private final TimelineItemRepository repository;

    public TimelineService(TimelineItemRepository repository) {
        this.repository = repository;
    }

    /** range: "today" 또는 "yesterday" (그 외 값은 today로 처리) */
    public TimelineListResponse getTimeline(Long ownerId, String range) {
        LocalDate date = "yesterday".equalsIgnoreCase(range)
                ? LocalDate.now().minusDays(1)
                : LocalDate.now();

        LocalDateTime start = LocalDateTime.of(date, LocalTime.MIN);
        LocalDateTime end = LocalDateTime.of(date, LocalTime.MAX);

        List<TimelineItemResponse> items = repository
                .findByOwnerIdAndRecordedAtBetweenOrderByRecordedAtAsc(ownerId, start, end)
                .stream()
                .map(TimelineItemResponse::from)
                .toList();

        return new TimelineListResponse(date, items);
    }

    public TimelineRangeResponse getRange(Long ownerId, LocalDate from, LocalDate to) {
        LocalDateTime start = LocalDateTime.of(from, LocalTime.MIN);
        LocalDateTime end = LocalDateTime.of(to, LocalTime.MAX);

        List<TimelineItemResponse> items = repository
                .findByOwnerIdAndRecordedAtBetweenOrderByRecordedAtAsc(ownerId, start, end)
                .stream()
                .map(TimelineItemResponse::from)
                .toList();

        return new TimelineRangeResponse(from, to, items);
    }

    public TimelineItemResponse getItem(UUID itemId) {
        return TimelineItemResponse.from(findOrThrow(itemId));
    }

    public TimelineItemResponse updateItem(UUID itemId, Long requesterId, TimelineItemUpdateRequest request) {
        TimelineItem item = findOrThrow(itemId);
        assertOwner(item, requesterId);

        if (request.activityType() != null) {
            item.setActivityType(request.activityType());
            // 사용자가 직접 지정한 값은 확신도 100%로 취급하고, AI의 2위 후보는 더 이상 의미 없으니 비운다.
            item.setConfidence(1.0);
            item.setSecondaryActivityType(null);
            item.setSecondaryConfidence(null);
        }
        if (request.recordedAt() != null) {
            item.setRecordedAt(request.recordedAt());
        }
        if (request.description() != null) {
            item.setDescription(request.description());
        }

        return TimelineItemResponse.from(repository.save(item));
    }

    public void deleteItem(UUID itemId, Long requesterId) {
        TimelineItem item = findOrThrow(itemId);
        assertOwner(item, requesterId);
        repository.delete(item);
    }

    private TimelineItem findOrThrow(UUID itemId) {
        return repository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "대상을 찾을 수 없습니다."));
    }

    private void assertOwner(TimelineItem item, Long requesterId) {
        if (!item.getOwnerId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인 소유가 아닌 항목입니다.");
        }
    }
}