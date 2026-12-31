import { initializeApp } from "https://www.gstatic.com/firebasejs/11.1.0/firebase-app.js";
import {
  getAuth,
  createUserWithEmailAndPassword,
  signInWithEmailAndPassword,
  sendPasswordResetEmail,
  sendEmailVerification,
  updateProfile,
  setPersistence,
  browserLocalPersistence,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  addDoc,
  deleteDoc,
  deleteField,
  query,
  where,
  onSnapshot,
  serverTimestamp,
  writeBatch,
} from "https://www.gstatic.com/firebasejs/11.1.0/firebase-firestore.js";
import {
  OFFICIAL_INFO,
  OFFICIAL_VISION_POINTS,
  OFFICIAL_ORGANS,
  OFFICIAL_BOARD_ROLES,
  KEY_FIGURES,
  STATUTES_ARTICLES,
  BYLAWS_ARTICLES,
  SANCTIONS_TABLE,
} from "./statuts.js?v=20261229i";

// Exact same Firebase project & named Firestore database as the Android application
const FIREBASE_CONFIG = {
  apiKey: "AIzaSyBuuxG2fgjsPteEAoKBxNjyhW4Ftwa4c7Y",
  authDomain: "gen-lang-client-0832174179.firebaseapp.com",
  projectId: "gen-lang-client-0832174179",
  storageBucket: "gen-lang-client-0832174179.firebasestorage.app",
  messagingSenderId: "819568073833",
};
const DATABASE_ID = "ai-studio-android-jcbbondo-56ced4c3-d3fa-48c0-bc26-5a88843e9a8f";
const ADMIN_EMAIL = "ctechnumeriquevision@gmail.com";

const MONTHS_FR = [
  "Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
  "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre",
];

const PROJECT_CATEGORIES = [
  ["EDUCATION", "Éducation & formation"],
  ["ENVIRONNEMENT", "Environnement & assainissement"],
  ["ENTREPRENEURIAT", "Entrepreneuriat"],
  ["AGRICULTURE", "Agriculture"],
  ["CULTURE_SPORT", "Culture & sport"],
  ["NUMERIQUE", "Innovation numérique"],
  ["COMMUNAUTAIRE", "Développement communautaire"],
];

const PROJECT_STATUSES = [
  ["BROUILLON", "Brouillon"],
  ["SOUMIS", "Soumis"],
  ["EN_EXAMEN", "En examen"],
  ["APPROUVE", "Approuvé"],
  ["EN_COURS", "En cours"],
  ["TERMINE", "Terminé"],
  ["REJETE", "Refusé"],
];

const ASSETS = document.body.dataset.assets || "./assets";

const JCB_ROLES = [
  ["MEMBER", "Membre"],
  ["SECTION_LEADER", "Responsable de section"],
  ["COMMUNICATION_OFFICER", "Chargé de Communication"],
  ["ADVISOR", "Conseiller"],
  ["CONTROL_COMMITTEE", "Comité de Contrôle"],
  ["STATUTORY_AUDITOR", "Commissaire aux Comptes"],
  ["DEPUTY_TREASURER", "Trésorier Général Adjoint"],
  ["TREASURER", "Trésorier Général"],
  ["DEPUTY_SECRETARY_GENERAL", "Secrétaire Général Adjoint"],
  ["SECRETARY_GENERAL", "Secrétaire Général"],
  ["VICE_PRESIDENT", "Vice-Président (Adjoint)"],
  ["PRESIDENT", "Président"],
  ["SUPER_ADMIN", "Super Admin"],
];

const NEWS_CATEGORIES = [
  ["ANNONCE", "Annonce"],
  ["COMMUNIQUE", "Communiqué"],
  ["CONVOCATION", "Convocation"],
  ["ACTUALITE", "Actualité"],
  ["RAPPORT", "Rapport"],
];

const NEWS_STATUS_META = {
  PENDING: { label: "En attente (SG)", cls: "warn" },
  PUBLISHED: { label: "Publiée", cls: "" },
  FLAGGED: { label: "Signalée", cls: "warn" },
  REJECTED: { label: "Refusée", cls: "err" },
};

const MEMBER_STATUSES = [
  ["PENDING", "En attente"],
  ["ACTIVE", "Actif"],
  ["REJECTED", "Refusé"],
  ["SUSPENDED", "Suspendu"],
  ["DISABLED", "Désactivé"],
];

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, DATABASE_ID);

// Keep session persistent across reloads on the web portal
setPersistence(auth, browserLocalPersistence).catch(() => {});

// State
const state = {
  tab: "home",
  hubSub: "news",
  adminSub: "overview",
  authMode: "register",
  projectCategory: "",
  memberSearch: "",
  authError: "",
  authSuccess: "",
  authBusy: false,
  syncStatus: "connecting",
  user: null,
  isAdmin: false,
  profile: null,
  branding: null,
  publicStats: null,
  sections: [],
  board: [],
  news: [],
  activities: [],
  documents: [],
  projects: [],
  contributions: [],
  notifications: [],
  readNotifIds: new Set(),
  allUsers: [],
  requests: [],
  auditLogs: [],
  pendingLogoDataUrl: null,
  pendingNewsImageUrl: null,
  editingNewsId: null,
  editingSectionId: null,
  presidentMessage: null,
  presidentExpanded: false,
  pendingPresidentPhotoUrl: null,
  removePresidentPhoto: false,
  siteBanners: {
    hero_banner: null,
    identity_banner: null,
    projects_banner: null,
  },
  pendingBannerPhotos: {},
  removeBannerPhoto: {},
  selectedProjectId: null,
  projectComments: [],
  privateUnsubs: [],
  privModUnsubs: [],
  privModTier: null,
  newsUnsubs: [],
  newsTier: null,
  projectsUnsubs: [],
  projectsTier: null,
  commentUnsub: null,
  lastLogoKey: null,
  deferredInstallPrompt: null,
  tickerIndex: 0,
  tickerPaused: false,
  tickerKey: "",
  appUpdate: null,
  githubVersion: null,
  notifPaused: localStorage.getItem("jcb_notif_paused") === "1",
  notifPerm: (typeof window !== "undefined" && "Notification" in window) ? Notification.permission : "unsupported",
};

// JCB Web Notifications + 20-minute Unread Announcement Reminder Engine
const REMINDER_INTERVAL_MS = 20 * 60 * 1000;
const SEEN_NEWS_STORAGE_KEY = "jcb_seen_news_ids";
const REMINDED_AT_STORAGE_KEY = "jcb_news_reminded_at";
const NOTIF_SENT_STORAGE_KEY = "jcb_notif_notified_ids";

function loadJsonStorage(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function saveJsonStorage(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {}
}

function getSeenNewsSet() {
  return new Set(loadJsonStorage(SEEN_NEWS_STORAGE_KEY, []));
}

function isNewsSeen(newsId) {
  return Boolean(newsId && getSeenNewsSet().has(newsId));
}

function markNewsSeen(newsId) {
  if (!newsId) return;
  const set = getSeenNewsSet();
  if (!set.has(newsId)) {
    set.add(newsId);
    saveJsonStorage(SEEN_NEWS_STORAGE_KEY, Array.from(set).slice(-300));
  }
  const map = loadJsonStorage(REMINDED_AT_STORAGE_KEY, {});
  if (map[newsId]) {
    delete map[newsId];
    saveJsonStorage(REMINDED_AT_STORAGE_KEY, map);
  }
}

function markAllNewsSeen() {
  const set = getSeenNewsSet();
  state.news.filter((n) => getNewsStatus(n) === "PUBLISHED").forEach((n) => set.add(n.id));
  saveJsonStorage(SEEN_NEWS_STORAGE_KEY, Array.from(set).slice(-300));
  saveJsonStorage(REMINDED_AT_STORAGE_KEY, {});
  render();
  showToast("Toutes les annonces ont été marquées comme vues.");
}

function getUnseenPublishedNews() {
  const seen = getSeenNewsSet();
  return state.news.filter((n) => getNewsStatus(n) === "PUBLISHED" && !seen.has(n.id));
}

function getNotificationLogoUrl() {
  const raw = state.branding?.logoDataUrl;
  if (isSafeLogoUrl(raw)) return raw;
  try {
    return new URL(`${ASSETS}/icon-192.png`, window.location.href).href;
  } catch {
    return `${ASSETS}/icon-192.png`;
  }
}

function getNotificationBadgeUrl() {
  try {
    return new URL(`${ASSETS}/icon-192.png`, window.location.href).href;
  } catch {
    return `${ASSETS}/icon-192.png`;
  }
}

async function showJcbWebNotification(title, body, { newsId = "", tag = "jcb-alert", image = "" } = {}) {
  if (typeof window === "undefined" || !("Notification" in window)) return false;
  state.notifPerm = Notification.permission;
  if (Notification.permission !== "granted") return false;
  const fullTitle = title.startsWith("JCB") ? title : `JCB • ${title}`;
  const icon = getNotificationLogoUrl();
  const badge = getNotificationBadgeUrl();
  const options = {
    body: String(body || "").slice(0, 220),
    icon,
    badge,
    tag,
    renotify: true,
    data: { newsId },
  };
  if (isSafeLogoUrl(image)) options.image = image;
  try {
    if ("serviceWorker" in navigator) {
      const reg = await Promise.race([
        navigator.serviceWorker.ready,
        new Promise((resolve) => setTimeout(() => resolve(null), 900)),
      ]);
      if (reg && typeof reg.showNotification === "function") {
        await reg.showNotification(fullTitle, options);
        return true;
      }
    }
  } catch {}
  try {
    const n = new Notification(fullTitle, options);
    n.onclick = () => {
      window.focus();
      if (newsId) {
        const found = state.news.find((x) => x.id === newsId);
        if (found) openNewsDetailModal(found);
      }
      n.close();
    };
    return true;
  } catch {
    return false;
  }
}

async function requestWebNotificationPermission() {
  if (typeof window === "undefined" || !("Notification" in window)) {
    showToast("Votre navigateur ne prend pas en charge les notifications.");
    return;
  }
  try {
    const res = await Notification.requestPermission();
    state.notifPerm = res;
    if (res === "granted") {
      state.notifPaused = false;
      localStorage.setItem("jcb_notif_paused", "0");
      showToast("Notifications JCB activées (rappel auto toutes les 20 min) !");
      await showJcbWebNotification(
        "Notifications JCB activées",
        "Vous recevrez les annonces JCB avec un rappel automatique toutes les 20 minutes tant qu'elles ne sont pas vues.",
        { tag: "jcb-welcome" }
      );
      await dispatchUnseenNewsReminders(true);
    } else if (res === "denied") {
      showToast("Notifications bloquées dans les paramètres du navigateur.");
    }
    render();
  } catch (err) {
    console.warn("Notification permission error:", err);
  }
}

async function dispatchUnseenNewsReminders(includeFirstTime = true) {
  if (state.notifPaused || typeof window === "undefined" || !("Notification" in window)) return;
  state.notifPerm = Notification.permission;
  if (Notification.permission !== "granted") return;
  const unseen = getUnseenPublishedNews();
  if (unseen.length === 0) return;

  const map = loadJsonStorage(REMINDED_AT_STORAGE_KEY, {});
  const now = Date.now();
  let dispatched = 0;

  for (const item of unseen) {
    const lastTs = Number(map[item.id] || 0);
    const isFirst = lastTs === 0;
    const dueForReminder = !isFirst && (now - lastTs >= REMINDER_INTERVAL_MS);
    if ((isFirst && includeFirstTime) || dueForReminder) {
      if (dispatched < 2) {
        const prefix = isFirst ? "Nouvelle annonce" : "Rappel (non vue)";
        const ok = await showJcbWebNotification(
          `${prefix} : ${item.title || "Communication officielle"}`,
          item.summary || item.content || "Appuyez pour lire l'annonce officielle de la JCB.",
          {
            newsId: item.id,
            tag: `jcb-news-${item.id}`,
            image: isSafeLogoUrl(item.imageDataUrl) ? item.imageDataUrl : "",
          }
        );
        if (ok) dispatched += 1;
      }
      map[item.id] = now;
    }
  }
  saveJsonStorage(REMINDED_AT_STORAGE_KEY, map);
}

async function dispatchNewMemberNotifications() {
  if (state.notifPaused || !state.user || typeof window === "undefined" || !("Notification" in window)) return;
  if (Notification.permission !== "granted") return;
  const sent = new Set(loadJsonStorage(NOTIF_SENT_STORAGE_KEY, []));
  const mine = state.notifications.filter((n) =>
    (n.targetUserId === "ALL" || n.targetUserId === state.user?.uid) &&
    !state.readNotifIds.has(n.id) &&
    !sent.has(n.id)
  );
  if (mine.length === 0) return;
  for (const n of mine.slice(0, 2)) {
    await showJcbWebNotification(n.title || "Information officielle", n.message || "", {
      tag: `jcb-notif-${n.id}`,
    });
  }
  mine.forEach((n) => sent.add(n.id));
  saveJsonStorage(NOTIF_SENT_STORAGE_KEY, Array.from(sent).slice(-200));
}

// Helpers
function esc(v) {
  return String(v ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function isSafeLogoUrl(url) {
  if (!url || typeof url !== "string") return false;
  return (
    /^data:image\/(png|jpeg|jpg|webp);base64,[A-Za-z0-9+/=]+$/.test(url) ||
    url.startsWith("https://")
  );
}

function defaultEmblemSvg() {
  return `<svg viewBox="0 0 120 120" xmlns="http://www.w3.org/2000/svg" aria-label="Emblème JCB">
    <circle cx="60" cy="60" r="58" fill="#0D5736"/>
    <circle cx="60" cy="60" r="50" fill="none" stroke="#D9A419" stroke-width="4"/>
    <path d="M60 26 C44 46, 36 62, 60 88 C84 62, 76 46, 60 26 Z" fill="#FFFFFF" opacity="0.92"/>
    <path d="M60 36 L60 80" stroke="#0D5736" stroke-width="4" stroke-linecap="round"/>
    <circle cx="60" cy="30" r="6" fill="#D9A419"/>
    <text x="60" y="103" font-size="13" font-weight="700" text-anchor="middle" fill="#D9A419" font-family="sans-serif">JCB</text>
  </svg>`;
}

function renderLogoInto(container, overrideUrl = null, animate = false) {
  if (!container) return;
  const raw = overrideUrl !== null ? overrideUrl : state.branding?.logoDataUrl;
  const url = isSafeLogoUrl(raw) ? raw : `${ASSETS}/img_jcb_emblem.jpg`;
  const animClass = animate ? "logo-animate" : "";
  container.innerHTML = `<img src="${esc(url)}" alt="Logo JCB Bondoukou" class="${animClass}" />`;
  const img = container.querySelector("img");
  if (img) {
    img.addEventListener("error", () => {
      container.innerHTML = `<div class="${animClass}" style="width:100%;height:100%">${defaultEmblemSvg()}</div>`;
    }, { once: true });
  }
}

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), 3400);
}

