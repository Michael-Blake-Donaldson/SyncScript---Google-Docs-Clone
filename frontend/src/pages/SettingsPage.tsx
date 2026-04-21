import { useAppStore } from "../lib/store";

export function SettingsPage() {
  const darkMode = useAppStore((s) => s.darkMode);
  const toggle = useAppStore((s) => s.toggleDarkMode);

  return (
    <div className="card">
      <h2>Settings</h2>
      <p style={{ color: "var(--muted)" }}>Theme and account preferences.</p>
      <div className="row">
        <span>Dark mode: {darkMode ? "Enabled" : "Disabled"}</span>
        <button onClick={toggle}>Toggle</button>
      </div>
    </div>
  );
}
