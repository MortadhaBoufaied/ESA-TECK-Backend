package com.esa.tech.controller;

import com.esa.tech.service.AIService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    @PostMapping("/analyze/{documentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Map<String, String>> analyzeDocument(
            @PathVariable Long documentId,
            @RequestHeader("Authorization") String token
    ) {
        // Start async analysis
        aiService.analyzeDocument(documentId);

        return ResponseEntity.ok(Map.of(
                "message", "AI analysis started for document " + documentId,
                "status", "PROCESSING"
        ));
    }

    @GetMapping("/models")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<?> getAvailableModels() {
        return ResponseEntity.ok(aiService.getAvailableModels());
    }

    @GetMapping("/health")
    public ResponseEntity<?> checkAIHealth() {
        return ResponseEntity.ok(aiService.checkHealth());
    }
}