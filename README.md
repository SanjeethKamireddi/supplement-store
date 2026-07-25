# IRONFUEL — Supplement Store

E-commerce site for a supplement shop. Customers browse, apply coupons, and check
out; the owner signs in, manages products and coupons, uploads product photos, and
gets every order (with delivery address) on WhatsApp automatically.

```
React (Vite)  ──HTTP──▶  Spring Boot API  ──▶  Postgres
     │                        │
     │                        ├──▶ WhatsApp Cloud API ──▶ owner's phone
     ├──▶ Firebase Auth       └──▶ Razorpay (payments)
     └──▶ Cloudinary (image uploads)
```

## What's built

| Feature | State |
|---|---|
| Storefront, cart, checkout | Working |
| Owner adds/edits products (name, price, descriptions) | Working |
| Product image **upload** (Cloudinary) | Working, needs Cloudinary keys |
| **Coupons** — owner creates codes, customers redeem | Working |
| Online payment (Razorpay) + cash on delivery | Working, test mode |
| Order → owner's WhatsApp | Code complete, needs Meta setup |
| **Sign in** (email/password, owner role server-side) | Working, needs Firebase |

Every paid feature is off by default — the store runs fully without any of them.

---

## 1. Run it locally

### With Docker
```bash
cp .env.example .env
docker compose up --build
```

### Without Docker (two terminals)
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local     # in-memory DB, no Postgres needed
```
```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Storefront <http://localhost:5173> · API <http://localhost:8080>

With `AUTH_ENABLED=false` (the default) there's no sign-in — the dashboard is
reached with the `ADMIN_KEY`. Turn on sign-in in section 3.

> **Note:** the `local` profile uses an in-memory database, so everything resets
> on restart. Use Postgres (the Docker path, or set `DB_URL`) to keep data.

---

## 2. Image uploads (Cloudinary) — free, 3 minutes

1. Sign up at <https://cloudinary.com>. Copy your **Cloud name** from the dashboard.
2. Settings → Upload → **Upload presets** → Add preset → set **Signing Mode = Unsigned** → save. Copy the preset name.
3. Put both in `frontend/.env`:
   ```
   VITE_CLOUDINARY_CLOUD_NAME=your_cloud_name
   VITE_CLOUDINARY_UPLOAD_PRESET=your_unsigned_preset
   ```
4. Restart `npm run dev`. The product editor now has an **Upload image** button
   with a live preview. Pasting a URL still works as a fallback.

Unsigned uploads are fine for an owner-only tool. Lock the preset down (allowed
formats, max size, target folder) in its Cloudinary settings.

---

## 3. Sign-in (Firebase Authentication) — free, email only

Email/password is free up to 50,000 monthly active users. **Phone OTP is
deliberately not used** — it requires a billing account and charges per SMS.

1. Create a project at <https://console.firebase.google.com>.
2. **Authentication → Sign-in method → enable Email/Password.** Leave Phone off.
3. **Project settings → Your apps → Web app** → copy the config into `frontend/.env`:
   ```
   VITE_FB_API_KEY=...
   VITE_FB_AUTH_DOMAIN=yourproject.firebaseapp.com
   VITE_FB_PROJECT_ID=yourproject
   VITE_FB_APP_ID=...
   ```
4. **Project settings → Service accounts → Generate new private key.** Set the
   backend env vars (paste the whole JSON as one line):
   ```
   AUTH_ENABLED=true
   OWNER_IDENTIFIERS=owner@email.com
   FIREBASE_CREDENTIALS={"type":"service_account",...}
   ```
5. Restart both. Click **Sign in**, create an account with the email you listed,
   and the **Dashboard** button appears.

### How the owner is identified

The client never decides. Every admin request carries a Firebase ID token; the
server verifies it, then checks the *verified* email against `OWNER_IDENTIFIERS`
and sets the role. Anyone else who signs up is a `CUSTOMER` and gets a 403 from
`/api/admin/**`. Hiding the Dashboard button is convenience — the role check is
the actual security.

