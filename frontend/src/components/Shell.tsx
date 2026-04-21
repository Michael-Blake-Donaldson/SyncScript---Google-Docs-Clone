import { Link, useLocation } from "react-router-dom";
import { PropsWithChildren } from "react";

export function Shell({ children, fullWidth = false }: PropsWithChildren<{ fullWidth?: boolean }>) {
  const location = useLocation();
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="logo">SyncScript</div>
        <nav>
          <Link className={location.pathname === "/" ? "active" : ""} to="/">Dashboard</Link>
          <Link className={location.pathname.startsWith("/search") ? "active" : ""} to="/search">Search</Link>
          <Link className={location.pathname.startsWith("/shared") ? "active" : ""} to="/shared">Shared</Link>
          <Link className={location.pathname.startsWith("/settings") ? "active" : ""} to="/settings">Settings</Link>
        </nav>
      </aside>
      <main className={fullWidth ? "content full" : "content"}>{children}</main>
    </div>
  );
}
