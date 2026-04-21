import { useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../lib/api";
import { useAppStore } from "../lib/store";

type Hit = { id: string; title: string; snippet: string };

export function SearchPage() {
  const workspaceId = useAppStore((s) => s.workspaceId);
  const [q, setQ] = useState("");
  const [hits, setHits] = useState<Hit[]>([]);

  async function runSearch() {
    if (!workspaceId) {
      return;
    }
    const res = await api.get("/api/search", { params: { workspaceId, q } });
    setHits(res.data);
  }

  return (
    <div className="card">
      <h2>Search</h2>
      <div className="row">
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search documents" />
        <button onClick={runSearch}>Search</button>
      </div>
      {hits.map((hit) => (
        <div key={hit.id} style={{ marginTop: 12 }}>
          <Link to={`/documents/${hit.id}`}>{hit.title}</Link>
          <p style={{ color: "var(--muted)" }}>{hit.snippet}</p>
        </div>
      ))}
    </div>
  );
}