To hand over to the shop owner: he creates an account with his own email, you add
that email to `OWNER_IDENTIFIERS`, he signs out and back in. Roles are recomputed
on every sign-in, so no redeploy dance.

---

## 4. Coupons

Dashboard → **Coupons** → Add coupon:

- **Type** — % off or ₹ off
- **Min order** — coupon only applies above this cart value
- **Max discount** — caps a percentage coupon
- **Usage limit** — total redemptions allowed
- **Active** — switch off without deleting

Customers type the code at checkout and hit Apply. Every rule is re-checked on
the server at three points (validate, payment creation, order placement), so a
customer editing the browser cannot invent a discount or change the amount
charged. The discount also appears on the WhatsApp message and in the Orders tab.

---

## 5. Online payments (Razorpay)

1. Sign up at <https://razorpay.com>, stay in **Test Mode**.
2. Settings → API Keys → Generate Test Key. The **secret is shown once** — use the
   Download button.
3. Backend env:
   ```
   RAZORPAY_ENABLED=true
   RAZORPAY_KEY_ID=rzp_test_xxxx
   RAZORPAY_KEY_SECRET=xxxx        # no rzp_test_ prefix
   ```
4. Test card `4111 1111 1111 1111`, any future expiry, any CVV.

The server creates the Razorpay order and verifies the signature before saving,
so a forged "I paid" call from the browser is rejected. Real payouts need
Razorpay KYC (the owner's PAN and bank account).

For production, add a Razorpay **webhook** as a backstop — the current callback
flow can miss a payment if the customer's connection drops after paying.

---

## 6. WhatsApp order notifications

Needs a Meta business identity, so the shop owner does this part.

1. <https://developers.facebook.com> → Create App (Business) → add **WhatsApp**.
2. **API Setup** gives a free test sending number, a **Phone Number ID**, and a
   temporary token. Add the owner's number under **To** (test mode allows 5).
3. Create a template (Meta must approve it):
   - Name `new_order`, Category **Utility**, Body: `New order received:\n\n{{1}}`
   - Exactly one variable — the whole order is sent as `{{1}}`.
4. Generate a **permanent token** via a System User (the temporary one dies in 24h).
5. Set:
   ```
   WHATSAPP_ENABLED=true
   WHATSAPP_PHONE_NUMBER_ID=...
   WHATSAPP_ACCESS_TOKEN=...
   WHATSAPP_OWNER_NUMBER=91XXXXXXXXXX     # country code, no +
   ```

The sending number must be one **not** already registered on the regular WhatsApp
app. Orders are saved even if the notification fails — the Orders tab flags any
that didn't send.

---

## 7. Deploying

Three pieces: database, API, storefront. **Render** covers all three on a free
tier with no credit card.

1. Push to GitHub.
2. **Postgres** — create a free instance, note the connection details.
3. **Backend** — new Web Service, root directory `backend`. Env vars: `DB_URL`,
   `DB_USER`, `DB_PASSWORD`, `CORS_ORIGINS` (the storefront URL), plus whichever
   of the `AUTH_*` / `RAZORPAY_*` / `WHATSAPP_*` values you're using.
4. **Frontend** — new Static Site, root directory `frontend`, build
   `npm install && npm run build`, publish directory `dist`. Set every `VITE_*`
   var here — Vite bakes them in at build time, so they must exist before the build.
5. Set the backend's `CORS_ORIGINS` to the final storefront URL and redeploy.

Free instances sleep after inactivity, so the first request takes ~a minute to
wake. Fine for a demo.

---

## 8. Before real customers

- **Razorpay webhook** for payment reliability (see section 5)
- **Flyway migrations** — JPA currently auto-creates tables (`ddl-auto: update`)
- **Stock tracking** — nothing prevents overselling today
- **Order status** — no "shipped/delivered" states yet
- Rotate any key that's been pasted into a chat or screenshot

---

## Project layout

```
backend/    Spring Boot — products, orders, coupons, auth, payments, WhatsApp
frontend/   React (Vite) — storefront + owner dashboard
docker-compose.yml
```

Every file is yours to change.
