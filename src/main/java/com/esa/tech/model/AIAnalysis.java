package com.esa.tech.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.swing.text.Document;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "ai_analysis")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AIAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "document_id", nullable = false, unique = true)
    private Document document;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @ElementCollection
    @CollectionTable(name = "ai_keywords", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "keyword")
    private List<String> keywords;

    @Enumerated(EnumType.STRING)
    private Sentiment sentiment;

    @ElementCollection
    @CollectionTable(name = "ai_entities", joinColumns = @JoinColumn(name = "analysis_id"))
    private List<Entity> entities;

    @Column
    private Double confidenceScore;

    @Column(nullable = false)
    private Double processingTimeSeconds;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @Column(nullable = false)
    private String modelUsed;

    @Column(columnDefinition = "TEXT")
    private String rawResponse;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Entity {
        private String text;

        @Enumerated(EnumType.STRING)
        private EntityType type;

        private Double confidence;
    }

    public enum EntityType {
        PERSON, ORGANIZATION, LOCATION, DATE, EMAIL, PHONE, OTHER
    }

    public enum Sentiment {
        POSITIVE, NEUTRAL, NEGATIVE
    }

    public enum Status {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}