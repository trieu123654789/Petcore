package com.petcore.repository;

import com.petcore.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {
    List<ChatSession> findByUserUserIdOrderByStartedAtDesc(Long userId);
    Optional<ChatSession> findFirstByUserUserIdAndEndedAtIsNullOrderByStartedAtDesc(Long userId);

    @Query("SELECT COUNT(s) FROM ChatSession s WHERE s.startedAt BETWEEN :from AND :to")
    long countByStartedAtBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
