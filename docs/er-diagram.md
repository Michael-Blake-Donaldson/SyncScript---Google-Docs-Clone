# ER Diagram

```mermaid
erDiagram
    USERS ||--o{ WORKSPACES : owns
    WORKSPACES ||--o{ FOLDERS : contains
    WORKSPACES ||--o{ DOCUMENTS : contains
    FOLDERS ||--o{ DOCUMENTS : organizes
    USERS ||--o{ REFRESH_TOKENS : has
    DOCUMENTS ||--o{ DOCUMENT_OPERATIONS : appends
    DOCUMENTS ||--o{ DOCUMENT_SNAPSHOTS : snapshots
    DOCUMENTS ||--o{ DOCUMENT_SHARES : shared_with
    USERS ||--o{ DOCUMENT_SHARES : receives
    USERS ||--o{ AUDIT_LOGS : emits
```
