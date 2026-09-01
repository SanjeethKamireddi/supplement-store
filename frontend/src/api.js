// All backend calls live here. Point VITE_API_URL at your deployed API.
import { auth } from "./firebase";

const BASE = import.meta.env.VITE_API_URL || "http://localhost:8080";

async function req(path, { method = "GET", body, adminKey } = {}) {
  const headers = { "Content-Type": "application/json" };
  if (adminKey) headers["X-Admin-Key"] = adminKey;

  // If someone is signed in, send their Firebase token. The server decides
  // what that token is allowed to do.
  const user = auth?.currentUser;
  if (user) headers["Authorization"] = "Bearer " + (await user.getIdToken());

  const res = await fetch(BASE + path, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!res.ok) {
    let msg = "";
    try {
      const t = await res.text();
      try { msg = JSON.parse(t).message || JSON.parse(t).error || t; } catch { msg = t; }
    } catch { /* ignore */ }
    throw new Error(msg || `${res.status} ${res.statusText}`);
  }
  return res.status === 204 ? null : res.json();
}

export const api = {
  // public
  getConfig: () => req("/api/config"),
  me: () => req("/api/me"),
  listProducts: () => req("/api/products"),
  listActiveCoupons: () => req("/api/coupons/active"),
  listReviews: (productId) => req(`/api/products/${productId}/reviews`),
  addReview: (productId, body) => req(`/api/products/${productId}/reviews`, { method: "POST", body }),
  getReviewSummary: () => req("/api/reviews/summary"),
  deleteReview: (id, key) => req(`/api/admin/reviews/${id}`, { method: "DELETE", adminKey: key }),
  validateCoupon: (code, items) => req("/api/coupons/validate", { method: "POST", body: { code, items } }),
  createPaymentOrder: (items, couponCode) =>
    req("/api/payments/create-order", { method: "POST", body: { items, couponCode } }),
  placeOrder: (order) => req("/api/orders", { method: "POST", body: order }),

  // owner only
  createProduct: (p, key) => req("/api/admin/products", { method: "POST", body: p, adminKey: key }),
  updateProduct: (id, p, key) => req(`/api/admin/products/${id}`, { method: "PUT", body: p, adminKey: key }),
  deleteProduct: (id, key) => req(`/api/admin/products/${id}`, { method: "DELETE", adminKey: key }),
  listOrders: (key) => req("/api/admin/orders", { adminKey: key }),
  getStats: (key) => req("/api/admin/stats", { adminKey: key }),
  changeAdminKey: (currentKey, newKey) =>
    req("/api/admin/change-key", { method: "POST", body: { currentKey, newKey }, adminKey: currentKey }),
  setOrderStatus: (id, status, key) =>
    req(`/api/admin/orders/${id}/status`, { method: "PATCH", body: { status }, adminKey: key }),
  listCoupons: (key) => req("/api/admin/coupons", { adminKey: key }),
  createCoupon: (c, key) => req("/api/admin/coupons", { method: "POST", body: c, adminKey: key }),
  updateCoupon: (id, c, key) => req(`/api/admin/coupons/${id}`, { method: "PUT", body: c, adminKey: key }),
  deleteCoupon: (id, key) => req(`/api/admin/coupons/${id}`, { method: "DELETE", adminKey: key }),
  recoveryAvailable: () => req("/api/recovery/available"),
  forgotPassword: () => req("/api/recovery/forgot", { method: "POST" }),
  resetPassword: (code, newKey) => req("/api/recovery/reset", { method: "POST", body: { code, newKey } }),
};

/** Uploads straight to Cloudinary and returns the hosted image URL. */
export async function uploadImage(file) {
  const cloud = import.meta.env.VITE_CLOUDINARY_CLOUD_NAME;
  const preset = import.meta.env.VITE_CLOUDINARY_UPLOAD_PRESET;
  if (!cloud || !preset) throw new Error("Image upload isn't configured yet — see README");
  const fd = new FormData();
  fd.append("file", file);
  fd.append("upload_preset", preset);
  const res = await fetch(`https://api.cloudinary.com/v1_1/${cloud}/image/upload`, {
    method: "POST",
    body: fd,
  });
  if (!res.ok) throw new Error("Upload failed — check your Cloudinary preset is 'unsigned'");
  const data = await res.json();
  return data.secure_url;
}
export async function uploadMedia(file) {
  const cloud = import.meta.env.VITE_CLOUDINARY_CLOUD_NAME;
  const preset = import.meta.env.VITE_CLOUDINARY_UPLOAD_PRESET;
  if (!cloud || !preset) throw new Error("Upload isn't configured yet — see README");
  const kind = file.type?.startsWith("video") ? "video" : "image";
  const body = new FormData();
  body.append("file", file);
  body.append("upload_preset", preset);
  const res = await fetch(`https://api.cloudinary.com/v1_1/${cloud}/${kind}/upload`, { method: "POST", body });
  if (!res.ok) throw new Error("Upload failed — try a smaller file");
  return (await res.json()).secure_url;
}
