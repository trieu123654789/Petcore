package com.petcore.dto.response;

import com.petcore.entity.ChatMessage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private Long messageId;
    private Long sessionId;
    private String reply;
    private String intent;
    private String content;
    private ChatMessage.SenderType sender;
    private LocalDateTime timestamp;
    private List<ProductCard> products;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductCard {
        private Long productId;
        private String name;
        private String imageUrl;
        private String price;
        private String category;
        private String description;
    }
}
