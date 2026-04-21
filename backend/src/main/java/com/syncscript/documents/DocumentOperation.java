package com.syncscript.documents;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_operations")
public class DocumentOperation {

    @Id
    private UUID id;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "base_version", nullable = false)
    private long baseVersion;

    @Column(name = "resulting_version", nullable = false)
    private long resultingVersion;

    @Column(name = "operation_json", nullable = false, columnDefinition = "jsonb")
    private String operationJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = Instant.now();
    }

    public void setDocumentId(UUID documentId) {
        this.documentId = documentId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public void setBaseVersion(long baseVersion) {
        this.baseVersion = baseVersion;
    }

    public void setResultingVersion(long resultingVersion) {
        this.resultingVersion = resultingVersion;
    }

    public void setOperationJson(String operationJson) {
        this.operationJson = operationJson;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public UUID getUserId() {
        return userId;
    }

    public long getBaseVersion() {
        return baseVersion;
    }

    public long getResultingVersion() {
        return resultingVersion;
    }

    public String getOperationJson() {
        return operationJson;
    }
}
