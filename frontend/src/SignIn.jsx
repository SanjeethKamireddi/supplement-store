import React, { useState } from "react";
import { X } from "lucide-react";
import { signInWithEmailAndPassword, createUserWithEmailAndPassword } from "firebase/auth";
import { auth } from "./firebase";

export default function SignIn({ onClose }) {
  const [email, setEmail] = useState("");
  const [pass, setPass] = useState("");
  const [isNew, setIsNew] = useState(false);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState("");

  const clean = (m) => (m || "").replace("Firebase:", "").replace(/\(auth.*\)\.?/, "").trim();
  const ready = email && pass.length >= 6;

  const submit = async () => {
    if (!ready) return;
    setErr(""); setBusy(true);
    try {
      if (isNew) await createUserWithEmailAndPassword(auth, email, pass);
      else await signInWithEmailAndPassword(auth, email, pass);
      onClose();
    } catch (e) { setErr(clean(e.message)); }
    finally { setBusy(false); }
  };

  return (
    <div className="ff-overlay" onClick={onClose}>
      <div className="ff-modal narrow" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onClose}><X size={18} /></button>
        <h2 className="ff-co-title">{isNew ? "Create account" : "Sign in"}</h2>
        <div className="ff-form">
          <label className="ff-field">
            <span>Email</span>
            <input value={email} autoComplete="email" placeholder="you@email.com"
              onChange={(e) => setEmail(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && submit()} />
          </label>
          <label className="ff-field">
            <span>Password</span>
            <input type="password" value={pass} placeholder="At least 6 characters"
              autoComplete={isNew ? "new-password" : "current-password"}
              onChange={(e) => setPass(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && submit()} />
          </label>
          {err && <p className="ff-err">{err}</p>}
          <button className="ff-cta full" disabled={busy || !ready} onClick={submit}>
            {busy ? "Please wait…" : isNew ? "Create account" : "Sign in"}
          </button>
          <button className="ff-ghost center" onClick={() => { setIsNew(!isNew); setErr(""); }}>
            {isNew ? "I already have an account" : "New here? Create an account"}
          </button>
        </div>
      </div>
    </div>
  );
}