// Theme toggle
const savedTheme = localStorage.getItem("jcb_theme") ||
  (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
document.documentElement.setAttribute("data-theme", savedTheme);

function updateThemeButton() {
  const dark = document.documentElement.getAttribute("data-theme") === "dark";
  document.getElementById("themeToggleBtn").textContent = dark ? "☀️" : "🌙";
}
updateThemeButton();

document.getElementById("themeToggleBtn").addEventListener("click", () => {
  const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem("jcb_theme", next);
  updateThemeButton();
});

// Public live listeners (safe unauthenticated single-doc reads)
onSnapshot(doc(db, "public_config", "branding"), (snap) => {
  state.syncStatus = "live";
  state.branding = snap.exists() ? snap.data() : null;
  const key = `${state.branding?.logoVersion ?? 0}:${(state.branding?.logoDataUrl ?? "").slice(0, 32)}`;
  const changed = state.lastLogoKey !== null && state.lastLogoKey !== key;
  state.lastLogoKey = key;
  renderLogoInto(document.getElementById("headerLogoRing"), null, changed);
  syncDynamicIcons();
  if (state.tab === "admin" || state.tab === "profile" || state.tab === "home") render();
}, (err) => {
  state.syncStatus = "error";
  console.warn("Branding listener error:", err);
  if (state.tab === "home") render();
});

onSnapshot(doc(db, "public_stats", "summary"), (snap) => {
  state.syncStatus = "live";
  state.publicStats = snap.exists() ? snap.data() : null;
  if (state.tab === "home") render();
}, (err) => {
  console.warn("Public stats listener error:", err);
});

onSnapshot(doc(db, "public_config", "president_message"), (snap) => {
  state.presidentMessage = snap.exists() ? snap.data() : null;
  if (state.tab === "home" || state.tab === "admin") render();
}, () => {});

["hero_banner", "identity_banner", "projects_banner"].forEach((bannerId) => {
  onSnapshot(doc(db, "public_config", bannerId), (snap) => {
    state.siteBanners[bannerId] = snap.exists() ? snap.data() : null;
    if (["home", "about", "admin"].includes(state.tab)) render();
  }, () => {});
});

const DEFAULT_APK_URL = "https://github.com/ctechnumeriquevision-hub/JCB_Jeunesse-Consciente-Ce-Bondoukou/releases/latest/download/JCB-Bondoukou.apk";

function getApkDownloadInfo() {
  const activeUpd = state.appUpdate || state.githubVersion;
  const url = activeUpd?.apkUrl && String(activeUpd.apkUrl).startsWith("https://")
    ? activeUpd.apkUrl
    : DEFAULT_APK_URL;
  const versionName = activeUpd?.versionName ? String(activeUpd.versionName).trim() : "";
  const vLabel = versionName ? `v${versionName}` : "";
  return { url, versionName, vLabel };
}

function renderApkDownloadCardHtml() {
  const { url, vLabel } = getApkDownloadInfo();
  return `
    <section class="card apk-card stack">
      <div class="row-between">
        <div>
          <span class="eyebrow">Application mobile officielle</span>
          <h3>Télécharger l'application Android (APK)</h3>
        </div>
        ${vLabel ? `<span class="badge gold">${esc(vLabel)}</span>` : `<span class="badge gold">Android</span>`}
      </div>
      <p class="muted">Installez l'application native JCB Bondoukou directement sur votre téléphone Android pour recevoir les actualités, gérer vos cotisations et afficher votre carte QR.</p>
      <div style="display:flex;gap:10px;flex-wrap:wrap;align-items:center;">
        <a class="btn btn-primary" href="${esc(url)}" target="_blank" rel="noopener" style="text-decoration:none;">
          📲 Télécharger l'APK Android${vLabel ? ` (${esc(vLabel)})` : ""}
        </a>
      </div>
    </section>
  `;
}

onSnapshot(doc(db, "public_config", "app_update"), (snap) => {
  state.appUpdate = snap.exists() ? snap.data() : null;
  syncFooter();
  if (["home", "profile", "admin"].includes(state.tab)) render();
}, (err) => {
  console.warn("App update listener error:", err);
});

(async () => {
  try {
    const versionUrl = document.body.dataset.assets === "./assets" ? "../version.json" : "./version.json";
    const resp = await fetch(`${versionUrl}?t=${Date.now()}`);
    if (resp.ok) {
      state.githubVersion = await resp.json();
      syncFooter();
      if (["home", "profile", "admin"].includes(state.tab)) render();
    }
  } catch {}
})();

function onDbError(label) {
  return (err) => {
    console.warn(`Firestore error (${label}):`, err);
    if (err?.code === "permission-denied") {
      showToast(`Accès refusé par les règles (${label}). Vérifiez votre session et la validation de votre e-mail.`);
    } else if (err?.code === "unavailable") {
      state.syncStatus = "error";
      showToast("Connexion à la base de données interrompue.");
    }
  };
}

function canModerateNews() {
  if (state.isAdmin) return true;
  if (!state.profile || state.profile.status !== "ACTIVE") return false;
  return ["SECRETARY_GENERAL", "DEPUTY_SECRETARY_GENERAL", "PRESIDENT", "SUPER_ADMIN"].includes(state.profile.role);
}

function canAccessConsole() {
  return Boolean(state.isAdmin || canModerateNews());
}

function isCommOfficer() {
  if (!state.profile || state.profile.status !== "ACTIVE") return false;
  return state.profile.role === "COMMUNICATION_OFFICER";
}

function isExecutiveBoard() {
  if (state.isAdmin) return true;
  if (!state.profile || state.profile.status !== "ACTIVE") return false;
  return [
    "PRESIDENT",
    "VICE_PRESIDENT",
    "SECRETARY_GENERAL",
    "DEPUTY_SECRETARY_GENERAL",
    "TREASURER",
    "DEPUTY_TREASURER",
    "CONTROL_COMMITTEE",
    "STATUTORY_AUDITOR",
    "ADVISOR",
    "SUPER_ADMIN",
  ].includes(state.profile.role);
}

function hasAssignedRole() {
  if (state.isAdmin) return true;
  if (!state.profile || state.profile.status !== "ACTIVE") return false;
  return Boolean(state.profile.role && state.profile.role !== "MEMBER");
}

function syncDynamicIcons() {
  const raw = state.branding?.logoDataUrl;
  const fallbackIcon = `${ASSETS}/icon-192.png`;
  const fallbackFav32 = `${ASSETS}/favicon-32.png`;
  const fallbackApple = `${ASSETS}/apple-touch-icon.png`;
  const isCustom = isSafeLogoUrl(raw);
  document.querySelectorAll('link[rel="icon"], link[rel="shortcut icon"]').forEach((link) => {
    if (isCustom) {
      link.href = raw;
      if (raw.startsWith("data:image/jpeg")) link.type = "image/jpeg";
      else if (raw.startsWith("data:image/webp")) link.type = "image/webp";
      else if (raw.startsWith("data:image/png")) link.type = "image/png";
    } else if (link.getAttribute("sizes") === "32x32" || link.getAttribute("sizes") === "16x16") {
      link.href = fallbackFav32;
      link.type = "image/png";
    } else {
      link.href = fallbackIcon;
      link.type = "image/png";
    }
  });
  const apple = document.querySelector('link[rel="apple-touch-icon"]');
  if (apple) apple.href = isCustom ? raw : fallbackApple;
}

function getTickerItems() {
  return state.news.filter((n) => getNewsStatus(n) === "PUBLISHED");
}

function renderTickerSlide(direction = "next") {
  const bar = document.getElementById("announcementSlideBar");
  if (!bar) return;
  const items = getTickerItems();
  if (items.length === 0) {
    bar.classList.add("hidden");
    return;
  }
  bar.classList.remove("hidden");
  state.tickerIndex = ((state.tickerIndex % items.length) + items.length) % items.length;
  const item = items[state.tickerIndex];
  const badge = document.getElementById("tickerBadge");
  const text = document.getElementById("tickerText");
  const counter = document.getElementById("tickerCounter");
  const controls = document.getElementById("tickerControls");
  if (badge) badge.textContent = item.pinned ? "À LA UNE" : (item.category || "ANNONCE");
  if (text) {
    text.textContent = item.title || "";
    text.classList.remove("slide-next", "slide-prev");
    void text.offsetWidth;
    text.classList.add(direction === "prev" ? "slide-prev" : "slide-next");
  }
  if (counter) {
    counter.textContent = `${state.tickerIndex + 1}/${items.length}`;
    counter.classList.toggle("hidden", items.length <= 1);
  }
  if (controls) {
    controls.classList.toggle("hidden", items.length <= 1);
  }
}

function syncAnnouncementBar() {
  const items = getTickerItems();
  const key = items.map((x) => `${x.id}:${x.title}:${x.pinned ? 1 : 0}`).join("|");
  if (key === state.tickerKey) return;
  state.tickerKey = key;
  if (state.tickerIndex >= items.length) state.tickerIndex = 0;
  renderTickerSlide("next");
}

function syncNavVisibility() {
  const full = hasAssignedRole();
  const restricted = new Set(["hub", "projects"]);
  if (!full && restricted.has(state.tab)) {
    state.tab = "home";
  }
  document.querySelectorAll("#desktopNav [data-tab]").forEach((btn) => {
    const t = btn.dataset.tab;
    const hide = restricted.has(t) && !full;
    btn.classList.toggle("hidden", hide);
    btn.classList.toggle("active", t === state.tab);
  });
  document.querySelectorAll("#bottomNav [data-tab]").forEach((btn) => {
    const t = btn.dataset.tab;
    const hide = (restricted.has(t) && !full) || (t === "about" && full);
    btn.classList.toggle("hidden", hide);
    btn.classList.toggle("active", t === state.tab);
  });
  const bottomNav = document.getElementById("bottomNav");
  if (bottomNav) {
    bottomNav.dataset.cols = full ? "5" : "4";
  }
  syncFooter();
  syncAnnouncementBar();
}

function syncFooter() {
  const footer = document.getElementById("siteFooter");
  if (!footer) return;
  const full = hasAssignedRole();
  footer.querySelectorAll("[data-footer-restricted]").forEach((el) => {
    el.classList.toggle("hidden", !full);
  });
  const logoEl = document.getElementById("footerLogoRing");
  if (logoEl && !logoEl.dataset.rendered) {
    renderLogoInto(logoEl, null, false);
    logoEl.dataset.rendered = "1";
  } else if (logoEl && state.lastLogoKey) {
    renderLogoInto(logoEl, null, false);
  }
  const installBtn = document.getElementById("pwaInstallBtn");
  if (installBtn) {
    installBtn.classList.toggle("hidden", !state.deferredInstallPrompt);
  }
  const apkLink = document.getElementById("footerApkLink");
  if (apkLink) {
    const { url, vLabel } = getApkDownloadInfo();
    apkLink.href = url;
    apkLink.textContent = `Télécharger l'APK Android${vLabel ? ` (${vLabel})` : ""}`;
  }
}

function getNewsStatus(item) {
  return item?.status || "PUBLISHED";
}

function sortNewsList(items) {
  return [...items].sort((a, b) => {
    const pinDiff = (b.pinned ? 1 : 0) - (a.pinned ? 1 : 0);
    if (pinDiff !== 0) return pinDiff;
    const ta = a.createdAt?.toMillis ? a.createdAt.toMillis() : 0;
    const tb = b.createdAt?.toMillis ? b.createdAt.toMillis() : 0;
    return tb - ta;
  });
}

function currentNewsTier() {
  if (!state.user) return "public";
  if (canModerateNews()) return "sg";
  if (isCommOfficer()) return "comm";
  return "member";
}

function clearNewsListeners() {
  state.newsUnsubs.forEach((u) => u());
  state.newsUnsubs = [];
}

function attachNewsListeners(force = false) {
  const tier = currentNewsTier();
  if (!force && state.newsTier === tier && state.newsUnsubs.length > 0) return;
  state.newsTier = tier;
  clearNewsListeners();
  const track = (u) => state.newsUnsubs.push(u);

  if (tier === "sg") {
    track(onSnapshot(collection(db, "news"), (s) => {
      state.news = sortNewsList(s.docs.map((d) => ({ id: d.id, ...d.data() })));
      render();
      setTimeout(() => dispatchUnseenNewsReminders(true), 200);
    }, onDbError("actualités")));
  } else if (tier === "comm" && state.user) {
    let pub = [];
    let own = [];
    const mergeNews = () => {
      const m = new Map();
      [...pub, ...own].forEach((n) => m.set(n.id, n));
      state.news = sortNewsList(Array.from(m.values()));
      render();
      setTimeout(() => dispatchUnseenNewsReminders(true), 200);
    };
    track(onSnapshot(query(collection(db, "news"), where("status", "==", "PUBLISHED")), (s) => {
      pub = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      mergeNews();
    }, onDbError("actualités publiées")));
    track(onSnapshot(query(collection(db, "news"), where("authorId", "==", state.user.uid)), (s) => {
      own = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      mergeNews();
    }, onDbError("mes annonces")));
  } else {
    track(onSnapshot(query(collection(db, "news"), where("status", "==", "PUBLISHED")), (s) => {
      state.news = sortNewsList(s.docs.map((d) => ({ id: d.id, ...d.data() })));
      render();
      setTimeout(() => dispatchUnseenNewsReminders(true), 200);
    }, () => {}));
  }
}

attachNewsListeners(true);

function clearProjectsListeners() {
  state.projectsUnsubs.forEach((u) => u());
  state.projectsUnsubs = [];
  state.projectsTier = null;
}

function attachProjectsListener(force = false) {
  if (!state.user) {
    clearProjectsListeners();
    state.projects = [];
    return;
  }
  const tier = isExecutiveBoard() ? "be" : "own";
  if (!force && state.projectsTier === tier && state.projectsUnsubs.length > 0) return;
  clearProjectsListeners();
  state.projectsTier = tier;
  const q = tier === "be"
    ? collection(db, "projects")
    : query(collection(db, "projects"), where("authorId", "==", state.user.uid));
  state.projectsUnsubs.push(onSnapshot(q, (s) => {
    state.projects = s.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  }, onDbError(tier === "be" ? "projets (Bureau Exécutif)" : "mes requêtes de projet")));
}

function clearPrivModListeners() {
  state.privModUnsubs.forEach((u) => u());
  state.privModUnsubs = [];
  state.privModTier = null;
}

function attachModConsoleListeners(user, force = false) {
  if (!user) {
    clearPrivModListeners();
    return;
  }
  const mod = canAccessConsole();
  if (!force && state.privModTier === mod && state.privModUnsubs.length > 0) return;
  clearPrivModListeners();
  state.privModTier = mod;
  const trackMod = (u) => state.privModUnsubs.push(u);

  if (mod) {
    trackMod(onSnapshot(collection(db, "users"), (s) => {
      state.allUsers = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    }, onDbError("membres")));
    trackMod(onSnapshot(collection(db, "membership_requests"), (s) => {
      state.requests = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    }, onDbError("demandes")));
    trackMod(onSnapshot(collection(db, "audit_logs"), (s) => {
      state.auditLogs = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    }, onDbError("audit")));
    trackMod(onSnapshot(collection(db, "notifications"), (s) => {
      state.notifications = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
      setTimeout(() => dispatchNewMemberNotifications(), 200);
    }, onDbError("notifications")));
  } else {
    state.allUsers = [];
    state.requests = [];
    state.auditLogs = [];
    trackMod(onSnapshot(query(collection(db, "notifications"), where("targetUserId", "in", ["ALL", user.uid])), (s) => {
      state.notifications = s.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
      setTimeout(() => dispatchNewMemberNotifications(), 200);
    }, onDbError("notifications")));
  }
}

function clearPrivateListeners() {
  state.privateUnsubs.forEach((u) => u());
  state.privateUnsubs = [];
  clearPrivModListeners();
  clearProjectsListeners();
  if (state.commentUnsub) {
    state.commentUnsub();
    state.commentUnsub = null;
  }
}

async function checkIsAdmin(user) {
  if (!user) return false;
  if ((user.email || "").toLowerCase() === ADMIN_EMAIL.toLowerCase() && user.emailVerified) return true;
  try {
    const s = await getDoc(doc(db, "admins", user.uid));
    return s.exists();
  } catch {
    return false;
  }
}

function attachPrivateListeners(user, isAdmin) {
  clearPrivateListeners();
  const track = (u) => state.privateUnsubs.push(u);

  track(onSnapshot(doc(db, "users", user.uid), (s) => {
    state.profile = s.exists() ? { id: s.id, ...s.data() } : null;
    attachNewsListeners(false);
    attachProjectsListener(false);
    attachModConsoleListeners(user, false);
    render();
  }, onDbError("profil")));
  track(onSnapshot(collection(db, "sections"), (s) => {
    state.sections = s.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  }, onDbError("sections")));
  track(onSnapshot(collection(db, "executive_board"), (s) => {
    state.board = s.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0));
    render();
  }, onDbError("bureau")));
  attachNewsListeners(true);
  attachProjectsListener(true);
  attachModConsoleListeners(user, true);
  track(onSnapshot(collection(db, "activities"), (s) => {
    state.activities = s.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  }, onDbError("activités")));

  const docsQ = isAdmin
    ? collection(db, "documents")
    : query(collection(db, "documents"), where("accessLevel", "==", "PUBLIC_MEMBER"));
  track(onSnapshot(docsQ, (s) => {
    state.documents = s.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  }, onDbError("documents")));

  const contribsQ = isAdmin
    ? collection(db, "contributions")
    : query(collection(db, "contributions"), where("userId", "==", user.uid));
  track(onSnapshot(contribsQ, (s) => {
    state.contributions = s.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  }, onDbError("cotisations")));

  track(onSnapshot(collection(db, "users", user.uid, "read_notifications"), (s) => {
    state.readNotifIds = new Set(s.docs.map((d) => d.id));
    render();
  }, () => {}));
}

function formatAuthError(e) {
  const code = e?.code || "";
  if (code === "auth/operation-not-allowed") {
    return "La connexion E-mail / Mot de passe n'est pas encore activée. Activez-la dans la console Firebase → Authentication → Sign-in method → Email/Password.";
  }
  if (code === "auth/invalid-credential" || code === "auth/wrong-password" || code === "auth/user-not-found") {
    return "Adresse e-mail ou mot de passe incorrect. Si ce compte a été créé via Google sur Android, utilisez « Mot de passe oublié » pour définir un mot de passe web.";
  }
  if (code === "auth/email-already-in-use") {
    return "Cette adresse e-mail possède déjà un compte (par ex. via Google sur Android). Utilisez l'onglet « Connexion » ou « Mot de passe oublié » pour définir un mot de passe.";
  }
  if (code === "auth/weak-password") {
    return "Le mot de passe doit contenir au moins 6 caractères.";
  }
  if (code === "auth/invalid-email") {
    return "Veuillez saisir une adresse e-mail valide.";
  }
  if (code === "auth/too-many-requests") {
    return "Trop de tentatives. Patientez quelques instants puis réessayez.";
  }
  if (code === "auth/unauthorized-domain") {
    return `Domaine non autorisé (${window.location.hostname}). Ajoutez-le dans Firebase Authentication → Settings → Authorized domains.`;
  }
  if (code === "auth/network-request-failed") {
    return "Erreur réseau. Vérifiez votre connexion Internet.";
  }
  return e?.message ? `Erreur (${code || "auth"}) : ${e.message}` : "Opération annulée.";
}

function openAuthPortal(mode = "register") {
  state.authMode = mode;
  state.authError = "";
  state.authSuccess = "";
  setTab("profile");
  window.scrollTo({ top: 0, behavior: "smooth" });
}

onAuthStateChanged(auth, async (user) => {
  state.user = user;
  document.getElementById("headerAuthBtn").textContent = user ? "Déconnexion" : "Connexion";
  if (user) {
    state.authError = "";
    state.isAdmin = await checkIsAdmin(user);
    attachPrivateListeners(user, state.isAdmin);
  } else {
    state.isAdmin = false;
    state.profile = null;
    state.sections = [];
    state.board = [];
    state.activities = [];
    state.documents = [];
    state.projects = [];
    state.contributions = [];
    state.notifications = [];
    state.allUsers = [];
    state.requests = [];
    state.auditLogs = [];
    clearPrivateListeners();
    attachNewsListeners(true);
    if (state.tab === "admin") state.tab = "home";
  }
  renderLogoInto(document.getElementById("headerLogoRing"), null, false);
  if (window.location.hash === "#admin") {
    history.replaceState(null, "", window.location.pathname + window.location.search);
    openAdminConsole();
    return;
  }
  render();
});

document.getElementById("headerAuthBtn").addEventListener("click", async () => {
  if (state.user) {
    await signOut(auth);
    showToast("Vous êtes déconnecté.");
  } else {
    openAuthPortal("register");
  }
});

const notifBellBtnEl = document.getElementById("notifBellBtn");
if (notifBellBtnEl) {
  notifBellBtnEl.addEventListener("click", () => openNotificationsModal());
}

async function openAdminConsole() {
  if (!state.user) {
    showToast("Connectez-vous avec votre compte autorisé.");
    openAuthPortal("login");
    return;
  }
  try {
    await state.user.reload();
    await state.user.getIdToken(true);
    state.isAdmin = await checkIsAdmin(state.user);
    if (canAccessConsole()) {
      attachModConsoleListeners(state.user, true);
    }
  } catch (err) {
    console.warn("Admin refresh error:", err);
  }
  if (!canAccessConsole()) {
    if ((state.user.email || "").toLowerCase() === ADMIN_EMAIL.toLowerCase() && !state.user.emailVerified) {
      showToast("E-mail administrateur non vérifié. Cliquez sur le lien reçu par e-mail puis appuyez sur « J'ai vérifié mon e-mail ».");
      setTab("profile");
      return;
    }
    showToast("Accès réservé à l'Administrateur et au Secrétaire Général.");
    return;
  }
  const next = state.tab === "admin" ? "home" : "admin";
  setTab(next);
  window.scrollTo({ top: 0, behavior: "smooth" });
  showToast(next === "admin" ? (state.isAdmin ? "Console administrateur ouverte." : "Console Secrétariat Général ouverte.") : "Console fermée.");
}

// Reliable hidden Admin triggers (zero visible Admin button on Web):
//   - Alt + Shift + J  (AZERTY/QWERTY/Mac safe)
//   - Ctrl + Alt + A   (supports AZERTY KeyQ/KeyA)
//   - 5 rapid clicks/taps on the JCB logo in the header
//   - Direct URL hash: .../#admin
// Firestore rules remain the real server-side access barrier.
window.addEventListener("keydown", (e) => {
  const key = (e.key || "").toLowerCase();
  const code = e.code || "";
  const altShiftJ = e.altKey && e.shiftKey && !e.ctrlKey && !e.metaKey && (code === "KeyJ" || key === "j");
  const ctrlAltA = (e.ctrlKey || e.metaKey) && e.altKey && !e.shiftKey && (code === "KeyA" || code === "KeyQ" || key === "a" || key === "æ");
  if (!altShiftJ && !ctrlAltA) return;
  e.preventDefault();
  e.stopPropagation();
  openAdminConsole();
}, true);

window.addEventListener("hashchange", () => {
  if (window.location.hash === "#admin") {
    history.replaceState(null, "", window.location.pathname + window.location.search);
    openAdminConsole();
  }
});

let logoTapCount = 0;
let logoTapTimer = null;
document.getElementById("headerLogoRing").addEventListener("click", (e) => {
  e.stopPropagation();
  logoTapCount += 1;
  clearTimeout(logoTapTimer);
  if (logoTapCount >= 5) {
    logoTapCount = 0;
    openAdminConsole();
    return;
  }
  logoTapTimer = setTimeout(() => {
    logoTapCount = 0;
  }, 1800);
});

document.getElementById("brandHomeBtn").addEventListener("click", () => setTab("home"));
document.querySelectorAll("[data-tab]").forEach((btn) => {
  btn.addEventListener("click", () => setTab(btn.dataset.tab));
});

function setTab(tab) {
  if ((tab === "hub" || tab === "projects") && !hasAssignedRole()) {
    state.tab = "home";
    showToast("Cet espace est réservé aux membres ayant un rôle attribué par le Bureau.");
  } else {
    state.tab = tab;
  }
  syncNavVisibility();
  render();
}

async function syncPublicStats() {
  if (!canAccessConsole()) return;
  try {
    const [sec, proj, act, nws, usr] = await Promise.all([
      getDocs(collection(db, "sections")),
      getDocs(collection(db, "projects")),
      getDocs(collection(db, "activities")),
      getDocs(collection(db, "news")),
      getDocs(collection(db, "users")),
    ]);
    await setDoc(doc(db, "public_stats", "summary"), {
      sectionsCount: sec.size,
      projectsCount: proj.size,
      activitiesCount: act.size,
      newsCount: nws.docs.filter((d) => !d.data().status || d.data().status === "PUBLISHED").length,
      activeMembersCount: usr.docs.filter((d) => d.data().status === "ACTIVE").length,
      updatedAt: serverTimestamp(),
    });
  } catch (e) {
    console.warn("Stats sync skipped", e);
  }
}

async function compressImageFile(file) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Impossible de lire le fichier."));
    reader.onload = () => {
      img.onload = () => {
        const maxDim = 256;
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, w, h);
        const pngUrl = canvas.toDataURL("image/png");
        if (pngUrl.length <= 280000) return resolve(pngUrl);
        const jpgUrl = canvas.toDataURL("image/jpeg", 0.82);
        if (jpgUrl.length <= 280000) return resolve(jpgUrl);
        reject(new Error("Image trop volumineuse. Choisissez un logo plus simple."));
      };
      img.onerror = () => reject(new Error("Format d'image non supporté."));
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

async function compressAnnouncementImage(file) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Impossible de lire le fichier."));
    reader.onload = () => {
      img.onload = () => {
        const maxDim = 720;
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.drawImage(img, 0, 0, w, h);
        for (const q of [0.84, 0.72, 0.6, 0.48]) {
          const jpgUrl = canvas.toDataURL("image/jpeg", q);
          if (jpgUrl.length <= 280000) return resolve(jpgUrl);
        }
        reject(new Error("Image trop volumineuse. Choisissez une image plus légère."));
      };
      img.onerror = () => reject(new Error("Format d'image non supporté."));
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

function renderNewsCardMediaHtml(url, alt) {
  if (!isSafeLogoUrl(url)) {
    return `<div class="news-media-card news-media-placeholder" aria-hidden="true"><span>JCB</span></div>`;
  }
  const safeAlt = esc(alt || "Illustration d'annonce");
  return `
    <div class="news-media-card zoomable" role="button" tabindex="0" aria-label="Agrandir l'image : ${safeAlt}" data-zoom-img="${esc(url)}" data-zoom-alt="${safeAlt}">
      <img class="news-media-bg" src="${esc(url)}" alt="" aria-hidden="true" loading="lazy" />
      <img class="news-media-fg" src="${esc(url)}" alt="${safeAlt}" loading="lazy" />
      <span class="news-zoom-hint" aria-hidden="true">🔍 Agrandir</span>
    </div>
  `;
}

function renderNewsBannerHtml(url, alt, { zoomable = true } = {}) {
  if (!isSafeLogoUrl(url)) return "";
  const safeAlt = esc(alt || "Illustration d'annonce");
  if (!zoomable) {
    return `<div class="news-media-frame"><img class="news-banner-img" src="${esc(url)}" alt="${safeAlt}" loading="lazy" /></div>`;
  }
  return `
    <div class="news-media-frame zoomable" role="button" tabindex="0" aria-label="Agrandir l'image : ${safeAlt}" data-zoom-img="${esc(url)}" data-zoom-alt="${safeAlt}">
      <img class="news-banner-img" src="${esc(url)}" alt="${safeAlt}" loading="lazy" />
      <span class="news-zoom-hint" aria-hidden="true">🔍 Agrandir</span>
    </div>
  `;
}

function ensureImageLightbox() {
  let lb = document.getElementById("imgLightbox");
  if (lb) return lb;
  lb = document.createElement("div");
  lb.id = "imgLightbox";
  lb.className = "img-lightbox hidden";
  lb.setAttribute("role", "dialog");
  lb.setAttribute("aria-modal", "true");
  lb.setAttribute("aria-label", "Aperçu de l'image en plein écran");
  lb.innerHTML = `
    <button type="button" class="img-lightbox-close" id="imgLightboxClose" aria-label="Fermer l'aperçu">✕</button>
    <img id="imgLightboxImg" alt="Aperçu plein écran" />
    <div class="img-lightbox-caption" id="imgLightboxCaption"></div>
  `;
  document.body.appendChild(lb);
  const close = () => lb.classList.add("hidden");
  lb.addEventListener("click", (e) => {
    if (e.target === lb) close();
  });
  lb.querySelector("#imgLightboxClose").addEventListener("click", close);
  window.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !lb.classList.contains("hidden")) close();
  });
  return lb;
}

function openImageLightbox(url, alt) {
  if (!isSafeLogoUrl(url)) return;
  const lb = ensureImageLightbox();
  const img = lb.querySelector("#imgLightboxImg");
  const cap = lb.querySelector("#imgLightboxCaption");
  img.src = url;
  img.alt = alt || "Aperçu de l'image";
  cap.textContent = alt || "";
  cap.classList.toggle("hidden", !alt);
  lb.classList.remove("hidden");
}

