package com.syncscript.workspaces;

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

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/workspaces")
@Validated
public class WorkspaceController {

    public record CreateWorkspaceRequest(@NotBlank String name) {
    }

    public record WorkspaceResponse(UUID id, String name) {
    }

    private final WorkspaceRepository repository;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public WorkspaceController(WorkspaceRepository repository, CurrentUser currentUser, AuditService auditService) {
        this.repository = repository;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<WorkspaceResponse> create(@Valid @RequestBody CreateWorkspaceRequest request) {
        Workspace workspace = new Workspace();
        workspace.setName(request.name());
        workspace.setOwnerId(currentUser.id());
        Workspace saved = repository.save(workspace);
        auditService.record(currentUser.id(), "WORKSPACE_CREATE", "WORKSPACE", saved.getId(), Map.of("name", saved.getName()));
        return ResponseEntity.ok(new WorkspaceResponse(saved.getId(), saved.getName()));
    }

    @GetMapping
    public ResponseEntity<List<WorkspaceResponse>> listMine() {
        List<WorkspaceResponse> result = repository.findByOwnerId(currentUser.id())
                .stream()
                .map(w -> new WorkspaceResponse(w.getId(), w.getName()))
                .toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkspaceResponse> get(@PathVariable UUID id) {
        Workspace workspace = repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Workspace not found"));
        if (!workspace.getOwnerId().equals(currentUser.id())) {
            throw new IllegalArgumentException("Workspace access denied");
        }
        return ResponseEntity.ok(new WorkspaceResponse(workspace.getId(), workspace.getName()));
    }
}
