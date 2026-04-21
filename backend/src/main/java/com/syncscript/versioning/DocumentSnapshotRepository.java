package com.syncscript.versioning;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentSnapshotRepository extends JpaRepository<DocumentSnapshot, UUID> {
    List<DocumentSnapshot> findByDocumentIdOrderByVersionDesc(UUID documentId);
}
