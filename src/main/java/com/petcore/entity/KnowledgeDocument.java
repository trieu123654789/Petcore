package com.petcore.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "knowledge_document")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class KnowledgeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "document_id")
    private Long documentId;

    @Column(name = "title", length = 200)
    private String title;

    @Column(name = "file_url", length = 255)
    private String fileUrl;

    @Column(name = "content_text", columnDefinition = "LONGTEXT")
    private String contentText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private DocStatus status = DocStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by")
    private User uploadedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "knowledgeDocument")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<DocumentChunk> documentChunks;

    public enum DocStatus {
        PENDING, PROCESSED, FAILED
    }
}
