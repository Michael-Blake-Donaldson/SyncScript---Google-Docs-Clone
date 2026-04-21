import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../lib/api";
import { useAppStore } from "../lib/store";

type Workspace = { id: string; name: string };
type Folder = { id: string; name: string; parentId?: string | null };
type Doc = { id: string; title: string; folderId?: string | null; version: number };

export function DashboardPage() {
  const [workspaces, setWorkspaces] = useState<Workspace[]>([]);
  const [folders, setFolders] = useState<Folder[]>([]);
  const [docs, setDocs] = useState<Doc[]>([]);
  const [newWorkspaceName, setNewWorkspaceName] = useState("Personal Workspace");
  const [query, setQuery] = useState("");
  const [sortBy, setSortBy] = useState<"title" | "version">("title");
  const workspaceId = useAppStore((s) => s.workspaceId);
  const setWorkspaceId = useAppStore((s) => s.setWorkspaceId);

  useEffect(() => {
    api.get("/api/workspaces").then((res) => {
      setWorkspaces(res.data);
      if (!workspaceId && res.data.length > 0) {
        setWorkspaceId(res.data[0].id);
      }
    });
  }, [setWorkspaceId, workspaceId]);

  useEffect(() => {
    if (!workspaceId) {
      return;
    }
    api.get(`/api/folders/workspace/${workspaceId}`).then((res) => setFolders(res.data));
    api.get(`/api/documents/workspace/${workspaceId}`).then((res) => setDocs(res.data));
  }, [workspaceId]);

  const filteredDocs = useMemo(() => {
    const sorted = [...docs].sort((a, b) => {
      if (sortBy === "version") {
        return b.version - a.version;
      }
      return a.title.localeCompare(b.title);
    });
    return sorted.filter((doc) => doc.title.toLowerCase().includes(query.toLowerCase()));
  }, [docs, query, sortBy]);

  async function createWorkspace() {
    const res = await api.post("/api/workspaces", { name: newWorkspaceName });
    setWorkspaces((prev) => [res.data, ...prev]);
    setWorkspaceId(res.data.id);
  }

  async function createDoc() {
    if (!workspaceId) {
      return;
    }
    const res = await api.post("/api/documents", {
      workspaceId,
      title: "Untitled document",
      contentJson: JSON.stringify({ type: "doc", content: "" }),
    });
    setDocs((prev) => [res.data, ...prev]);
  }

  return (
    <div style={{ display: "grid", gap: 16 }}>
      <div className="card row" style={{ justifyContent: "space-between" }}>
        <div className="row" style={{ width: "100%" }}>
          <select value={workspaceId} onChange={(e) => setWorkspaceId(e.target.value)}>
            {workspaces.map((w) => (
              <option key={w.id} value={w.id}>
                {w.name}
              </option>
            ))}
          </select>
          <input value={newWorkspaceName} onChange={(e) => setNewWorkspaceName(e.target.value)} placeholder="Workspace name" />
          <button onClick={createWorkspace}>New Workspace</button>
          <button onClick={createDoc}>New Document</button>
        </div>
      </div>

      <div className="row">
        <input placeholder="Filter documents" value={query} onChange={(e) => setQuery(e.target.value)} />
        <select value={sortBy} onChange={(e) => setSortBy(e.target.value as "title" | "version")}>
          <option value="title">Sort by title</option>
          <option value="version">Sort by version</option>
        </select>
      </div>

      <div className="card">
        <h3>Folders ({folders.length})</h3>
        <div className="row" style={{ flexWrap: "wrap" }}>
          {folders.map((f) => (
            <span key={f.id} style={{ border: "1px solid var(--line)", borderRadius: 999, padding: "4px 10px" }}>
              {f.name}
            </span>
          ))}
        </div>
      </div>

      <div className="card">
        <h3>Documents</h3>
        {filteredDocs.map((doc) => (
          <div key={doc.id} className="row" style={{ justifyContent: "space-between", marginBottom: 10 }}>
            <div>
              <strong>{doc.title}</strong>
              <div style={{ color: "var(--muted)" }}>v{doc.version}</div>
            </div>
            <Link to={`/documents/${doc.id}`}>Open</Link>
          </div>
        ))}
      </div>
    </div>
  );
}
