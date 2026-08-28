package com.example.wewell.repository;

import com.example.wewell.entity.TimelineItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface TimelineItemRepository extends JpaRepository<TimelineItem, UUID> {

    List<TimelineItem> findByOwnerIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long ownerId, LocalDateTime start, LocalDateTime end
    );
}