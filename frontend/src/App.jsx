import React, { useState, useEffect, useMemo, useRef } from "react";
import {
  ShoppingCart, Plus, Minus, X, Trash2, Search, ArrowRight,
  Settings, Pencil, Package, Send, Check, ChevronLeft, Flame,
  Image as ImageIcon, LogOut, User, Lock, Tag, Headphones, Phone, Mail, ShieldCheck, Truck, BadgePercent,
} from "lucide-react";
import { onAuthStateChanged, signOut } from "firebase/auth";
import { auth, authEnabled } from "./firebase";
import { api, uploadImage, uploadMedia } from "./api";
import SignIn from "./SignIn";
import "./styles.css";

const BRAND = "BACK2BEAST";
const INR = (n) => "₹" + Number(n || 0).toLocaleString("en-IN");
const offPct = (p) => (p.mrp && Number(p.mrp) > Number(p.price) ? Math.round((1 - p.price / p.mrp) * 100) : 0);
const roundHalf = (n) => Math.round(n * 2) / 2;

export default function App() {
  const [products, setProducts] = useState(null);
  const [config, setConfig] = useState({ razorpayEnabled: false, razorpayKeyId: "" });
  const [err, setErr] = useState("");
  const [cart, setCart] = useState({});
  const [flavourChoices, setFlavourChoices] = useState({});
  const [view, setView] = useState("shop");
  const [active, setActive] = useState(null);
  const [cartOpen, setCartOpen] = useState(false);
  const [checkout, setCheckout] = useState(false);
  const [query, setQuery] = useState("");
  const [cat, setCat] = useState("All");
  const [banner, setBanner] = useState([]);
  const [reviewSummary, setReviewSummary] = useState({});

  const [toast, setToast] = useState("");
  const toastTimer = useRef();

  const showToast = (msg) => {
    setToast(msg);
    clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(""), 2200);
  };

  // auth
  const [me, setMe] = useState({ signedIn: false, role: "GUEST", email: "" });
  const [signInOpen, setSignInOpen] = useState(false);
  const [supportOpen, setSupportOpen] = useState(false);

  const load = () => {
    api.listProducts().then(setProducts).catch((e) => setErr(e.message));
    api.listActiveCoupons().then(setBanner).catch(() => {});
    api.getReviewSummary().then(setReviewSummary).catch(() => {});
  };

  useEffect(() => {
    load();
    api.getConfig().then(setConfig).catch(() => {});
  }, []);

  // React to sign-in / sign-out, then ask the server who we are.
  useEffect(() => {
    if (!authEnabled) return;
    return onAuthStateChanged(auth, async (u) => {
      if (!u) {
        setMe({ signedIn: false, role: "GUEST", email: "" });
        setView("shop");
        return;
      }
      try { setMe(await api.me()); }
      catch { setMe({ signedIn: false, role: "GUEST", email: "" }); }
    });
  }, []);

  const cartItems = useMemo(() => {
    if (!products) return [];
    return Object.entries(cart)
      .map(([id, qty]) => ({ ...products.find((p) => p.id === id), qty, flavour: flavourChoices[id] }))
      .filter((x) => x.id);
  }, [cart, products, flavourChoices]);
  const cartCount = Object.values(cart).reduce((a, b) => a + b, 0);
  const cartTotal = cartItems.reduce((a, x) => a + x.price * x.qty, 0);

  const addToCart = (id, qty = 1, flavour) => {
    setCart((c) => ({ ...c, [id]: (c[id] || 0) + qty }));
    if (flavour) setFlavourChoices((f) => ({ ...f, [id]: flavour }));
    const p = products?.find((x) => x.id === id);
    showToast(p ? `${p.name} — added to cart` : "Added to cart");
  };
  const setQty = (id, qty) =>
    setCart((c) => { const n = { ...c }; if (qty <= 0) delete n[id]; else n[id] = qty; return n; });

  const cats = products
    ? ["All", ...Array.from(new Set(products.map((p) => p.category).filter(Boolean)))]
    : ["All"];
  const shown = (products || []).filter(
    (p) => (cat === "All" || p.category === cat) &&
      ((p.name || "") + (p.shortDesc || "")).toLowerCase().includes(query.toLowerCase())
  );

  return (
    <div className="ff-root">
      <div className="ff-strip">
        <span><ShieldCheck size={13} /> 100% Authentic</span>
        <span><Truck size={13} /> Doorstep Delivery</span>
        <span><BadgePercent size={13} /> Best Prices</span>
      </div>
      <header className="ff-header">
        <div className="ff-logo"><img src="/logo.png" alt="Back2Beast Supplements" className="ff-logo-img" /></div>
        <div className="ff-header-actions">
          <div className="ff-support-wrap">
            <button className="ff-ghost" onClick={() => setSupportOpen(!supportOpen)}>
              <Headphones size={16} /> Support
            </button>
            {supportOpen && (
              <div className="ff-support-pop" onClick={(e) => e.stopPropagation()}>
                <b>Customer support</b>
                <a href="tel:+917032171004"><Phone size={14} /> 70321 71004</a>
                <a href="tel:+917032071005"><Phone size={14} /> 70320 71005</a>
                <a href="mailto:back2beast08@gmail.com"><Mail size={14} /> back2beast08@gmail.com</a>
              </div>
            )}
          </div>
          {(me.role === "OWNER" || !authEnabled) && (
            <button className="ff-ghost" onClick={() => setView(view === "admin" ? "shop" : "admin")}>
              {view === "admin"
                ? <><ChevronLeft size={16} /> Store</>
                : <><Settings size={16} /> Dashboard</>}
            </button>
          )}
          {authEnabled && (me.signedIn
            ? <button className="ff-ghost" onClick={() => signOut(auth)}><LogOut size={16} /> Sign out</button>
            : <button className="ff-ghost" onClick={() => setSignInOpen(true)}><User size={16} /> Sign in</button>)}
          {view !== "admin" && (
            <button className="ff-cart-btn" onClick={() => setCartOpen(true)}>
              <ShoppingCart size={18} />
              {cartCount > 0 && <span className="ff-badge">{cartCount}</span>}
            </button>
          )}
        </div>
      </header>

      {supportOpen && <div className="ff-pop-scrim" onClick={() => setSupportOpen(false)} />}
      {view === "shop" ? (
        <>
          {banner.length > 0 && (
            <div className="ff-banner">
              <Tag size={15} />
              <span>
                {banner.map((c) =>
                  `${c.code} — ${c.type === "FLAT" ? `₹${c.value} off` : `${c.value}% off`}` +
                  (c.minOrder > 0 ? ` on orders over ₹${c.minOrder}` : " on all products")
                ).join("   ·   ")}
              </span>
            </div>
          )}
          <Hero banner={banner} onShop={() => document.getElementById("grid")?.scrollIntoView({ behavior: "smooth" })} />
          <main id="grid" className="ff-wrap">
            <div className="ff-toolbar">
              <div className="ff-cats">
                {cats.map((c) => (
                  <button key={c} className={"ff-chip" + (cat === c ? " on" : "")} onClick={() => setCat(c)}>{c}</button>
                ))}
              </div>
              <label className="ff-search">
                <Search size={16} />
                <input placeholder="Search supplements" value={query} onChange={(e) => setQuery(e.target.value)} />
              </label>
            </div>
            {err && <p className="ff-empty">Couldn't load products — is the API running? ({err})</p>}
            {!products && !err && <p className="ff-empty">Loading…</p>}
            <div className="ff-grid">
              {shown.map((p) => (
                <ProductCard key={p.id} p={p} summary={reviewSummary[p.id]} onOpen={() => setActive(p)} onAdd={() => addToCart(p.id)} />
              ))}
            </div>
            {products && shown.length === 0 && <p className="ff-empty">Nothing here yet.</p>}
          </main>
          <footer className="ff-foot">
            <p>{BRAND} · Orders go straight to the store's WhatsApp</p>
            <p className="ff-foot-brand">Need help? Tap <b>Support</b> at the top for call &amp; email.</p>
          </footer>
        </>
      ) : (
        <Admin onChanged={load} />
      )}

      {active && (
        <ProductModal p={active} summary={reviewSummary[active.id]}
          onReviewed={() => api.getReviewSummary().then(setReviewSummary)}
          onClose={() => setActive(null)}
          onAdd={(qty, flavour) => { addToCart(active.id, qty, flavour); setActive(null); setCartOpen(true); }} />
      )}
      {cartOpen && (
        <CartDrawer items={cartItems} total={cartTotal} onClose={() => setCartOpen(false)}
          onQty={setQty} onCheckout={() => { setCartOpen(false); setCheckout(true); }} />
      )}
      {checkout && (
        <Checkout items={cartItems} total={cartTotal} config={config}
          onClose={() => setCheckout(false)} onDone={() => { setCart({}); setCheckout(false); }} />
      )}
      {signInOpen && <SignIn onClose={() => setSignInOpen(false)} />}
      {toast && (
        <div className="ff-toast" role="status" aria-live="polite">
          <Check size={16} /> {toast}
        </div>
      )}
    </div>
  );
}

