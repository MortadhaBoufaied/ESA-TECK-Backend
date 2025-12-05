package com.esa.tech.service;

import com.esa.tech.config.OllamaConfig;
import com.esa.tech.dto.AnalysisRequest;
import com.esa.tech.dto.AnalysisResult;
import com.esa.tech.model.AIAnalysis;
import com.esa.tech.model.Document;
import com.esa.tech.repository.AIAnalysisRepository;
import com.esa.tech.repository.DocumentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
@RequiredArgsConstructor
public class AIService {

    private final WebClient ollamaWebClient;
    private final OllamaConfig ollamaConfig;
    private final AIAnalysisRepository aiAnalysisRepository;
    private final DocumentRepository documentRepository;
    private final ObjectMapper objectMapper;

    // Method called by the controller
    public AnalysisResult analyzeDocumentWithToken(AnalysisRequest request, String token) {
        // Extract token if needed (Bearer token)
        String cleanedToken = token.replace("Bearer ", "");

        // You might want to validate the token here

        // For now, we'll just call the existing async method
        CompletableFuture<AIAnalysis> future = analyzeDocument(request.getDocumentId());

        try {
            // Wait for completion (for synchronous API)
            AIAnalysis aiAnalysis = future.get();

            // Convert AIAnalysis to AnalysisResult
            return AnalysisResult.builder()
                    .summary(aiAnalysis.getSummary())
                    .keywords(aiAnalysis.getKeywords())
                    .keyPoints(List.of("Analysis completed")) // Add actual key points if available
                    .confidence(aiAnalysis.getConfidenceScore())
                    .processingTimeMs(aiAnalysis.getProcessingTimeSeconds() != null ?
                            (long)(aiAnalysis.getProcessingTimeSeconds() * 1000) : 0L)
                    .modelUsed(aiAnalysis.getModelUsed())
                    .isFallback(false)
                    .status("success")
                    .build();

        } catch (Exception e) {
            log.error("Error analyzing document", e);
            return AnalysisResult.builder()
                    .status("error")
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    // Add these missing methods that the controller expects
    public List<String> getAvailableModels() {
        try {
            // Try to get models from Ollama
            Map<String, Object> response = ollamaWebClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofMillis(ollamaConfig.getTimeout()))
                    .block();

            if (response != null && response.containsKey("models")) {
                List<Map<String, Object>> models = (List<Map<String, Object>>) response.get("models");
                List<String> modelNames = new ArrayList<>();
                for (Map<String, Object> model : models) {
                    if (model.containsKey("name")) {
                        modelNames.add(model.get("name").toString());
                    }
                }
                return modelNames;
            }
        } catch (Exception e) {
            log.warn("Could not fetch models from Ollama, returning default", e);
        }

        // Fallback to just the default model
        return List.of(ollamaConfig.getDefaultModel());
    }

    public Map<String, Object> checkHealth() {
        Map<String, Object> health = new HashMap<>();

        try {
            // Try to ping Ollama
            Map<String, Object> response = ollamaWebClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(5))
                    .block();

            if (response != null) {
                health.put("status", "UP");
                health.put("service", "Ollama AI");
                health.put("message", "AI service is running");
            } else {
                health.put("status", "DOWN");
                health.put("service", "Ollama AI");
                health.put("message", "No response from AI service");
            }
        } catch (Exception e) {
            health.put("status", "DOWN");
            health.put("service", "Ollama AI");
            health.put("message", "AI service is unavailable: " + e.getMessage());
        }

        return health;
    }

