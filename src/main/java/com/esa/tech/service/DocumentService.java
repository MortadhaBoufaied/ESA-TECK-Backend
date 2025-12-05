package com.esa.tech.service;

import com.esa.tech.model.Document;
import com.esa.tech.model.User;
import com.esa.tech.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final AIService aiService;

    private final Path storageRoot = Paths.get("uploads");

    public Page<Document> getAllDocuments(Pageable pageable, User user) {
        if (user != null && user.getRole() != null && user.getRole().name().equals("ADMIN")) {
            return documentRepository.findAll(pageable);
        }
        // for non-admin, return their documents and public ones
        List<Document> docs = documentRepository.findByUploadedBy(user.getId());
        return new PageImpl<>(docs, pageable, docs.size());
    }

    public Page<Document> searchDocuments(String query, Map<String, Object> filters, Pageable pageable, User user) {
        // Simple adapter: call repository.searchDocuments (returns List)
        Long userId = user != null ? user.getId() : null;
        String category = (String) filters.getOrDefault("type", null);
        List<Document> list = documentRepository.searchDocuments(userId, category, query);
        return new PageImpl<>(list, pageable, list.size());
    }

    public Document getDocumentById(Long id, User user) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found with id: " + id));
    }

    public Document uploadDocument(MultipartFile file,
                                   String title,
                                   String description,
                                   String documentType,
                                   List<String> tags,
                                   String confidentialityLevel,
                                   User user) {
        try {
            if (!Files.exists(storageRoot)) Files.createDirectories(storageRoot);

            String filename = System.currentTimeMillis() + "_" + Paths.get(file.getOriginalFilename()).getFileName().toString();
            Path target = storageRoot.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            Document doc = new Document();
            doc.setTitle(title);
            doc.setDescription(description);
            doc.setCategory(documentType);
            doc.setFileName(filename);
            doc.setMimeType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
            doc.setFileSize(file.getSize());
            doc.setStoragePath(target.toAbsolutePath().toString());
            doc.setTags(tags);
            doc.setUploadedBy(user != null ? user.getId() : 0L);
            doc.setUploadedAt(LocalDateTime.now());
            doc.setIsPublic(false);

            return documentRepository.save(doc);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file", e);
        }
    }

    public Resource downloadDocument(Long id, User user) {
        Document doc = getDocumentById(id, user);
        try {
            byte[] bytes = Files.readAllBytes(Paths.get(doc.getStoragePath()));
            return new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return doc.getFileName();
                }
            };
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file", e);
        }
    }

    public Resource previewDocument(Long id, User user) {
        // same as download for now; client can render
        return downloadDocument(id, user);
    }

    public void deleteDocument(Long id, User user) {
        Document doc = getDocumentById(id, user);
        try {
            Files.deleteIfExists(Paths.get(doc.getStoragePath()));
        } catch (IOException e) {
            // log but continue to delete DB record
        }
        documentRepository.delete(doc);
    }

    public void triggerAIAnalysis(Long id, User user) {
        // async fire-and-forget
        aiService.analyzeDocument(id);
    }

    public Object getDocumentAnalysis(Long id, User user) {
        Document doc = getDocumentById(id, user);
        // simple: return stored aiAnalysis text or a placeholder
        if (doc.getAiAnalysis() != null) return doc.getAiAnalysis();
        return Map.of("status", "NOT_AVAILABLE");
    }

    public Map<String, Object> getDocumentStats(User user) {
        long total = documentRepository.count();
        long byUser = user != null ? documentRepository.findByUploadedBy(user.getId()).size() : 0;
        return Map.of(
                "totalDocuments", total,
                "yourDocuments", byUser
        );
    }
}
