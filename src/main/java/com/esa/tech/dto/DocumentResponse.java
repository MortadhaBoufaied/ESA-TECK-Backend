package com.esa.tech.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {
    private Long id;
    private String title;
    private String description;
    private String category;
    private String fileName;
    private String mimeType;
    private Long fileSize;
    private String storagePath;
    private String thumbnailUrl;
    private String previewUrl;
    private Map<String, String> metadata;
    private List<String> tags;
    private String ocrText;
    private AnalysisResult analysis;
    private Long uploadedBy;
    private String uploadedByName;
    private LocalDateTime uploadedAt;
    private LocalDateTime updatedAt;
    private boolean isPublic;
    private List<PermissionResponse> permissions;
}