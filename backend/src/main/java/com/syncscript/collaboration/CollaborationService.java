package com.syncscript.collaboration;

import com.syncscript.collaboration.CollaborationDtos.OperationAppliedMessage;
import com.syncscript.collaboration.CollaborationDtos.OperationMessage;
import com.syncscript.collaboration.CollaborationDtos.PresenceMessage;
import com.syncscript.documents.DocumentService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class CollaborationService {

    private final DocumentService documentService;
    private final PresenceService presenceService;
    private final SimpMessagingTemplate messagingTemplate;

    public CollaborationService(
            DocumentService documentService,
            PresenceService presenceService,
            SimpMessagingTemplate messagingTemplate
    ) {
        this.documentService = documentService;
        this.presenceService = presenceService;
        this.messagingTemplate = messagingTemplate;
    }

    public OperationAppliedMessage applyOperation(OperationMessage message) {
        DocumentService.OperationApplyResult result = documentService.applyOperation(
                message.actorUserId(),
                message.documentId(),
                message.baseVersion(),
                message.operation()
        );

        OperationAppliedMessage appliedMessage = new OperationAppliedMessage(
                message.documentId(),
                message.actorUserId(),
                result.document().version(),
                result.appliedOperation(),
                result.document().contentJson(),
                result.transformed()
        );
        messagingTemplate.convertAndSend("/topic/documents/" + message.documentId() + "/ops", appliedMessage);
        return appliedMessage;
    }

    public PresenceMessage joinPresence(PresenceMessage message) {
        presenceService.markPresent(message.documentId(), message.userId());
        PresenceMessage result = new PresenceMessage(message.documentId(), message.userId(), "online");
        messagingTemplate.convertAndSend("/topic/documents/" + message.documentId() + "/presence", result);
        return result;
    }

    public PresenceMessage leavePresence(PresenceMessage message) {
        presenceService.markAbsent(message.documentId(), message.userId());
        PresenceMessage result = new PresenceMessage(message.documentId(), message.userId(), "offline");
        messagingTemplate.convertAndSend("/topic/documents/" + message.documentId() + "/presence", result);
        return result;
    }
}
