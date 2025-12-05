package com.esa.tech.repository;

import com.esa.tech.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUploadedBy(Long userId);
    List<Document> findByIsPublicTrue();
    Optional<Document> findByMayanDocumentId(String mayanDocumentId);

    @Query("SELECT d FROM Document d WHERE " +
            "(:userId IS NULL OR d.uploadedBy = :userId) AND " +
            "(:category IS NULL OR d.category = :category) AND " +
            "(:searchTerm IS NULL OR LOWER(d.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(d.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(d.ocrText) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    List<Document> searchDocuments(
            @Param("userId") Long userId,
            @Param("category") String category,
            @Param("searchTerm") String searchTerm
    );
}