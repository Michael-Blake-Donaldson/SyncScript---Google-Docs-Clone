import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../lib/api";

type Share = { id: string; documentId: string; permission: string };

export function SharedPage() {
  const [shares, setShares] = useState<Share[]>([]);

  useEffect(() => {
    api.get("/api/workspaces").then(async (res) => {
      if (!res.data.length) {
        return;
      }
      const docsRes = await api.get(`/api/documents/workspace/${res.data[0].id}`);
      const allShares: Share[] = [];
      for (const doc of docsRes.data) {
        const shareRes = await api.get(`/api/shares/${doc.id}`);
        allShares.push(...shareRes.data);
      }
      setShares(allShares);
    });
  }, []);

  return (
    <div className="card">
      <h2>Shared Documents</h2>
      {shares.map((s) => (
        <div key={s.id} className="row" style={{ justifyContent: "space-between", marginBottom: 8 }}>
          <div>{s.permission}</div>
          <Link to={`/documents/${s.documentId}`}>Open</Link>
        </div>
      ))}
    </div>
  );
}
