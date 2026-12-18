package com.petcore.repository;

import com.petcore.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByChatSessionSessionIdOrderByCreatedAtAsc(Long sessionId);

    @org.springframework.data.jpa.repository.Query("SELECT AVG(c.ratingScore) FROM ChatMessage c WHERE c.ratingScore IS NOT NULL")
    Double getAverageRatingScore();

    @Query("SELECT COUNT(m) FROM ChatMessage m WHERE m.chatSession.startedAt BETWEEN :from AND :to")
    long countBySessionStartedAtBetween(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);

    void deleteByChatSessionSessionId(Long sessionId);
}