function ensureNewsDetailModal() {
  let modal = document.getElementById("newsDetailModal");
  if (modal) return modal;
  modal = document.createElement("div");
  modal.id = "newsDetailModal";
  modal.className = "news-modal hidden";
  modal.setAttribute("role", "dialog");
  modal.setAttribute("aria-modal", "true");
  modal.setAttribute("aria-label", "Détail de l'annonce");
  modal.innerHTML = `
    <div class="news-modal-dialog">
      <button type="button" class="news-modal-close" id="newsModalClose" aria-label="Fermer l'annonce">✕</button>
      <div id="newsModalMedia"></div>
      <div class="news-modal-body">
        <div id="newsModalBadges" style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;"></div>
        <h2 id="newsModalTitle"></h2>
        <div class="muted" id="newsModalMeta"></div>
        <div class="divider"></div>
        <p class="news-modal-text" id="newsModalText"></p>
        <div style="margin-top:8px;">
          <button type="button" class="btn btn-primary" id="newsModalDismissBtn" style="width:100%;">Fermer</button>
        </div>
      </div>
    </div>
  `;
  document.body.appendChild(modal);
  const close = () => {
    modal.classList.remove("open");
    setTimeout(() => modal.classList.add("hidden"), 200);
  };
  modal.addEventListener("click", (e) => {
    if (e.target === modal) close();
  });
  modal.querySelector("#newsModalClose").addEventListener("click", close);
  modal.querySelector("#newsModalDismissBtn").addEventListener("click", close);
  window.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !modal.classList.contains("hidden")) close();
  });
  return modal;
}

function openNewsDetailModal(newsItem) {
  if (!newsItem) return;
  const wasUnseen = !isNewsSeen(newsItem.id);
  markNewsSeen(newsItem.id);
  if (wasUnseen) render();
  const modal = ensureNewsDetailModal();
  const mediaWrap = modal.querySelector("#newsModalMedia");
  if (isSafeLogoUrl(newsItem.imageDataUrl)) {
    mediaWrap.innerHTML = renderNewsBannerHtml(newsItem.imageDataUrl, newsItem.title, { zoomable: true });
    mediaWrap.querySelectorAll("[data-zoom-img]").forEach((el) => {
      el.addEventListener("click", () => openImageLightbox(el.dataset.zoomImg, el.dataset.zoomAlt));
    });
  } else {
    mediaWrap.innerHTML = "";
  }
  modal.querySelector("#newsModalBadges").innerHTML = `
    <span class="badge">${esc(newsItem.category || "ANNONCE")}</span>
    ${newsItem.pinned ? `<span class="badge gold">À la une</span>` : ""}
  `;
  modal.querySelector("#newsModalTitle").textContent = newsItem.title || "";
  modal.querySelector("#newsModalMeta").textContent = `Publié par ${newsItem.authorName || "Secrétariat Général"}`;
  modal.querySelector("#newsModalText").textContent = newsItem.content || newsItem.summary || "";
  modal.classList.remove("hidden");
  requestAnimationFrame(() => modal.classList.add("open"));
}

