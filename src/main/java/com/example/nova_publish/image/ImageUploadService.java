package com.example.nova_publish.image;

import com.example.nova_publish.common.ApiException;
import com.example.nova_publish.image.dto.ImageUploadResponse;
import com.example.nova_publish.user.AppUser;
import com.example.nova_publish.user.UserRepository;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageUploadService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/gif",
            "image/webp");

    private final ImageUploadRepository imageUploadRepository;
    private final UserRepository userRepository;

    public ImageUploadService(ImageUploadRepository imageUploadRepository, UserRepository userRepository) {
        this.imageUploadRepository = imageUploadRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ImageUploadResponse upload(MultipartFile image, String description, String uploaderEmail) {
        validateImage(image);
        AppUser uploader = userRepository.findByEmail(uploaderEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user was not found"));

        byte[] bytes = readBytes(image);
        ImageUpload upload = new ImageUpload(
                sanitizeFilename(image.getOriginalFilename()),
                image.getContentType(),
                image.getSize(),
                sha256(bytes),
                normalizeDescription(description),
                bytes,
                uploader);

        return ImageUploadResponse.from(imageUploadRepository.save(upload));
    }

    private void validateImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        if (!ALLOWED_CONTENT_TYPES.contains(image.getContentType())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, GIF, and WEBP images are supported");
        }
    }

    private byte[] readBytes(MultipartFile image) {
        try {
            return image.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded image");
        }
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private String sanitizeFilename(String originalFilename) {
        String filename = StringUtils.cleanPath(originalFilename == null ? "image" : originalFilename);
        if (filename.contains("..")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid image filename");
        }
        return filename;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
