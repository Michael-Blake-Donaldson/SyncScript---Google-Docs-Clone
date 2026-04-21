package com.syncscript.versioning;

import com.syncscript.common.security.CurrentUser;
import com.syncscript.documents.DocumentService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/versions")
public class VersionController {

    private final DocumentService documentService;
    private final CurrentUser currentUser;

    public VersionController(DocumentService documentService, CurrentUser currentUser) {
        this.documentService = documentService;
        this.currentUser = currentUser;
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<List<DocumentSnapshot>> list(@PathVariable UUID documentId) {
        return ResponseEntity.ok(documentService.versions(currentUser.id(), documentId));
    }
}
