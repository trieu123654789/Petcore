package com.petcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class DocumentUploadRequest {
    @NotBlank
    private String title;

    private String content;

    private MultipartFile file;
}
