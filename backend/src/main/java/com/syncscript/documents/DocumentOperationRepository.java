package com.syncscript.documents;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentOperationRepository extends JpaRepository<DocumentOperation, UUID> {
    List<DocumentOperation> findTop500ByDocumentIdOrderByResultingVersionDesc(UUID documentId);

    List<DocumentOperation> findByDocumentIdAndResultingVersionGreaterThanOrderByResultingVersionAsc(UUID documentId, long version);
}
