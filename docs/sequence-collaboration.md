# Collaboration Sequence

```mermaid
sequenceDiagram
    participant U1 as User A
    participant UI as React Editor
    participant WS as WebSocket Controller
    participant COL as Collaboration Service
    participant OT as OT Service
    participant DB as PostgreSQL
    participant R as Redis
    participant U2 as Other Users

    U1->>UI: edit text
    UI->>WS: /app/documents.operations (baseVersion, op)
    WS->>COL: applyOperation
    COL->>DB: load concurrent operations
    COL->>OT: transform(op, concurrent)
    OT-->>COL: transformed op
    COL->>DB: persist operation + update document
    COL->>DB: snapshot every N ops
    COL-->>U2: /topic/documents/{id}/ops
    UI->>WS: /app/documents.presence.join
    WS->>R: mark user online (TTL)
    WS-->>U2: /topic/documents/{id}/presence
```
