package com.example.wewell.controller;

import com.example.wewell.dto.TimelineItemResponse;
import com.example.wewell.service.PhotoUploadService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/photos")
public class PhotoController {
    private final PhotoUploadService photoUploadService;

    public PhotoController(PhotoUploadService photoUploadService) {
        this.photoUploadService = photoUploadService;
    }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<TimelineItemResponse> upload(
            @RequestHeader("X-User-Id") Long ownerId,
            @RequestParam("image") MultipartFile image,
            @RequestParam("recordedAt") LocalDateTime recordedAt
    ) {
        TimelineItemResponse response = photoUploadService.upload(ownerId, image, recordedAt);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-User-Id") Long ownerId,
            @PathVariable UUID photoId
    ) {
        photoUploadService.delete(photoId, ownerId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