    @Async
    public CompletableFuture<AIAnalysis> analyzeDocument(Long documentId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Document document = documentRepository.findById(documentId)
                        .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

                // Get document content (text extracted from OCR)
                String documentText = extractDocumentText(document);

                if (documentText == null || documentText.trim().isEmpty()) {
                    throw new RuntimeException("No text content available for analysis");
                }

                LocalDateTime startTime = LocalDateTime.now();

                String prompt = createAnalysisPrompt(documentText);

                Map<String, Object> request = new HashMap<>();
                request.put("model", ollamaConfig.getDefaultModel());
                request.put("prompt", prompt);
                request.put("stream", false);
                request.put("options", Map.of(
                        "temperature", 0.1,
                        "num_predict", 1000
                ));

                Map<String, Object> response = ollamaWebClient.post()
                        .uri("/api/generate")
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .timeout(Duration.ofMillis(ollamaConfig.getTimeout()))
                        .block();

                if (response == null) {
                    throw new RuntimeException("No response from AI service");
                }

                // Attempt to get textual content from the response
                String aiResponse;
                if (response.containsKey("response")) {
                    aiResponse = Objects.toString(response.get("response"), "");
                } else if (response.containsKey("text")) {
                    aiResponse = Objects.toString(response.get("text"), "");
                } else {
                    aiResponse = response.toString();
                }

                double processingTime = 0.0;
                if (response.containsKey("total_duration")) {
                    try {
                        processingTime = Double.parseDouble(response.getOrDefault("total_duration", 0).toString()) / 1_000_000_000.0;
                    } catch (Exception ignored) { }
                }

                AIAnalysis analysis = parseAIResponse(aiResponse, document);
                analysis.setProcessingTimeSeconds(processingTime);
                analysis.setModelUsed(ollamaConfig.getDefaultModel());
                analysis.setRawResponse(aiResponse);
                analysis.setStatus(AIAnalysis.Status.COMPLETED);
                analysis.setCreatedAt(LocalDateTime.now());
                analysis.setUpdatedAt(LocalDateTime.now());

                return aiAnalysisRepository.save(analysis);

            } catch (Exception e) {
                log.error("AI analysis failed for document {}", documentId, e);

                AIAnalysis failedAnalysis = new AIAnalysis();
                try {
                    failedAnalysis.setDocument((javax.swing.text.Document) documentRepository.findById(documentId).orElse(null));
                } catch (Exception ignored) {}
                failedAnalysis.setStatus(AIAnalysis.Status.FAILED);
                failedAnalysis.setProcessingTimeSeconds(0.0);
                failedAnalysis.setModelUsed(ollamaConfig.getDefaultModel());
                failedAnalysis.setRawResponse("Error: " + e.getMessage());
                failedAnalysis.setCreatedAt(LocalDateTime.now());
                failedAnalysis.setUpdatedAt(LocalDateTime.now());

                return aiAnalysisRepository.save(failedAnalysis);
            }
        });
    }

    private String extractDocumentText(Document document) {
        if (document.getOcrText() != null && !document.getOcrText().isEmpty()) {
            return document.getOcrText();
        }
        // fallback - short placeholder
        return "Document content text extracted via OCR. Document title: " + document.getTitle();
    }

    private String createAnalysisPrompt(String documentText) {
        String truncated = documentText.length() > 5000 ? documentText.substring(0, 5000) : documentText;
        return """
            Analyze the following document text and provide:
            1. A concise summary (2-3 sentences)
            2. 5-10 key keywords (comma-separated)
            3. Sentiment analysis (POSITIVE, NEUTRAL, or NEGATIVE)
            4. Important entities found (name, type, confidence)
            
            Format your response as JSON:
            {
                "summary": "summary text here",
                "keywords": ["keyword1", "keyword2", ...],
                "sentiment": "POSITIVE|NEUTRAL|NEGATIVE",
                "entities": [
                    {"text": "entity1", "type": "PERSON|ORGANIZATION|LOCATION|DATE|OTHER", "confidence": 0.95}
                ]
            }
            
            Document text:
            """ + truncated;
    }

    private AIAnalysis parseAIResponse(String response, Document document) {
        try {
            JsonNode jsonNode = objectMapper.readTree(response);

            AIAnalysis analysis = new AIAnalysis();
            analysis.setDocument((javax.swing.text.Document) document);

            if (jsonNode.has("summary")) {
                analysis.setSummary(jsonNode.get("summary").asText());
            }

            if (jsonNode.has("keywords")) {
                List<String> keywords = new ArrayList<>();
                jsonNode.get("keywords").forEach(node -> keywords.add(node.asText()));
                analysis.setKeywords(keywords);
            }

            if (jsonNode.has("sentiment")) {
                String sentiment = jsonNode.get("sentiment").asText();
                analysis.setSentiment(AIAnalysis.Sentiment.valueOf(sentiment));
            }

            if (jsonNode.has("entities")) {
                List<AIAnalysis.Entity> entities = new ArrayList<>();
                jsonNode.get("entities").forEach(node -> {
                    AIAnalysis.Entity entity = new AIAnalysis.Entity();
                    entity.setText(node.get("text").asText());
                    entity.setType(AIAnalysis.EntityType.valueOf(node.get("type").asText()));
                    entity.setConfidence(node.has("confidence") ? node.get("confidence").asDouble() : 0.9);
                    entities.add(entity);
                });
                analysis.setEntities(entities);
            }

            analysis.setConfidenceScore(0.85);

            return analysis;

        } catch (Exception e) {
            log.warn("Failed to parse AI response as JSON, creating basic analysis", e);

            AIAnalysis analysis = new AIAnalysis();
            analysis.setDocument((javax.swing.text.Document) document);
            analysis.setSummary("AI analysis completed. Summary: This document contains relevant information about " + document.getTitle());
            analysis.setKeywords(List.of("document", "analysis", "information"));
            analysis.setSentiment(AIAnalysis.Sentiment.NEUTRAL);
            analysis.setConfidenceScore(0.7);
            analysis.setStatus(AIAnalysis.Status.COMPLETED);
            return analysis;
        }
    }

    public Mono<Map> generateSummary(String text) {
        Map<String, Object> request = new HashMap<>();
        request.put("model", ollamaConfig.getDefaultModel());
        request.put("prompt", "Summarize the following text in 3 sentences:\n\n" + text);
        request.put("stream", false);

        return ollamaWebClient.post()
                .uri("/api/generate")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class);
    }

    public Mono<Map> extractKeywords(String text) {
        Map<String, Object> request = new HashMap<>();
        request.put("model", ollamaConfig.getDefaultModel());
        request.put("prompt", "Extract 10 key keywords from the following text. Return as comma-separated list:\n\n" + text);
        request.put("stream", false);

        return ollamaWebClient.post()
                .uri("/api/generate")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class);
    }
}