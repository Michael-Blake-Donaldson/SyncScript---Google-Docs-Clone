import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../lib/api";

export function AuthPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [registerMode, setRegisterMode] = useState(false);
  const navigate = useNavigate();

  async function submit() {
    const endpoint = registerMode ? "/api/auth/register" : "/api/auth/login";
    const payload = registerMode ? { email, password, fullName } : { email, password };
    const res = await api.post(endpoint, payload);
    localStorage.setItem("accessToken", res.data.accessToken);
    localStorage.setItem("refreshToken", res.data.refreshToken);
    navigate("/");
  }

  return (
    <div style={{ display: "grid", placeItems: "center", minHeight: "100vh", padding: 16 }}>
      <div className="card" style={{ width: "min(460px, 100%)" }}>
        <h1>{registerMode ? "Create account" : "Welcome back"}</h1>
        {registerMode && <input value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Full name" />}
        <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="Email" />
        <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Password" />
        <div className="row" style={{ marginTop: 12 }}>
          <button onClick={submit}>{registerMode ? "Register" : "Login"}</button>
          <button onClick={() => setRegisterMode((v) => !v)}>{registerMode ? "Switch to login" : "Switch to register"}</button>
        </div>
      </div>
    </div>
  );
}
