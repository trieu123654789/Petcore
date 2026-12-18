package com.petcore.service;

import com.petcore.entity.DocumentChunk;
import com.petcore.entity.KnowledgeDocument;
import com.petcore.entity.User;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.DocumentChunkRepository;
import com.petcore.repository.KnowledgeDocumentRepository;
import com.petcore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RAGService {

    private final KnowledgeDocumentRepository knowledgeDocumentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final UserRepository userRepository;
    private final EmbeddingService embeddingService;

    public List<KnowledgeDocument> getDocuments() {
        return knowledgeDocumentRepository.findAll();
    }

    @Transactional
    public KnowledgeDocument uploadDocument(String title, String content, Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("User", adminId));
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setTitle(title);
        doc.setContentText(content);
        doc.setStatus(KnowledgeDocument.DocStatus.PENDING);
        doc.setUploadedBy(admin);
        doc.setUploadedAt(LocalDateTime.now());
        return knowledgeDocumentRepository.save(doc);
    }

    public void processDocument(Long documentId) {
        KnowledgeDocument doc = knowledgeDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("KnowledgeDocument", documentId));
        String text = doc.getContentText();
        if (text == null || text.isBlank()) {
            doc.setStatus(KnowledgeDocument.DocStatus.FAILED);
            knowledgeDocumentRepository.save(doc);
            return;
        }
        try {
            List<DocumentChunk> oldChunks = documentChunkRepository.findByKnowledgeDocumentDocumentId(documentId);
            if (!oldChunks.isEmpty()) {
                documentChunkRepository.deleteAll(oldChunks);
            }
            List<String> chunks = chunkText(text, 500);
            for (int i = 0; i < chunks.size(); i++) {
                double[] embedding = embeddingService.generateEmbedding(chunks.get(i));
                DocumentChunk chunk = new DocumentChunk();
                chunk.setKnowledgeDocument(doc);
                chunk.setChunkText(chunks.get(i));
                chunk.setEmbeddingVector(vectorToString(embedding));
                chunk.setChunkIndex(i);
                documentChunkRepository.save(chunk);
            }
            doc.setStatus(KnowledgeDocument.DocStatus.PROCESSED);
        } catch (Exception e) {
            System.err.println("Document processing failed: " + e.getMessage());
            e.printStackTrace();
            doc.setStatus(KnowledgeDocument.DocStatus.FAILED);
        }
        knowledgeDocumentRepository.save(doc);
    }

    public List<DocumentChunk> retrieveRelevantChunks(String query, int topK) {
        double[] queryEmbedding = embeddingService.generateEmbedding(query);
        List<DocumentChunk> allChunks = documentChunkRepository.findTopNChunks(1000);
        if (allChunks.isEmpty()) return List.of();
        return allChunks.stream()
                .map(chunk -> {
                    double[] chunkEmbedding = stringToVector(chunk.getEmbeddingVector());
                    double similarity = cosineSimilarity(queryEmbedding, chunkEmbedding);
                    return Map.entry(chunk, similarity);
                })
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topK)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private List<String> chunkText(String text, int chunkSize) {
        List<String> chunks = new ArrayList<>();
        String[] sentences = text.split("(?<=[.!?])\\s*");
        StringBuilder current = new StringBuilder();
        for (String sentence : sentences) {
            if (current.length() + sentence.length() > chunkSize && !current.isEmpty()) {
                chunks.add(current.toString().trim());
                current = new StringBuilder();
            }
            current.append(sentence).append(" ");
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString().trim());
        }
        return chunks;
    }

    public static double cosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || b.length == 0) return 0;
        int minLen = Math.min(a.length, b.length);
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < minLen; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        return denominator == 0 ? 0 : dot / denominator;
    }

    private String vectorToString(double[] vec) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vec.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vec[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    public void deleteDocument(Long documentId) {
        KnowledgeDocument doc = knowledgeDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("KnowledgeDocument", documentId));
        knowledgeDocumentRepository.delete(doc);
    }

    private double[] stringToVector(String str) {
        if (str == null || str.isBlank()) return new double[0];
        str = str.trim();
        if (str.startsWith("[")) str = str.substring(1);
        if (str.endsWith("]")) str = str.substring(0, str.length() - 1);
        if (str.isBlank()) return new double[0];
        String[] parts = str.split(",");
        double[] vec = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vec[i] = Double.parseDouble(parts[i].trim());
        }
        return vec;
    }
}
