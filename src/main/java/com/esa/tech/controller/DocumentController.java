package com.esa.tech.controller;

import com.esa.tech.model.Document;
import com.esa.tech.model.User;
import com.esa.tech.service.DocumentService;
import com.esa.tech.service.MayanService;
import com.esa.tech.service.AIService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final MayanService mayanService;
    private final AIService aiService;

    @GetMapping
    public ResponseEntity<Page<Document>> getAllDocuments(
            Pageable pageable,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getAllDocuments(pageable, user));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Document>> searchDocuments(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) String owner,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            Pageable pageable,
            @AuthenticationPrincipal User user) {

        Map<String, Object> filters = new HashMap<>();
        if (type != null) filters.put("type", type);
        if (tags != null) filters.put("tags", tags);
        if (owner != null) filters.put("owner", owner);
        if (startDate != null) filters.put("startDate", startDate);
        if (endDate != null) filters.put("endDate", endDate);

        return ResponseEntity.ok(documentService.searchDocuments(query, filters, pageable, user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Document> getDocumentById(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocumentById(id, user));
    }

    @PostMapping("/upload")
    public ResponseEntity<Document> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String documentType,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(defaultValue = "INTERNAL") String confidentialityLevel,
            @AuthenticationPrincipal User user) {

        Document document = documentService.uploadDocument(
                file, title, description, documentType, tags, confidentialityLevel, user);
        return ResponseEntity.ok(document);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        Resource resource = documentService.downloadDocument(id, user);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> previewDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        Resource resource = documentService.previewDocument(id, user);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .contentType(MediaType.APPLICATION_PDF)
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        documentService.deleteDocument(id, user);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<Map<String, String>> analyzeDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        documentService.triggerAIAnalysis(id, user);

        return ResponseEntity.ok(Map.of(
                "message", "AI analysis started for document " + id,
                "status", "PROCESSING"
        ));
    }

    @GetMapping("/{id}/analysis")
    public ResponseEntity<?> getDocumentAnalysis(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocumentAnalysis(id, user));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDocumentStats(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(documentService.getDocumentStats(user));
    }
}