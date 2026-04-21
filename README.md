# SyncScript - Collaborative Document Editor

SyncScript is a production-style full-stack collaborative editor inspired by Google Docs, built as a portfolio flagship project.

## Stack

- Backend: Java 21, Spring Boot, Spring Web, Spring Security, Spring Data JPA, Spring WebSocket, Flyway
- Data: PostgreSQL (durable), Redis (ephemeral presence/session coordination)
- Frontend: React, TypeScript, Vite, Tiptap
- Auth: JWT access + refresh token rotation
- Architecture: Modular monolith

## Modules

- auth, users, workspaces, folders, documents, collaboration, versioning, sharing, search, common

## Features

- Authentication and refresh token rotation
- Workspace/folder/document management
- Role-based document sharing (viewer/commenter/editor)
- Full-text search over extracted plain text
- Live collaboration via WebSocket with OT-style conflict handling
- Operation log persistence and periodic snapshots for history/restore
- Autosave and version history restore
- Audit logging and global exception handling
- Responsive SaaS-like frontend with dark mode

## Local Run (Docker)

```bash
docker compose up --build
```

- Frontend: http://localhost:5173
- Backend: http://localhost:8080
- PostgreSQL: localhost:5432
- Redis: localhost:6379

## Local Run (Manual)

### Backend

```bash
cd backend
mvn spring-boot:run
```

### Frontend

```bash
cd frontend
npm install
npm run dev
```

## API Surface

- Auth: `/api/auth/*`
- Workspaces: `/api/workspaces`
- Folders: `/api/folders`
- Documents: `/api/documents`
- Versions: `/api/versions`
- Sharing: `/api/shares`
- Search: `/api/search`
- WebSocket STOMP endpoint: `/ws/collab`

## Collaboration Message Routes

- Publish operations: `/app/documents.operations`
- Subscribe operations: `/topic/documents/{documentId}/ops`
- Publish presence join/leave: `/app/documents.presence.join`, `/app/documents.presence.leave`
- Subscribe presence: `/topic/documents/{documentId}/presence`

## Diagrams

- Architecture notes: [docs/architecture.md](docs/architecture.md)
- ER diagram: [docs/er-diagram.md](docs/er-diagram.md)
- Collaboration sequence: [docs/sequence-collaboration.md](docs/sequence-collaboration.md)

## CI

GitHub Actions workflow at `.github/workflows/ci.yml` runs:

- Backend tests (`mvn test`)
- Frontend tests (`npm run test`)
- Frontend production build (`npm run build`)
