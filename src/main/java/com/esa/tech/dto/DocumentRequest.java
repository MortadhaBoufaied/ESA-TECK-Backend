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
public class DocumentRequest {
    private String title;
    private String description;
    private String category;
    private Map<String, String> metadata;
    private List<String> tags;
    private String base64Content; // For direct upload
    private String fileUrl; // For URL upload
    private String fileName;
    private String mimeType;
}