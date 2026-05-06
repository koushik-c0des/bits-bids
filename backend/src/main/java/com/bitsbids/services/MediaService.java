package com.bitsbids.services;

import com.bitsbids.models.Media;
import com.bitsbids.models.ProductListing;
import com.bitsbids.models.enums.MediaFileType;
import com.bitsbids.repositories.MediaRepository;
import com.bitsbids.repositories.ProductListingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaService {

    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024; // 5MB
    private static final long MAX_VIDEO_SIZE = 50 * 1024 * 1024; // 50MB
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp"
    );
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of("video/mp4");

    private final MediaRepository mediaRepository;
    private final ProductListingRepository productListingRepository;
    private final String uploadDir;

    public MediaService(MediaRepository mediaRepository,
                        ProductListingRepository productListingRepository,
                        @Value("${bitsbids.upload-dir}") String uploadDir) {
        this.mediaRepository = mediaRepository;
        this.productListingRepository = productListingRepository;
        this.uploadDir = uploadDir;
    }

    public Media validateAndStoreImage(MultipartFile file, UUID listingId) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Invalid image type. Allowed: JPEG, PNG, WebP");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new IllegalArgumentException("Image exceeds maximum size of 5MB");
        }
        return storeFile(file, listingId, MediaFileType.IMAGE);
    }

    public Media validateAndStoreVideo(MultipartFile file, UUID listingId) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_VIDEO_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Invalid video type. Allowed: MP4");
        }
        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new IllegalArgumentException("Video exceeds maximum size of 50MB");
        }
        return storeFile(file, listingId, MediaFileType.VIDEO);
    }

    public List<Media> getMediaForListing(UUID listingId) {
        return mediaRepository.findByListingIdOrderBySortOrder(listingId);
    }

    private Media storeFile(MultipartFile file, UUID listingId, MediaFileType mediaType) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found: " + listingId));

        try {
            Path listingDir = Paths.get(uploadDir, listingId.toString());
            Files.createDirectories(listingDir);

            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path filePath = listingDir.resolve(filename);
            Files.copy(file.getInputStream(), filePath);

            int sortOrder = mediaRepository.findByListingIdOrderBySortOrder(listingId).size();

            Media media = new Media();
            media.setListing(listing);
            media.setFilePath(filePath.toString());
            media.setMediaType(mediaType);
            media.setContentType(file.getContentType());
            media.setFileSize(file.getSize());
            media.setSortOrder(sortOrder);

            return mediaRepository.save(media);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }
}