function Hero({ banner, onShop }) {
  return (
    <section className="ff-hero">
      <div className="ff-hero-grid" />
      <div className="ff-hero-inner">
        <p className="ff-eyebrow">Tested · Sealed · Delivered</p>
        <h1 className="ff-h1">FUEL. FOCUS.<br /><span>DOMINATE.</span></h1>
        <p className="ff-lede">Protein, creatine and pre-workout with nothing to hide. Every label is the whole label.</p>
        <button className="ff-cta" onClick={onShop}>Shop the range <ArrowRight size={18} /></button>
      </div>
      <div className="ff-hero-panel">
        <PromoPanel banner={banner} onShop={onShop} />
      </div>
    </section>
  );
}

function PromoPanel({ banner, onShop }) {
  const c = banner?.[0];
  if (c) {
    return (
      <div className="ff-promo">
        <p className="ff-promo-eyebrow">Limited time offer</p>
        <p className="ff-promo-off">{c.type === "FLAT" ? `₹${c.value} OFF` : `${c.value}% OFF`}</p>
        <p className="ff-promo-code">Use code <b>{c.code}</b></p>
        <p className="ff-promo-terms">{c.minOrder > 0 ? `On orders over ₹${c.minOrder}` : "On all products"} · Apply at checkout</p>
        <button className="ff-cta" onClick={onShop}>Grab the deal <ArrowRight size={16} /></button>
      </div>
    );
  }
  return (
    <div className="ff-promo trust">
      <div className="ff-trust-item"><ShieldCheck size={20} /> <span>100% authentic products</span></div>
      <div className="ff-trust-item"><Truck size={20} /> <span>Pay via UPI on WhatsApp · doorstep delivery</span></div>
      <div className="ff-trust-item"><BadgePercent size={20} /> <span>Honest prices, real offers</span></div>
    </div>
  );
}

function Stars({ value, size = 14 }) {
  const full = Math.floor(value);
  const half = value - full >= 0.5;
  return (
    <span className="ff-stars" style={{ fontSize: size }}>
      {Array.from({ length: 5 }).map((_, i) => (
        <span key={i} className={i < full ? "on" : i === full && half ? "half" : ""}>★</span>
      ))}
    </span>
  );
}

