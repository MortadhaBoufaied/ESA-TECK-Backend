package com.esa.tech.service;

import com.esa.tech.config.MayanConfig;
import com.esa.tech.model.Document;
import com.esa.tech.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class MayanService {

    @Autowired
    private WebClient mayanWebClient;

    @Autowired
    private MayanConfig mayanConfig;

    public Mono<Map> uploadToMayan(Resource fileResource,
                                   String filename,
                                   Document document,
                                   User user) {

        return mayanWebClient.post()
                .uri("/api/documents/documents/")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData("file", fileResource)
                        .with("document_type", getDocumentTypeId(document.getCategory())) // Use getCategory() instead of getDocumentType()
                        .with("label", document.getTitle())
                        .with("description", document.getDescription())
                        .with("language", "fra"))
                .retrieve()
                .bodyToMono(Map.class)
                .doOnSuccess(response -> {
                    log.info("Document uploaded to Mayan EDMS: {}", response);
                })
                .doOnError(error -> {
                    log.error("Failed to upload document to Mayan EDMS", error);
                });
    }

    public Mono<Resource> downloadFromMayan(Long mayanDocumentId) {
        return mayanWebClient.get()
                .uri("/api/documents/documents/{id}/download/", mayanDocumentId)
                .retrieve()
                .bodyToMono(ByteArrayResource.class)
                .map(byteArrayResource -> (Resource) byteArrayResource);
    }

    public Mono<Map> getDocumentMetadata(Long mayanDocumentId) {
        return mayanWebClient.get()
                .uri("/api/documents/documents/{id}/", mayanDocumentId)
                .retrieve()
                .bodyToMono(Map.class);
    }

    public Mono<Map> searchDocuments(String query, Map<String, String> filters) {
        return mayanWebClient.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder.path("/api/search/documents/");
                    if (query != null && !query.isEmpty()) {
                        builder.queryParam("q", query);
                    }
                    filters.forEach(builder::queryParam);
                    return builder.build();
                })
                .retrieve()
                .bodyToMono(Map.class);
    }

    public Mono<Map> triggerOCR(Long mayanDocumentId) {
        return mayanWebClient.post()
                .uri("/api/ocr/documents/{id}/submit/", mayanDocumentId)
                .retrieve()
                .bodyToMono(Map.class);
    }

    private String getDocumentTypeId(String documentType) {
        // Map your document types to Mayan document type IDs
        Map<String, String> typeMapping = new HashMap<>();
        typeMapping.put("PDF", "1");
        typeMapping.put("IMAGE", "2");
        typeMapping.put("DOCX", "3");
        typeMapping.put("XLSX", "4");
        typeMapping.put("PPTX", "5");
        typeMapping.put("TXT", "6");
        typeMapping.put("CSV", "7");

        return typeMapping.getOrDefault(documentType != null ? documentType.toUpperCase() : "PDF", "1");
    }
}