import { useEffect, useMemo, useRef, useState } from "react";
import { useEditor, EditorContent } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import Placeholder from "@tiptap/extension-placeholder";
import { useParams } from "react-router-dom";
import { api } from "../lib/api";
import { createCollaborationClient, TextOperation } from "../lib/collaboration";
import { SharingModal } from "../components/SharingModal";
import { VersionHistory } from "../components/VersionHistory";

type DocPayload = {
  id: string;
  title: string;
  contentJson: string;
  version: number;
};

function computeOperation(previousText: string, nextText: string): TextOperation | null {
  if (previousText === nextText) {
    return null;
  }
  let start = 0;
  while (start < previousText.length && start < nextText.length && previousText[start] === nextText[start]) {
    start += 1;
  }
  let endPrev = previousText.length - 1;
  let endNext = nextText.length - 1;
  while (endPrev >= start && endNext >= start && previousText[endPrev] === nextText[endNext]) {
    endPrev -= 1;
    endNext -= 1;
  }
  const deleted = previousText.slice(start, endPrev + 1);
  const inserted = nextText.slice(start, endNext + 1);
  if (inserted.length > 0 && deleted.length === 0) {
    return { type: "insert", index: start, text: inserted, length: 0 };
  }
  if (deleted.length > 0 && inserted.length === 0) {
    return { type: "delete", index: start, length: deleted.length, text: "" };
  }
  return { type: "delete", index: start, length: deleted.length, text: "" };
}

export function EditorPage() {
  const { documentId = "" } = useParams();
  const [doc, setDoc] = useState<DocPayload | null>(null);
  const [connected, setConnected] = useState(false);
  const [autosaveState, setAutosaveState] = useState("Saved");
  const [showSharing, setShowSharing] = useState(false);
  const [presence, setPresence] = useState<Set<string>>(new Set());
  const [remoteCursors, setRemoteCursors] = useState<Record<string, number>>({});
  const [openHistory, setOpenHistory] = useState(true);
  const previousTextRef = useRef("");
  const currentVersionRef = useRef(0);
  const userId = useMemo(() => localStorage.getItem("userId") ?? crypto.randomUUID(), []);

  useEffect(() => {
    localStorage.setItem("userId", userId);
  }, [userId]);

  const editor = useEditor({
    extensions: [StarterKit, Placeholder.configure({ placeholder: "Start writing collaboratively..." })],
    content: "",
    editorProps: {
      attributes: {
        class: "card",
        style: "min-height: calc(100vh - 110px); border-radius: 0; border: 0;",
      },
    },
    onUpdate: ({ editor: e }) => {
      const nextText = e.getText();
      const operation = computeOperation(previousTextRef.current, nextText);
      previousTextRef.current = nextText;
      if (!operation || !doc || !collabRef.current) {
        return;
      }
      collabRef.current.sendOperation({
        documentId,
        actorUserId: userId,
        baseVersion: currentVersionRef.current,
        operation,
      });
      setAutosaveState("Typing...");
      scheduleAutosave();
    },
  });

  const autosaveTimer = useRef<number | null>(null);
  const collabRef = useRef<ReturnType<typeof createCollaborationClient> | null>(null);

  useEffect(() => {
    api.get(`/api/documents/${documentId}`).then((res) => {
      const payload = res.data as DocPayload;
      setDoc(payload);
      currentVersionRef.current = payload.version;
      const parsed = JSON.parse(payload.contentJson);
      const text = typeof parsed.content === "string" ? parsed.content : "";
      previousTextRef.current = text;
      editor?.commands.setContent(text);
    });
  }, [documentId, editor]);

  useEffect(() => {
    const collab = createCollaborationClient({
      documentId,
      onConnectionState: setConnected,
      onOperation: (msg) => {
        if (msg.actorUserId && msg.actorUserId !== userId && msg.operation) {
          setRemoteCursors((prev) => ({ ...prev, [msg.actorUserId]: msg.operation.index ?? 0 }));
        }
        currentVersionRef.current = msg.resultingVersion;
        const parsed = JSON.parse(msg.content);
        const text = typeof parsed.content === "string" ? parsed.content : "";
        previousTextRef.current = text;
        editor?.commands.setContent(text);
      },
      onPresence: (msg) => {
        setPresence((prev) => {
          const next = new Set(prev);
          if (msg.status === "online") {
            next.add(msg.userId);
          } else {
            next.delete(msg.userId);
          }
          return next;
        });
      },
    });
    collabRef.current = collab;
    collab.connect();
    collab.joinPresence({ documentId, userId, status: "online" });
    return () => {
      collab.leavePresence({ documentId, userId, status: "offline" });
      collab.disconnect();
    };
  }, [documentId, editor, userId]);

  function scheduleAutosave() {
    if (autosaveTimer.current) {
      window.clearTimeout(autosaveTimer.current);
    }
    autosaveTimer.current = window.setTimeout(async () => {
      if (!doc || !editor) {
        return;
      }
      setAutosaveState("Saving...");
      const content = editor.getText();
      await api.put(`/api/documents/${documentId}`, {
        title: doc.title,
        contentJson: JSON.stringify({ type: "doc", content }),
        snapshot: false,
      });
      setAutosaveState("Saved");
    }, 1200);
  }

  return (
    <div style={{ display: "grid", gridTemplateColumns: openHistory ? "1fr 360px" : "1fr", minHeight: "100vh" }}>
      <section>
        <div className="row" style={{ padding: 12, borderBottom: "1px solid var(--line)", justifyContent: "space-between" }}>
          <div>
            <h2 style={{ margin: 0 }}>{doc?.title ?? "Loading..."}</h2>
            <small style={{ color: connected ? "var(--accent)" : "var(--danger)" }}>
              {connected ? "Connected" : "Reconnecting..."}
            </small>
          </div>
          <div className="row">
            <span>{autosaveState}</span>
            <span>Collaborators: {presence.size}</span>
            <button onClick={() => setShowSharing(true)}>Share</button>
            <button onClick={() => setOpenHistory((v) => !v)}>{openHistory ? "Hide" : "Show"} history</button>
          </div>
        </div>
        <div className="row" style={{ gap: 8, padding: 8 }}>
          {[...presence].slice(0, 6).map((id) => (
            <span key={id} style={{ border: "1px solid var(--line)", borderRadius: 999, padding: "4px 8px", background: "var(--panel)" }}>
              {id.slice(0, 8)}
            </span>
          ))}
        </div>
        <div className="row" style={{ gap: 8, padding: "0 8px 8px" }}>
          {Object.entries(remoteCursors).slice(0, 6).map(([id, index]) => (
            <span key={id} style={{ border: "1px dashed var(--accent)", borderRadius: 999, padding: "4px 8px" }}>
              Cursor {id.slice(0, 6)} @ {index}
            </span>
          ))}
        </div>
        <EditorContent editor={editor} />
      </section>
      {openHistory && (
        <aside style={{ borderLeft: "1px solid var(--line)", padding: 12 }}>
          <VersionHistory documentId={documentId} />
        </aside>
      )}
      {showSharing && <SharingModal documentId={documentId} onClose={() => setShowSharing(false)} />}
    </div>
  );
}
