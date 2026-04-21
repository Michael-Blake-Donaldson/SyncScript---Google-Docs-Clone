package com.syncscript.folders;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.syncscript.common.audit.AuditService;
import com.syncscript.common.security.CurrentUser;
import com.syncscript.workspaces.Workspace;
import com.syncscript.workspaces.WorkspaceRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/folders")
@Validated
public class FolderController {

    public record CreateFolderRequest(UUID workspaceId, UUID parentId, @NotBlank String name) {
    }

    public record FolderResponse(UUID id, UUID workspaceId, UUID parentId, String name) {
    }

    private final FolderRepository folderRepository;
    private final WorkspaceRepository workspaceRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public FolderController(
            FolderRepository folderRepository,
            WorkspaceRepository workspaceRepository,
            CurrentUser currentUser,
            AuditService auditService
    ) {
        this.folderRepository = folderRepository;
        this.workspaceRepository = workspaceRepository;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<FolderResponse> create(@Valid @RequestBody CreateFolderRequest request) {
        Workspace workspace = workspaceRepository.findById(request.workspaceId())
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (!workspace.getOwnerId().equals(currentUser.id())) {
            throw new IllegalArgumentException("Workspace access denied");
        }
        Folder folder = new Folder();
        folder.setWorkspaceId(request.workspaceId());
        folder.setParentId(request.parentId());
        folder.setName(request.name());
        Folder saved = folderRepository.save(folder);
        auditService.record(currentUser.id(), "FOLDER_CREATE", "FOLDER", saved.getId(), Map.of("workspaceId", saved.getWorkspaceId()));
        return ResponseEntity.ok(new FolderResponse(saved.getId(), saved.getWorkspaceId(), saved.getParentId(), saved.getName()));
    }

    @GetMapping("/workspace/{workspaceId}")
    public ResponseEntity<List<FolderResponse>> byWorkspace(@PathVariable UUID workspaceId) {
        Workspace workspace = workspaceRepository.findById(workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (!workspace.getOwnerId().equals(currentUser.id())) {
            throw new IllegalArgumentException("Workspace access denied");
        }
        List<FolderResponse> result = folderRepository.findByWorkspaceId(workspaceId)
                .stream()
                .map(f -> new FolderResponse(f.getId(), f.getWorkspaceId(), f.getParentId(), f.getName()))
                .toList();
        return ResponseEntity.ok(result);
    }
}
