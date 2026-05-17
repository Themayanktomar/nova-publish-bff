package com.example.nova_publish.image.dto;

import com.example.nova_publish.image.ImageUpload;
import java.time.Instant;

public record ImageUploadResponse(
        Long id,
        String fileName,
        String contentType,
        long sizeInBytes,
        String sha256Checksum,
        String description,
        Long uploadedByUserId,
        String uploadedByEmail,
        Instant uploadedAt) {

    public static ImageUploadResponse from(ImageUpload upload) {
        return new ImageUploadResponse(
                upload.getId(),
                upload.getFileName(),
                upload.getContentType(),
                upload.getSizeInBytes(),
                upload.getSha256Checksum(),
                upload.getDescription(),
                upload.getUploadedBy().getId(),
                upload.getUploadedBy().getEmail(),
                upload.getUploadedAt());
    }
}
