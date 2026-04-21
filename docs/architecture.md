# SyncScript Architecture

## Modular Monolith Modules

- auth: registration, login, refresh tokens, logout
- users: user identity and global roles
- workspaces: workspace management and ownership
- folders: hierarchical organization
- documents: document CRUD and autosave payloads
- collaboration: WebSocket OT-style operation handling and Redis presence
- versioning: snapshots and restore flow
- sharing: per-document role-based sharing
- search: PostgreSQL full-text document search
- common: security, audit logging, exception handling, config, utilities

## Operational Model

- PostgreSQL is the durable source of truth for users, docs, operations, snapshots, and shares.
- Redis stores ephemeral presence state only.
- Live editing uses WebSocket messaging and OT-style transforms against concurrent operations.
- Periodic snapshots are persisted every 20 operations.