function renderNewsPublisherCard({ idPrefix = "adminNews", isMod = true } = {}) {
  const editing = state.editingNewsId ? state.news.find((n) => n.id === state.editingNewsId) : null;
  const previewUrl = state.pendingNewsImageUrl !== null ? state.pendingNewsImageUrl : (editing?.imageDataUrl || null);
  const editingPublished = Boolean(editing && getNewsStatus(editing) === "PUBLISHED");
  const cardTitle = editing
    ? (isMod ? "Modifier l'annonce publiée" : "Modifier & renvoyer l'annonce au SG")
    : (isMod ? "Publier une annonce à l'accueil" : "Proposer une annonce (validation SG)");
  const submitLabel = editing
    ? (isMod ? "Enregistrer les modifications" : "Renvoyer au SG")
    : (isMod ? "Publier à l'accueil" : "Envoyer au SG pour validation");
  return `
    <div class="card stack">
      <h3>${cardTitle}</h3>
      <p class="muted">
        ${isMod
          ? "Espace réservé au Secrétaire Général (SG) et à l'Administrateur. Vous pouvez publier et modifier n'importe quelle annonce (image, titre, texte, épinglage) à tout moment."
          : "En tant que Chargé de Communication, vos annonces sont transmises au Secrétaire Général (statut « En attente ») qui peut les accepter, les signaler ou les refuser."}
      </p>
      ${editing && !isMod && editingPublished ? `
        <div class="news-review-note">
          Cette annonce est actuellement publiée. En enregistrant vos modifications, elle repassera <strong>En attente</strong> pour une nouvelle validation du Secrétaire Général.
        </div>` : ""}
      <form id="${idPrefix}Form" class="stack" data-editing-news="${esc(editing?.id || "")}">
        ${previewUrl ? renderNewsBannerHtml(previewUrl, "Aperçu de l'image d'annonce", { zoomable: true }) : ""}
        <div class="field" style="margin-bottom:0;">
          <label>Image de l'annonce (PNG, JPG ou WebP)</label>
          <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
            <input type="file" id="${idPrefix}File" accept="image/png,image/jpeg,image/webp" style="flex:1;min-width:200px;" />
            ${previewUrl ? `<button type="button" class="btn btn-outline" id="${idPrefix}ClearImg">Retirer l'image</button>` : ""}
          </div>
          <div class="news-upload-tip">
            📐 <strong>Format recommandé :</strong> Paysage <strong>16:9</strong> (ex. 1280×720 px, JPG/PNG/WebP). Les affiches en portrait sont centrées automatiquement sur un fond assorti sans couper le texte.
          </div>
        </div>
        <div class="field" style="margin-bottom:0;">
          <label>Ou coller une URL HTTPS d'image</label>
          <div style="display:flex;gap:8px;">
            <input type="url" id="${idPrefix}Url" placeholder="https://..." value="${esc(state.pendingNewsImageUrl === "" ? "" : (editing?.imageDataUrl?.startsWith("https://") ? editing.imageDataUrl : ""))}" />
            <button type="button" class="btn btn-outline" id="${idPrefix}PreviewUrl">Aperçu</button>
          </div>
        </div>
        <div class="grid grid-2">
          <div class="field" style="margin-bottom:0;">
            <label>Titre de l'annonce *</label>
            <input name="title" required minlength="3" maxlength="160" value="${esc(editing?.title || "")}" placeholder="Ex : Grande réunion mensuelle à Zanzan" />
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Catégorie</label>
            <select name="category">
              ${NEWS_CATEGORIES.map(([k, l]) => `<option value="${k}" ${(editing?.category || "ANNONCE") === k ? "selected" : ""}>${l}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="field" style="margin-bottom:0;">
          <label>Résumé court (optionnel)</label>
          <input name="summary" maxlength="400" value="${esc(editing?.summary || "")}" placeholder="Affiché en aperçu sous le titre" />
        </div>
        <div class="field" style="margin-bottom:0;">
          <label>Texte complet de l'événement *</label>
          <textarea name="content" rows="4" required minlength="5" maxlength="4000" placeholder="Date, lieu, programme et détails de l'événement…">${esc(editing?.content || "")}</textarea>
        </div>
        ${isMod ? `
          <label style="display:flex;align-items:center;gap:8px;font-size:0.88rem;cursor:pointer;">
            <input type="checkbox" name="pinned" ${editing ? (editing.pinned ? "checked" : "") : "checked"} style="width:auto;" />
            <span>Épingler cette annonce en haut de l'accueil</span>
          </label>` : ""}
        <div class="news-actions">
          <button type="submit" class="btn btn-primary">${submitLabel}</button>
          ${editing ? `<button type="button" class="btn btn-outline" id="${idPrefix}CancelEdit">Annuler</button>` : ""}
        </div>
      </form>
    </div>
  `;
}

function renderNewsModerationItem(n, { showModActions = false, showAuthorResubmit = false } = {}) {
  const st = getNewsStatus(n);
  const meta = NEWS_STATUS_META[st] || NEWS_STATUS_META.PUBLISHED;
  const isOwnEditable = showAuthorResubmit && n.authorId === state.user?.uid;
  return `
    <div class="card stack news-card">
      ${renderNewsBannerHtml(n.imageDataUrl, n.title)}
      <div class="row-between">
        <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
          <span class="badge">${esc(n.category)}</span>
          ${n.pinned ? `<span class="badge gold">Épinglée</span>` : ""}
          ${(showModActions || showAuthorResubmit) ? `<span class="badge ${meta.cls}">${esc(meta.label)}</span>` : ""}
        </div>
        <span class="muted">${esc(n.authorName || "Secrétariat Général")}</span>
      </div>
      <h3>${esc(n.title)}</h3>
      ${n.summary ? `<p class="muted">${esc(n.summary)}</p>` : ""}
      <p style="white-space:pre-line;">${esc(n.content)}</p>
      ${n.reviewNote && (showModActions || n.authorId === state.user?.uid) ? `
        <div class="news-review-note ${st === "REJECTED" ? "rejected" : ""}">
          <strong>Note du SG${n.reviewedBy ? ` (${esc(n.reviewedBy)})` : ""} :</strong> ${esc(n.reviewNote)}
        </div>` : ""}
      ${showModActions ? `
        <div class="news-actions">
          <button type="button" class="btn btn-outline" data-news-edit="${esc(n.id)}">Modifier</button>
          ${st !== "PUBLISHED" ? `<button type="button" class="btn btn-primary" data-news-accept="${esc(n.id)}" data-news-title="${esc(n.title)}">Accepter & Publier</button>` : ""}
          <button type="button" class="btn btn-warn" data-news-flag="${esc(n.id)}" data-news-title="${esc(n.title)}">Signaler</button>
          <button type="button" class="btn btn-danger" data-news-reject="${esc(n.id)}" data-news-title="${esc(n.title)}">Refuser</button>
          <button type="button" class="btn btn-outline" data-news-delete="${esc(n.id)}" data-news-title="${esc(n.title)}">Supprimer</button>
        </div>` : ""}
      ${!showModActions && isOwnEditable ? `
        <div class="news-actions">
          <button type="button" class="btn btn-outline" data-news-edit="${esc(n.id)}">${st === "PUBLISHED" ? "Modifier (revalidation SG)" : "Modifier & Renvoyer au SG"}</button>
        </div>` : ""}
    </div>
  `;
}

function liveCounter(kind) {
  if (kind === "news") {
    const pubCount = state.news.filter((n) => getNewsStatus(n) === "PUBLISHED").length;
    if (pubCount > 0 || state.user) return pubCount;
  }
  if (state.user) {
    if (kind === "sections") return state.sections.length;
    if (kind === "projects") return state.projects.length;
    if (kind === "activities") return state.activities.length;
  }
  const s = state.publicStats;
  if (!s) return "—";
  if (kind === "sections") return s.sectionsCount ?? "—";
  if (kind === "projects") return s.projectsCount ?? "—";
  if (kind === "activities") return s.activitiesCount ?? "—";
  if (kind === "news") return s.newsCount ?? "—";
  return "—";
}

function renderPresidentMessageCard() {
  const pm = state.presidentMessage;
  const title = (pm?.title || "").trim() || "Bâtir ensemble l'avenir de Bondoukou";
  const message = (pm?.message || "").trim() ||
    "Chers membres et partenaires de la Jeunesse Consciente de Bondoukou, notre engagement collectif repose sur l'unité, la formation, le travail et la solidarité. Chaque rencontre, chaque cotisation et chaque projet contribuent à faire rayonner notre jeunesse dans le Gontougo.";
  const signature = (pm?.signature || "").trim() || "La Présidence — JCB Bondoukou";
  const customPhoto = isSafeLogoUrl(pm?.photoDataUrl) ? pm.photoDataUrl : null;
  const photoSrc = customPhoto || `${ASSETS}/img_jcb_community.jpg`;
  const isLong = message.length > 170 || message.includes("\n");
  const clampedClass = !state.presidentExpanded && isLong ? "clamped" : "";
  return `
    <section class="card president-card">
      <div class="president-media zoomable" role="button" tabindex="0" aria-label="Agrandir la photo : ${esc(title)}" data-zoom-img="${esc(photoSrc)}" data-zoom-alt="${esc(title)}">
        <img class="news-media-bg" src="${esc(photoSrc)}" alt="" aria-hidden="true" loading="lazy" />
        <img class="news-media-fg" src="${esc(photoSrc)}" alt="${esc(title)}" loading="lazy" />
        <span class="news-zoom-hint" aria-hidden="true">🔍 Agrandir</span>
      </div>
      <div class="president-body">
        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
          <span class="badge gold">Mot du Président</span>
        </div>
        <h3>${esc(title)}</h3>
        <p class="president-text ${clampedClass}">${esc(message)}</p>
        ${isLong ? `
          <button type="button" class="btn btn-outline" id="presidentSeeMoreBtn" style="align-self:flex-start;min-height:40px;padding:6px 14px;font-size:0.84rem;">
            ${state.presidentExpanded ? "Voir moins ↑" : "Voir plus ↓"}
          </button>` : ""}
        ${signature ? `<div class="president-signature">— ${esc(signature)}</div>` : ""}
      </div>
    </section>
  `;
}

function getUnreadMemberNotifications() {
  if (!state.user) return [];
  return state.notifications.filter(
    (n) => (n.targetUserId === "ALL" || n.targetUserId === state.user?.uid) && !state.readNotifIds.has(n.id)
  );
}

function syncNotifBell() {
  const badge = document.getElementById("notifBellBadge");
  const dot = document.getElementById("notifBellDot");
  const btn = document.getElementById("notifBellBtn");
  const unseenCount = getUnseenPublishedNews().length + getUnreadMemberNotifications().length;
  const perm = (typeof window !== "undefined" && "Notification" in window) ? Notification.permission : "unsupported";
  if (badge) {
    if (unseenCount > 0) {
      badge.textContent = unseenCount > 9 ? "9+" : String(unseenCount);
      badge.classList.remove("hidden");
    } else {
      badge.classList.add("hidden");
    }
  }
  if (dot) {
    if (unseenCount === 0 && perm !== "unsupported" && perm !== "granted") {
      dot.classList.remove("hidden");
    } else {
      dot.classList.add("hidden");
    }
  }
  if (btn) {
    btn.setAttribute(
      "aria-label",
      unseenCount > 0
        ? `Notifications JCB (${unseenCount} non lues)`
        : perm !== "granted" && perm !== "unsupported"
          ? "Activer les notifications JCB"
          : "Notifications JCB"
    );
  }
}

async function markWebNotificationRead(notifId) {
  if (!notifId || !state.user) return;
  try {
    state.readNotifIds.add(notifId);
    await setDoc(doc(db, "users", state.user.uid, "read_notifications", notifId), {
      notifId,
      readAt: serverTimestamp(),
    });
    render();
  } catch (err) {
    console.warn("markWebNotificationRead error:", err);
  }
}

function ensureNotificationsModal() {
  let modal = document.getElementById("jcbNotificationsModal");
  if (modal) return modal;
  modal = document.createElement("div");
  modal.id = "jcbNotificationsModal";
  modal.className = "notif-modal hidden";
  modal.innerHTML = `
    <div class="notif-modal-dialog" role="dialog" aria-modal="true" aria-label="Notifications JCB">
      <div class="notif-modal-head">
        <div class="notif-brand-cluster">
          <div class="notif-jcb-logo" id="notifModalLogo" style="width:38px;height:38px;"></div>
          <div style="min-width:0;">
            <div style="display:flex;align-items:center;gap:6px;">
              <h3>Notifications JCB</h3>
              <span class="badge gold hidden" id="notifModalCount"></span>
            </div>
            <div class="notif-modal-sub" id="notifModalSub"></div>
          </div>
        </div>
        <button type="button" class="notif-modal-close" id="notifModalClose" aria-label="Fermer les notifications">✕</button>
      </div>
      <div class="notif-modal-body" id="notifModalBody"></div>
      <div class="notif-modal-foot" id="notifModalFoot"></div>
    </div>
  `;
  document.body.appendChild(modal);
  const close = () => {
    modal.classList.remove("open");
    setTimeout(() => modal.classList.add("hidden"), 200);
  };
  modal.querySelector("#notifModalClose").addEventListener("click", close);
  modal.addEventListener("click", (e) => {
    if (e.target === modal) close();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && !modal.classList.contains("hidden")) close();
  });
  return modal;
}

function populateNotificationsModal(modal) {
  const unseenNews = getUnseenPublishedNews();
  const memberNotifs = getUnreadMemberNotifications();
  const totalUnread = unseenNews.length + memberNotifs.length;
  const perm = (typeof window !== "undefined" && "Notification" in window) ? Notification.permission : "unsupported";

  renderLogoInto(modal.querySelector("#notifModalLogo"), null, false);
  const countBadge = modal.querySelector("#notifModalCount");
  if (totalUnread > 0) {
    countBadge.textContent = String(totalUnread);
    countBadge.classList.remove("hidden");
  } else {
    countBadge.classList.add("hidden");
  }
  modal.querySelector("#notifModalSub").textContent =
    perm !== "granted" && perm !== "unsupported"
      ? "Alertes désactivées"
      : state.notifPaused
        ? "Rappels en pause"
        : "Rappel auto toutes les 20 min";

  const body = modal.querySelector("#notifModalBody");
  body.innerHTML = `
    ${perm !== "unsupported" && perm !== "granted"
      ? `<div class="notif-perm-prompt">
          <span>Activez les alertes pour recevoir le logo JCB et le rappel toutes les 20 min.</span>
          <button type="button" class="btn btn-primary" id="modalEnableWebNotifBtn">🔔 Activer</button>
        </div>`
      : ""}
    ${totalUnread === 0
      ? `<div class="notif-item-row">
          <div class="notif-item-main">
            <div class="notif-item-title">Toutes les annonces sont à jour ✓</div>
            <div class="notif-item-body">Dès qu'une nouvelle annonce officielle est publiée, JCB vous alerte automatiquement via vos notifications.</div>
          </div>
        </div>`
      : `<div class="notif-list">
          ${unseenNews.map((n) => `
            <div class="notif-item-row unread clickable" role="button" tabindex="0" data-modal-news-open="${esc(n.id)}">
              <div class="notif-item-main">
                <div class="notif-item-title">JCB • ${esc(n.title)}</div>
                <div class="notif-item-body">${esc(n.summary || n.content || "Nouvelle annonce officielle — appuyez pour lire et marquer vu.")}</div>
              </div>
              <button type="button" class="btn btn-outline" style="min-height:36px;padding:4px 10px;font-size:0.78rem;" data-modal-news-seen="${esc(n.id)}">Vu</button>
            </div>`).join("")}
          ${memberNotifs.map((n) => `
            <div class="notif-item-row unread clickable" role="button" tabindex="0" data-modal-notif-read="${esc(n.id)}">
              <div class="notif-item-main">
                <div class="notif-item-title">JCB • ${esc(n.title || "Notification")}</div>
                <div class="notif-item-body">${esc(n.message || "")}</div>
              </div>
              <button type="button" class="btn btn-outline" style="min-height:36px;padding:4px 10px;font-size:0.78rem;" data-modal-notif-read="${esc(n.id)}">Lu</button>
            </div>`).join("")}
        </div>`}
  `;

  const foot = modal.querySelector("#notifModalFoot");
  foot.innerHTML = `
    <div>
      ${perm === "granted"
        ? `<button type="button" class="btn btn-outline" id="modalToggleNotifPauseBtn" style="min-height:38px;padding:6px 12px;font-size:0.82rem;">${state.notifPaused ? "▶️ Reprendre (20 min)" : "⏸️ Mettre en pause"}</button>`
        : `<span class="muted" style="font-size:0.8rem;">Les alertes s'affichent dans cette cloche.</span>`}
    </div>
    ${unseenNews.length > 0
      ? `<button type="button" class="btn btn-primary" id="modalMarkAllNewsSeenBtn" style="min-height:38px;padding:6px 14px;font-size:0.82rem;">✓ Tout marquer vu</button>`
      : ""}
  `;

  const close = () => {
    modal.classList.remove("open");
    setTimeout(() => modal.classList.add("hidden"), 200);
  };
  const enableBtn = body.querySelector("#modalEnableWebNotifBtn");
  if (enableBtn) enableBtn.addEventListener("click", () => requestWebNotificationPermission());
  const pauseBtn = foot.querySelector("#modalToggleNotifPauseBtn");
  if (pauseBtn) {
    pauseBtn.addEventListener("click", () => {
      state.notifPaused = !state.notifPaused;
      localStorage.setItem("jcb_notif_paused", state.notifPaused ? "1" : "0");
      showToast(state.notifPaused ? "Rappels 20 min mis en pause." : "Rappels automatiques 20 min réactivés !");
      if (!state.notifPaused) dispatchUnseenNewsReminders(true);
      render();
    });
  }
  const markAllBtn = foot.querySelector("#modalMarkAllNewsSeenBtn");
  if (markAllBtn) markAllBtn.addEventListener("click", () => markAllNewsSeen());

  body.querySelectorAll("[data-modal-news-seen]").forEach((btn) => {
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      markNewsSeen(btn.dataset.modalNewsSeen);
      render();
    });
  });
  body.querySelectorAll("[data-modal-news-open]").forEach((row) => {
    row.addEventListener("click", () => {
      const item = state.news.find((x) => x.id === row.dataset.modalNewsOpen);
      close();
      if (item) openNewsDetailModal(item);
    });
  });
  body.querySelectorAll("[data-modal-notif-read]").forEach((el) => {
    el.addEventListener("click", (e) => {
      e.stopPropagation();
      markWebNotificationRead(el.dataset.modalNotifRead);
    });
  });
}

function openNotificationsModal() {
  const modal = ensureNotificationsModal();
  populateNotificationsModal(modal);
  modal.classList.remove("hidden");
  requestAnimationFrame(() => modal.classList.add("open"));
}

function refreshNotificationsModalIfOpen() {
  const modal = document.getElementById("jcbNotificationsModal");
  if (modal && !modal.classList.contains("hidden")) {
    populateNotificationsModal(modal);
  }
}

function renderHome() {
  const actor = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : state.user?.displayName;
  const canExploreAll = hasAssignedRole();
  const apk = getApkDownloadInfo();
  const pubNews = state.news.filter((n) => getNewsStatus(n) === "PUBLISHED");
  const heroB = state.siteBanners.hero_banner;
  const heroImg = isSafeLogoUrl(heroB?.photoDataUrl) ? heroB.photoDataUrl : `${ASSETS}/img_jcb_hero.jpg`;
  const heroEyebrow = (heroB?.eyebrow || "").trim() || "Jeunesse Consciente de Bondoukou";
  const heroTitle = (heroB?.title || "").trim() || "La jeunesse en maturité";
  const heroSub = (heroB?.subtitle || "").trim();
  return `
    <section class="hero hero-compact">
      <img class="hero-bg-img" src="${esc(heroImg)}" alt="${esc(heroTitle)}" />
      <div class="hero-scrim"></div>
      <div class="hero-content">
        <div class="eyebrow">${esc(heroEyebrow)}</div>
        <h2>${esc(heroTitle)}</h2>
        <p>
          ${actor
            ? `Bienvenue, <strong>${esc(actor)}</strong>.`
            : esc(heroSub || "Portail officiel de la jeunesse de Bondoukou et du Gontougo.")}
        </p>
        <div class="hero-actions">
          ${state.user
            ? `<button class="btn btn-gold" data-go="profile">Ma carte membre</button>`
            : `<button class="btn btn-gold" id="heroJoinBtn">Rejoindre la JCB</button>`}
          <button class="btn btn-ghost-light" data-go="about">À propos</button>
          <a class="btn btn-outline-light" href="${esc(apk.url)}" target="_blank" rel="noopener">📲 APK${apk.vLabel ? ` (${esc(apk.vLabel)})` : ""}</a>
        </div>
      </div>
    </section>

    <!-- Position 1 : Chiffres en temps réel dès l'entrée -->
    <section class="kpi-panel">
      <div class="live-header">
        <div class="live-header-left">
          <span class="live-dot"></span>
          <span>${state.syncStatus === "error" ? "Connexion interrompue" : "Chiffres en temps réel"}</span>
        </div>
        <span class="badge">${esc(OFFICIAL_INFO.foundedDate)}</span>
      </div>
      <div class="grid-kpi">
        <div class="kpi-tile">
          <div class="kpi-tile-icon" aria-hidden="true">🏛️</div>
          <div class="val">${esc(liveCounter("sections"))}</div>
          <div class="lbl">Sections actives</div>
        </div>
        <div class="kpi-tile">
          <div class="kpi-tile-icon" aria-hidden="true">🚀</div>
          <div class="val">${esc(liveCounter("projects"))}</div>
          <div class="lbl">Projets suivis</div>
        </div>
        <div class="kpi-tile">
          <div class="kpi-tile-icon" aria-hidden="true">📅</div>
          <div class="val">${esc(liveCounter("activities"))}</div>
          <div class="lbl">Activités</div>
        </div>
        <div class="kpi-tile">
          <div class="kpi-tile-icon" aria-hidden="true">📢</div>
          <div class="val">${esc(liveCounter("news"))}</div>
          <div class="lbl">Publications</div>
        </div>
      </div>
    </section>

    <!-- Position 2 : Annonces officielles (notifications déplacées dans la cloche d'en-tête) -->
    <section class="stack">
      <div class="row-between">
        <div>
          <span class="eyebrow">Communications • Secrétariat Général</span>
          <h3>Annonces officielles</h3>
        </div>
        ${canExploreAll ? `<button class="btn btn-outline" data-go-hub-news="1">Tout voir</button>` : ""}
      </div>
      ${pubNews.length === 0
        ? `<div class="card muted">Aucune annonce publiée pour le moment.</div>`
        : `<div class="news-grid">
          ${pubNews.map((n) => {
            const previewText = n.summary || n.content || "";
            const unseen = !isNewsSeen(n.id);
            return `
            <article class="card news-card">
              ${renderNewsCardMediaHtml(n.imageDataUrl, n.title)}
              <div class="news-card-content">
                <div class="row-between">
                  <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
                    <span class="badge">${esc(n.category)}</span>
                    ${n.pinned ? `<span class="badge gold">À la une</span>` : ""}
                    ${unseen ? `<span class="badge warn">Nouveau</span>` : ""}
                  </div>
                  <span class="muted news-author">${esc(n.authorName || "Secrétariat Général")}</span>
                </div>
                <h3 class="news-card-title">${esc(n.title)}</h3>
                ${previewText ? `<p class="muted news-card-excerpt">${esc(previewText)}</p>` : `<p class="muted news-card-excerpt"></p>`}
                <button type="button" class="btn btn-outline news-see-more" data-news-open="${esc(n.id)}">Voir plus →</button>
              </div>
            </article>`;
          }).join("")}
        </div>`}
    </section>

    ${renderPresidentMessageCard()}

    <section class="card row-between" style="gap:14px;">
      <div style="flex:1;min-width:220px;">
        <span class="eyebrow">Identité & Gouvernance</span>
        <h3>Découvrir la JCB Bondoukou</h3>
        <p class="muted">Retrouvez notre identité, notre vision et nos missions, l'organisation officielle (4 organes & Bureau Exécutif), les repères statutaires et nos coordonnées.</p>
      </div>
      <button type="button" class="btn btn-primary" data-go="about">Ouvrir À propos →</button>
    </section>
  `;
}

function renderAbout() {
  const canExploreAll = hasAssignedRole();
  const displayedBoard = state.board.length > 0 ? state.board : OFFICIAL_BOARD_ROLES;
  const heroB = state.siteBanners.hero_banner;
  const idB = state.siteBanners.identity_banner;
  const projB = state.siteBanners.projects_banner;
  const heroImg = isSafeLogoUrl(heroB?.photoDataUrl) ? heroB.photoDataUrl : `${ASSETS}/img_jcb_hero.jpg`;
  const idImg = isSafeLogoUrl(idB?.photoDataUrl) ? idB.photoDataUrl : `${ASSETS}/img_jcb_community.jpg`;
  const projImg = isSafeLogoUrl(projB?.photoDataUrl) ? projB.photoDataUrl : `${ASSETS}/img_jcb_project_eco.jpg`;
  return `
    <section class="hero">
      <img class="hero-bg-img" src="${esc(heroImg)}" alt="${esc(heroB?.title || OFFICIAL_INFO.name)}" />
      <div class="hero-scrim"></div>
      <div class="hero-content">
        <div class="eyebrow">${esc((heroB?.eyebrow || "").trim() || "À propos de l'association")}</div>
        <h2>${esc((heroB?.title || "").trim() || OFFICIAL_INFO.name)}</h2>
        <p>${esc((heroB?.subtitle || "").trim() || `« ${OFFICIAL_INFO.motto} » — Association apolitique pour le développement socioculturel, créée le ${OFFICIAL_INFO.foundedDate}.`)}</p>
        <div class="hero-actions">
          <button type="button" class="btn btn-gold" data-go="home">← Retour à l'accueil</button>
          ${canExploreAll ? `<button type="button" class="btn btn-ghost-light" data-go-hub-docs="1">Statuts & Règlement</button>` : ""}
        </div>
      </div>
    </section>

    <section class="card stack">
      <span class="eyebrow">${esc((idB?.eyebrow || "").trim() || "Objectifs officiels (Art. 3 Statuts & Art. 2 RI)")}</span>
      <h3>${esc((idB?.title || "").trim() || "Notre Identité — Histoire, Vision & Mission")}</h3>
      <img class="card-banner" src="${esc(idImg)}" alt="${esc(idB?.title || "Organisation et vie communautaire JCB")}" />
      ${(idB?.subtitle || "").trim() ? `<p class="muted">${esc(idB.subtitle.trim())}</p>` : ""}
      <ul class="official-list">
        ${OFFICIAL_VISION_POINTS.map((p) => `<li>${esc(p)}</li>`).join("")}
      </ul>
    </section>

    <section class="card stack">
      <div class="row-between">
        <div>
          <span class="eyebrow">Art. 5 des Statuts</span>
          <h3>Organisation officielle • 4 organes & Bureau Exécutif</h3>
        </div>
        <span class="badge gold">${esc(OFFICIAL_INFO.mandatePeriod)}</span>
      </div>
      <ul class="official-list">
        ${OFFICIAL_ORGANS.map((o) => `<li>${esc(o)}</li>`).join("")}
      </ul>
      <div class="divider"></div>
      <div class="grid grid-2">
        ${displayedBoard.map((m) => `
          <div style="padding:14px;border-radius:14px;background:var(--surface-variant);border:1px solid var(--outline);" class="stack">
            <div class="row-between">
              <strong>${esc(m.position)}</strong>
              <span class="badge">${esc(m.mandatePeriod)}</span>
            </div>
            <div style="font-size:0.9rem;"><strong>${esc(m.fullName)}</strong></div>
            <div class="muted">${esc(m.commission)}</div>
            <p style="font-size:0.86rem;">${esc(m.bio)}</p>
          </div>`).join("")}
      </div>
    </section>

    <section class="card stack">
      <span class="eyebrow">${esc((projB?.eyebrow || "").trim() || "Cotisations, solidarité & repères")}</span>
      <h3>${esc((projB?.title || "").trim() || "Repères statutaires")}</h3>
      <img class="card-banner" src="${esc(projImg)}" alt="${esc(projB?.title || "Initiatives et développement durable JCB")}" />
      <p class="muted">${esc((projB?.subtitle || "").trim() || "Adhésion : 1 000 FCFA (membre actif) ou 2 000 FCFA (membre du Bureau Exécutif). Cotisation de réunion : 200 FCFA / membre, validée manuellement par la Trésorerie Générale.")}</p>
      <div class="kpi-mini-grid">
        ${KEY_FIGURES.map(([k, v]) => `<div class="kpi-mini"><span>${esc(k)}</span><strong>${esc(v)}</strong></div>`).join("")}
      </div>
      <div style="display:flex;gap:10px;flex-wrap:wrap;">
        <button class="btn btn-primary" data-go="dues">Suivre mes cotisations</button>
        ${canExploreAll ? `<button class="btn btn-outline" data-go-hub-docs="1">Lire les Statuts complets</button>` : ""}
      </div>
    </section>

    <section class="card stack">
      <span class="eyebrow">Références officielles</span>
      <h3>Siège social, Contacts & Légalisation</h3>
      <p><strong>Siège social :</strong> ${esc(OFFICIAL_INFO.headquarters)}</p>
      <p><strong>Adresse postale :</strong> ${esc(OFFICIAL_INFO.postalAddress)}</p>
      <p><strong>Téléphones (CEL) :</strong> ${esc(OFFICIAL_INFO.phones)}</p>
      <p class="muted">${esc(OFFICIAL_INFO.legalBasis)}</p>
      <p class="muted">${esc(OFFICIAL_INFO.legalizationRef)}</p>
      <p class="muted">${esc(OFFICIAL_INFO.adoptionFooter)}</p>
    </section>

    ${renderApkDownloadCardHtml()}
  `;
}

function renderHub() {
  const subs = [
    ["news", "Actualités"],
    ["activities", "Activités"],
    ["sections", "Sections"],
    ["documents", "Documents"],
    ["board", "Bureau"],
  ];
  let body = "";
  if (state.hubSub === "documents") {
    const statutesHtml = `
      <div class="card stack">
        <span class="eyebrow">Textes officiels légalisés (2019)</span>
        <h3>Statuts & Règlement Intérieur</h3>
        <p class="muted">${esc(OFFICIAL_INFO.legalBasis)} • ${esc(OFFICIAL_INFO.legalizationRef)}</p>
        <p class="muted">Siège : ${esc(OFFICIAL_INFO.headquarters)} • ${esc(OFFICIAL_INFO.postalAddress)} • CEL : ${esc(OFFICIAL_INFO.phones)}</p>
      </div>
      <details class="card official-accordion">
        <summary><strong>Statuts officiels de la JCB</strong> <span class="muted">(Articles 1 à 29 • Titres I à V)</span></summary>
        <div class="official-articles">
          ${STATUTES_ARTICLES.map(([num, title, body]) => `<div class="article-box"><strong>${esc(num)} : ${esc(title)}</strong><p>${esc(body)}</p></div>`).join("")}
        </div>
      </details>
      <details class="card official-accordion">
        <summary><strong>Règlement Intérieur JCB</strong> <span class="muted">(Articles 1 à 33 • Solidarité, prêts, organes & élections)</span></summary>
        <div class="official-articles">
          ${BYLAWS_ARTICLES.map(([num, title, body]) => `<div class="article-box"><strong>${esc(num)} : ${esc(title)}</strong><p>${esc(body)}</p></div>`).join("")}
          <p class="muted" style="margin-top:8px;">${esc(OFFICIAL_INFO.adoptionFooter)}</p>
        </div>
      </details>
      <details class="card official-accordion">
        <summary><strong>Tableau des sanctions (Art. 26 RI)</strong> <span class="muted">(Avertissement, suspension, blâme, perte de poste & radiation)</span></summary>
        <div class="official-table-wrap">
          <table class="official-table">
            <thead><tr><th>Nature</th><th>Motifs</th><th>Organe habilité</th></tr></thead>
            <tbody>
              ${SANCTIONS_TABLE.map(([nat, mot, auth]) => `<tr><td><strong>${esc(nat)}</strong></td><td>${esc(mot)}</td><td><span class="badge">${esc(auth)}</span></td></tr>`).join("")}
            </tbody>
          </table>
        </div>
      </details>
    `;
    const memberDocsHtml = !state.user
      ? `<div class="card stack"><h3>Archives réservées aux membres</h3><p class="muted">Inscrivez-vous ou connectez-vous pour consulter les comptes rendus, rapports financiers et documents archivés.</p><button class="btn btn-primary" id="hubLoginBtn" style="align-self:flex-start;">S'inscrire / Se connecter</button></div>`
      : state.documents.map((d) => `
          <div class="card stack">
            <div class="row-between"><span class="badge">${esc(d.category)}</span>${d.accessLevel === "CONFIDENTIAL_BOARD" ? `<span class="badge gold">Confidentiel</span>` : ""}</div>
            <h3>${esc(d.title)}</h3>
            <p class="muted">${esc(d.summary)}</p>
            <div class="muted">Version ${esc(d.version)} • ${esc(d.dateLabel)}</div>
          </div>`).join("");
    body = statutesHtml + memberDocsHtml;
  } else if (state.hubSub === "news") {
    const isMod = canModerateNews();
    const isComm = isCommOfficer();
    const visibleNews = (isMod || isComm)
      ? state.news
      : state.news.filter((n) => getNewsStatus(n) === "PUBLISHED");
    const composerHtml = (isMod || isComm)
      ? renderNewsPublisherCard({ idPrefix: "hubNews", isMod })
      : "";
    const listHtml = visibleNews.length === 0
      ? `<div class="card muted">Aucune annonce publiée pour le moment.</div>`
      : visibleNews.map((n) => renderNewsModerationItem(n, { showModActions: isMod, showAuthorResubmit: isComm })).join("");
    body = composerHtml + listHtml;
  } else if (state.hubSub === "activities") {
    body = state.activities.length === 0
      ? `<div class="card muted">Aucune activité programmée pour le moment.</div>`
      : state.activities.map((a) => `
        <div class="card stack">
          <div class="row-between"><span class="badge gold">${esc(a.type)}</span><span class="muted">${esc(a.organizer)}</span></div>
          <h3>${esc(a.title)}</h3>
          <p class="muted">${esc(a.description)}</p>
          <div class="muted">📅 ${esc(a.dateLabel)} • ${esc(a.timeLabel)} • 📍 ${esc(a.location)}</div>
          <button class="btn btn-outline" data-rsvp="${esc(a.id)}" style="align-self:flex-start;">${state.user ? "Confirmer ma présence" : "Se connecter pour participer"}</button>
        </div>`).join("");
  } else if (state.hubSub === "sections") {
    body = state.sections.length === 0
      ? `<div class="card muted">Aucune section publiée pour le moment.</div>`
      : state.sections.map((s) => `
        <div class="card stack">
          <div class="row-between"><h3>${esc(s.name)}</h3><span class="badge">${esc(s.code)}</span></div>
          <p class="muted">${esc(s.description)}</p>
          <div class="muted">Commune : ${esc(s.commune)} • ${esc(s.meetingSchedule)} • Resp. : ${esc(s.leaderName)}</div>
        </div>`).join("");
  } else {
    const displayedBoard = state.board.length > 0 ? state.board : OFFICIAL_BOARD_ROLES;
    body = `
      <div class="card stack">
        <span class="eyebrow">Art. 5 des Statuts</span>
        <h3>Les 4 organes officiels</h3>
        <ul class="official-list">
          ${OFFICIAL_ORGANS.map((o) => `<li>${esc(o)}</li>`).join("")}
        </ul>
        <p class="muted">${esc(OFFICIAL_INFO.mandatePeriod)}</p>
      </div>
      ${displayedBoard.map((m) => `
        <div class="card stack">
          <h3>${esc(m.position)}</h3>
          <div><strong>${esc(m.fullName)}</strong> — ${esc(m.mandatePeriod)}</div>
          <div class="muted">${esc(m.commission)}</div>
          <p>${esc(m.bio)}</p>
        </div>`).join("")}
    `;
  }

  return `
    <div class="card stack">
      <span class="eyebrow">Vie associative</span>
      <h2>Informations & Organisation</h2>
      <div class="chips">
        ${subs.map(([k, l]) => `<button class="chip ${state.hubSub === k ? "active" : ""}" data-hub="${k}">${l}</button>`).join("")}
      </div>
    </div>
    <div class="stack">${body}</div>
  `;
}

function renderMeetingBoxHtml(p) {
  if (!p.meetingDate && !p.meetingTime && !p.meetingLocation && !p.meetingNote) return "";
  const dt = [p.meetingDate, p.meetingTime].filter(Boolean).join(" à ");
  return `
    <div class="rdv-box">
      <div style="font-weight:700;">📅 Rendez-vous confirmé</div>
      ${dt ? `<div>${esc(dt)}</div>` : ""}
      ${p.meetingLocation ? `<div>Lieu : ${esc(p.meetingLocation)}</div>` : ""}
      ${p.meetingNote ? `<div class="muted" style="color:inherit;opacity:0.86;">${esc(p.meetingNote)}</div>` : ""}
      ${p.meetingScheduledBy ? `<div style="font-size:0.75rem;opacity:0.78;">Fixé par ${esc(p.meetingScheduledBy)}</div>` : ""}
    </div>
  `;
}

function renderProjects() {
  const isBe = isExecutiveBoard();
  const visible = isBe ? state.projects : state.projects.filter((p) => p.authorId === state.user?.uid);
  const filtered = state.projectCategory
    ? visible.filter((p) => p.category === state.projectCategory)
    : visible;
  const defaultPhone = state.profile?.telephone || "";
  return `
    <div class="hero">
      <span class="eyebrow">${isBe ? "Espace Bureau Exécutif (Confidentiel)" : "Mes requêtes de projet"}</span>
      <h2>Projets & Initiatives</h2>
      <p>${isBe
        ? "Seuls les membres du Bureau Exécutif peuvent consulter les requêtes déposées, appeler les porteurs de projet et planifier un rendez-vous."
        : "Soumettez votre idée avec votre numéro de téléphone. Seul le Bureau Exécutif peut consulter votre demande et fixer un rendez-vous."}</p>
    </div>
    <div class="chips">
      <button class="chip ${!state.projectCategory ? "active" : ""}" data-pcat="">Tous (${visible.length})</button>
      ${PROJECT_CATEGORIES.map(([k, l]) => `<button class="chip ${state.projectCategory === k ? "active" : ""}" data-pcat="${k}">${l}</button>`).join("")}
    </div>
    ${!state.user
      ? `<div class="card stack"><p class="muted">Inscrivez-vous ou connectez-vous pour proposer vos initiatives.</p><button class="btn btn-primary" id="projLoginBtn" style="align-self:flex-start;">S'inscrire / Se connecter</button></div>`
      : `<div class="card stack">
          <h3>Proposer une nouvelle requête de projet</h3>
          <form id="newProjectForm" class="stack">
            <div class="grid grid-2">
              <div class="field" style="margin-bottom:0;"><label>Titre *</label><input name="title" required minlength="3" /></div>
              <div class="field" style="margin-bottom:0;"><label>Votre téléphone *</label><input name="authorPhone" type="tel" value="${esc(defaultPhone)}" required minlength="6" placeholder="Ex : 07 00 00 00 00" /></div>
              <div class="field" style="margin-bottom:0;"><label>Localité *</label><input name="locality" value="Bondoukou Centre" required /></div>
              <div class="field" style="margin-bottom:0;"><label>Catégorie</label><select name="category">${PROJECT_CATEGORIES.map(([k, l]) => `<option value="${k}">${l}</option>`).join("")}</select></div>
            </div>
            <div class="field" style="margin-bottom:0;"><label>Description *</label><textarea name="description" rows="2" required minlength="5"></textarea></div>
            <div class="field" style="margin-bottom:0;"><label>Objectifs</label><input name="objectives" /></div>
            <button class="btn btn-primary" type="submit" style="align-self:flex-start;">Soumettre au Bureau Exécutif</button>
          </form>
        </div>`}
    <div class="stack">
      ${filtered.length === 0
        ? `<div class="card muted">${isBe ? "Aucune requête dans cette catégorie." : "Vous n'avez aucune requête de projet dans cette catégorie."}</div>`
        : filtered.map((p) => `
          <div class="card stack">
            <div class="row-between">
              <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
                <span class="badge">${esc(p.status)}</span>
                <span class="badge gold">${esc(p.category)}</span>
              </div>
              <strong>${p.progressPercent ?? 0}%</strong>
            </div>
            <h3>${esc(p.title)}</h3>
            <p class="muted">${esc(p.description)}</p>
            <div class="row-between muted">
              <span>📍 ${esc(p.locality)} • Porteur : <strong>${esc(p.authorName)}</strong></span>
              ${p.authorPhone ? `<span>📞 ${esc(p.authorPhone)}</span>` : ""}
            </div>
            <div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, Math.max(0, p.progressPercent ?? 0))}%"></div></div>
            ${renderMeetingBoxHtml(p)}
            ${isBe ? `
              <div class="divider"></div>
              <div class="row-between">
                <strong>Validation & Rendez-vous (Bureau Exécutif)</strong>
                ${p.authorPhone ? `<a class="btn btn-primary call-btn" href="tel:${esc(String(p.authorPhone).replace(/\s+/g, ""))}">📞 Appeler l'auteur</a>` : ""}
              </div>
              <form class="stack" data-project-rdv-form="${esc(p.id)}">
                <div class="grid grid-2">
                  <div class="field" style="margin-bottom:0;">
                    <label>Statut</label>
                    <select name="status">
                      ${PROJECT_STATUSES.map(([k, l]) => `<option value="${k}" ${(p.status || "SOUMIS") === k ? "selected" : ""}>${l}</option>`).join("")}
                    </select>
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Avancement (%)</label>
                    <input type="number" name="progressPercent" min="0" max="100" value="${Number(p.progressPercent ?? 0)}" />
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Date du rendez-vous</label>
                    <input type="date" name="meetingDate" value="${esc(p.meetingDate || "")}" />
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Heure</label>
                    <input type="time" name="meetingTime" value="${esc(p.meetingTime || "")}" />
                  </div>
                </div>
                <div class="field" style="margin-bottom:0;">
                  <label>Lieu du rendez-vous</label>
                  <input name="meetingLocation" value="${esc(p.meetingLocation || "Siège JCB — Bondoukou Zanzan")}" placeholder="Ex : Siège JCB — Quartier Zanzan" />
                </div>
                <div class="field" style="margin-bottom:0;">
                  <label>Note / Message à l'auteur</label>
                  <input name="meetingNote" value="${esc(p.meetingNote || "")}" placeholder="Ex : Veuillez apporter le budget estimatif" />
                </div>
                <button type="submit" class="btn btn-primary" style="align-self:flex-start;">Valider & Fixer le rendez-vous</button>
              </form>
            ` : ""}
          </div>`).join("")}
    </div>
  `;
}

function renderDues() {
  const year = new Date().getFullYear();
  const mine = state.contributions.filter((c) => c.userId === state.user?.uid && c.year === year);
  return `
    <div class="hero">
      <span class="badge gold" style="align-self:flex-start;">COTISATION MENSUELLE OFFICIELLE</span>
      <h2>200 FCFA / mois</h2>
      <p>Aucun paiement n'est validé automatiquement : chaque versement reste « En attente » jusqu'à confirmation manuelle par la Trésorerie Générale.</p>
    </div>
    ${!state.user
      ? `<div class="card stack"><p class="muted">Inscrivez-vous ou connectez-vous pour consulter votre grille de cotisations ${year} et déclarer un versement.</p><button class="btn btn-primary" id="duesLoginBtn" style="align-self:flex-start;">S'inscrire / Se connecter</button></div>`
      : `
        <div class="card stack">
          <h3>Calendrier personnel ${year}</h3>
          <div class="dues-grid">
            ${MONTHS_FR.map((m, i) => {
              const rec = mine.find((x) => x.month === i + 1);
              const cls = rec ? rec.status.toLowerCase() : "";
              const lbl = rec ? (rec.status === "CONFIRMED" ? "Payé" : rec.status === "PENDING" ? "Attente" : "Refusé") : "Dû";
              return `<div class="month-cell ${cls}"><div>${m.slice(0, 3)}</div><div>${lbl}</div></div>`;
            }).join("")}
          </div>
        </div>
        <div class="card stack">
          <h3>Déclarer un versement (${year})</h3>
          <form id="duesForm" class="stack">
            <div class="grid grid-2">
              <div class="field"><label>Mois</label><select name="month">${MONTHS_FR.map((m, i) => `<option value="${i + 1}" ${i === new Date().getMonth() ? "selected" : ""}>${m}</option>`).join("")}</select></div>
              <div class="field"><label>Montant (min 200 FCFA)</label><input name="amount" type="number" min="200" value="200" required /></div>
              <div class="field"><label>Mode</label><select name="method"><option value="ORANGE_MONEY">Orange Money</option><option value="MTN_MONEY">MTN MoMo</option><option value="MOOV_MONEY">Moov Money</option><option value="WAVE">Wave</option><option value="ESPECES">Espèces</option><option value="VIREMENT">Virement</option></select></div>
              <div class="field"><label>Référence</label><input name="reference" placeholder="Optionnel" /></div>
            </div>
            <button class="btn btn-primary" type="submit" style="align-self:flex-start;">Enregistrer (En attente)</button>
          </form>
        </div>
        <div class="stack">
          ${state.contributions.map((c) => `
            <div class="card stack">
              <div class="row-between">
                <strong>${esc(MONTHS_FR[(c.month - 1) % 12] || "Mois")} ${c.year} • ${c.amountFcfa} FCFA</strong>
                <span class="badge ${c.status === "CONFIRMED" ? "" : c.status === "PENDING" ? "warn" : "err"}">${esc(c.status)}</span>
              </div>
              <div class="muted">${esc(c.memberName)} • ${esc(c.paymentMethod)} ${c.receiptCode ? `• Reçu : ${esc(c.receiptCode)}` : ""}</div>
              ${state.isAdmin && c.status === "PENDING" ? `
                <div class="row-between">
                  <button class="btn btn-outline" data-contrib-reject="${esc(c.id)}">Refuser</button>
                  <button class="btn btn-primary" data-contrib-confirm="${esc(c.id)}">Confirmer</button>
                </div>` : ""}
            </div>`).join("")}
        </div>
      `}
  `;
}

function renderProfile() {
  if (!state.user) {
    const mode = state.authMode || "register";
    return `
      <div class="card stack" style="max-width:560px;width:100%;margin:0 auto;padding:28px 22px;">
        <div style="display:flex;flex-direction:column;align-items:center;text-align:center;gap:10px;">
          <div class="logo-ring large" id="authLogoPreview"></div>
          <span class="eyebrow">Portail membre JCB</span>
          <h2>${mode === "register" ? "Créer un compte membre" : mode === "reset" ? "Réinitialiser le mot de passe" : "Connexion membre"}</h2>
          <p class="muted">Utilisez votre adresse e-mail et votre mot de passe pour accéder à l'espace web synchronisé avec la base JCB.</p>
        </div>

        <div class="chips" style="justify-content:center;">
          <button type="button" class="chip ${mode === "register" ? "active" : ""}" data-authmode="register">Inscription</button>
          <button type="button" class="chip ${mode === "login" ? "active" : ""}" data-authmode="login">Connexion</button>
          <button type="button" class="chip ${mode === "reset" ? "active" : ""}" data-authmode="reset">Mot de passe oublié</button>
        </div>

        ${state.authError ? `<div class="card" style="background:var(--error-container);color:var(--on-error-container);border:none;font-size:0.86rem;">${esc(state.authError)}</div>` : ""}
        ${state.authSuccess ? `<div class="card" style="background:var(--primary-container);color:var(--on-primary-container);border:none;font-size:0.86rem;">${esc(state.authSuccess)}</div>` : ""}

        ${mode === "register" ? `
          <form id="registerForm" class="stack">
            <div class="grid grid-2">
              <div class="field" style="margin-bottom:0;"><label>Prénoms *</label><input name="prenoms" required minlength="1" autocomplete="given-name" /></div>
              <div class="field" style="margin-bottom:0;"><label>Nom *</label><input name="nom" required minlength="1" autocomplete="family-name" /></div>
              <div class="field" style="margin-bottom:0;"><label>Téléphone *</label><input name="telephone" type="tel" required minlength="6" placeholder="07 00 00 00 00" autocomplete="tel" /></div>
              <div class="field" style="margin-bottom:0;"><label>Commune *</label><input name="commune" value="Bondoukou" required minlength="2" /></div>
            </div>
            <div class="field" style="margin-bottom:0;"><label>Adresse e-mail *</label><input name="email" type="email" required autocomplete="email" placeholder="exemple@email.com" /></div>
            <div class="grid grid-2">
              <div class="field" style="margin-bottom:0;"><label>Mot de passe * (min. 6 caractères)</label><input name="password" type="password" required minlength="6" autocomplete="new-password" /></div>
              <div class="field" style="margin-bottom:0;"><label>Confirmer le mot de passe *</label><input name="confirmPassword" type="password" required minlength="6" autocomplete="new-password" /></div>
            </div>
            <label style="display:flex;align-items:flex-start;gap:8px;font-size:0.84rem;color:var(--ink-muted);cursor:pointer;">
              <input name="consent" type="checkbox" required style="width:auto;margin-top:3px;" />
              <span>J'accepte les statuts, le règlement intérieur et le traitement de mes informations d'adhésion par la JCB.</span>
            </label>
            <button class="btn btn-primary" type="submit" ${state.authBusy ? "disabled" : ""}>${state.authBusy ? "Création du compte…" : "S'inscrire"}</button>
          </form>
        ` : mode === "login" ? `
          <form id="loginForm" class="stack">
            <div class="field" style="margin-bottom:0;"><label>Adresse e-mail *</label><input name="email" type="email" required autocomplete="email" placeholder="exemple@email.com" /></div>
            <div class="field" style="margin-bottom:0;"><label>Mot de passe *</label><input name="password" type="password" required autocomplete="current-password" /></div>
            <button class="btn btn-primary" type="submit" ${state.authBusy ? "disabled" : ""}>${state.authBusy ? "Connexion…" : "Se connecter"}</button>
          </form>
        ` : `
          <form id="resetForm" class="stack">
            <div class="field" style="margin-bottom:0;"><label>Votre adresse e-mail *</label><input name="email" type="email" required autocomplete="email" placeholder="exemple@email.com" /></div>
            <button class="btn btn-primary" type="submit" ${state.authBusy ? "disabled" : ""}>${state.authBusy ? "Envoi…" : "Envoyer le lien de réinitialisation"}</button>
          </form>
        `}
      </div>
      ${renderApkDownloadCardHtml()}
    `;
  }

  const p = state.profile;
  if (state.authBusy && !p) {
    return `<div class="card stack" style="text-align:center;padding:32px;"><h3>Création de votre profil membre…</h3><p class="muted">Enregistrement dans la base partagée JCB.</p></div>`;
  }
  if (!p && !state.isAdmin) {
    return `
      <div class="card stack">
        <span class="eyebrow">Adhésion</span>
        <h2>Compléter mon profil membre</h2>
        <form id="onboardingForm" class="stack">
          <div class="grid grid-2">
            <div class="field"><label>Nom *</label><input name="nom" required /></div>
            <div class="field"><label>Prénoms *</label><input name="prenoms" required /></div>
            <div class="field"><label>Téléphone *</label><input name="telephone" required minlength="6" /></div>
            <div class="field"><label>Commune *</label><input name="commune" value="Bondoukou" required /></div>
          </div>
          <button class="btn btn-primary" type="submit" style="align-self:flex-start;">Envoyer ma demande</button>
        </form>
      </div>
    `;
  }

  const fullName = p ? `${p.prenoms} ${p.nom}`.trim() : (state.user.displayName || state.user.email);
  const memberNo = p?.memberNumber || "EN-ATTENTE";
  const verifyPayload = `JCB-VERIFY:${memberNo}`;
  const qrImgUrl = `https://api.qrserver.com/v1/create-qr-code/?size=180x180&color=073A23&data=${encodeURIComponent(verifyPayload)}`;

  return `
    ${!state.user.emailVerified ? `
      <div class="card stack" style="background:var(--warning-container);color:var(--on-warning-container);border:none;">
        <strong>Adresse e-mail non vérifiée (${esc(state.user.email || "")})</strong>
        <div style="font-size:0.86rem;">Ouvrez le lien reçu dans votre boîte mail pour valider définitivement votre compte (et vos accès vérifiés).</div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          <button class="btn btn-primary" id="resendVerifyBtn" type="button">Renvoyer le lien</button>
          <button class="btn btn-outline" id="refreshVerifyBtn" type="button" style="border-color:currentColor;color:inherit;">J'ai vérifié mon e-mail</button>
        </div>
      </div>` : ""}
    <div class="member-card">
      <div class="row-between">
        <div style="display:flex;align-items:center;gap:12px;">
          <div class="logo-ring" id="cardLogoPreview"></div>
          <div>
            <div class="eyebrow">JCB • BONDOUKOU</div>
            <div style="font-size:0.8rem;opacity:0.85;">Carte Numérique de Membre</div>
          </div>
        </div>
        <span class="badge gold">${esc(p?.status || (state.isAdmin ? "ACTIVE" : "PENDING"))}</span>
      </div>
      <div class="divider" style="background:rgba(255,255,255,0.2);"></div>
      <div class="member-card-body">
        <div class="stack" style="gap:4px;">
          <h2 style="color:#fff;">${esc(fullName)}</h2>
          <div style="color:var(--gold);font-weight:700;">${esc(state.isAdmin ? "Membre vérifié" : (p?.role || "MEMBER"))}</div>
          <div style="font-size:0.72rem;opacity:0.72;margin-top:6px;">IDENTIFIANT OFFICIEL</div>
          <div class="mono" style="font-weight:700;">${esc(memberNo)}</div>
        </div>
        <div style="text-align:center;">
          <div class="qr-box"><img src="${qrImgUrl}" alt="QR code de vérification non-PII" style="width:100%;height:100%;" /></div>
          <div style="font-size:0.7rem;opacity:0.78;margin-top:4px;">Sans données PII</div>
        </div>
      </div>
    </div>
    ${(() => {
      const myProjects = state.projects.filter((x) => x.authorId === state.user?.uid);
      const defaultPhone = p?.telephone || "";
      return `
      <div class="card stack">
        <div class="row-between">
          <h3>Mes requêtes de projet</h3>
          <span class="badge">${myProjects.length}</span>
        </div>
        <p class="muted">Soumettez une requête avec votre numéro de téléphone. Seul le Bureau Exécutif pourra consulter votre dossier et fixer un rendez-vous.</p>
        <form id="profileProjectForm" class="stack">
          <div class="grid grid-2">
            <div class="field" style="margin-bottom:0;"><label>Titre du projet *</label><input name="title" required minlength="3" placeholder="Ex : Atelier numérique pour jeunes" /></div>
            <div class="field" style="margin-bottom:0;"><label>Votre téléphone *</label><input name="authorPhone" type="tel" value="${esc(defaultPhone)}" required minlength="6" placeholder="Ex : 07 00 00 00 00" /></div>
            <div class="field" style="margin-bottom:0;"><label>Localité *</label><input name="locality" value="${esc(p?.commune || "Bondoukou Centre")}" required /></div>
            <div class="field" style="margin-bottom:0;"><label>Catégorie</label><select name="category">${PROJECT_CATEGORIES.map(([k, l]) => `<option value="${k}">${l}</option>`).join("")}</select></div>
          </div>
          <div class="field" style="margin-bottom:0;"><label>Description *</label><textarea name="description" rows="2" required minlength="5" placeholder="Présentez votre initiative…"></textarea></div>
          <button type="submit" class="btn btn-primary" style="align-self:flex-start;">Soumettre ma requête au BE</button>
        </form>
        ${myProjects.length === 0
          ? `<p class="muted">Aucune requête envoyée pour le moment.</p>`
          : myProjects.map((proj) => `
            <div style="padding:12px;border-radius:14px;background:var(--surface-variant);" class="stack">
              <div class="row-between">
                <strong>${esc(proj.title)}</strong>
                <span class="badge">${esc(proj.status)}</span>
              </div>
              <div class="muted">📍 ${esc(proj.locality)}${proj.authorPhone ? ` • 📞 ${esc(proj.authorPhone)}` : ""}</div>
              ${renderMeetingBoxHtml(proj)}
            </div>`).join("")}
      </div>`;
    })()}
    ${canAccessConsole() ? `
      <div class="card row-between" style="border:1.5px solid rgba(217,164,25,0.55);background:linear-gradient(135deg,var(--surface) 0%,var(--secondary-container) 100%);">
        <div style="flex:1;min-width:220px;">
          <span class="eyebrow">Administration & Secrétariat Général</span>
          <h3>${state.isAdmin ? "Tableau de bord Administrateur" : "Console Secrétariat Général"}</h3>
          <p class="muted">Créez et gérez les sections locales, attribuez des rôles et sections aux membres, validez les adhésions et publiez les annonces.</p>
        </div>
        <button type="button" class="btn btn-primary" id="openConsoleBtn">Ouvrir la console →</button>
      </div>` : ""}
    <div class="card stack">
      <div class="row-between">
        <div>
          <h3>Notifications officielles JCB</h3>
          <p class="muted">Rappel automatique toutes les 20 minutes pour toute annonce non lue.</p>
        </div>
        ${typeof window !== "undefined" && "Notification" in window ? `
          <div class="notif-actions-bar">
            ${Notification.permission !== "granted"
              ? `<button type="button" class="btn btn-primary" id="profileEnableNotifBtn">🔔 Activer alertes navigateur</button>`
              : `<button type="button" class="btn btn-outline" id="profileToggleNotifBtn">${state.notifPaused ? "▶️ Reprendre (20 min)" : "⏸️ Mettre en pause"}</button>`}
          </div>` : ""}
      </div>
      ${state.notifications.length === 0
        ? `<p class="muted">Aucune notification.</p>`
        : state.notifications.slice(0, 6).map((n) => `
          <div style="padding:10px;border-radius:12px;background:var(--surface-variant);">
            <div class="row-between"><strong>JCB • ${esc(n.title)}</strong><span class="badge">${esc(n.type)}</span></div>
            <div class="muted">${esc(n.message)}</div>
          </div>`).join("")}
    </div>
    ${renderApkDownloadCardHtml()}
  `;
}

