package com.example.wewell.repository;

import com.example.wewell.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {
    Optional<Recommendation> findByUserIdAndDate(Long userId, LocalDate date);
}

