import { useState } from "react";
import { api } from "../lib/api";

export function SharingModal({
  documentId,
  onClose,
}: {
  documentId: string;
  onClose: () => void;
}) {
  const [userId, setUserId] = useState("");
  const [permission, setPermission] = useState("VIEWER");

  async function share() {
    await api.post("/api/shares", { documentId, userId, permission });
    onClose();
  }

  return (
    <div className="card" style={{ position: "fixed", inset: "20% 20% auto", zIndex: 20 }}>
      <h3>Share Document</h3>
      <input value={userId} onChange={(e) => setUserId(e.target.value)} placeholder="Target user UUID" />
      <select value={permission} onChange={(e) => setPermission(e.target.value)}>
        <option value="VIEWER">Viewer</option>
        <option value="COMMENTER">Commenter</option>
        <option value="EDITOR">Editor</option>
      </select>
      <div className="row" style={{ marginTop: 12 }}>
        <button onClick={share}>Share</button>
        <button onClick={onClose}>Cancel</button>
      </div>
    </div>
  );
}