function renderAdmin() {
  if (!canAccessConsole()) {
    return `<div class="card muted">Accès réservé à l'Administrateur et au Secrétaire Général de la JCB.</div>`;
  }
  const activeMembers = state.allUsers.filter((u) => u.status === "ACTIVE").length;
  const pendingReqs = state.requests.filter((r) => r.status === "PENDING");
  const pendingNews = state.news.filter((n) => getNewsStatus(n) === "PENDING");
  const totalConfirmed = state.contributions.filter((c) => c.status === "CONFIRMED").reduce((a, b) => a + (b.amountFcfa || 0), 0);
  const subs = [
    ["overview", "Aperçu"],
    ["news", `Annonces (${pendingNews.length > 0 ? `${pendingNews.length} en att.` : state.news.length})`],
    ["sections", `Sections (${state.sections.length})`],
    ["requests", `Demandes (${pendingReqs.length})`],
    ["members", `Membres (${state.allUsers.length})`],
    ...(state.isAdmin ? [
      ["president", "Photos & Textes"],
      ["branding", "Logo & Web"],
      ["board", `Bureau (${state.board.length})`],
    ] : []),
    ["audit", "Audit"],
  ];
  if (!state.isAdmin && ["president", "branding", "board"].includes(state.adminSub)) {
    state.adminSub = "overview";
  }
  const roleOptionsForActor = (selectedRole) =>
    JCB_ROLES
      .filter(([k]) => state.isAdmin || k !== "SUPER_ADMIN")
      .map(([k, l]) => `<option value="${k}" ${selectedRole === k ? "selected" : ""}>${l}</option>`)
      .join("");

  let body = "";
  if (state.adminSub === "overview") {
    body = `
      <div class="grid grid-4">
        <div class="kpi"><div class="val">${activeMembers}</div><div class="lbl">Membres validés</div></div>
        <div class="kpi"><div class="val">${state.sections.length}</div><div class="lbl">Sections actives</div></div>
        <div class="kpi"><div class="val">${pendingReqs.length}</div><div class="lbl">Adhésions att.</div></div>
        <div class="kpi"><div class="val">${pendingNews.length}</div><div class="lbl">Annonces att.</div></div>
      </div>
      <div class="card row-between">
        <div>
          <h3>Gestion des Sections &amp; Affectation de rôles</h3>
          <p class="muted">Créez les sections locales de la JCB et intégrez les membres en leur attribuant un rôle et une section.</p>
        </div>
        <button class="btn btn-primary" data-admin="sections">Gérer les sections</button>
      </div>
      <div class="card row-between">
        <div>
          <h3>Publication des annonces à l'accueil</h3>
          <p class="muted">Le Secrétaire Général publie les annonces (image, titre, texte) et valide, signale ou refuse les propositions des Chargés de Communication.</p>
        </div>
        <button class="btn btn-primary" data-admin="news">Gérer les annonces</button>
      </div>
      ${state.isAdmin ? `
        <div class="card row-between">
          <div>
            <h3>Mot du Président &amp; Photo officielle</h3>
            <p class="muted">Remplacez l'illustration par une photo des réunions officielles et mettez à jour le message affiché à l'accueil (cotisations confirmées : ${totalConfirmed} F).</p>
          </div>
          <button class="btn btn-primary" data-admin="president">Modifier le Mot du Président</button>
        </div>` : ""}
    `;
  } else if (state.adminSub === "sections") {
    const editingSec = state.editingSectionId ? state.sections.find((s) => s.id === state.editingSectionId) : null;
    const assignableUsers = state.allUsers.filter((u) => state.isAdmin || u.role !== "SUPER_ADMIN");
    body = `
      <div class="card stack">
        <div class="row-between">
          <div>
            <span class="eyebrow">Secrétariat Général • Organisation</span>
            <h3>${editingSec ? `Modifier la section : ${esc(editingSec.name)}` : "Créer une nouvelle section"}</h3>
          </div>
          ${editingSec ? `<button type="button" class="btn btn-outline" id="secCancelEditBtn">Annuler la modification</button>` : ""}
        </div>
        <p class="muted">Définissez les sections territoriales ou thématiques de la JCB. Chaque membre intégré reçoit automatiquement une notification officielle.</p>
        <form id="sectionForm" class="stack" data-editing-section="${esc(editingSec?.id || "")}">
          <div class="grid grid-2">
            <div class="field" style="margin-bottom:0;"><label>Nom de la section *</label><input name="name" required minlength="2" maxlength="100" value="${esc(editingSec?.name || "")}" placeholder="Ex : Section Bondoukou Zanzan" /></div>
            <div class="field" style="margin-bottom:0;"><label>Code court *</label><input name="code" required minlength="2" maxlength="20" value="${esc(editingSec?.code || "")}" placeholder="Ex : BDK-ZNZ" /></div>
            <div class="field" style="margin-bottom:0;"><label>Commune / Zone *</label><input name="commune" required minlength="2" maxlength="80" value="${esc(editingSec?.commune || "Bondoukou")}" placeholder="Ex : Zanzan / Gontougo" /></div>
            <div class="field" style="margin-bottom:0;"><label>Calendrier de réunion</label><input name="meetingSchedule" maxlength="120" value="${esc(editingSec?.meetingSchedule || "")}" placeholder="Ex : 1er samedi du mois • 15h" /></div>
            <div class="field" style="margin-bottom:0;"><label>Responsable désigné</label><input name="leaderName" maxlength="100" value="${esc(editingSec?.leaderName || "")}" placeholder="Nom du responsable de section" /></div>
            <div class="field" style="margin-bottom:0;"><label>Titre du responsable</label><input name="leaderRole" maxlength="80" value="${esc(editingSec?.leaderRole || "Responsable de section")}" placeholder="Ex : Responsable de section" /></div>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Description &amp; mission</label>
            <textarea name="description" rows="2" maxlength="500" placeholder="Mission locale et périmètre d'action…">${esc(editingSec?.description || "")}</textarea>
          </div>
          <button type="submit" class="btn btn-primary" style="align-self:flex-start;">${editingSec ? "Enregistrer la section" : "Créer la section"}</button>
        </form>
      </div>
      ${state.sections.length === 0
        ? `<div class="card muted">Aucune section créée pour le moment.</div>`
        : state.sections.map((s) => {
          const secMembers = state.allUsers.filter((u) => u.sectionId === s.id);
          return `
            <div class="card stack section-admin-card">
              <div class="row-between">
                <div>
                  <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap;">
                    <h3>${esc(s.name)}</h3>
                    <span class="badge">${esc(s.code || "SEC")}</span>
                    <span class="badge gold">${secMembers.length} membre${secMembers.length > 1 ? "s" : ""}</span>
                  </div>
                  <div class="muted">${esc(s.commune || "")}${s.meetingSchedule ? ` • ${esc(s.meetingSchedule)}` : ""}${s.leaderName ? ` • Resp. : ${esc(s.leaderName)}` : ""}</div>
                </div>
                <button type="button" class="btn btn-outline" data-sec-edit="${esc(s.id)}">Modifier</button>
              </div>
              ${s.description ? `<p class="muted">${esc(s.description)}</p>` : ""}
              ${secMembers.length > 0 ? `
                <div class="section-members-list">
                  ${secMembers.map((m) => `<span class="member-pill">${esc(`${m.prenoms || ""} ${m.nom || ""}`.trim() || m.email || m.id)} • ${esc(JCB_ROLES.find(([k]) => k === m.role)?.[1] || m.role || "Membre")}</span>`).join("")}
                </div>` : `<div class="muted">Aucun membre rattaché à cette section.</div>`}
              ${assignableUsers.length > 0 ? `
                <div class="divider"></div>
                <form class="stack" data-sec-assign-form="${esc(s.id)}">
                  <strong style="font-size:0.88rem;">Intégrer un membre &amp; attribuer un rôle dans « ${esc(s.name)} »</strong>
                  <div class="grid grid-2">
                    <div class="field" style="margin-bottom:0;">
                      <label>Membre</label>
                      <select name="userId" required>
                        ${assignableUsers.map((u) => `<option value="${esc(u.userId || u.id)}">${esc(`${u.prenoms || ""} ${u.nom || ""}`.trim() || u.email || u.id)} (${esc(u.memberNumber || u.status || "")})</option>`).join("")}
                      </select>
                    </div>
                    <div class="field" style="margin-bottom:0;">
                      <label>Rôle attribué</label>
                      <select name="role" required>
                        ${roleOptionsForActor("SECTION_LEADER")}
                      </select>
                    </div>
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Fonction précise (optionnel)</label>
                    <input name="fonction" maxlength="100" placeholder="Ex : Secrétaire de section, Chargé de mobilisation…" />
                  </div>
                  <button type="submit" class="btn btn-primary" style="align-self:flex-start;">Intégrer à cette section</button>
                </form>` : ""}
            </div>`;
        }).join("")}
    `;
  } else if (state.adminSub === "president" && state.isAdmin) {
    const pm = state.presidentMessage;
    const previewUrl = state.removePresidentPhoto
      ? null
      : (isSafeLogoUrl(state.pendingPresidentPhotoUrl)
          ? state.pendingPresidentPhotoUrl
          : (isSafeLogoUrl(pm?.photoDataUrl) ? pm.photoDataUrl : null));
    const displayPhoto = previewUrl || `${ASSETS}/img_jcb_community.jpg`;
    const curTitle = (pm?.title || "").trim() || "Bâtir ensemble l'avenir de Bondoukou";
    const curMessage = (pm?.message || "").trim() ||
      "Chers membres et partenaires de la Jeunesse Consciente de Bondoukou, notre engagement collectif repose sur l'unité, la formation, le travail et la solidarité. Chaque rencontre, chaque cotisation et chaque projet contribuent à faire rayonner notre jeunesse dans le Gontougo.";
    const curSignature = (pm?.signature || "").trim() || "La Présidence — JCB Bondoukou";
    body = `
      <div class="card stack">
        <div class="row-between">
          <div>
            <span class="eyebrow">Accueil • Mot du Président</span>
            <h3>Photo officielle & Message du Président</h3>
          </div>
          ${pm?.version ? `<span class="badge gold">v${esc(pm.version)}</span>` : ""}
        </div>
        <p class="muted">Choisissez une photo des réunions officielles (pour remplacer l'image par défaut) et rédigez le titre et le message affichés dans l'encadré « Mot du Président » à l'accueil.</p>
        <div class="president-media zoomable" role="button" tabindex="0" data-zoom-img="${esc(displayPhoto)}" data-zoom-alt="Aperçu photo Mot du Président">
          <img class="news-media-bg" src="${esc(displayPhoto)}" alt="" aria-hidden="true" />
          <img class="news-media-fg" src="${esc(displayPhoto)}" alt="Aperçu photo Mot du Président" />
          <span class="news-zoom-hint" aria-hidden="true">🔍 Agrandir</span>
        </div>
        <form id="presidentMessageForm" class="stack">
          <div class="field" style="margin-bottom:0;">
            <label>Photo officielle de réunion (PNG, JPG ou WebP)</label>
            <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
              <input type="file" id="presFileInput" accept="image/png,image/jpeg,image/webp" style="flex:1;min-width:200px;" />
              ${previewUrl ? `<button type="button" class="btn btn-outline" id="presResetPhotoBtn">Image par défaut</button>` : ""}
            </div>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Ou coller une URL HTTPS d'image</label>
            <div style="display:flex;gap:8px;">
              <input type="url" id="presUrlInput" placeholder="https://..." value="${esc(pm?.photoDataUrl?.startsWith("https://") && !state.removePresidentPhoto ? pm.photoDataUrl : "")}" />
              <button type="button" class="btn btn-outline" id="presPreviewUrlBtn">Aperçu</button>
            </div>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Titre du Mot du Président *</label>
            <input name="title" required minlength="2" maxlength="160" value="${esc(curTitle)}" placeholder="Ex : Cap sur l'insertion des jeunes en 2026" />
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Message du Président *</label>
            <textarea name="message" rows="6" required minlength="5" maxlength="4000" placeholder="Rédigez le mot du Président…">${esc(curMessage)}</textarea>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Signature</label>
            <input name="signature" maxlength="120" value="${esc(curSignature)}" placeholder="Ex : Le Président — JCB Bondoukou" />
          </div>
          <div class="news-actions">
            <button type="submit" class="btn btn-primary">Enregistrer le Mot du Président</button>
          </div>
        </form>
      </div>
      ${[
        {
          id: "hero_banner",
          heading: "Bannière d'accueil (Hero — App & Web)",
          desc: "Remplace l'illustration de fond en haut de l'accueil (Android & Web) et de la page À propos (Web) par une vraie photo de vos séminaires.",
          fallback: `${ASSETS}/img_jcb_hero.jpg`,
          defaultEyebrow: "Bondoukou • Région du Gontougo",
          defaultTitle: "Jeunesse Consciente de Bondoukou",
          defaultSubtitle: "Portail officiel de la jeunesse de Bondoukou et du Gontougo.",
        },
        {
          id: "identity_banner",
          heading: "Bannière Identité & Vision (À propos Web)",
          desc: "Remplace la photo par défaut de la section « Notre Identité — Histoire, Vision & Mission » sur la page À propos.",
          fallback: `${ASSETS}/img_jcb_community.jpg`,
          defaultEyebrow: "Objectifs officiels (Art. 3 Statuts & Art. 2 RI)",
          defaultTitle: "Notre Identité — Histoire, Vision & Mission",
          defaultSubtitle: "Découvrez l'histoire, les objectifs et la vision de la Jeunesse Consciente de Bondoukou.",
        },
        {
          id: "projects_banner",
          heading: "Bannière Projets & Développement (App & Web)",
          desc: "Remplace la photo par défaut en haut de l'écran Projets (Android) et de la section Repères statutaires (Web).",
          fallback: `${ASSETS}/img_jcb_project_eco.jpg`,
          defaultEyebrow: "MODULE STRATÉGIQUE",
          defaultTitle: "Projets & Initiatives",
          defaultSubtitle: "De la soumission au bilan final pour le développement de Bondoukou.",
        },
      ].map((slot) => {
        const b = state.siteBanners[slot.id];
        const removed = Boolean(state.removeBannerPhoto[slot.id]);
        const pending = state.pendingBannerPhotos[slot.id];
        const pUrl = removed ? null : (isSafeLogoUrl(pending) ? pending : (isSafeLogoUrl(b?.photoDataUrl) ? b.photoDataUrl : null));
        const img = pUrl || slot.fallback;
        return `
        <div class="card stack">
          <div class="row-between">
            <div>
              <span class="eyebrow">Zone personnalisable</span>
              <h3>${esc(slot.heading)}</h3>
            </div>
            ${b?.version ? `<span class="badge gold">v${esc(b.version)}</span>` : ""}
          </div>
          <p class="muted">${esc(slot.desc)}</p>
          <div class="president-media zoomable" role="button" tabindex="0" data-zoom-img="${esc(img)}" data-zoom-alt="Aperçu ${esc(slot.heading)}">
            <img class="news-media-bg" src="${esc(img)}" alt="" aria-hidden="true" />
            <img class="news-media-fg" src="${esc(img)}" alt="Aperçu ${esc(slot.heading)}" />
            <span class="news-zoom-hint" aria-hidden="true">🔍 Agrandir</span>
          </div>
          <form class="stack" data-banner-form="${esc(slot.id)}">
            <div class="field" style="margin-bottom:0;">
              <label>Photo réelle de séminaire (PNG, JPG ou WebP)</label>
              <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;">
                <input type="file" data-banner-file="${esc(slot.id)}" accept="image/png,image/jpeg,image/webp" style="flex:1;min-width:200px;" />
                ${pUrl ? `<button type="button" class="btn btn-outline" data-banner-reset="${esc(slot.id)}">Image par défaut</button>` : ""}
              </div>
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Ou coller une URL HTTPS d'image</label>
              <div style="display:flex;gap:8px;">
                <input type="url" data-banner-url="${esc(slot.id)}" placeholder="https://..." value="${esc(b?.photoDataUrl?.startsWith("https://") && !removed ? b.photoDataUrl : "")}" />
                <button type="button" class="btn btn-outline" data-banner-preview="${esc(slot.id)}">Aperçu</button>
              </div>
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Sur-titre / Badge</label>
              <input name="eyebrow" maxlength="120" value="${esc((b?.eyebrow || "").trim() || slot.defaultEyebrow)}" />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Titre *</label>
              <input name="title" required minlength="2" maxlength="160" value="${esc((b?.title || "").trim() || slot.defaultTitle)}" />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Texte / Sous-titre</label>
              <textarea name="subtitle" rows="3" maxlength="600">${esc((b?.subtitle || "").trim() || slot.defaultSubtitle)}</textarea>
            </div>
            <div class="news-actions">
              <button type="submit" class="btn btn-primary">Enregistrer cette zone</button>
            </div>
          </form>
        </div>`;
      }).join("")}
    `;
  } else if (state.adminSub === "news") {
    body = renderNewsPublisherCard({ idPrefix: "adminNews", isMod: true }) + (
      state.news.length === 0
        ? `<div class="card muted">Aucune annonce enregistrée pour le moment.</div>`
        : state.news.map((n) => renderNewsModerationItem(n, { showModActions: true, showAuthorResubmit: false })).join("")
    );
  } else if (state.adminSub === "branding" && state.isAdmin) {
    body = `
      <div class="card stack">
        <h3>Logo officiel synchronisé (Android + Web)</h3>
        <p class="muted">Tout changement effectué ici s'applique instantanément avec une animation fluide sur l'application mobile Android et sur cet espace web.</p>
        <div class="hero" style="flex-direction:row;align-items:center;gap:18px;padding:18px;">
          <div class="logo-ring large" id="adminLogoPreview"></div>
          <div>
            <h3 style="color:#fff;">JCB Bondoukou</h3>
            <div style="color:var(--gold);font-size:0.86rem;">
              ${state.pendingLogoDataUrl ? "Nouveau logo prêt à appliquer" : state.branding?.logoDataUrl ? `Logo personnalisé actif (v${state.branding.logoVersion ?? 1})` : "Emblème officiel par défaut"}
            </div>
          </div>
        </div>
        <div class="field">
          <label>Choisir une image PNG/JPG/WebP depuis votre ordinateur ou téléphone</label>
          <input type="file" id="logoFileInput" accept="image/png,image/jpeg,image/webp" />
        </div>
        <div class="field">
          <label>Ou coller une URL HTTPS</label>
          <div style="display:flex;gap:8px;">
            <input type="url" id="logoUrlInput" placeholder="https://..." />
            <button class="btn btn-outline" id="previewLogoUrlBtn" type="button">Aperçu</button>
          </div>
        </div>
        <div class="row-between">
          <button class="btn btn-outline" id="resetLogoBtn" type="button">Emblème par défaut</button>
          <button class="btn btn-primary" id="applyLogoBtn" type="button" ${state.pendingLogoDataUrl ? "" : "disabled"}>Appliquer en temps réel</button>
        </div>
        <div class="divider"></div>
        <div class="field">
          <label>URL publique de cet espace web (partagée avec l'application Android)</label>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <input type="url" id="webPortalUrlInput" value="${esc(state.branding?.webPortalUrl || "")}" placeholder="https://votre-site.github.io/..." style="flex:1;min-width:220px;" />
            <button class="btn btn-primary" id="saveWebUrlBtn" type="button">Enregistrer</button>
          </div>
        </div>
      </div>
      <div class="card stack">
        <div class="row-between">
          <h3>Mise à jour APK Android (GitHub)</h3>
          <span class="badge gold">
            ${state.appUpdate?.versionName ? `Diffusée : v${esc(state.appUpdate.versionName)} (#${esc(state.appUpdate.versionCode)})` : (state.githubVersion?.versionName ? `GitHub : v${esc(state.githubVersion.versionName)} (#${esc(state.githubVersion.versionCode)})` : "Non publiée")}
          </span>
        </div>
        <p class="muted">
          À chaque nouvelle version poussée sur GitHub, GitHub Actions génère automatiquement l'APK dans les Releases. Publiez la version ici pour alerter instantanément tous les utilisateurs Android dans l'application.
        </p>
        <form id="appUpdateForm" class="stack">
          <div class="grid grid-2">
            <div class="field" style="margin-bottom:0;">
              <label>Numéro de build (versionCode) *</label>
              <input name="versionCode" type="number" min="1" required value="${esc(state.appUpdate?.versionCode || state.githubVersion?.versionCode || 2)}" />
            </div>
            <div class="field" style="margin-bottom:0;">
              <label>Nom de version (versionName) *</label>
              <input name="versionName" required placeholder="Ex : 1.2.0" value="${esc(state.appUpdate?.versionName || state.githubVersion?.versionName || "1.1.0")}" />
            </div>
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Lien HTTPS de téléchargement de l'APK *</label>
            <input name="apkUrl" type="url" required placeholder="https://github.com/.../JCB-Bondoukou.apk" value="${esc(state.appUpdate?.apkUrl || state.githubVersion?.apkUrl || DEFAULT_APK_URL)}" />
          </div>
          <div class="field" style="margin-bottom:0;">
            <label>Notes de mise à jour (affichées aux membres)</label>
            <textarea name="releaseNotes" rows="2" maxlength="1000" placeholder="Nouveautés, améliorations et corrections…">${esc(state.appUpdate?.releaseNotes || state.githubVersion?.releaseNotes || "")}</textarea>
          </div>
          <label style="display:flex;align-items:center;gap:8px;font-size:0.86rem;cursor:pointer;">
            <input type="checkbox" name="mandatory" ${state.appUpdate?.mandatory ? "checked" : ""} style="width:auto;" />
            <span>Rendre cette mise à jour obligatoire</span>
          </label>
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            <button type="submit" class="btn btn-primary">Notifier tous les utilisateurs Android</button>
            ${state.githubVersion ? `<button type="button" class="btn btn-outline" id="fillFromGithubBtn">Charger version.json (v${esc(state.githubVersion.versionName)})</button>` : ""}
          </div>
        </form>
      </div>
    `;
  } else if (state.adminSub === "requests") {
    body = pendingReqs.length === 0
      ? `<div class="card muted">Aucune demande en attente.</div>`
      : pendingReqs.map((r) => `
        <div class="card row-between">
          <div><strong>${esc(r.prenoms)} ${esc(r.nom)}</strong><div class="muted">${esc(r.commune)} • ${esc(r.telephone)}</div></div>
          <div style="display:flex;gap:8px;">
            <button class="btn btn-outline" data-req-reject="${esc(r.userId)}">Refuser</button>
            <button class="btn btn-primary" data-req-approve="${esc(r.userId)}">Valider</button>
          </div>
        </div>`).join("");
  } else if (state.adminSub === "members") {
    const q = state.memberSearch.trim().toLowerCase();
    const list = state.allUsers.filter((u) =>
      !q ||
      `${u.prenoms || ""} ${u.nom || ""} ${u.memberNumber || ""} ${u.commune || ""}`.toLowerCase().includes(q)
    );
    body = `
      <div class="card">
        <div class="field" style="margin-bottom:0;">
          <label>Rechercher un membre</label>
          <input id="memberSearchInput" value="${esc(state.memberSearch)}" placeholder="Nom, prénom, commune ou numéro JCB..." />
        </div>
      </div>
      ${list.length === 0
        ? `<div class="card muted">Aucun membre trouvé.</div>`
        : list.map((u) => {
          const uid = u.userId || u.id;
          const lockedSuper = !state.isAdmin && u.role === "SUPER_ADMIN";
          return `
            <div class="card stack" data-member-card="${esc(uid)}">
              <div class="row-between">
                <div>
                  <strong>${esc(u.prenoms)} ${esc(u.nom)}</strong>
                  <div class="muted">${esc(u.commune)} • ${esc(u.memberNumber || "Sans numéro")}</div>
                </div>
                <span class="badge ${u.status === "ACTIVE" ? "" : u.status === "PENDING" ? "warn" : "err"}">${esc(u.status)}</span>
              </div>
              ${lockedSuper
                ? `<div class="muted">Compte Super Administrateur protégé.</div>`
                : `
                <div class="grid grid-2">
                  <div class="field" style="margin-bottom:0;">
                    <label>Statut</label>
                    <select data-mstatus="${esc(uid)}">
                      ${MEMBER_STATUSES.map(([k, l]) => `<option value="${k}" ${u.status === k ? "selected" : ""}>${l}</option>`).join("")}
                    </select>
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Rôle</label>
                    <select data-mrole="${esc(uid)}">
                      ${roleOptionsForActor(u.role)}
                    </select>
                  </div>
                  <div class="field" style="margin-bottom:0;">
                    <label>Section rattachée</label>
                    <select data-msection="${esc(uid)}">
                      <option value="">Aucune section</option>
                      ${state.sections.map((s) => `<option value="${esc(s.id)}" ${u.sectionId === s.id ? "selected" : ""}>${esc(s.name)} (${esc(s.code || s.commune || "")})</option>`).join("")}
                    </select>
                  </div>
                </div>
                <button class="btn btn-primary" data-msave="${esc(uid)}" style="align-self:flex-start;">Mettre à jour</button>`}
            </div>`;
        }).join("")}
    `;
  } else if (state.adminSub === "board" && state.isAdmin) {
    body = `
      <div class="card stack">
        <h3>Ajouter un membre du Bureau Exécutif</h3>
        <form id="boardForm" class="stack">
          <div class="grid grid-2">
            <div class="field"><label>Nom complet *</label><input name="fullName" required minlength="2" /></div>
            <div class="field"><label>Fonction / Poste *</label><input name="position" placeholder="Ex: Vice-président" required minlength="2" /></div>
            <div class="field"><label>Commission</label><input name="commission" placeholder="Ex: Finances & Cotisations" /></div>
            <div class="field"><label>Mandat</label><input name="mandatePeriod" value="3 ans (renouvelable 1 fois)" /></div>
          </div>
          <div class="field"><label>Biographie courte</label><textarea name="bio" rows="2"></textarea></div>
          <button class="btn btn-primary" type="submit" style="align-self:flex-start;">Ajouter au Bureau</button>
        </form>
      </div>
      ${state.board.length === 0
        ? `<div class="card muted">Aucun membre du Bureau Exécutif enregistré.</div>`
        : state.board.map((m) => `
          <div class="card stack">
            <div class="row-between"><h3>${esc(m.position)}</h3><span class="badge gold">${esc(m.mandatePeriod)}</span></div>
            <div><strong>${esc(m.fullName)}</strong> — <span class="muted">${esc(m.commission)}</span></div>
            <p class="muted">${esc(m.bio)}</p>
          </div>`).join("")}
    `;
  } else {
    body = state.auditLogs.length === 0
      ? `<div class="card muted">Journal d'audit vide.</div>`
      : state.auditLogs.slice(0, 30).map((l) => `
        <div class="card stack" style="gap:4px;">
          <div class="row-between"><span class="badge gold">${esc(l.action)}</span><span class="muted">${esc(l.actorName)}</span></div>
          <div class="muted">${esc(l.details)}</div>
        </div>`).join("");
  }

  return `
    <div class="card stack">
      <span class="eyebrow">${state.isAdmin ? "Administration" : "Secrétariat Général"}</span>
      <h2>Console de gestion JCB</h2>
      <div class="chips">
        ${subs.map(([k, l]) => `<button class="chip ${state.adminSub === k ? "active" : ""}" data-admin="${k}">${l}</button>`).join("")}
      </div>
    </div>
    <div class="stack">${body}</div>
  `;
}

function render() {
  syncNavVisibility();
  const main = document.getElementById("mainView");
  if (state.tab === "home") main.innerHTML = renderHome();
  else if (state.tab === "about") main.innerHTML = renderAbout();
  else if (state.tab === "hub") main.innerHTML = renderHub();
  else if (state.tab === "projects") main.innerHTML = renderProjects();
  else if (state.tab === "dues") main.innerHTML = renderDues();
  else if (state.tab === "profile") main.innerHTML = renderProfile();
  else if (state.tab === "admin") main.innerHTML = renderAdmin();

  // Render live animated logos inside active containers
  renderLogoInto(document.getElementById("authLogoPreview"), null, false);
  renderLogoInto(document.getElementById("cardLogoPreview"), null, false);
  renderLogoInto(document.getElementById("adminLogoPreview"), state.pendingLogoDataUrl ?? state.branding?.logoDataUrl, Boolean(state.pendingLogoDataUrl));
  syncNotifBell();
  refreshNotificationsModalIfOpen();

  // Wire view listeners
  main.querySelectorAll("[data-go]").forEach((el) => {
    el.addEventListener("click", (e) => { e.stopPropagation(); setTab(el.dataset.go); window.scrollTo({ top: 0, behavior: "smooth" }); });
  });
  main.querySelectorAll("[data-go-hub-news]").forEach((el) => {
    el.addEventListener("click", () => {
      if (!hasAssignedRole()) return;
      state.hubSub = "news";
      setTab("hub");
    });
  });
  main.querySelectorAll("[data-go-hub-docs]").forEach((el) => {
    el.addEventListener("click", () => {
      if (!hasAssignedRole()) return;
      state.hubSub = "documents";
      setTab("hub");
      window.scrollTo({ top: 0, behavior: "smooth" });
    });
  });
  const presSeeMoreBtn = document.getElementById("presidentSeeMoreBtn");
  if (presSeeMoreBtn) {
    presSeeMoreBtn.addEventListener("click", () => {
      state.presidentExpanded = !state.presidentExpanded;
      render();
    });
  }
  main.querySelectorAll("[data-zoom-img]").forEach((el) => {
    const open = () => openImageLightbox(el.dataset.zoomImg, el.dataset.zoomAlt);
    el.addEventListener("click", open);
    el.addEventListener("keydown", (e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        open();
      }
    });
  });
  main.querySelectorAll(".news-media-fg").forEach((img) => {
    const classify = () => {
      if (img.naturalWidth > 0 && img.naturalHeight > 0 && img.naturalWidth >= img.naturalHeight * 1.15) {
        img.classList.add("is-landscape");
      } else {
        img.classList.add("is-portrait");
      }
    };
    if (img.complete) classify();
    else img.addEventListener("load", classify, { once: true });
  });
  main.querySelectorAll("[data-news-open]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const item = state.news.find((x) => x.id === btn.dataset.newsOpen);
      if (item) openNewsDetailModal(item);
    });
  });

  // Notifications & Profile Console buttons
  ["profileEnableNotifBtn"].forEach((id) => {
    const b = document.getElementById(id);
    if (b) b.addEventListener("click", () => requestWebNotificationPermission());
  });
  ["profileToggleNotifBtn"].forEach((id) => {
    const b = document.getElementById(id);
    if (b) {
      b.addEventListener("click", () => {
        state.notifPaused = !state.notifPaused;
        localStorage.setItem("jcb_notif_paused", state.notifPaused ? "1" : "0");
        showToast(state.notifPaused ? "Rappels 20 min mis en pause." : "Rappels automatiques 20 min réactivés !");
        if (!state.notifPaused) dispatchUnseenNewsReminders(true);
        render();
      });
    }
  });
  const openConsoleBtn = document.getElementById("openConsoleBtn");
  if (openConsoleBtn) {
    openConsoleBtn.addEventListener("click", () => openAdminConsole());
  }

  ["heroJoinBtn", "hubLoginBtn", "projLoginBtn", "duesLoginBtn"].forEach((id) => {
    const b = document.getElementById(id);
    if (b) b.addEventListener("click", () => openAuthPortal("register"));
  });
  main.querySelectorAll("[data-authmode]").forEach((b) => {
    b.addEventListener("click", () => {
      state.authMode = b.dataset.authmode;
      state.authError = "";
      state.authSuccess = "";
      render();
    });
  });

  // Email/Password Registration
  const regForm = document.getElementById("registerForm");
  if (regForm) {
    regForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(regForm);
      const prenoms = String(fd.get("prenoms") || "").trim();
      const nom = String(fd.get("nom") || "").trim();
      const telephone = String(fd.get("telephone") || "").trim();
      const commune = String(fd.get("commune") || "Bondoukou").trim();
      const email = String(fd.get("email") || "").trim();
      const password = String(fd.get("password") || "");
      const confirmPassword = String(fd.get("confirmPassword") || "");
      if (password !== confirmPassword) {
        state.authError = "Les deux mots de passe ne correspondent pas.";
        render();
        return;
      }
      state.authBusy = true;
      state.authError = "";
      state.authSuccess = "";
      render();
      try {
        const cred = await createUserWithEmailAndPassword(auth, email, password);
        await updateProfile(cred.user, { displayName: `${prenoms} ${nom}`.trim() });
        const batch = writeBatch(db);
        const base = {
          userId: cred.user.uid,
          nom,
          prenoms,
          telephone,
          commune,
          sectionId: "sec_bdk_centre",
          status: "PENDING",
          consentAccepted: true,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        };
        batch.set(doc(db, "users", cred.user.uid), {
          ...base,
          email,
          role: "MEMBER",
          notificationsEnabled: true,
        });
        batch.set(doc(db, "membership_requests", cred.user.uid), base);
        await batch.commit();
        sendEmailVerification(cred.user).catch(() => {});
        showToast("Inscription réussie ! Vérifiez votre boîte mail.");
      } catch (err) {
        state.authError = formatAuthError(err);
        showToast(state.authError);
      } finally {
        state.authBusy = false;
        render();
      }
    });
  }

  // Email/Password Sign-In
  const loginForm = document.getElementById("loginForm");
  if (loginForm) {
    loginForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(loginForm);
      const email = String(fd.get("email") || "").trim();
      const password = String(fd.get("password") || "");
      state.authBusy = true;
      state.authError = "";
      state.authSuccess = "";
      render();
      try {
        await signInWithEmailAndPassword(auth, email, password);
        showToast("Connexion réussie.");
      } catch (err) {
        state.authError = formatAuthError(err);
        showToast(state.authError);
      } finally {
        state.authBusy = false;
        render();
      }
    });
  }

  // Password Reset
  const resetForm = document.getElementById("resetForm");
  if (resetForm) {
    resetForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(resetForm);
      const email = String(fd.get("email") || "").trim();
      state.authBusy = true;
      state.authError = "";
      state.authSuccess = "";
      render();
      try {
        await sendPasswordResetEmail(auth, email);
        state.authSuccess = "Un lien de réinitialisation a été envoyé à votre adresse e-mail.";
        showToast("Lien envoyé.");
      } catch (err) {
        state.authError = formatAuthError(err);
        showToast(state.authError);
      } finally {
        state.authBusy = false;
        render();
      }
    });
  }

  // Email Verification actions
  const resendBtn = document.getElementById("resendVerifyBtn");
  if (resendBtn) {
    resendBtn.addEventListener("click", async () => {
      try {
        await sendEmailVerification(state.user);
        showToast("E-mail de vérification renvoyé.");
      } catch (err) {
        showToast(formatAuthError(err));
      }
    });
  }
  const refreshBtn = document.getElementById("refreshVerifyBtn");
  if (refreshBtn) {
    refreshBtn.addEventListener("click", async () => {
      try {
        await state.user.reload();
        await state.user.getIdToken(true);
        state.isAdmin = await checkIsAdmin(state.user);
        attachPrivateListeners(state.user, state.isAdmin);
        showToast(state.user.emailVerified ? "E-mail vérifié ! Accès actualisés." : "E-mail pas encore vérifié.");
        render();
      } catch (err) {
        showToast(formatAuthError(err));
      }
    });
  }

  main.querySelectorAll("[data-hub]").forEach((b) => {
    b.addEventListener("click", () => { state.hubSub = b.dataset.hub; render(); });
  });
  main.querySelectorAll("[data-admin]").forEach((b) => {
    b.addEventListener("click", () => { state.adminSub = b.dataset.admin; render(); });
  });
  main.querySelectorAll("[data-pcat]").forEach((b) => {
    b.addEventListener("click", () => { state.projectCategory = b.dataset.pcat; render(); });
  });

  // Activity RSVP
  main.querySelectorAll("[data-rsvp]").forEach((b) => {
    b.addEventListener("click", async () => {
      if (!state.user) return openAuthPortal("register");
      const name = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user.displayName || "Membre JCB");
      await setDoc(doc(db, "activities", b.dataset.rsvp, "attendance", state.user.uid), {
        userId: state.user.uid,
        memberName: name,
        status: "REGISTERED",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      showToast("Participation enregistrée.");
    });
  });

  // Onboarding
  const obForm = document.getElementById("onboardingForm");
  if (obForm) {
    obForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(obForm);
      const batch = writeBatch(db);
      const base = {
        userId: state.user.uid,
        nom: String(fd.get("nom")).trim(),
        prenoms: String(fd.get("prenoms")).trim(),
        telephone: String(fd.get("telephone")).trim(),
        commune: String(fd.get("commune")).trim(),
        sectionId: "sec_bdk_centre",
        status: "PENDING",
        consentAccepted: true,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      batch.set(doc(db, "users", state.user.uid), { ...base, email: state.user.email || "", role: "MEMBER", notificationsEnabled: true });
      batch.set(doc(db, "membership_requests", state.user.uid), base);
      await batch.commit();
      showToast("Demande d'adhésion envoyée.");
    });
  }

  // New project (from Projets tab or Profil card)
  ["newProjectForm", "profileProjectForm"].forEach((formId) => {
    const npForm = document.getElementById(formId);
    if (!npForm) return;
    npForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!state.user) return openAuthPortal("register");
      const fd = new FormData(npForm);
      const authorName = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user.displayName || "Membre JCB");
      const authorPhone = String(fd.get("authorPhone") || state.profile?.telephone || "").trim();
      const payload = {
        authorId: state.user.uid,
        authorName,
        sectionId: state.profile?.sectionId || "sec_bdk_centre",
        title: String(fd.get("title") || "").trim(),
        description: String(fd.get("description") || "").trim(),
        category: String(fd.get("category") || "COMMUNAUTAIRE"),
        locality: String(fd.get("locality") || "Bondoukou Centre").trim(),
        objectives: String(fd.get("objectives") || "").trim(),
        expectedResults: "",
        needs: "",
        status: "SOUMIS",
        progressPercent: 0,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (authorPhone) payload.authorPhone = authorPhone.slice(0, 30);
      try {
        await addDoc(collection(db, "projects"), payload);
        npForm.reset();
        await syncPublicStats();
        showToast("Requête envoyée au Bureau Exécutif !");
      } catch (err) {
        showActionErr("projet", err);
      }
    });
  });

  // Executive Board project validation & rendez-vous scheduling
  main.querySelectorAll("[data-project-rdv-form]").forEach((formEl) => {
    formEl.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!isExecutiveBoard()) return showToast("Action réservée au Bureau Exécutif.");
      const projId = formEl.dataset.projectRdvForm;
      const fd = new FormData(formEl);
      const status = String(fd.get("status") || "APPROUVE");
      const progressPercent = Math.min(100, Math.max(0, Math.round(Number(fd.get("progressPercent") || 0))));
      const meetingDate = String(fd.get("meetingDate") || "").trim();
      const meetingTime = String(fd.get("meetingTime") || "").trim();
      const meetingLocation = String(fd.get("meetingLocation") || "").trim();
      const meetingNote = String(fd.get("meetingNote") || "").trim();
      const actorName = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Bureau Exécutif");
      const payload = {
        status,
        progressPercent,
        updatedAt: serverTimestamp(),
      };
      if (meetingDate) payload.meetingDate = meetingDate.slice(0, 40);
      if (meetingTime) payload.meetingTime = meetingTime.slice(0, 30);
      if (meetingLocation) payload.meetingLocation = meetingLocation.slice(0, 160);
      if (meetingNote) payload.meetingNote = meetingNote.slice(0, 400);
      if (meetingDate || meetingTime || meetingLocation || meetingNote) {
        payload.meetingScheduledBy = actorName.slice(0, 120);
      }
      try {
        await updateDoc(doc(db, "projects", projId), payload);
        showToast(meetingDate ? "Requête validée et rendez-vous fixé !" : "Suivi du projet enregistré.");
      } catch (err) {
        showActionErr("rendez-vous projet", err);
      }
    });
  });

  // Dues declaration
  const duesForm = document.getElementById("duesForm");
  if (duesForm) {
    duesForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(duesForm);
      const year = new Date().getFullYear();
      const month = Number(fd.get("month"));
      const amountFcfa = Math.max(200, Number(fd.get("amount")));
      const docId = `${state.user.uid}_${year}_${month}`;
      const memberName = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user.displayName || "Membre JCB");
      const refVal = String(fd.get("reference") || "").trim();
      const payload = {
        userId: state.user.uid,
        memberName,
        sectionId: state.profile?.sectionId || "sec_bdk_centre",
        year,
        month,
        amountFcfa,
        paymentMethod: String(fd.get("method")),
        status: "PENDING",
        paidDateLabel: new Date().toLocaleDateString("fr-FR"),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (refVal) payload.paymentReference = refVal;
      await setDoc(doc(db, "contributions", docId), payload);
      showToast("Versement enregistré (en attente de confirmation).");
    });
  }

  function showActionErr(label, err) {
    console.warn(`Admin action error (${label}):`, err);
    showToast(`Erreur (${label}) : ${err?.code || err?.message || "action refusée"}`);
  }

  // Admin contribution confirm/reject
  main.querySelectorAll("[data-contrib-confirm]").forEach((b) => {
    b.addEventListener("click", async () => {
      try {
        const id = b.dataset.contribConfirm;
        await updateDoc(doc(db, "contributions", id), {
          status: "CONFIRMED",
          confirmedBy: state.user.displayName || "Trésorerie JCB",
          receiptCode: `JCB-${id.slice(-5).toUpperCase()}`,
          updatedAt: serverTimestamp(),
        });
        showToast("Cotisation confirmée.");
      } catch (err) { showActionErr("cotisation", err); }
    });
  });
  main.querySelectorAll("[data-contrib-reject]").forEach((b) => {
    b.addEventListener("click", async () => {
      try {
        await updateDoc(doc(db, "contributions", b.dataset.contribReject), {
          status: "REJECTED",
          confirmedBy: state.user.displayName || "Trésorerie JCB",
          updatedAt: serverTimestamp(),
        });
        showToast("Cotisation refusée.");
      } catch (err) { showActionErr("cotisation", err); }
    });
  });

  // Admin membership requests
  main.querySelectorAll("[data-req-approve]").forEach((b) => {
    b.addEventListener("click", async () => {
      try {
        const uid = b.dataset.reqApprove;
        const num = `JCB-BDK-${new Date().getFullYear()}-${uid.slice(0, 4).toUpperCase()}`;
        const batch = writeBatch(db);
        batch.update(doc(db, "users", uid), { status: "ACTIVE", memberNumber: num, updatedAt: serverTimestamp() });
        batch.update(doc(db, "membership_requests", uid), { status: "APPROVED", assignedMemberNumber: num, reviewedBy: state.user.uid, updatedAt: serverTimestamp() });
        await batch.commit();
        await syncPublicStats();
        showToast(`Adhésion validée (${num}).`);
      } catch (err) { showActionErr("adhésion", err); }
    });
  });
  main.querySelectorAll("[data-req-reject]").forEach((b) => {
    b.addEventListener("click", async () => {
      try {
        const uid = b.dataset.reqReject;
        const batch = writeBatch(db);
        batch.update(doc(db, "users", uid), { status: "REJECTED", updatedAt: serverTimestamp() });
        batch.update(doc(db, "membership_requests", uid), { status: "REJECTED", reviewedBy: state.user.uid, updatedAt: serverTimestamp() });
        await batch.commit();
        showToast("Demande refusée.");
      } catch (err) { showActionErr("adhésion", err); }
    });
  });

  // Admin Branding / Logo controls
  const fileInput = document.getElementById("logoFileInput");
  if (fileInput) {
    fileInput.addEventListener("change", async () => {
      const file = fileInput.files?.[0];
      if (!file) return;
      try {
        state.pendingLogoDataUrl = await compressImageFile(file);
        render();
        showToast("Aperçu du logo prêt.");
      } catch (err) {
        showToast(err.message);
      }
    });
  }
  const previewBtn = document.getElementById("previewLogoUrlBtn");
  if (previewBtn) {
    previewBtn.addEventListener("click", () => {
      const val = document.getElementById("logoUrlInput").value.trim();
      if (!val.startsWith("https://")) return showToast("L'URL doit commencer par https://");
      state.pendingLogoDataUrl = val;
      render();
    });
  }
  const applyBtn = document.getElementById("applyLogoBtn");
  if (applyBtn) {
    applyBtn.addEventListener("click", async () => {
      if (!state.pendingLogoDataUrl) return;
      try {
        applyBtn.disabled = true;
        const ver = (state.branding?.logoVersion ?? 0) + 1;
        const payload = {
          logoDataUrl: state.pendingLogoDataUrl,
          logoVersion: ver,
          updatedBy: state.user.displayName || "Admin JCB",
          updatedAt: serverTimestamp(),
        };
        if (state.branding?.webPortalUrl) payload.webPortalUrl = state.branding.webPortalUrl;
        await setDoc(doc(db, "public_config", "branding"), payload);
        state.pendingLogoDataUrl = null;
        showToast("Logo mis à jour sur Android et Web !");
        render();
      } catch (err) {
        applyBtn.disabled = false;
        showActionErr("logo", err);
      }
    });
  }
  const resetBtn = document.getElementById("resetLogoBtn");
  if (resetBtn) {
    resetBtn.addEventListener("click", async () => {
      try {
        const ver = (state.branding?.logoVersion ?? 0) + 1;
        const payload = {
          logoVersion: ver,
          updatedBy: state.user.displayName || "Admin JCB",
          updatedAt: serverTimestamp(),
        };
        if (state.branding?.webPortalUrl) payload.webPortalUrl = state.branding.webPortalUrl;
        await setDoc(doc(db, "public_config", "branding"), payload);
        state.pendingLogoDataUrl = null;
        showToast("Emblème officiel restauré.");
      } catch (err) { showActionErr("logo", err); }
    });
  }
  const saveWebUrlBtn = document.getElementById("saveWebUrlBtn");
  if (saveWebUrlBtn) {
    saveWebUrlBtn.addEventListener("click", async () => {
      const val = document.getElementById("webPortalUrlInput").value.trim();
      if (val && !val.startsWith("https://")) return showToast("L'URL doit commencer par https://");
      try {
        const payload = {
          logoVersion: state.branding?.logoVersion ?? 0,
          updatedBy: state.user.displayName || "Admin JCB",
          updatedAt: serverTimestamp(),
        };
        if (state.branding?.logoDataUrl) payload.logoDataUrl = state.branding.logoDataUrl;
        if (val) payload.webPortalUrl = val;
        await setDoc(doc(db, "public_config", "branding"), payload);
        showToast("URL du portail web enregistrée.");
      } catch (err) { showActionErr("url web", err); }
    });
  }

  // Admin Android APK Update publishing
  const fillGhBtn = document.getElementById("fillFromGithubBtn");
  if (fillGhBtn && state.githubVersion) {
    fillGhBtn.addEventListener("click", () => {
      const f = document.getElementById("appUpdateForm");
      if (!f) return;
      f.elements.versionCode.value = String(state.githubVersion.versionCode || 2);
      f.elements.versionName.value = String(state.githubVersion.versionName || "1.1.0");
      f.elements.apkUrl.value = String(state.githubVersion.apkUrl || DEFAULT_APK_URL);
      f.elements.releaseNotes.value = String(state.githubVersion.releaseNotes || "");
      f.elements.mandatory.checked = Boolean(state.githubVersion.mandatory);
      showToast("Informations chargées depuis version.json.");
    });
  }
  const appUpdateForm = document.getElementById("appUpdateForm");
  if (appUpdateForm) {
    appUpdateForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(appUpdateForm);
      const versionCode = Math.max(1, Math.round(Number(fd.get("versionCode") || 1)));
      const versionName = String(fd.get("versionName") || "").trim();
      const apkUrl = String(fd.get("apkUrl") || "").trim();
      const releaseNotes = String(fd.get("releaseNotes") || "").trim();
      const mandatory = Boolean(fd.get("mandatory"));
      if (!apkUrl.startsWith("https://")) {
        return showToast("L'URL de l'APK doit commencer par https://");
      }
      const payload = {
        versionCode,
        versionName: versionName.slice(0, 40),
        apkUrl: apkUrl.slice(0, 500),
        mandatory,
        updatedBy: (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Admin JCB")).slice(0, 120),
        updatedAt: serverTimestamp(),
      };
      if (releaseNotes) payload.releaseNotes = releaseNotes.slice(0, 1000);
      try {
        await setDoc(doc(db, "public_config", "app_update"), payload);
        showToast(`Mise à jour APK v${versionName} diffusée à tous les utilisateurs !`);
      } catch (err) {
        showActionErr("mise à jour APK", err);
      }
    });
  }

  // Admin Members search & update (status, role & sectionId)
  const memberSearchInput = document.getElementById("memberSearchInput");
  if (memberSearchInput) {
    memberSearchInput.addEventListener("input", () => {
      const pos = memberSearchInput.selectionStart;
      state.memberSearch = memberSearchInput.value;
      render();
      const el = document.getElementById("memberSearchInput");
      if (el) { el.focus(); el.setSelectionRange(pos, pos); }
    });
  }
  main.querySelectorAll("[data-msave]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        const uid = btn.dataset.msave;
        const status = main.querySelector(`[data-mstatus="${uid}"]`)?.value;
        const role = main.querySelector(`[data-mrole="${uid}"]`)?.value;
        const sectionId = main.querySelector(`[data-msection="${uid}"]`)?.value || "";
        if (!state.isAdmin && role === "SUPER_ADMIN") {
          return showToast("Action non autorisée pour ce rôle.");
        }
        const actorName = (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétariat Général")).slice(0, 120);
        const batch = writeBatch(db);
        const updates = { status, role, updatedAt: serverTimestamp() };
        if (sectionId) updates.sectionId = sectionId;
        else updates.sectionId = deleteField();
        batch.update(doc(db, "users", uid), updates);
        const secName = sectionId ? (state.sections.find((s) => s.id === sectionId)?.name || sectionId) : "Aucune";
        const roleLabel = JCB_ROLES.find(([k]) => k === role)?.[1] || role;
        const nRef = doc(collection(db, "notifications"));
        batch.set(nRef, {
          title: "Mise à jour de votre profil JCB",
          message: `Statut : ${status} • Rôle : ${roleLabel} • Section : ${secName}`,
          type: "SECTION_ROLE",
          targetUserId: uid,
          createdAt: serverTimestamp(),
        });
        const aRef = doc(collection(db, "audit_logs"));
        batch.set(aRef, {
          actorId: state.user.uid,
          actorName,
          action: "MEMBER_UPDATE",
          targetId: uid,
          details: `Rôle=${roleLabel}, Statut=${status}, Section=${secName}`,
          createdAt: serverTimestamp(),
        });
        await batch.commit();
        await syncPublicStats();
        showToast("Profil, rôle et section mis à jour.");
      } catch (err) { showActionErr("membre", err); }
    });
  });

  // SG / Admin Sections Create, Edit & Member Assignment
  const secCancelEditBtn = document.getElementById("secCancelEditBtn");
  if (secCancelEditBtn) {
    secCancelEditBtn.addEventListener("click", () => {
      state.editingSectionId = null;
      render();
    });
  }
  main.querySelectorAll("[data-sec-edit]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.editingSectionId = btn.dataset.secEdit;
      render();
      window.scrollTo({ top: 0, behavior: "smooth" });
    });
  });
  const sectionForm = document.getElementById("sectionForm");
  if (sectionForm) {
    sectionForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!canAccessConsole()) return showToast("Accès réservé.");
      const fd = new FormData(sectionForm);
      const name = String(fd.get("name") || "").trim().slice(0, 100);
      const code = String(fd.get("code") || "").trim().toUpperCase().slice(0, 20);
      const commune = String(fd.get("commune") || "Bondoukou").trim().slice(0, 80);
      const meetingSchedule = String(fd.get("meetingSchedule") || "").trim().slice(0, 120);
      const leaderName = String(fd.get("leaderName") || "").trim().slice(0, 100);
      const leaderRole = String(fd.get("leaderRole") || "Responsable de section").trim().slice(0, 80);
      const description = String(fd.get("description") || "").trim().slice(0, 500);
      const editingId = sectionForm.dataset.editingSection || "";
      const secId = editingId || `sec_${code.toLowerCase().replace(/[^a-z0-9]+/g, "_")}_${Date.now().toString(36)}`;
      const actorName = (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétariat Général")).slice(0, 120);
      try {
        const payload = {
          name,
          code,
          commune,
          meetingSchedule,
          leaderName,
          leaderRole,
          description,
          updatedAt: serverTimestamp(),
        };
        if (!editingId) payload.createdAt = serverTimestamp();
        await setDoc(doc(db, "sections", secId), payload, { merge: true });
        await addDoc(collection(db, "audit_logs"), {
          actorId: state.user.uid,
          actorName,
          action: editingId ? "SECTION_UPDATED" : "SECTION_CREATED",
          targetId: secId,
          details: `${name} (${code}) — ${commune}`,
          createdAt: serverTimestamp(),
        });
        state.editingSectionId = null;
        await syncPublicStats();
        showToast(editingId ? `Section « ${name} » mise à jour.` : `Section « ${name} » créée !`);
        render();
      } catch (err) {
        showActionErr("section", err);
      }
    });
  }
  main.querySelectorAll("[data-sec-assign-form]").forEach((formEl) => {
    formEl.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!canAccessConsole()) return showToast("Accès réservé.");
      const sectionId = formEl.dataset.secAssignForm;
      const sec = state.sections.find((s) => s.id === sectionId);
      const fd = new FormData(formEl);
      const uid = String(fd.get("userId") || "").trim();
      const role = String(fd.get("role") || "MEMBER").trim();
      const fonction = String(fd.get("fonction") || "").trim().slice(0, 100);
      if (!uid) return;
      if (!state.isAdmin && role === "SUPER_ADMIN") {
        return showToast("Action non autorisée pour ce rôle.");
      }
      const actorName = (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétariat Général")).slice(0, 120);
      const roleLabel = JCB_ROLES.find(([k]) => k === role)?.[1] || role;
      const secLabel = sec?.name || sectionId;
      try {
        const batch = writeBatch(db);
        const upd = {
          sectionId,
          role,
          status: "ACTIVE",
          updatedAt: serverTimestamp(),
        };
        if (fonction) upd.fonction = fonction;
        batch.update(doc(db, "users", uid), upd);
        batch.set(doc(collection(db, "notifications")), {
          title: `Intégration à la section ${secLabel}`,
          message: `Vous avez été intégré à « ${secLabel} » avec le rôle : ${roleLabel}${fonction ? ` (${fonction})` : ""}.`,
          type: "SECTION_ASSIGNED",
          targetUserId: uid,
          createdAt: serverTimestamp(),
        });
        batch.set(doc(collection(db, "audit_logs")), {
          actorId: state.user.uid,
          actorName,
          action: "SECTION_MEMBER_ASSIGNED",
          targetId: uid,
          details: `Section=${secLabel}, Rôle=${roleLabel}${fonction ? ` (${fonction})` : ""}`,
          createdAt: serverTimestamp(),
        });
        await batch.commit();
        await syncPublicStats();
        showToast(`Membre intégré à « ${secLabel} » (${roleLabel}).`);
      } catch (err) {
        showActionErr("affectation section", err);
      }
    });
  });

  // Admin Executive Board create
  const boardForm = document.getElementById("boardForm");
  if (boardForm) {
    boardForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      try {
        const fd = new FormData(boardForm);
        await addDoc(collection(db, "executive_board"), {
          fullName: String(fd.get("fullName")).trim(),
          position: String(fd.get("position")).trim(),
          commission: String(fd.get("commission") || "").trim(),
          mandatePeriod: String(fd.get("mandatePeriod") || "3 ans (renouvelable 1 fois)").trim(),
          bio: String(fd.get("bio") || "").trim(),
          orderIndex: state.board.length + 1,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        boardForm.reset();
        showToast("Membre ajouté au Bureau Exécutif.");
      } catch (err) { showActionErr("bureau", err); }
    });
  }

  // Admin Mot du Président controls & form
  const presFileInput = document.getElementById("presFileInput");
  if (presFileInput) {
    presFileInput.addEventListener("change", async () => {
      const f = presFileInput.files?.[0];
      if (!f) return;
      try {
        state.pendingPresidentPhotoUrl = await compressAnnouncementImage(f);
        state.removePresidentPhoto = false;
        showToast("Photo prête à être enregistrée.");
        render();
      } catch (err) {
        showToast(err.message);
      }
    });
  }
  const presPreviewUrlBtn = document.getElementById("presPreviewUrlBtn");
  if (presPreviewUrlBtn) {
    presPreviewUrlBtn.addEventListener("click", () => {
      const val = document.getElementById("presUrlInput")?.value.trim() || "";
      if (!val.startsWith("https://")) return showToast("L'URL doit commencer par https://");
      state.pendingPresidentPhotoUrl = val;
      state.removePresidentPhoto = false;
      render();
    });
  }
  const presResetPhotoBtn = document.getElementById("presResetPhotoBtn");
  if (presResetPhotoBtn) {
    presResetPhotoBtn.addEventListener("click", () => {
      state.pendingPresidentPhotoUrl = null;
      state.removePresidentPhoto = true;
      showToast("L'image par défaut sera restaurée lors de l'enregistrement.");
      render();
    });
  }
  const presForm = document.getElementById("presidentMessageForm");
  if (presForm) {
    presForm.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!state.isAdmin) return showToast("Action réservée à l'administrateur.");
      const fd = new FormData(presForm);
      const title = String(fd.get("title") || "").trim().slice(0, 160);
      const message = String(fd.get("message") || "").trim().slice(0, 4000);
      const signature = String(fd.get("signature") || "").trim().slice(0, 120);
      if (title.length < 2) return showToast("Le titre doit contenir au moins 2 caractères.");
      if (message.length < 5) return showToast("Le message est trop court.");
      const existingPhoto = state.presidentMessage?.photoDataUrl;
      const finalPhoto = state.removePresidentPhoto
        ? ""
        : (isSafeLogoUrl(state.pendingPresidentPhotoUrl)
            ? state.pendingPresidentPhotoUrl
            : (isSafeLogoUrl(existingPhoto) ? existingPhoto : ""));
      const actorName = (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Admin JCB")).slice(0, 120);
      const payload = {
        title,
        message,
        version: (state.presidentMessage?.version ?? 0) + 1,
        updatedBy: actorName,
        updatedAt: serverTimestamp(),
      };
      if (signature) payload.signature = signature;
      if (finalPhoto) payload.photoDataUrl = finalPhoto;
      try {
        await setDoc(doc(db, "public_config", "president_message"), payload);
        state.pendingPresidentPhotoUrl = null;
        state.removePresidentPhoto = false;
        showToast("Mot du Président mis à jour !");
        render();
      } catch (err) {
        showActionErr("Mot du Président", err);
      }
    });
  }

  // Admin editable site banners (Hero, Identité, Projets)
  main.querySelectorAll("[data-banner-file]").forEach((inputEl) => {
    inputEl.addEventListener("change", async () => {
      const slotId = inputEl.dataset.bannerFile;
      const f = inputEl.files?.[0];
      if (!f) return;
      try {
        state.pendingBannerPhotos[slotId] = await compressAnnouncementImage(f);
        state.removeBannerPhoto[slotId] = false;
        showToast("Photo prête à être enregistrée.");
        render();
      } catch (err) {
        showToast(err.message);
      }
    });
  });
  main.querySelectorAll("[data-banner-preview]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const slotId = btn.dataset.bannerPreview;
      const val = main.querySelector(`[data-banner-url="${slotId}"]`)?.value.trim() || "";
      if (!val.startsWith("https://")) return showToast("L'URL doit commencer par https://");
      state.pendingBannerPhotos[slotId] = val;
      state.removeBannerPhoto[slotId] = false;
      render();
    });
  });
  main.querySelectorAll("[data-banner-reset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const slotId = btn.dataset.bannerReset;
      delete state.pendingBannerPhotos[slotId];
      state.removeBannerPhoto[slotId] = true;
      showToast("L'image par défaut sera restaurée lors de l'enregistrement.");
      render();
    });
  });
  main.querySelectorAll("[data-banner-form]").forEach((formEl) => {
    formEl.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (!state.isAdmin) return showToast("Action réservée à l'administrateur.");
      const slotId = formEl.dataset.bannerForm;
      const fd = new FormData(formEl);
      const eyebrow = String(fd.get("eyebrow") || "").trim().slice(0, 120);
      const title = String(fd.get("title") || "").trim().slice(0, 160);
      const subtitle = String(fd.get("subtitle") || "").trim().slice(0, 600);
      if (title.length < 2) return showToast("Le titre doit contenir au moins 2 caractères.");
      const existing = state.siteBanners[slotId];
      const removed = Boolean(state.removeBannerPhoto[slotId]);
      const pending = state.pendingBannerPhotos[slotId];
      const finalPhoto = removed
        ? ""
        : (isSafeLogoUrl(pending) ? pending : (isSafeLogoUrl(existing?.photoDataUrl) ? existing.photoDataUrl : ""));
      const actorName = (state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Admin JCB")).slice(0, 120);
      const payload = {
        title,
        version: (existing?.version ?? 0) + 1,
        updatedBy: actorName,
        updatedAt: serverTimestamp(),
      };
      if (eyebrow) payload.eyebrow = eyebrow;
      if (subtitle) payload.subtitle = subtitle;
      if (finalPhoto) payload.photoDataUrl = finalPhoto;
      try {
        await setDoc(doc(db, "public_config", slotId), payload);
        delete state.pendingBannerPhotos[slotId];
        delete state.removeBannerPhoto[slotId];
        showToast("Photo et texte mis à jour sur toute la plateforme !");
        render();
      } catch (err) {
        showActionErr("Bannière", err);
      }
    });
  });

  // News composer wiring (Admin Annonces + Hub Actualités for SG & Chargé de Com)
  ["adminNews", "hubNews"].forEach((prefix) => {
    const fileEl = document.getElementById(`${prefix}File`);
    if (fileEl) {
      fileEl.addEventListener("change", async () => {
        const f = fileEl.files?.[0];
        if (!f) return;
        try {
          state.pendingNewsImageUrl = await compressAnnouncementImage(f);
          showToast("Image prête à être publiée.");
          render();
        } catch (err) {
          showToast(err.message);
        }
      });
    }
    const clearImgBtn = document.getElementById(`${prefix}ClearImg`);
    if (clearImgBtn) {
      clearImgBtn.addEventListener("click", () => {
        state.pendingNewsImageUrl = "";
        render();
      });
    }
    const prevUrlBtn = document.getElementById(`${prefix}PreviewUrl`);
    if (prevUrlBtn) {
      prevUrlBtn.addEventListener("click", () => {
        const val = document.getElementById(`${prefix}Url`)?.value.trim() || "";
        if (!val.startsWith("https://")) return showToast("L'URL doit commencer par https://");
        state.pendingNewsImageUrl = val;
        render();
      });
    }
    const cancelEditBtn = document.getElementById(`${prefix}CancelEdit`);
    if (cancelEditBtn) {
      cancelEditBtn.addEventListener("click", () => {
        state.editingNewsId = null;
        state.pendingNewsImageUrl = null;
        render();
      });
    }
    const formEl = document.getElementById(`${prefix}Form`);
    if (formEl) {
      formEl.addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!state.user) return showToast("Connectez-vous pour publier.");
        const isMod = canModerateNews();
        const fd = new FormData(formEl);
        const title = String(fd.get("title") || "").trim();
        const content = String(fd.get("content") || "").trim();
        const summary = String(fd.get("summary") || "").trim() || content.slice(0, 140);
        const category = String(fd.get("category") || "ANNONCE");
        const pinned = isMod ? Boolean(fd.get("pinned")) : false;
        const editingId = formEl.dataset.editingNews || "";
        const existingItem = editingId ? state.news.find((x) => x.id === editingId) : null;
        const removedImage = state.pendingNewsImageUrl === "";
        const rawImg = state.pendingNewsImageUrl !== null
          ? state.pendingNewsImageUrl
          : (existingItem?.imageDataUrl || "");
        const imgUrl = rawImg && isSafeLogoUrl(rawImg) ? rawImg : "";

        const authorName = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user.displayName || "Secrétariat Général");
        const authorRole = state.profile?.role || (state.isAdmin ? "SECRETARY_GENERAL" : "COMMUNICATION_OFFICER");

        try {
          if (existingIdValid(editingId) && existingItem) {
            const payload = {
              title,
              summary,
              content,
              category,
              pinned: isMod ? pinned : false,
              status: isMod ? (existingItem.status || "PUBLISHED") : "PENDING",
              updatedAt: serverTimestamp(),
            };
            if (imgUrl) {
              payload.imageDataUrl = imgUrl;
            } else if (removedImage && existingItem.imageDataUrl) {
              payload.imageDataUrl = deleteField();
            }
            await updateDoc(doc(db, "news", editingId), payload);
            showToast(isMod ? "Annonce mise à jour." : "Annonce modifiée et renvoyée au SG pour validation.");
          } else {
            const payload = {
              title,
              summary,
              content,
              category,
              authorName,
              authorId: state.user.uid,
              authorRole,
              sectionId: state.profile?.sectionId || "sec_bdk_centre",
              status: isMod ? "PUBLISHED" : "PENDING",
              pinned,
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp(),
            };
            if (imgUrl) payload.imageDataUrl = imgUrl;
            await addDoc(collection(db, "news"), payload);
            showToast(isMod ? "Annonce publiée à l'accueil !" : "Annonce envoyée au SG pour validation.");
          }
          state.pendingNewsImageUrl = null;
          state.editingNewsId = null;
          await syncPublicStats();
          render();
        } catch (err) {
          showActionErr("annonce", err);
        }
      });
    }
  });

  function existingIdValid(id) {
    return typeof id === "string" && /^[a-zA-Z0-9_-]+$/.test(id);
  }

  // News moderation actions (SG / Admin)
  main.querySelectorAll("[data-news-accept]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      try {
        const reviewer = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétaire Général");
        await updateDoc(doc(db, "news", btn.dataset.newsAccept), {
          status: "PUBLISHED",
          reviewedBy: reviewer,
          reviewNote: "Validée et publiée par le Secrétariat Général.",
          updatedAt: serverTimestamp(),
        });
        await syncPublicStats();
        showToast("Annonce acceptée et publiée à l'accueil !");
      } catch (err) { showActionErr("validation annonce", err); }
    });
  });

  main.querySelectorAll("[data-news-flag]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const note = window.prompt(`Motif du signalement pour « ${btn.dataset.newsTitle} » :`, "Merci de vérifier et compléter les informations.");
      if (note === null) return;
      try {
        const reviewer = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétaire Général");
        await updateDoc(doc(db, "news", btn.dataset.newsFlag), {
          status: "FLAGGED",
          pinned: false,
          reviewedBy: reviewer,
          reviewNote: note.trim().slice(0, 400) || "Annonce signalée par le SG pour révision.",
          updatedAt: serverTimestamp(),
        });
        await syncPublicStats();
        showToast("Annonce signalée.");
      } catch (err) { showActionErr("signalement annonce", err); }
    });
  });

  main.querySelectorAll("[data-news-reject]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const note = window.prompt(`Motif du refus pour « ${btn.dataset.newsTitle} » :`, "Contenu non conforme aux règles de publication.");
      if (note === null) return;
      try {
        const reviewer = state.profile ? `${state.profile.prenoms} ${state.profile.nom}`.trim() : (state.user?.displayName || "Secrétaire Général");
        await updateDoc(doc(db, "news", btn.dataset.newsReject), {
          status: "REJECTED",
          pinned: false,
          reviewedBy: reviewer,
          reviewNote: note.trim().slice(0, 400) || "Annonce refusée par le Secrétariat Général.",
          updatedAt: serverTimestamp(),
        });
        await syncPublicStats();
        showToast("Annonce refusée.");
      } catch (err) { showActionErr("refus annonce", err); }
    });
  });

  main.querySelectorAll("[data-news-delete]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      if (!window.confirm(`Supprimer définitivement « ${btn.dataset.newsTitle} » ?`)) return;
      try {
        await deleteDoc(doc(db, "news", btn.dataset.newsDelete));
        await syncPublicStats();
        showToast("Annonce supprimée.");
      } catch (err) { showActionErr("suppression annonce", err); }
    });
  });

  main.querySelectorAll("[data-news-edit]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.editingNewsId = btn.dataset.newsEdit;
      state.pendingNewsImageUrl = null;
      render();
      window.scrollTo({ top: 0, behavior: "smooth" });
    });
  });
}

