package com.petcore.controller;

import com.petcore.dto.request.ChatRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.ChatResponse;
import com.petcore.entity.ChatMessage;
import com.petcore.entity.ChatSession;
import com.petcore.service.ChatbotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @PostMapping("/session")
    public ResponseEntity<ApiResponse<ChatSession>> createSession(@RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(ApiResponse.ok(chatbotService.createSession(getCurrentUserId(), body.get("petId"))));
    }

    @PostMapping("/message")
    public ResponseEntity<ApiResponse<ChatResponse>> sendMessage(@Valid @RequestBody ChatRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(chatbotService.sendMessage(getCurrentUserId(), req)));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<ChatSession>>> getSessions() {
        return ResponseEntity.ok(ApiResponse.ok(chatbotService.getUserSessions(getCurrentUserId())));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ApiResponse<List<ChatMessage>>> getMessages(@PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.ok(chatbotService.getHistory(sessionId, getCurrentUserId())));
    }

    @PostMapping("/messages/{messageId}/rate")
    public ResponseEntity<ApiResponse<Void>> rateMessage(@PathVariable Long messageId, @RequestBody Map<String, Integer> body) {
        chatbotService.rateMessage(messageId, body.get("ratingScore"));
        return ResponseEntity.ok(ApiResponse.ok("Đã đánh giá", null));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(@PathVariable Long sessionId) {
        chatbotService.deleteSession(sessionId, getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa cuộc trò chuyện", null));
    }
}