function ProductCard({ p, summary, onOpen, onAdd }) {
  const [added, setAdded] = useState(false);

  const handleAdd = () => {
    if (p.flavours?.length > 0) { onOpen(); return; }
    onAdd();
    setAdded(true);
    setTimeout(() => setAdded(false), 1400);
  };

  return (
    <article className={"ff-card" + (p.outOfStock ? " ff-oos" : "")}>
      <button className="ff-card-img" onClick={onOpen} aria-label={`View ${p.name}`}>
        <img src={p.imageUrl} alt={p.name} onError={(e) => (e.currentTarget.style.opacity = 0)} />
        {p.category && <span className="ff-tag">{p.category}</span>}
        {p.outOfStock && <span className="ff-oos-ribbon">Out of Stock</span>}
      </button>
      <div className="ff-card-body">
        <h3 onClick={onOpen}>{p.name}</h3>
        {summary && (
          <div className="ff-rating-row">
            <Stars value={summary.avg} />
            <span>{summary.avg} · {summary.count} review{summary.count === 1 ? "" : "s"}</span>
          </div>
        )}
        <p className="ff-card-desc">{p.shortDesc}</p>
        <div className="ff-card-foot">
          <span className="ff-price-wrap">
            {offPct(p) > 0 && <s className="ff-mrp">{INR(p.mrp)}</s>}
            <span className="ff-price">{INR(p.price)}</span>
            {offPct(p) > 0 && <em className="ff-off">{offPct(p)}% off</em>}
          </span>
          <button className={"ff-add" + (added ? " done" : "")} onClick={handleAdd} disabled={p.outOfStock}>
            {p.outOfStock ? "Out of stock" : added ? <><Check size={16} /> Added</> : <><Plus size={16} /> Add</>}
          </button>
        </div>
      </div>
    </article>
  );
}

function Media({ url, name }) {
  const yt = url.match(/(?:youtube\.com\/watch\?v=|youtu\.be\/)([\w-]{6,})/);
  if (yt) return <iframe className="ff-media-frame" src={`https://www.youtube.com/embed/${yt[1]}`} title={name} allowFullScreen />;
  if (/\.(mp4|webm|mov)(\?|$)/i.test(url)) return <video className="ff-media-frame" src={url} controls playsInline />;
  return <img className="ff-media-frame" src={url} alt={name} onError={(e) => (e.currentTarget.style.opacity = 0)} />;
}

function ProductModal({ p, summary, onReviewed, onClose, onAdd }) {
  const [qty, setQty] = useState(1);
  const [flavour, setFlavour] = useState(p.flavours?.[0] || "");
  const media = [p.imageUrl, ...(p.gallery || [])].filter(Boolean);
  const [mi, setMi] = useState(0);
  const [reviews, setReviews] = useState(null);
  const [showForm, setShowForm] = useState(false);

  useEffect(() => { api.listReviews(p.id).then(setReviews).catch(() => setReviews([])); }, [p.id]);

  const handleNewReview = (r) => {
    setReviews((prev) => [r, ...(prev || [])]);
    setShowForm(false);
    onReviewed?.();
  };

  return (
    <Overlay onClose={onClose}>
      <div className="ff-modal" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onClose}><X size={18} /></button>
        <div className="ff-modal-grid">
          <div className="ff-modal-img">
            <div className="ff-media">
              <Media url={media[mi] || ""} name={p.name} />
              {media.length > 1 && (
                <>
                  <button className="ff-media-nav left" onClick={() => setMi((mi - 1 + media.length) % media.length)}>‹</button>
                  <button className="ff-media-nav right" onClick={() => setMi((mi + 1) % media.length)}>›</button>
                  <div className="ff-media-dots">
                    {media.map((_, i) => <span key={i} className={i === mi ? "on" : ""} onClick={() => setMi(i)} />)}
                  </div>
                </>
              )}
            </div>
          </div>
          <div className="ff-modal-info">
            {p.category && <span className="ff-tag dark">{p.category}</span>}
            <h2>{p.name}</h2>
            <div className="ff-price-wrap">
              {offPct(p) > 0 && <s className="ff-mrp">{INR(p.mrp)}</s>}
              <span className="ff-price">{INR(p.price)}</span>
              {offPct(p) > 0 && <em className="ff-off">{offPct(p)}% off</em>}
            </div>
            <p className="ff-long">{p.longDesc || p.shortDesc}</p>
            {summary && (
              <div className="ff-rating-row modal">
                <Stars value={summary.avg} size={17} />
                <span>{summary.avg} out of 5 · {summary.count} review{summary.count === 1 ? "" : "s"}</span>
              </div>
            )}
            {p.flavours?.length > 0 && (
              <div className="ff-flavours">
                <span className="ff-flavours-label">Flavour</span>
                <div className="ff-flavour-chips">
                  {p.flavours.map((f) => (
                    <button key={f} type="button" className={"ff-chip" + (flavour === f ? " on" : "")}
                      onClick={() => setFlavour(f)}>{f}</button>
                  ))}
                </div>
              </div>
            )}
            <div className="ff-modal-buy">
              <div className="ff-stepper">
                <button onClick={() => setQty((q) => Math.max(1, q - 1))}><Minus size={16} /></button>
                <span>{qty}</span>
                <button onClick={() => setQty((q) => q + 1)}><Plus size={16} /></button>
              </div>
              <button className="ff-cta full" onClick={() => onAdd(qty, flavour)}
                disabled={p.outOfStock || (p.flavours?.length > 0 && !flavour)}>
                {p.outOfStock ? "Out of stock" : `Add to cart — ${INR(p.price * qty)}`}
              </button>
            </div>
          </div>
        </div>

        <div className="ff-reviews">
          <div className="ff-reviews-head">
            <h3>Reviews</h3>
            {!showForm && <button className="ff-mini" onClick={() => setShowForm(true)}>Write a review</button>}
          </div>
          {showForm && <ReviewForm productId={p.id} onDone={handleNewReview} onCancel={() => setShowForm(false)} />}
          {reviews === null && <p className="ff-empty">Loading…</p>}
          {reviews?.length === 0 && !showForm && <p className="ff-empty">No reviews yet — be the first.</p>}
          {reviews?.map((r) => (
            <div className="ff-review" key={r.id}>
              <div className="ff-review-top">
                <b>{r.customerName}</b>
                <Stars value={r.rating} />
              </div>
              {r.comment && <p>{r.comment}</p>}
              <span className="ff-review-date">{new Date(r.createdAt).toLocaleDateString("en-IN")}</span>
            </div>
          ))}
        </div>
      </div>
    </Overlay>
  );
}

