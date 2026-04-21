package com.syncscript.search;

import com.syncscript.common.security.CurrentUser;
import com.syncscript.documents.Document;
import com.syncscript.documents.DocumentRepository;
import com.syncscript.documents.DocumentService;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@Validated
public class SearchController {

    public record SearchResponse(UUID id, String title, String snippet, UUID workspaceId) {
    }

    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final CurrentUser currentUser;

    public SearchController(DocumentRepository documentRepository, DocumentService documentService, CurrentUser currentUser) {
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public ResponseEntity<List<SearchResponse>> search(
            @RequestParam UUID workspaceId,
            @RequestParam @NotBlank String q
    ) {
        documentService.validateWorkspaceAccess(currentUser.id(), workspaceId);
        List<SearchResponse> response = documentRepository.searchInWorkspace(workspaceId, q)
                .stream()
                .filter(doc -> canAccess(doc))
                .map(doc -> new SearchResponse(doc.getId(), doc.getTitle(), makeSnippet(doc.getPlainText(), q), doc.getWorkspaceId()))
                .toList();
        return ResponseEntity.ok(response);
    }

    private boolean canAccess(Document document) {
        try {
            documentService.getWithAccess(currentUser.id(), document.getId());
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String makeSnippet(String text, String query) {
        String lowered = text.toLowerCase();
        int idx = lowered.indexOf(query.toLowerCase());
        if (idx < 0) {
            return text.length() > 120 ? text.substring(0, 120) + "..." : text;
        }
        int start = Math.max(0, idx - 30);
        int end = Math.min(text.length(), idx + query.length() + 60);
        return text.substring(start, end);
    }
}
