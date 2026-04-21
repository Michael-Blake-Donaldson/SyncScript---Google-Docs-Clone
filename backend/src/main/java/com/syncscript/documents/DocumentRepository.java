package com.syncscript.documents;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByWorkspaceIdOrderByUpdatedAtDesc(UUID workspaceId);

    List<Document> findByFolderIdOrderByUpdatedAtDesc(UUID folderId);

    @Query(value = """
        SELECT * FROM documents d
        WHERE d.workspace_id = :workspaceId
          AND to_tsvector('english', d.plain_text || ' ' || d.title) @@ plainto_tsquery('english', :term)
        ORDER BY d.updated_at DESC
        """, nativeQuery = true)
    List<Document> searchInWorkspace(@Param("workspaceId") UUID workspaceId, @Param("term") String term);
}
