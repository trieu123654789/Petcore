package com.petcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChatRequest {
    private Long sessionId;
    private Long petId;

    @NotBlank
    @Size(max = 2000)
    private String message;
}
