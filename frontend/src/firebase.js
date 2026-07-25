import { initializeApp } from "firebase/app";
import { getAuth } from "firebase/auth";

// Values come from Firebase console -> Project settings -> your web app.
// If VITE_FB_API_KEY is missing, auth stays off and the app falls back to the
// admin-key flow, so the store still runs before Firebase is configured.
const cfg = {
  apiKey: import.meta.env.VITE_FB_API_KEY,
  authDomain: import.meta.env.VITE_FB_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FB_PROJECT_ID,
  appId: import.meta.env.VITE_FB_APP_ID,
};

export const authEnabled = Boolean(cfg.apiKey);
export const auth = authEnabled ? getAuth(initializeApp(cfg)) : null;
