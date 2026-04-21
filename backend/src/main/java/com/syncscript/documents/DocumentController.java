package com.syncscript.documents;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.syncscript.common.security.CurrentUser;
import com.syncscript.versioning.DocumentSnapshot;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/documents")
@Validated
public class DocumentController {

    public record CreateDocumentRequest(@NotNull UUID workspaceId, UUID folderId, @NotBlank String title, @NotBlank String contentJson) {
    }

    public record UpdateDocumentRequest(@NotBlank String title, @NotBlank String contentJson, boolean snapshot) {
    }

    public record RestoreVersionRequest(@NotNull UUID snapshotId) {
    }

    private final DocumentService documentService;
    private final CurrentUser currentUser;

    public DocumentController(DocumentService documentService, CurrentUser currentUser) {
        this.documentService = documentService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<DocumentService.DocumentPayload> create(@Valid @RequestBody CreateDocumentRequest request) {
        return ResponseEntity.ok(documentService.create(
                currentUser.id(),
                request.workspaceId(),
                request.folderId(),
                request.title(),
                request.contentJson()
        ));
    }

    @GetMapping("/workspace/{workspaceId}")
    public ResponseEntity<List<DocumentService.DocumentPayload>> byWorkspace(@PathVariable UUID workspaceId) {
        return ResponseEntity.ok(documentService.listByWorkspace(currentUser.id(), workspaceId));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<DocumentService.DocumentPayload> get(@PathVariable UUID documentId) {
        return ResponseEntity.ok(documentService.get(currentUser.id(), documentId));
    }

    @PutMapping("/{documentId}")
    public ResponseEntity<DocumentService.DocumentPayload> update(
            @PathVariable UUID documentId,
            @Valid @RequestBody UpdateDocumentRequest request
    ) {
        return ResponseEntity.ok(documentService.updateContent(
                currentUser.id(),
                documentId,
                request.title(),
                request.contentJson(),
                request.snapshot()
        ));
    }

    @GetMapping("/{documentId}/versions")
    public ResponseEntity<List<DocumentSnapshot>> versions(@PathVariable UUID documentId) {
        return ResponseEntity.ok(documentService.versions(currentUser.id(), documentId));
    }

    @PostMapping("/{documentId}/restore")
    public ResponseEntity<Void> restore(@PathVariable UUID documentId, @Valid @RequestBody RestoreVersionRequest request) {
        documentService.restoreVersion(currentUser.id(), documentId, request.snapshotId());
        return ResponseEntity.noContent().build();
    }
}
