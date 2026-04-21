package com.syncscript.sharing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentShareRepository extends JpaRepository<DocumentShare, UUID> {
    List<DocumentShare> findByDocumentId(UUID documentId);
    Optional<DocumentShare> findByDocumentIdAndUserId(UUID documentId, UUID userId);
}
