package com.syncscript.collaboration;

import com.syncscript.collaboration.CollaborationDtos.OperationAppliedMessage;
import com.syncscript.collaboration.CollaborationDtos.OperationMessage;
import com.syncscript.collaboration.CollaborationDtos.PresenceMessage;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

@Controller
public class CollaborationWebSocketController {

    private final CollaborationService collaborationService;

    public CollaborationWebSocketController(CollaborationService collaborationService) {
        this.collaborationService = collaborationService;
    }

    @MessageMapping("/documents.operations")
    public OperationAppliedMessage operations(@Payload OperationMessage message) {
        return collaborationService.applyOperation(message);
    }

    @MessageMapping("/documents.presence.join")
    public PresenceMessage join(@Payload PresenceMessage message) {
        return collaborationService.joinPresence(message);
    }

    @MessageMapping("/documents.presence.leave")
    public PresenceMessage leave(@Payload PresenceMessage message) {
        return collaborationService.leavePresence(message);
    }
}
