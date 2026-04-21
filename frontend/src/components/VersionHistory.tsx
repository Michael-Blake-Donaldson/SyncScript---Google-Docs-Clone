import { useEffect, useState } from "react";
import { api } from "../lib/api";

type Version = {
  id: string;
  version: number;
  createdAt: string;
};

export function VersionHistory({ documentId }: { documentId: string }) {
  const [versions, setVersions] = useState<Version[]>([]);

  useEffect(() => {
    api.get(`/api/documents/${documentId}/versions`).then((res) => setVersions(res.data));
  }, [documentId]);

  async function restore(snapshotId: string) {
    await api.post(`/api/documents/${documentId}/restore`, { snapshotId });
  }

  return (
    <div className="card">
      <h3>Version History</h3>
      {versions.map((v) => (
        <div key={v.id} className="row" style={{ justifyContent: "space-between", marginBottom: 8 }}>
          <span>v{v.version} • {new Date(v.createdAt).toLocaleString()}</span>
          <button onClick={() => restore(v.id)}>Restore</button>
        </div>
      ))}
    </div>
  );
}
