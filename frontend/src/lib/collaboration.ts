import { Client, IMessage } from "@stomp/stompjs";
import SockJS from "sockjs-client";

export type TextOperation = {
  type: "insert" | "delete";
  index: number;
  text?: string;
  length?: number;
};

export type OperationMessage = {
  documentId: string;
  actorUserId: string;
  baseVersion: number;
  operation: TextOperation;
};

export type PresenceMessage = {
  documentId: string;
  userId: string;
  status: "online" | "offline";
};

export function createCollaborationClient(params: {
  documentId: string;
  onOperation: (message: any) => void;
  onPresence: (message: PresenceMessage) => void;
  onConnectionState: (connected: boolean) => void;
}) {
  const client = new Client({
    webSocketFactory: () => new SockJS(`${import.meta.env.VITE_API_URL ?? "http://localhost:8080"}/ws/collab`),
    reconnectDelay: 2000,
    debug: () => undefined,
  });

  client.onConnect = () => {
    params.onConnectionState(true);
    client.subscribe(`/topic/documents/${params.documentId}/ops`, (frame: IMessage) => {
      params.onOperation(JSON.parse(frame.body));
    });
    client.subscribe(`/topic/documents/${params.documentId}/presence`, (frame: IMessage) => {
      params.onPresence(JSON.parse(frame.body) as PresenceMessage);
    });
  };

  client.onStompError = () => params.onConnectionState(false);
  client.onWebSocketClose = () => params.onConnectionState(false);

  return {
    connect: () => client.activate(),
    disconnect: () => client.deactivate(),
    sendOperation: (message: OperationMessage) => {
      client.publish({ destination: "/app/documents.operations", body: JSON.stringify(message) });
    },
    joinPresence: (presence: PresenceMessage) => {
      client.publish({ destination: "/app/documents.presence.join", body: JSON.stringify(presence) });
    },
    leavePresence: (presence: PresenceMessage) => {
      client.publish({ destination: "/app/documents.presence.leave", body: JSON.stringify(presence) });
    },
  };
}
