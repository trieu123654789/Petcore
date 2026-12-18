package com.petcore.repository;

import com.petcore.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {
    List<DocumentChunk> findByKnowledgeDocumentDocumentId(Long documentId);

    @Query(value = "SELECT * FROM document_chunk ORDER BY chunk_id DESC LIMIT :limit", nativeQuery = true)
    List<DocumentChunk> findTopNChunks(@Param("limit") int limit);
}
