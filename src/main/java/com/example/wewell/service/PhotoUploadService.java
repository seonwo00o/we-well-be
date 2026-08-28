package com.example.wewell.service;

import com.example.wewell.client.ClassificationResult;
import com.example.wewell.client.PhotoClassificationClient;
import com.example.wewell.dto.TimelineItemResponse;
import com.example.wewell.entity.TimelineItem;
import com.example.wewell.repository.TimelineItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
@Service
public class PhotoUploadService {

    private final PhotoClassificationClient classificationClient;
    private final TimelineItemRepository timelineItemRepository;
    private final String uploadDir;
    private final String publicBaseUrl;

    public PhotoUploadService(
            PhotoClassificationClient classificationClient,
            TimelineItemRepository timelineItemRepository,
            @Value("${app.upload.dir:uploads/photos}") String uploadDir,
            @Value("${app.public-base-url:http://localhost:8081}") String publicBaseUrl
    ) {
        this.classificationClient = classificationClient;
        this.timelineItemRepository = timelineItemRepository;
        this.uploadDir = uploadDir;
        this.publicBaseUrl = publicBaseUrl;
    }

    public TimelineItemResponse upload(Long ownerId, MultipartFile image, LocalDateTime recordedAt) {
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "image가 필요합니다.");
        }

        String photoUrl;
        byte[] imageBytes;
        try {
            imageBytes = image.getBytes();
            photoUrl = saveToLocalDisk(image);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "사진 저장에 실패했습니다.", e);
        }

        ClassificationResult classification = classificationClient.classify(
                imageBytes,
                image.getContentType() != null ? image.getContentType() : "image/jpeg"
        );

        TimelineItem item = TimelineItem.builder()
                .ownerId(ownerId)
                .photoUrl(photoUrl)
                .recordedAt(recordedAt)
                .activityType(classification.primaryType())               // null이면 프론트가 "확인 필요" UI 표시
                .confidence(classification.primaryType() != null ? classification.primaryConfidence() : null)
                .secondaryActivityType(classification.secondaryType())
                .secondaryConfidence(classification.secondaryType() != null ? classification.secondaryConfidence() : null)
                .createdAt(LocalDateTime.now())
                .build();

        return TimelineItemResponse.from(timelineItemRepository.save(item));
    }

    public void delete(UUID photoId, Long requesterId) {
        TimelineItem item = timelineItemRepository.findById(photoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "대상을 찾을 수 없습니다."));

        if (!item.getOwnerId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인 소유가 아닌 사진 기록입니다.");
        }

        timelineItemRepository.delete(item);
    }

    private String saveToLocalDisk(MultipartFile image) throws IOException {
        Files.createDirectories(Path.of(uploadDir));
        String filename = UUID.randomUUID() + "_" + image.getOriginalFilename();
        Path dest = Path.of(uploadDir, filename);
        image.transferTo(dest);
        return publicBaseUrl + "/images/" + filename;
    }
}