function ReviewForm({ productId, onDone, onCancel }) {
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState("");
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState("");

  const submit = async () => {
    if (!name.trim()) return setErr("Enter your name.");
    if (phone.trim().length < 10) return setErr("Enter the phone number you ordered with.");
    setErr(""); setBusy(true);
    try {
      const r = await api.addReview(productId, {
        customerName: name.trim(), phone: phone.trim(), rating, comment: comment.trim(),
      });
      onDone(r);
    } catch (e) {
      const msg = e.message || "";
      if (msg.toLowerCase().includes("already reviewed")) setErr("You've already reviewed this product.");
      else if (msg.toLowerCase().includes("only customers")) setErr("Only customers who've ordered this product can review it.");
      else setErr(msg || "Couldn't post review");
    } finally { setBusy(false); }
  };

  return (
    <div className="ff-review-form">
      <Field label="Your name" value={name} onChange={(e) => setName(e.target.value)} placeholder="Priya" />
      <Field label="Phone number you ordered with" value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="98765 43210" />
      <label className="ff-field">
        <span>Rating</span>
        <span className="ff-star-pick">
          {[1, 2, 3, 4, 5].map((n) => (
            <span key={n} className={n <= rating ? "on" : ""} onClick={() => setRating(n)}>★</span>
          ))}
        </span>
      </label>
      <Field label="Comment (optional)" area value={comment} onChange={(e) => setComment(e.target.value)} placeholder="How was it?" />
      {err && <p className="ff-err">{err}</p>}
      <div className="ff-review-form-actions">
        <button className="ff-cta" disabled={busy} onClick={submit}>{busy ? "Posting…" : "Post review"}</button>
        <button className="ff-ghost" onClick={onCancel}>Cancel</button>
      </div>
    </div>
  );
}

function CartDrawer({ items, total, onClose, onQty, onCheckout }) {
  return (
    <Overlay onClose={onClose} align="right">
      <aside className="ff-drawer" onClick={(e) => e.stopPropagation()}>
        <div className="ff-drawer-head">
          <h2>Your cart</h2>
          <button className="ff-close static" onClick={onClose}><X size={18} /></button>
        </div>
        {items.length === 0 ? (
          <div className="ff-drawer-empty"><Package size={40} /><p>Cart's empty. Go add some fuel.</p></div>
        ) : (
          <>
            <div className="ff-drawer-items">
              {items.map((it) => (
                <div className="ff-line" key={it.id}>
                  <img src={it.imageUrl} alt="" />
                  <div className="ff-line-mid">
                    <p className="ff-line-name">{it.name}</p>
                    {it.flavour && <p className="ff-line-flavour">{it.flavour}</p>}
                    <p className="ff-line-price">{INR(it.price)}</p>
                    <div className="ff-stepper sm">
                      <button onClick={() => onQty(it.id, it.qty - 1)}><Minus size={14} /></button>
                      <span>{it.qty}</span>
                      <button onClick={() => onQty(it.id, it.qty + 1)}><Plus size={14} /></button>
                    </div>
                  </div>
                  <button className="ff-line-del" onClick={() => onQty(it.id, 0)}><Trash2 size={16} /></button>
                </div>
              ))}
            </div>
            <div className="ff-drawer-foot">
              <div className="ff-total"><span>Total</span><span>{INR(total)}</span></div>
              <button className="ff-cta full" onClick={onCheckout}>Checkout <ArrowRight size={16} /></button>
            </div>
          </>
        )}
      </aside>
    </Overlay>
  );
}

