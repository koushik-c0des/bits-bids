package com.bitsbids.controllers;

import com.bitsbids.models.Media;
import com.bitsbids.repositories.MediaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@RestController
@RequestMapping("/api/media")
@Tag(name = "Media", description = "Serve uploaded images and videos")
public class MediaController {

    private final MediaRepository mediaRepository;

    public MediaController(MediaRepository mediaRepository) {
        this.mediaRepository = mediaRepository;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an uploaded media file by ID")
    public ResponseEntity<Resource> getMedia(@PathVariable UUID id) {
        Media media = mediaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Media not found: " + id));

        try {
            Path filePath = Paths.get(media.getFilePath());
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new RuntimeException("File not found on disk: " + media.getFilePath());
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(media.getContentType()))
                    .header(HttpHeaders.CACHE_CONTROL, "max-age=86400")
                    .body(resource);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serve file: " + e.getMessage());
        }
    }
}
