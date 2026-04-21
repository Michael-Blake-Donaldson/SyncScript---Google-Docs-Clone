package com.syncscript.sharing;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.syncscript.common.audit.AuditService;
import com.syncscript.common.security.CurrentUser;
import com.syncscript.documents.Document;
import com.syncscript.documents.DocumentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/shares")
@Validated
public class SharingController {

    public record ShareRequest(@NotNull UUID documentId, @NotNull UUID userId, @NotNull SharePermission permission) {
    }

    public record ShareResponse(UUID id, UUID documentId, UUID userId, SharePermission permission) {
    }

    private final DocumentShareRepository shareRepository;
    private final DocumentService documentService;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public SharingController(
            DocumentShareRepository shareRepository,
            DocumentService documentService,
            CurrentUser currentUser,
            AuditService auditService
    ) {
        this.shareRepository = shareRepository;
        this.documentService = documentService;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<ShareResponse> upsertShare(@Valid @RequestBody ShareRequest request) {
        Document document = documentService.getWithAccess(currentUser.id(), request.documentId());
        documentService.ensureEditPermission(currentUser.id(), document);

        DocumentShare share = shareRepository.findByDocumentIdAndUserId(request.documentId(), request.userId())
                .orElseGet(DocumentShare::new);
        share.setDocumentId(request.documentId());
        share.setUserId(request.userId());
        share.setPermission(request.permission());
        share.setCreatedBy(currentUser.id());
        DocumentShare saved = shareRepository.save(share);

        auditService.record(currentUser.id(), "DOCUMENT_SHARE_UPSERT", "DOCUMENT", request.documentId(), Map.of("targetUserId", request.userId()));
        return ResponseEntity.ok(new ShareResponse(saved.getId(), saved.getDocumentId(), saved.getUserId(), saved.getPermission()));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<List<ShareResponse>> list(@PathVariable UUID documentId) {
        documentService.getWithAccess(currentUser.id(), documentId);
        return ResponseEntity.ok(shareRepository.findByDocumentId(documentId)
                .stream()
                .map(s -> new ShareResponse(s.getId(), s.getDocumentId(), s.getUserId(), s.getPermission()))
                .toList());
    }

    @DeleteMapping("/{shareId}")
    public ResponseEntity<Void> remove(@PathVariable UUID shareId) {
        DocumentShare share = shareRepository.findById(shareId)
                .orElseThrow(() -> new IllegalArgumentException("Share not found"));
        Document document = documentService.getWithAccess(currentUser.id(), share.getDocumentId());
        documentService.ensureEditPermission(currentUser.id(), document);
        shareRepository.delete(share);
        auditService.record(currentUser.id(), "DOCUMENT_SHARE_REMOVE", "DOCUMENT", share.getDocumentId(), Map.of("shareId", shareId));
        return ResponseEntity.noContent().build();
    }
}
