package com.syncscript.documents;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.syncscript.collaboration.CollaborationDtos.TextOperation;
import com.syncscript.collaboration.OperationalTransformService;
import com.syncscript.common.audit.AuditService;
import com.syncscript.common.utils.PlainTextExtractor;
import com.syncscript.sharing.DocumentShare;
import com.syncscript.sharing.DocumentShareRepository;
import com.syncscript.sharing.SharePermission;
import com.syncscript.versioning.DocumentSnapshot;
import com.syncscript.versioning.DocumentSnapshotRepository;
import com.syncscript.workspaces.Workspace;
import com.syncscript.workspaces.WorkspaceRepository;

@Service
public class DocumentService {

    private static final int SNAPSHOT_INTERVAL = 20;

    public record DocumentPayload(UUID id, UUID workspaceId, UUID folderId, String title, String contentJson, long version) {
    }

    public record OperationApplyResult(DocumentPayload document, TextOperation appliedOperation, boolean transformed) {
    }

    private final DocumentRepository documentRepository;
    private final DocumentOperationRepository operationRepository;
    private final DocumentSnapshotRepository snapshotRepository;
    private final WorkspaceRepository workspaceRepository;
    private final DocumentShareRepository shareRepository;
    private final PlainTextExtractor plainTextExtractor;
    private final AuditService auditService;
    private final OperationalTransformService operationalTransformService;
    private final ObjectMapper objectMapper;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentOperationRepository operationRepository,
            DocumentSnapshotRepository snapshotRepository,
            WorkspaceRepository workspaceRepository,
            DocumentShareRepository shareRepository,
            PlainTextExtractor plainTextExtractor,
            AuditService auditService,
            OperationalTransformService operationalTransformService,
            ObjectMapper objectMapper
    ) {
        this.documentRepository = documentRepository;
        this.operationRepository = operationRepository;
        this.snapshotRepository = snapshotRepository;
        this.workspaceRepository = workspaceRepository;
        this.shareRepository = shareRepository;
        this.plainTextExtractor = plainTextExtractor;
        this.auditService = auditService;
        this.operationalTransformService = operationalTransformService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public DocumentPayload create(UUID actorUserId, UUID workspaceId, UUID folderId, String title, String contentJson) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (!workspace.getOwnerId().equals(actorUserId)) {
            throw new IllegalArgumentException("Workspace access denied");
        }

        Document doc = new Document();
        doc.setWorkspaceId(workspaceId);
        doc.setFolderId(folderId);
        doc.setTitle(title);
        doc.setContentJson(contentJson);
        doc.setPlainText(plainTextExtractor.extract(contentJson));
        doc.setCreatedBy(actorUserId);
        doc.setLastOperationVersion(0);
        Document saved = documentRepository.save(doc);
        createSnapshot(saved, actorUserId);

        auditService.record(actorUserId, "DOCUMENT_CREATE", "DOCUMENT", saved.getId(), Map.of("title", title));
        return toPayload(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentPayload> listByWorkspace(UUID actorUserId, UUID workspaceId) {
        validateWorkspaceAccess(actorUserId, workspaceId);
        return documentRepository.findByWorkspaceIdOrderByUpdatedAtDesc(workspaceId).stream().map(this::toPayload).toList();
    }

    @Transactional(readOnly = true)
    public DocumentPayload get(UUID actorUserId, UUID documentId) {
        Document doc = getWithAccess(actorUserId, documentId);
        return toPayload(doc);
    }

    @Transactional
    public DocumentPayload updateContent(UUID actorUserId, UUID documentId, String title, String contentJson, boolean snapshot) {
        Document doc = getWithAccess(actorUserId, documentId);
        doc.setTitle(title);
        doc.setContentJson(contentJson);
        doc.setPlainText(plainTextExtractor.extract(contentJson));
        Document saved = documentRepository.save(doc);
        if (snapshot) {
            createSnapshot(saved, actorUserId);
        }
        auditService.record(actorUserId, "DOCUMENT_UPDATE", "DOCUMENT", saved.getId(), Map.of("snapshot", snapshot));
        return toPayload(saved);
    }

    @Transactional
    public void restoreVersion(UUID actorUserId, UUID documentId, UUID snapshotId) {
        Document doc = getWithAccess(actorUserId, documentId);
        DocumentSnapshot snapshot = snapshotRepository.findById(snapshotId)
                .orElseThrow(() -> new IllegalArgumentException("Snapshot not found"));
        if (!snapshot.getDocumentId().equals(documentId)) {
            throw new IllegalArgumentException("Snapshot/document mismatch");
        }
        doc.setTitle(snapshot.getTitle());
        doc.setContentJson(snapshot.getContentJson());
        doc.setPlainText(snapshot.getPlainText());
        doc.setLastOperationVersion(doc.getLastOperationVersion() + 1);
        documentRepository.save(doc);
        createSnapshot(doc, actorUserId);
        auditService.record(actorUserId, "DOCUMENT_RESTORE_VERSION", "DOCUMENT", doc.getId(), Map.of("snapshotId", snapshotId));
    }

    @Transactional(readOnly = true)
    public List<DocumentSnapshot> versions(UUID actorUserId, UUID documentId) {
        getWithAccess(actorUserId, documentId);
        return snapshotRepository.findByDocumentIdOrderByVersionDesc(documentId);
    }

    @Transactional
    public OperationApplyResult applyOperation(UUID actorUserId, UUID documentId, long baseVersion, TextOperation operation) {
        Document document = getWithAccess(actorUserId, documentId);
        ensureEditPermission(actorUserId, document);

        List<TextOperation> concurrentOperations = operationRepository
                .findByDocumentIdAndResultingVersionGreaterThanOrderByResultingVersionAsc(documentId, baseVersion)
                .stream()
                .map(op -> parseOperation(op.getOperationJson()))
                .toList();

        OperationalTransformService.TransformResult transform = operationalTransformService.transform(operation, concurrentOperations);
        TextOperation appliedOperation = transform.operation();

        String updatedText = operationalTransformService.apply(document.getPlainText(), appliedOperation);
        long nextVersion = document.getLastOperationVersion() + 1;

        document.setPlainText(updatedText);
        document.setContentJson(toSimpleContentJson(updatedText));
        document.setLastOperationVersion(nextVersion);
        Document saved = documentRepository.save(document);

        DocumentOperation operationEntity = new DocumentOperation();
        operationEntity.setDocumentId(documentId);
        operationEntity.setUserId(actorUserId);
        operationEntity.setBaseVersion(baseVersion);
        operationEntity.setResultingVersion(nextVersion);
        operationEntity.setOperationJson(writeOperation(appliedOperation));
        operationRepository.save(operationEntity);

        if (nextVersion % SNAPSHOT_INTERVAL == 0) {
            createSnapshot(saved, actorUserId);
        }

        auditService.record(actorUserId, "DOCUMENT_OPERATION_APPLY", "DOCUMENT", documentId, Map.of("baseVersion", baseVersion, "resultingVersion", nextVersion));
        return new OperationApplyResult(toPayload(saved), appliedOperation, transform.transformed());
    }

    public Document getWithAccess(UUID actorUserId, UUID documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));
        validateDocumentAccess(actorUserId, doc);
        return doc;
    }

    public void validateWorkspaceAccess(UUID actorUserId, UUID workspaceId) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (!workspace.getOwnerId().equals(actorUserId)) {
            throw new IllegalArgumentException("Workspace access denied");
        }
    }

    public void validateDocumentAccess(UUID actorUserId, Document document) {
        Workspace workspace = workspaceRepository.findById(document.getWorkspaceId())
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (workspace.getOwnerId().equals(actorUserId)) {
            return;
        }
        DocumentShare share = shareRepository.findByDocumentIdAndUserId(document.getId(), actorUserId).orElse(null);
        if (share == null || share.getPermission() == SharePermission.VIEWER) {
            if (share == null) {
                throw new IllegalArgumentException("Document access denied");
            }
        }
    }

    public void ensureEditPermission(UUID actorUserId, Document document) {
        Workspace workspace = workspaceRepository.findById(document.getWorkspaceId())
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (workspace.getOwnerId().equals(actorUserId)) {
            return;
        }
        DocumentShare share = shareRepository.findByDocumentIdAndUserId(document.getId(), actorUserId)
                .orElseThrow(() -> new IllegalArgumentException("Document access denied"));
        if (share.getPermission() == SharePermission.VIEWER) {
            throw new IllegalArgumentException("Edit access denied");
        }
    }

    private void createSnapshot(Document saved, UUID actorUserId) {
        DocumentSnapshot snapshot = new DocumentSnapshot();
        snapshot.setDocumentId(saved.getId());
        snapshot.setVersion(saved.getLastOperationVersion());
        snapshot.setTitle(saved.getTitle());
        snapshot.setContentJson(saved.getContentJson());
        snapshot.setPlainText(saved.getPlainText());
        snapshot.setCreatedBy(actorUserId);
        snapshotRepository.save(snapshot);
    }

    private DocumentPayload toPayload(Document doc) {
        return new DocumentPayload(doc.getId(), doc.getWorkspaceId(), doc.getFolderId(), doc.getTitle(), doc.getContentJson(), doc.getLastOperationVersion());
    }

    private String writeOperation(TextOperation operation) {
        try {
            return objectMapper.writeValueAsString(operation);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize operation", ex);
        }
    }

    private TextOperation parseOperation(String operationJson) {
        try {
            return objectMapper.readValue(operationJson, TextOperation.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize operation", ex);
        }
    }

    private String toSimpleContentJson(String plainText) {
        try {
            return objectMapper.writeValueAsString(Map.of("type", "doc", "content", plainText));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to build content JSON", ex);
        }
    }
}