function Checkout({ items, total, config, onClose, onDone }) {
  const [f, setF] = useState({ customerName: "", phone: "", address: "", city: "", pincode: "", note: "" });
  const [state, setState] = useState("form");      // form | sending | done | error
  const [msg, setMsg] = useState("");
  const [coupon, setCoupon] = useState("");
  const [applied, setApplied] = useState(null);    // { code, discount, total }
  const [cpErr, setCpErr] = useState("");
  const [howOpen, setHowOpen] = useState(false);

  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const valid = f.customerName && f.phone.length >= 10 && f.address && f.city && f.pincode.length >= 5;
  const lines = () => items.map((it) => ({ productId: it.id, qty: it.qty, flavour: it.flavour || null }));
  const payable = applied ? applied.total : total;

  const applyCoupon = async () => {
    setCpErr("");
    try { setApplied(await api.validateCoupon(coupon, lines())); }
    catch (e) { setApplied(null); setCpErr(e.message || "Invalid coupon"); }
  };

  const placeCOD = async () => {
    setState("sending");
    try {
      await api.placeOrder({ ...f, paymentMethod: "COD", couponCode: applied?.code, items: lines() });
      setState("done");
    } catch (e) { setMsg(e.message); setState("error"); }
  };

  const payOnline = async () => {
    setState("sending");
    try {
      const po = await api.createPaymentOrder(lines(), applied?.code);
      const rzp = new window.Razorpay({
        key: po.keyId,
        amount: po.amount,
        currency: po.currency,
        name: BRAND,
        description: "Supplement order",
        order_id: po.razorpayOrderId,
        prefill: { name: f.customerName, contact: f.phone },
        theme: { color: "#FF5C1A" },
        modal: { ondismiss: () => setState("form") },
        handler: async (resp) => {
          try {
            await api.placeOrder({
              ...f,
              paymentMethod: "ONLINE",
              couponCode: applied?.code,
              razorpayOrderId: resp.razorpay_order_id,
              razorpayPaymentId: resp.razorpay_payment_id,
              razorpaySignature: resp.razorpay_signature,
              items: lines(),
            });
            setState("done");
          } catch (e) { setMsg(e.message); setState("error"); }
        },
      });
      rzp.on("payment.failed", (r) => { setMsg(r.error?.description || "Payment failed"); setState("error"); });
      rzp.open();
    } catch (e) { setMsg(e.message); setState("error"); }
  };

  const online = config?.razorpayEnabled;

  const waLink = () => {
    const num = config?.whatsappNumber;
    if (!num) return "";
    const lines_ = items.map((it) => `• ${it.qty} × ${it.name} — ${INR(it.price * it.qty)}`).join("\n");
    const text =
      `*New order — ${BRAND}*\n\n${lines_}\n` +
      (applied ? `Coupon ${applied.code}: −${INR(applied.discount)}\n` : "") +
      `*Total: ${INR(payable)}*\n\n` +
      `*Name*\n${f.customerName}\n\n*Phone*\n${f.phone}\n\n` +
      `*Deliver to*\n${f.address}\n${f.city} — ${f.pincode}` +
      (f.note ? `\n\n*Note*\n${f.note}` : "");
    return `https://wa.me/${num}?text=${encodeURIComponent(text)}`;
  };
  const showWaButton = !config?.whatsappAuto && Boolean(config?.whatsappNumber);

  return (
    <Overlay onClose={onClose}>
      <div className="ff-modal narrow" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onClose}><X size={18} /></button>
        {state === "done" ? (
          <div className="ff-done">
            <div className="ff-done-icon"><Check size={30} /></div>
            <h2>Order placed</h2>
            {showWaButton ? (
              <>
                <p>Thanks, {f.customerName.split(" ")[0]}! Send it on WhatsApp to confirm and pay via UPI — delivery follows right after.</p>
                <a className="ff-cta full" href={waLink()} target="_blank" rel="noreferrer">
                  <Send size={16} /> Send order on WhatsApp
                </a>
                <button className="ff-ghost center" onClick={onDone}>Skip — I'll message later</button>
              </>
            ) : (
              <>
                <p>Thanks, {f.customerName.split(" ")[0]}! Your order is in — the store will be in touch to confirm.</p>
                <button className="ff-cta full" onClick={onDone}>Keep shopping</button>
              </>
            )}
          </div>
        ) : (
          <>
            <h2 className="ff-co-title">Checkout</h2>
            <div className="ff-form">
              <Field label="Full name" value={f.customerName} onChange={set("customerName")} placeholder="Rahul Sharma" />
              <Field label="Phone (WhatsApp)" value={f.phone} onChange={set("phone")} placeholder="98765 43210" />
              <Field label="Delivery address" value={f.address} onChange={set("address")} placeholder="Flat / house, street, area" area />
              <div className="ff-form-row">
                <Field label="City" value={f.city} onChange={set("city")} placeholder="Hyderabad" />
                <Field label="Pincode" value={f.pincode} onChange={set("pincode")} placeholder="500001" />
              </div>
              <Field label="Note (optional)" value={f.note} onChange={set("note")} placeholder="Landmark, timing…" />
            </div>

            <div className="ff-coupon">
              <input value={coupon} placeholder="Coupon code"
                onChange={(e) => { setCoupon(e.target.value.toUpperCase()); setApplied(null); setCpErr(""); }}
                onKeyDown={(e) => e.key === "Enter" && coupon && applyCoupon()} />
              <button className="ff-mini" onClick={applyCoupon} disabled={!coupon}>Apply</button>
            </div>
            {cpErr && <p className="ff-err inset">{cpErr}</p>}
            {applied && <p className="ff-ok inset">{applied.code} applied — you saved {INR(applied.discount)}</p>}

            <div className="ff-total co"><span>Total</span><span>{INR(payable)}</span></div>
            {state === "error" && <p className="ff-err inset">{msg}</p>}

            {online ? (
              <>
                <button className="ff-cta full" disabled={!valid || state === "sending"} onClick={payOnline}>
                  <Send size={16} /> {state === "sending" ? "Please wait…" : `Pay ${INR(payable)} online`}
                </button>
                <button className="ff-ghost center" style={{ marginTop: 10 }}
                  disabled={!valid || state === "sending"} onClick={placeCOD}>
                  Pay on delivery instead
                </button>
              </>
            ) : (
              <button className="ff-cta full" disabled={!valid || state === "sending"} onClick={placeCOD}>
                <Send size={16} /> {state === "sending" ? "Placing…" : "Place order"}
              </button>
            )}
            <p className="ff-fineprint">
              Payment is by UPI on WhatsApp after you order.{" "}
              <button type="button" className="ff-link" onClick={() => setHowOpen(true)}>How it works</button>
            </p>
            {howOpen && (
              <div className="ff-how" onClick={() => setHowOpen(false)}>
                <p>1. Place your order here</p>
                <p>2. Send it on WhatsApp — we confirm &amp; you pay via UPI</p>
                <p>3. We send it by Rapido/Uber parcel — share the delivery OTP with the rider on arrival</p>
              </div>
            )}
          </>
        )}
      </div>
    </Overlay>
  );
}

function Field({ label, area, ...rest }) {
  return (
    <label className="ff-field">
      <span>{label}</span>
      {area ? <textarea rows={2} {...rest} /> : <input {...rest} />}
    </label>
  );
}