// Wire static footer navigation & PWA installation
document.querySelectorAll("#siteFooter [data-tab]").forEach((btn) => {
  btn.addEventListener("click", () => {
    setTab(btn.dataset.tab);
    window.scrollTo({ top: 0, behavior: "smooth" });
  });
});

window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  state.deferredInstallPrompt = e;
  syncFooter();
});

window.addEventListener("appinstalled", () => {
  state.deferredInstallPrompt = null;
  syncFooter();
  showToast("JCB Bondoukou installé sur votre écran !");
});

const pwaInstallBtn = document.getElementById("pwaInstallBtn");
if (pwaInstallBtn) {
  pwaInstallBtn.addEventListener("click", async () => {
    if (!state.deferredInstallPrompt) return;
    state.deferredInstallPrompt.prompt();
    try {
      await state.deferredInstallPrompt.userChoice;
    } catch {}
    state.deferredInstallPrompt = null;
    syncFooter();
  });
}

if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  });
}

// Wire fixed top announcement slide bar (auto-slide every 4.5s, pause on hover)
let tickerTimer = null;
function restartTickerTimer() {
  if (tickerTimer) clearInterval(tickerTimer);
  tickerTimer = setInterval(() => {
    if (state.tickerPaused) return;
    const items = getTickerItems();
    if (items.length <= 1) return;
    state.tickerIndex = (state.tickerIndex + 1) % items.length;
    renderTickerSlide("next");
  }, 4500);
}

