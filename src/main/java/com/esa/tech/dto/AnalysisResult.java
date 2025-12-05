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
public class AnalysisResult {
    private String summary;
    private List<String> keyPoints;
    private List<String> keywords;
    private Map<String, Object> metadata;
    private Double confidence;
    private Long processingTimeMs;
    private String modelUsed;
    private boolean isFallback;

    @Builder.Default
    private String status = "success";

    private String errorMessage;
}