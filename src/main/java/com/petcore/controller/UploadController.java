package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Value("${app.upload.dir:${user.dir}/uploads}")
    private String uploadDir;

    @PostMapping("/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.ok("No file provided", null));
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null) {
            return ResponseEntity.badRequest().body(ApiResponse.ok("Invalid file", null));
        }

        String ext = "";
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = originalName.substring(dotIndex).toLowerCase();
        }

        if (!ext.matches("\\.(jpg|jpeg|png|gif|webp)")) {
            return ResponseEntity.badRequest().body(ApiResponse.ok("Only image files (jpg, png, gif, webp) are allowed", null));
        }

        try {
            String filename = UUID.randomUUID() + ext;
            Path dirPath = Paths.get(uploadDir);
            Files.createDirectories(dirPath);
            Path filePath = dirPath.resolve(filename);
            file.transferTo(filePath.toFile());

            String url = "/uploads/" + filename;
            return ResponseEntity.ok(ApiResponse.ok("Upload successful", Map.of("url", url, "filename", filename)));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(ApiResponse.ok("Upload failed: " + e.getMessage(), null));
        }
    }
}