const tickerBar = document.getElementById("announcementSlideBar");
if (tickerBar) {
  tickerBar.addEventListener("mouseenter", () => { state.tickerPaused = true; });
  tickerBar.addEventListener("mouseleave", () => { state.tickerPaused = false; });
  tickerBar.addEventListener("focusin", () => { state.tickerPaused = true; });
  tickerBar.addEventListener("focusout", () => { state.tickerPaused = false; });
}
const tickerViewport = document.getElementById("tickerViewport");
if (tickerViewport) {
  tickerViewport.addEventListener("click", () => {
    const items = getTickerItems();
    const item = items[state.tickerIndex];
    if (item) openNewsDetailModal(item);
  });
}
const tickerPrevBtn = document.getElementById("tickerPrevBtn");
if (tickerPrevBtn) {
  tickerPrevBtn.addEventListener("click", (e) => {
    e.stopPropagation();
    const items = getTickerItems();
    if (items.length <= 1) return;
    state.tickerIndex = (state.tickerIndex - 1 + items.length) % items.length;
    renderTickerSlide("prev");
    restartTickerTimer();
  });
}
const tickerNextBtn = document.getElementById("tickerNextBtn");
if (tickerNextBtn) {
  tickerNextBtn.addEventListener("click", (e) => {
    e.stopPropagation();
    const items = getTickerItems();
    if (items.length <= 1) return;
    state.tickerIndex = (state.tickerIndex + 1) % items.length;
    renderTickerSlide("next");
    restartTickerTimer();
  });
}
restartTickerTimer();

// 20-minute periodic web notification reminder loop + SW notification click bridge + URL deep link (?news=)
setInterval(() => {
  dispatchUnseenNewsReminders(true);
}, 60 * 1000);

document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible") {
    dispatchUnseenNewsReminders(false);
  }
});

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.addEventListener("message", (event) => {
    if (event.data?.type === "JCB_OPEN_NEWS" && event.data?.newsId) {
      const found = state.news.find((n) => n.id === event.data.newsId);
      if (found) openNewsDetailModal(found);
    }
  });
}

try {
  const params = new URLSearchParams(window.location.search);
  const deepNewsId = params.get("news");
  if (deepNewsId) {
    const checkDeepNews = setInterval(() => {
      const found = state.news.find((n) => n.id === deepNewsId);
      if (found) {
        openNewsDetailModal(found);
        clearInterval(checkDeepNews);
      }
    }, 350);
    setTimeout(() => clearInterval(checkDeepNews), 10000);
  }
} catch {}

render();