/* ---------------- OWNER DASHBOARD ---------------- */
function Admin({ onChanged }) {
  // With auth on, the Firebase token does the work and no key is needed.
  // With auth off, we fall back to the admin key for local development.
  const [key, setKey] = useState(sessionStorage.getItem("adminKey") || "");
  const [authed, setAuthed] = useState(authEnabled);
  const [tab, setTab] = useState("products");
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [coupons, setCoupons] = useState([]);
  const [editing, setEditing] = useState(null);
  const [editingCoupon, setEditingCoupon] = useState(null);
  const [orderFilter, setOrderFilter] = useState("NEW");
  const [stats, setStats] = useState(null);
  const [err, setErr] = useState("");
   const [forgot, setForgot] = useState(false);

  const loadAll = (k) => {
    api.listProducts().then(setProducts).catch(() => {});
    api.listOrders(k).then(setOrders).catch(() => {});
    api.listCoupons(k).then(setCoupons).catch(() => {});
    api.getStats(k).then(setStats).catch(() => {});
  };

  useEffect(() => { if (authEnabled) loadAll(undefined); }, []);

  const unlock = async () => {
    try {
      await api.listOrders(key);
      sessionStorage.setItem("adminKey", key);
      setAuthed(true); setErr("");
      loadAll(key);
    } catch { setErr("Wrong key or API unreachable."); }
  };

  const refresh = () => { api.listProducts().then(setProducts); onChanged?.(); };

  const saveProduct = async (prod) => {
    try {
      if (prod.id) await api.updateProduct(prod.id, prod, key);
      else await api.createProduct(prod, key);
      setEditing(null); refresh();
    } catch (e) { alert("Save failed: " + e.message); }
  };

  const removeProduct = async (id) => {
    if (!confirm("Delete this product?")) return;
    try { await api.deleteProduct(id, key); refresh(); } catch (e) { alert("Delete failed: " + e.message); }
  };

  const advanceOrder = async (o) => {
    const next = o.status === "NEW" ? "IN_PROGRESS" : "DELIVERED";
    try {
      await api.setOrderStatus(o.id, next, key);
      api.listOrders(key).then(setOrders);
    } catch (e) { alert("Update failed: " + e.message); }
  };

  const saveCoupon = async (c) => {
    try {
      const body = {
        ...c,
        value: Number(c.value) || 0,
        minOrder: Number(c.minOrder) || 0,
        maxDiscount: c.maxDiscount ? Number(c.maxDiscount) : null,
        usageLimit: c.usageLimit ? Number(c.usageLimit) : null,
      };
      if (c.id) await api.updateCoupon(c.id, body, key);
      else await api.createCoupon(body, key);
      setEditingCoupon(null);
      api.listCoupons(key).then(setCoupons);
      onChanged?.();
    } catch (e) { alert("Save failed: " + e.message); }
  };

  if (!authed) {
    return (
      <div className="ff-wrap">
        <div className="ff-gate">
          <Lock size={26} />
          <h2>Owner access</h2>
          <p>Enter your admin key to manage the store.</p>
          <input type="password" value={key} placeholder="Admin key"
            onChange={(e) => setKey(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && unlock()} />
          {err && <p className="ff-err">{err}</p>}
          <button className="ff-cta full" onClick={unlock}>Unlock</button>
          <p className="ff-fineprint">Set on the server via the <b>ADMIN_KEY</b> environment variable.</p>
          <button className="ff-ghost center" onClick={() => setForgot(true)}>Forgot password?</button>
          {forgot && <ForgotPassword onDone={() => setForgot(false)} />}
        </div>
      </div>
    );
  }

  return (
    <div className="ff-wrap">
      <div className="ff-admin-head">
        <h2>Dashboard</h2>
        <div className="ff-tabs">
          <button className={tab === "products" ? "on" : ""} onClick={() => setTab("products")}>Products</button>
          <button className={tab === "orders" ? "on" : ""}
            onClick={() => { setTab("orders"); api.listOrders(key).then(setOrders); api.getStats(key).then(setStats); }}>Orders</button>
          <button className={tab === "coupons" ? "on" : ""}
            onClick={() => { setTab("coupons"); api.listCoupons(key).then(setCoupons); api.getStats(key).then(setStats); onChanged?.(); }}>Coupons</button>
            <button className={tab === "settings" ? "on" : ""} onClick={() => setTab("settings")}>Settings</button>
        </div>
      </div>

      {stats && (
        <div className="ff-stats">
          <div className="ff-stat"><span>Today's sales</span><b>{INR(stats.todayTotal)}</b><em>{stats.todayOrders} order{stats.todayOrders === 1 ? "" : "s"}</em></div>
          <div className="ff-stat"><span>This month</span><b>{INR(stats.monthTotal)}</b><em>{stats.monthOrders} order{stats.monthOrders === 1 ? "" : "s"}</em></div>
        </div>
      )}

      {tab === "products" && (
        <>
          <button className="ff-cta" onClick={() => setEditing({
            id: "", name: "", category: "", price: "", imageUrl: "", shortDesc: "", longDesc: "", gallery: [],
          })}>
            <Plus size={16} /> Add product
          </button>
          <div className="ff-admin-list">
            {products.map((p) => (
              <div className="ff-admin-row" key={p.id}>
                <img src={p.imageUrl} alt="" />
                <div className="ff-admin-mid"><b>{p.name}</b><span>{p.category} · {INR(p.price)}</span></div>
                <button className="ff-icon" onClick={() => setEditing(p)}><Pencil size={16} /></button>
                <button className="ff-icon danger" onClick={() => removeProduct(p.id)}><Trash2 size={16} /></button>
              </div>
            ))}
            {products.length === 0 && <p className="ff-empty">No products yet.</p>}
          </div>
        </>
      )}

      {tab === "orders" && (
        <div className="ff-admin-list">
          <div className="ff-status-tabs">
            {[["NEW", "New"], ["IN_PROGRESS", "In progress"], ["DELIVERED", "Delivered"]].map(([val, label]) => {
              const count = orders.filter((o) => (o.status || "NEW") === val).length;
              return (
                <button key={val} className={orderFilter === val ? "on" : ""} onClick={() => setOrderFilter(val)}>
                  {label}{count > 0 ? ` (${count})` : ""}
                </button>
              );
            })}
          </div>
          {orders.filter((o) => (o.status || "NEW") === orderFilter).length === 0 &&
            <p className="ff-empty">No {orderFilter === "NEW" ? "new" : orderFilter === "IN_PROGRESS" ? "in-progress" : "delivered"} orders.</p>}
          {orders.filter((o) => (o.status || "NEW") === orderFilter).map((o) => (
            <div className="ff-order" key={o.id}>
              <div className="ff-order-top"><b>{o.customerName}</b><span>{INR(o.total)}</span></div>
              <p>{o.phone} · {new Date(o.createdAt).toLocaleString("en-IN")}</p>
              <p>{o.items.map((it) => `${it.qty}× ${it.productName}${it.flavour ? ` (${it.flavour})` : ""}`).join(", ")}</p>
              <p>{o.address}{o.city ? ", " + o.city : ""}{o.pincode ? " — " + o.pincode : ""}</p>
              {o.couponCode && <p>Coupon {o.couponCode} · −{INR(o.discount)}</p>}
              {o.note && <p>Note: {o.note}</p>}
              <p>{o.paid ? "💳 Paid online" : "🚚 Pay on delivery"} · {o.whatsappNotified ? "✓ WhatsApp sent" : "⚠ WhatsApp not sent"}</p>
              {(o.status || "NEW") !== "DELIVERED" && (
                <button className="ff-mini solid" onClick={() => advanceOrder(o)}>
                  {(o.status || "NEW") === "NEW" ? "Start preparing →" : "Mark delivered ✓"}
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      {tab === "coupons" && (
        <>
          <button className="ff-cta" onClick={() => setEditingCoupon({
            code: "", type: "PERCENT", value: "", minOrder: "", maxDiscount: "", usageLimit: "", active: true,
          })}>
            <Plus size={16} /> Add coupon
          </button>
          <div className="ff-admin-list">
            {coupons.map((c) => (
              <div className="ff-admin-row" key={c.id}>
                <div className="ff-admin-mid">
                  <b>{c.code}</b>
                  <span>
                    {c.type === "FLAT" ? `₹${c.value} off` : `${c.value}% off`}
                    {c.minOrder > 0 ? ` · min ₹${c.minOrder}` : ""}
                    {c.usageLimit ? ` · ${c.usedCount}/${c.usageLimit} used` : ` · ${c.usedCount} used`}
                    {c.active ? "" : " · inactive"}
                  </span>
                  {(() => {
                    const st = stats?.couponStats?.find((x) => x.code === (c.code || "").toUpperCase());
                    return st
                      ? <p className="ff-coupon-usage">{st.orders} order{st.orders === 1 ? "" : "s"} · {INR(st.revenue)} in sales</p>
                      : <p className="ff-coupon-usage">No orders yet</p>;
                  })()}
                </div>
                <button className="ff-icon" onClick={() => setEditingCoupon(c)}><Pencil size={16} /></button>
                <button className="ff-icon danger" onClick={async () => {
                  if (!confirm("Delete this coupon?")) return;
                  await api.deleteCoupon(c.id, key);
                  api.listCoupons(key).then(setCoupons);
                  onChanged?.();
                }}><Trash2 size={16} /></button>
              </div>
            ))}
            {coupons.length === 0 && <p className="ff-empty">No coupons yet.</p>}
          </div>
        </>
      )}
  {tab === "settings" && (
        <ChangePassword currentKeyStored={key} onChanged={(newKey) => {
          sessionStorage.setItem("adminKey", newKey);
          setKey(newKey);
        }} />
      )}
      {editing && <ProductEditor product={editing} onClose={() => setEditing(null)} onSave={saveProduct} />}
      {editingCoupon && <CouponEditor coupon={editingCoupon} onClose={() => setEditingCoupon(null)} onSave={saveCoupon} />}
    </div>
  );
}

function ProductEditor({ product, onClose, onSave }) {
  const [p, setP] = useState({ ...product, gallery: product.gallery || [] });
  const [uploading, setUploading] = useState(false);
  const [upErr, setUpErr] = useState("");
  const set = (k) => (e) => setP({ ...p, [k]: e.target.value });
  const valid = p.name && p.price && p.shortDesc;

  const pickFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUpErr(""); setUploading(true);
    try {
      const url = await uploadImage(file);
      setP((prev) => ({ ...prev, imageUrl: url }));
    } catch (err) { setUpErr(err.message); }
    finally { setUploading(false); }
  };

  return (
    <Overlay onClose={onClose}>
      <div className="ff-modal narrow" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onClose}><X size={18} /></button>
        <h2 className="ff-co-title">{product.id ? "Edit product" : "New product"}</h2>
        <div className="ff-form">
          <Field label="Product name" value={p.name} onChange={set("name")} placeholder="Whey Protein — Chocolate" />
          <div className="ff-form-row">
            <Field label="Category" value={p.category} onChange={set("category")} placeholder="Protein" />
            <Field label="Price (₹)" value={p.price} onChange={set("price")} placeholder="2499" />
            <Field label="Original price / MRP (₹, optional — shows struck-through with % off)"
              value={p.mrp ?? ""} onChange={set("mrp")} placeholder="4999" />
          </div>
          <Field label="Flavours (comma-separated, optional)"
            value={(p.flavours || []).join(", ")}
            onChange={(e) => setP({ ...p, flavours: e.target.value.split(",").map((s) => s.trim()).filter(Boolean) })}
            placeholder="Chocolate, Vanilla, Mango" />

          <label className="ff-field">
            <span>Product image</span>
            <div className="ff-img-upload">
              {p.imageUrl
                ? <img className="ff-img-preview" src={p.imageUrl} alt="" />
                : <div className="ff-img-preview empty"><ImageIcon size={22} /></div>}
              <div className="ff-img-actions">
                <label className="ff-upload-btn">
                  {uploading ? "Uploading…" : "Upload image"}
                  <input type="file" accept="image/*" hidden disabled={uploading} onChange={pickFile} />
                </label>
                <input className="ff-macro-in" value={p.imageUrl || ""}
                  placeholder="…or paste an image URL" onChange={set("imageUrl")} />
              </div>
            </div>
            {upErr && <span className="ff-err">{upErr}</span>}
          </label>

          <Field label="Short description (card)" value={p.shortDesc} onChange={set("shortDesc")} placeholder="24g protein per scoop." />
          <Field label="Full description" value={p.longDesc} onChange={set("longDesc")} area placeholder="What it is, who it's for…" />
          <label className="ff-check">
            <input type="checkbox" checked={p.outOfStock || false}
              onChange={(e) => setP({ ...p, outOfStock: e.target.checked })} />
            <span>Out of stock</span>
          </label>
        </div>
        <button className="ff-cta full" disabled={!valid}
          onClick={() => onSave({
            ...p,
            price: Number(p.price) || 0,
            mrp: p.mrp ? Number(p.mrp) : null,
            gallery: (p.gallery || []).map((x) => x.trim()).filter(Boolean),
            outOfStock: p.outOfStock || false,
            flavours: p.flavours || [],
          })}>
          Save product
        </button>
      </div>
    </Overlay>
  );
}

function CouponEditor({ coupon, onClose, onSave }) {
  const [c, setC] = useState({ ...coupon });
  const set = (k) => (e) => setC({ ...c, [k]: e.target.value });
  return (
    <Overlay onClose={onClose}>
      <div className="ff-modal narrow" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onClose}><X size={18} /></button>
        <h2 className="ff-co-title">{c.id ? "Edit coupon" : "New coupon"}</h2>
        <div className="ff-form">
          <Field label="Code" value={c.code} placeholder="GAINS10"
            onChange={(e) => setC({ ...c, code: e.target.value.toUpperCase() })} />
          <div className="ff-form-row">
            <label className="ff-field">
              <span>Type</span>
              <select className="ff-macro-in" value={c.type} onChange={set("type")}>
                <option value="PERCENT">% off</option>
                <option value="FLAT">₹ off</option>
              </select>
            </label>
            <Field label={c.type === "FLAT" ? "Amount (₹)" : "Percent (%)"} value={c.value}
              onChange={set("value")} placeholder="10" />
          </div>
          <div className="ff-form-row">
            <Field label="Min order (₹, optional)" value={c.minOrder ?? ""} onChange={set("minOrder")} placeholder="1000" />
            <Field label="Max discount (₹, optional)" value={c.maxDiscount ?? ""} onChange={set("maxDiscount")} placeholder="500" />
          </div>
          <Field label="Usage limit (optional)" value={c.usageLimit ?? ""} onChange={set("usageLimit")} placeholder="100" />
          <label className="ff-check">
            <input type="checkbox" checked={c.active} onChange={(e) => setC({ ...c, active: e.target.checked })} />
            <span>Active</span>
          </label>
          <label className="ff-check">
            <input type="checkbox" checked={c.showOnBanner !== false}
              onChange={(e) => setC({ ...c, showOnBanner: e.target.checked })} />
            <span>Show on storefront banner</span>
          </label>
        </div>
        <button className="ff-cta full" disabled={!c.code || !c.value} onClick={() => onSave(c)}>
          Save coupon
        </button>
      </div>
    </Overlay>
  );
}
function ForgotPassword({ onDone }) {
  const [step, setStep] = useState("send");   // send | code | done
  const [code, setCode] = useState("");
  const [next, setNext] = useState("");
  const [confirm, setConfirm] = useState("");
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState("");

  const sendCode = async () => {
    setErr(""); setBusy(true);
    try { await api.forgotPassword(); setStep("code"); }
    catch (e) { setErr(e.message || "Couldn't send the code"); }
    finally { setBusy(false); }
  };

  const doReset = async () => {
    setErr("");
    if (next.trim().length < 8) return setErr("New password must be at least 8 characters.");
    if (next !== confirm) return setErr("Passwords don't match.");
    setBusy(true);
    try { await api.resetPassword(code.trim(), next.trim()); setStep("done"); }
    catch (e) { setErr(e.message || "Reset failed"); }
    finally { setBusy(false); }
  };

  return (
    <div className="ff-overlay" onClick={onDone}>
      <div className="ff-modal narrow" onClick={(e) => e.stopPropagation()}>
        <button className="ff-close" onClick={onDone}><X size={18} /></button>
        <h2 className="ff-co-title">Reset password</h2>
        <div className="ff-form">
          {step === "send" && (
            <>
              <p className="ff-fineprint" style={{ marginTop: 0 }}>
                A 6-digit code will be emailed to the store's registered email address.
              </p>
              {err && <p className="ff-err">{err}</p>}
              <button className="ff-cta full" disabled={busy} onClick={sendCode}>
                {busy ? "Sending…" : "Email me a code"}
              </button>
            </>
          )}
          {step === "code" && (
            <>
              <Field label="6-digit code from the email" value={code}
                onChange={(e) => setCode(e.target.value)} placeholder="123456" />
              <Field label="New password (min 8 characters)" type="password" value={next}
                onChange={(e) => setNext(e.target.value)} />
              <Field label="Confirm new password" type="password" value={confirm}
                onChange={(e) => setConfirm(e.target.value)} />
              {err && <p className="ff-err">{err}</p>}
              <button className="ff-cta full" disabled={busy || !code || !next || !confirm} onClick={doReset}>
                {busy ? "Resetting…" : "Set new password"}
              </button>
            </>
          )}
          {step === "done" && (
            <>
              <p className="ff-ok">Password reset. Sign in with the new one.</p>
              <button className="ff-cta full" onClick={onDone}>Back to sign in</button>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
function ChangePassword({ currentKeyStored, onChanged }) {
  const [current, setCurrent] = useState("");
  const [next, setNext] = useState("");
  const [confirm, setConfirm] = useState("");
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState(null);

  const submit = async () => {
    setMsg(null);
    if (next.trim().length < 8) return setMsg({ ok: false, text: "New password must be at least 8 characters." });
    if (next !== confirm) return setMsg({ ok: false, text: "New passwords don't match." });
    setBusy(true);
    try {
      await api.changeAdminKey(current, next.trim());
      onChanged(next.trim());
      setCurrent(""); setNext(""); setConfirm("");
      setMsg({ ok: true, text: "Password changed. Use the new one from now on — everywhere." });
    } catch (e) {
      setMsg({ ok: false, text: e.message || "Change failed" });
    } finally { setBusy(false); }
  };

  return (
    <div className="ff-settings-card">
      <h3>Change dashboard password</h3>
      <p className="ff-fineprint" style={{ margin: "0 0 14px" }}>
        This is the password used to open this dashboard. Keep it safe — anyone with it can manage the store.
      </p>
      <div className="ff-form" style={{ maxWidth: 380 }}>
        <Field label="Current password" type="password" value={current} onChange={(e) => setCurrent(e.target.value)} />
        <Field label="New password (min 8 characters)" type="password" value={next} onChange={(e) => setNext(e.target.value)} />
        <Field label="Confirm new password" type="password" value={confirm} onChange={(e) => setConfirm(e.target.value)} />
      </div>
      {msg && <p className={msg.ok ? "ff-ok" : "ff-err"} style={{ marginTop: 10 }}>{msg.text}</p>}
      <button className="ff-cta" style={{ marginTop: 14 }} disabled={busy || !current || !next || !confirm} onClick={submit}>
        {busy ? "Changing…" : "Change password"}
      </button>
    </div>
  );
}
function Overlay({ children, onClose, align }) {
  useEffect(() => {
    const h = (e) => e.key === "Escape" && onClose();
    document.addEventListener("keydown", h);
    return () => document.removeEventListener("keydown", h);
  }, [onClose]);
  return <div className={"ff-overlay" + (align === "right" ? " right" : "")} onClick={onClose}>{children}</div>;
}
