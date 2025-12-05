package com.esa.tech.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisRequest {
    private String text;
    private String documentType;
    private Long documentId;
    private String language;
    private Map<String, Object> parameters;

    @Builder.Default
    private boolean extractSummary = true;

    @Builder.Default
    private boolean extractKeyPoints = true;

    @Builder.Default
    private boolean extractKeywords = true;
}