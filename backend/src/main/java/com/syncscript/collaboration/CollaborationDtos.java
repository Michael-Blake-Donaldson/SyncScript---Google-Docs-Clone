package com.syncscript.collaboration;

import java.util.UUID;

public class CollaborationDtos {

    public record TextOperation(String type, int index, String text, int length) {
    }

    public record OperationMessage(UUID documentId, UUID actorUserId, long baseVersion, TextOperation operation) {
    }

    public record OperationAppliedMessage(
            UUID documentId,
            UUID actorUserId,
            long resultingVersion,
            TextOperation operation,
            String content,
            boolean transformed
    ) {
    }

    public record PresenceMessage(UUID documentId, UUID userId, String status) {
    }
}
