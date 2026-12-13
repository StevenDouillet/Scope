/* =========================================================
   HOMEBASE — nouvel onglet
   Données (tâches, raccourcis, réglages) : chrome.storage.sync
   → suivent le profil Chrome connecté, sur tous les PC.
   Cache météo / position : chrome.storage.local (propre à la machine).
   ========================================================= */
const $ = (s) => document.querySelector(s);
const $$ = (s) => document.querySelectorAll(s);
const HAS_CHROME = typeof chrome !== "undefined" && !!chrome.storage?.sync;

const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const pad = (n) => String(n).padStart(2, "0");
const uid = () => Math.random().toString(36).slice(2, 10);
const bytes = (v) => new TextEncoder().encode(JSON.stringify(v)).length;

/* =========================================================
   STORAGE
   ========================================================= */
const ls = {
  get: (k, d) => { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; },
  set: (k, v) => localStorage.setItem(k, JSON.stringify(v)),
};

// Cache machine (météo, position)
const local = {
  async get(k, d) { if (!HAS_CHROME) return ls.get(k, d); const r = await chrome.storage.local.get(k); return r[k] ?? d; },
  async set(k, v) { if (!HAS_CHROME) return ls.set(k, v); return chrome.storage.local.set({ [k]: v }); },
};

// Données du profil, synchronisées. Les listes sont découpées en morceaux
// pour respecter la limite de 8 Ko par élément de chrome.storage.sync.
const CHUNK_MAX = 7000;
const sync = {
  async getObj(k, d) {
    if (!HAS_CHROME) return ls.get("sync_" + k, d);
    const r = await chrome.storage.sync.get(k);
    return r[k] ?? d;
  },
  async setObj(k, v) {
    if (!HAS_CHROME) return ls.set("sync_" + k, v);
    return chrome.storage.sync.set({ [k]: v });
  },
  async getArr(k) {
    if (!HAS_CHROME) return ls.get("sync_" + k, null);
    const nKey = k + "_n";
    const { [nKey]: n } = await chrome.storage.sync.get(nKey);
    if (n == null) return null;
    const keys = Array.from({ length: n }, (_, i) => `${k}_${i}`);
    const r = await chrome.storage.sync.get(keys);
    return keys.flatMap((key) => r[key] || []);
  },
  async setArr(k, arr) {
    if (!HAS_CHROME) return ls.set("sync_" + k, arr);
    const chunks = [];
    let cur = [];
    for (const item of arr) {
      if (cur.length && bytes([...cur, item]) > CHUNK_MAX) { chunks.push(cur); cur = []; }
      cur.push(item);
    }
    if (cur.length || !chunks.length) chunks.push(cur);
    const nKey = k + "_n";
    const { [nKey]: oldN = 0 } = await chrome.storage.sync.get(nKey);
    const obj = { [nKey]: chunks.length };
    chunks.forEach((c, i) => (obj[`${k}_${i}`] = c));
    await chrome.storage.sync.set(obj);
    const stale = [];
    for (let i = chunks.length; i < oldN; i++) stale.push(`${k}_${i}`);
    if (stale.length) await chrome.storage.sync.remove(stale);
  },
};

// Écritures différées (limite d'écritures/minute de storage.sync)
const timers = {};
function persist(key, fn, delay = 400) {
  clearTimeout(timers[key]);
  timers[key] = setTimeout(() => fn().catch((e) => console.warn("Sync", key, e)), delay);
}

/* =========================================================
   STATE
   ========================================================= */
const DEFAULT_SETTINGS = { baseName: "HOMEBASE" };
const DEFAULT_SHORTCUTS = [
  { id: uid(), name: "Gmail", url: "https://mail.google.com", group: "Perso" },
  { id: uid(), name: "Agenda", url: "https://calendar.google.com", group: "Perso" },
  { id: uid(), name: "Drive", url: "https://drive.google.com", group: "Travail" },
  { id: uid(), name: "Claude", url: "https://claude.ai", group: "Travail" },
  { id: uid(), name: "GitHub", url: "https://github.com", group: "Travail" },
  { id: uid(), name: "YouTube", url: "https://youtube.com", group: "Loisirs" },
  { id: uid(), name: "Netflix", url: "https://netflix.com", group: "Loisirs" },
  { id: uid(), name: "Maps", url: "https://maps.google.com", group: "Perso" },
];
let settings = { ...DEFAULT_SETTINGS }, tasks = [], shortcuts = [];
let activeGroup = "Tous", editMode = false, wRange = "24h", taskFilter = "all";
let weather = null, place = null;
let page = "overview";

/* =========================================================
   PAGES / ROUTER
   ========================================================= */
const PAGES = {
  overview:   { crumb: "HOME / OVERVIEW",   label: "VUE D'ENSEMBLE", layout: { weather: 2, status: 1, tasks: 1, shortcuts: 2 } },
  meteo:      { crumb: "HOME / MÉTÉO",      label: "MÉTÉO",          layout: { weather: 3, week: 2, status: 1 } },
  taches:     { crumb: "HOME / TÂCHES",     label: "TÂCHES",         layout: { tasks: 3 } },
  raccourcis: { crumb: "HOME / RACCOURCIS", label: "RACCOURCIS",     layout: { shortcuts: 3 } },
};
const CARDS = ["weather", "week", "status", "tasks", "shortcuts"];

function route() {
  const name = location.hash.replace(/^#\/?/, "") || "overview";
  page = PAGES[name] ? name : "overview";
  document.body.dataset.page = page;
  const cfg = PAGES[page];
  CARDS.forEach((id) => {
    const el = document.getElementById(id);
    const span = cfg.layout[id];
    el.classList.toggle("hidden", !span);
    el.classList.remove("span-1", "span-2", "span-3");
    if (span) el.classList.add("span-" + span);
  });
  $$("[data-show]").forEach((el) => el.classList.toggle("hidden", el.dataset.show !== page));
  $$(".nav-item[data-page]").forEach((n) => n.classList.toggle("active", n.dataset.page === page));
  $("#crumb").textContent = cfg.crumb;
  const grid = $("#grid");
  grid.classList.remove("page-enter"); void grid.offsetWidth; grid.classList.add("page-enter");
  window.scrollTo(0, 0);
  renderHeader();
  renderWeather();
  renderShortcuts();
}
window.addEventListener("hashchange", route);
const go = (p) => { location.hash = p === "overview" ? "#/" : "#/" + p; };

/* =========================================================
   HEADER / CLOCK
   ========================================================= */
const DAYS = ["dimanche", "lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi"];
const cap = (s) => s.charAt(0).toUpperCase() + s.slice(1);
function isoWeek(d) {
  const t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
  const day = t.getUTCDay() || 7;
  t.setUTCDate(t.getUTCDate() + 4 - day);
  const y = new Date(Date.UTC(t.getUTCFullYear(), 0, 1));
  return Math.ceil(((t - y) / 864e5 + 1) / 7);
}
function renderBaseName() {
  const n = (settings.baseName || DEFAULT_SETTINGS.baseName).toUpperCase();
  $("#logo").innerHTML = `${esc(n)}<span class="logo-dot">.</span>`;
  document.title = `${settings.baseName || DEFAULT_SETTINGS.baseName} — Nouvel onglet`;
}
function renderHeader() {
  const d = new Date();
  const h = d.getHours();
  const base = (settings.baseName || DEFAULT_SETTINGS.baseName).toUpperCase();
  $("#eyebrow").textContent = `${base} · ${PAGES[page].label}`;
  const dateStr = cap(d.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "long", year: "numeric" }));
  const open = tasks.filter((t) => !t.done).length;
  let title, sub;
  if (page === "meteo") {
    title = `Météo / <em>${esc(place?.name || "locale")}.</em>`;
    sub = weather?.current ? `${wInfo(weather.current.weather_code, weather.current.is_day).l} · ${Math.round(weather.current.temperature_2m)}°C · ${dateStr}` : dateStr;
  } else if (page === "taches") {
    title = `Tâches / <em>à faire.</em>`;
    sub = `${open} en cours · ${tasks.length - open} terminée${tasks.length - open > 1 ? "s" : ""}`;
  } else if (page === "raccourcis") {
    title = `Raccourcis / <em>accès.</em>`;
    sub = `${shortcuts.length} raccourcis · ${groups().length} groupes · glisse-dépose en mode Modifier`;
  } else {
    const greet = h < 5 ? "Bonne nuit" : h < 12 ? "Bonjour" : h < 18 ? "Bon après-midi" : "Bonsoir";
    title = `${greet} / <em>${DAYS[d.getDay()]}.</em>`;
    sub = `${dateStr} · Semaine ${isoWeek(d)}${place ? " · " + esc(place.name) : ""}`;
  }
  $("#title").innerHTML = title;
  $("#subtitle").innerHTML = sub;
  $("#s-date").textContent = d.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "long" });
  $("#s-week").textContent = "S" + pad(isoWeek(d));
}
function tick() {
  const d = new Date();
  $("#top-clock").textContent = `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  $("#s-clock").innerHTML = `${pad(d.getHours())}:${pad(d.getMinutes())}<span class="sec">${pad(d.getSeconds())}</span>`;
  const pct = ((d.getHours() * 3600 + d.getMinutes() * 60 + d.getSeconds()) / 86400) * 100;
  $("#s-day-pct").textContent = pct.toFixed(1) + "%";
  $("#s-day-bar").style.width = pct + "%";
  if (d.getSeconds() === 0) renderHeader();
}

/* =========================================================
   PROFIL CHROME
   ========================================================= */
async function renderProfile() {
  let email = "";
  if (typeof chrome !== "undefined" && chrome.identity?.getProfileUserInfo) {
    const info = await new Promise((r) => chrome.identity.getProfileUserInfo({ accountStatus: "ANY" }, r)).catch(() => null);
    email = info?.email || "";
  }
  const dot = $("#profile-sync i"), txt = $("#profile-sync b");
  if (email) {
    $("#profile-id").textContent = email;
    $("#profile").title = `Base liée au profil Chrome ${email}`;
    dot.className = "sync-dot on"; txt.textContent = "Synchronisé via Chrome";
  } else {
    $("#profile-id").textContent = HAS_CHROME ? "Profil non connecté" : "Aperçu local";
    dot.className = "sync-dot off"; txt.textContent = "Données sur ce PC uniquement";
  }
}

/* =========================================================
   SEARCH
   ========================================================= */
$("#search-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const q = $("#search-input").value.trim();
  if (!q) return;
  const looksUrl = /^(https?:\/\/)?[\w-]+(\.[\w-]+)+(:\d+)?(\/\S*)?$/i.test(q) && !q.includes(" ");
  location.href = looksUrl ? (q.startsWith("http") ? q : "https://" + q) : "https://www.google.com/search?q=" + encodeURIComponent(q);
});

/* =========================================================
   WEATHER
   ========================================================= */
const ICONS = {
  sun: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="4.5"/><path d="M12 1.5v2.5M12 20v2.5M3.6 3.6l1.8 1.8M18.6 18.6l1.8 1.8M1.5 12H4M20 12h2.5M3.6 20.4l1.8-1.8M18.6 5.4l1.8-1.8"/></svg>',
  moon: '<svg viewBox="0 0 24 24"><path d="M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5z"/></svg>',
  partly: '<svg viewBox="0 0 24 24"><path d="M8 3v1.5M3.5 8H2M4.3 4.3l1 1M12.7 4.3l-1 1"/><path d="M5.5 10.5a3.5 3.5 0 0 1 6.4-2.3"/><path d="M7 20h10a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.4 1.6A3.2 3.2 0 0 0 7 20z"/></svg>',
  cloud: '<svg viewBox="0 0 24 24"><path d="M6.5 19h11a4.5 4.5 0 0 0 0-9 6 6 0 0 0-11.5 1.8A3.6 3.6 0 0 0 6.5 19z"/></svg>',
  fog: '<svg viewBox="0 0 24 24"><path d="M6.5 14h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 14z"/><path d="M4 17.5h16M6 21h12"/></svg>',
  rain: '<svg viewBox="0 0 24 24"><path d="M6.5 15h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 15z"/><path d="M8 18l-1 3M12 18l-1 3M16 18l-1 3"/></svg>',
  snow: '<svg viewBox="0 0 24 24"><path d="M6.5 14h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 14z"/><path d="M8 18h.01M12 17h.01M16 18h.01M10 21h.01M14 21h.01" stroke-width="2.4"/></svg>',
  storm: '<svg viewBox="0 0 24 24"><path d="M6.5 14h11a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.5 1.6A3.2 3.2 0 0 0 6.5 14z"/><path d="M13 14l-3 4h4l-3 4"/></svg>',
};
function wInfo(code, isDay = 1) {
  if (code === 0) return { l: isDay ? "Ensoleillé" : "Ciel dégagé", i: isDay ? "sun" : "moon" };
  if (code === 1) return { l: "Plutôt dégagé", i: isDay ? "partly" : "moon" };
  if (code === 2) return { l: "Partiellement nuageux", i: "partly" };
  if (code === 3) return { l: "Couvert", i: "cloud" };
  if (code === 45 || code === 48) return { l: "Brouillard", i: "fog" };
  if (code >= 51 && code <= 57) return { l: "Bruine", i: "rain" };
  if (code >= 61 && code <= 67) return { l: code >= 65 ? "Forte pluie" : "Pluie", i: "rain" };
  if (code >= 71 && code <= 77) return { l: "Neige", i: "snow" };
  if (code >= 80 && code <= 82) return { l: "Averses", i: "rain" };
  if (code === 85 || code === 86) return { l: "Averses de neige", i: "snow" };
  if (code >= 95) return { l: "Orage", i: "storm" };
  return { l: "—", i: "cloud" };
}

function getPosition() {
  return new Promise((res, rej) => {
    if (!navigator.geolocation) return rej(new Error("no geo"));
    navigator.geolocation.getCurrentPosition(
      (p) => res({ lat: p.coords.latitude, lon: p.coords.longitude }),
      rej,
      { timeout: 10000, maximumAge: 30 * 60 * 1000 }
    );
  });
}
async function reverseGeocode(lat, lon) {
  try {
    const r = await fetch(`https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lon}&localityLanguage=fr`);
    const j = await r.json();
    return { name: j.city || j.locality || j.principalSubdivision || "Position actuelle", country: j.countryName || "" };
  } catch {
    return { name: "Position actuelle", country: "" };
  }
}
async function resolvePlace() {
  const cached = await local.get("hb_place", null);
  try {
    const pos = await getPosition();
    if (cached && Math.abs(cached.lat - pos.lat) < 0.05 && Math.abs(cached.lon - pos.lon) < 0.05) return cached;
    const p = { ...pos, ...(await reverseGeocode(pos.lat, pos.lon)) };
    local.set("hb_place", p);
    return p;
  } catch {
    return cached;
  }
}

async function loadWeather() {
  const cache = await local.get("hb_weather", null);
  if (cache) { place = cache.place; weather = cache.data; renderWeather(); renderHeader(); }
  if (cache && Date.now() - cache.t < 20 * 60 * 1000) return;

  const p = await resolvePlace();
  if (!p) {
    $("#w-sub").textContent = "Localisation indisponible.";
    $("#w-note").textContent = "Autorise la localisation pour cette page dans Chrome (icône à droite de la barre d'adresse), puis rouvre un onglet.";
    return;
  }
  place = p;
  try {
    const url =
      `https://api.open-meteo.com/v1/forecast?latitude=${p.lat}&longitude=${p.lon}` +
      `&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day,precipitation` +
      `&hourly=temperature_2m,precipitation_probability,weather_code` +
      `&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max,uv_index_max` +
      `&timezone=auto&forecast_days=7`;
    weather = await (await fetch(url)).json();
    local.set("hb_weather", { t: Date.now(), place: p, data: weather });
    renderWeather();
    renderHeader();
  } catch {
    $("#w-note").textContent = "Impossible de joindre le service météo. Nouvel essai au prochain onglet.";
  }
}

const hhmm = (iso) => (iso ? iso.slice(11, 16) : "--:--");

function renderWeather() {
  if (!weather?.current) return;
  const c = weather.current, d = weather.daily, h = weather.hourly;
  const info = wInfo(c.weather_code, c.is_day);
  $("#w-icon").innerHTML = ICONS[info.i];
  $("#w-cond").textContent = info.l;
  $("#w-temp").textContent = Math.round(c.temperature_2m);
  $("#w-range").textContent = `min ${Math.round(d.temperature_2m_min[0])}° / max ${Math.round(d.temperature_2m_max[0])}°`;
  $("#w-feels").textContent = Math.round(c.apparent_temperature);
  $("#w-hum").textContent = Math.round(c.relative_humidity_2m);
  $("#w-wind").textContent = Math.round(c.wind_speed_10m);
  $("#w-rain").textContent = d.precipitation_probability_max[0] ?? 0;
  $("#w-sub").textContent = `${place.name}${place.country ? ", " + place.country : ""} · Mis à jour ${hhmm(c.time)}`;
  $("#s-sunrise").textContent = hhmm(d.sunrise[0]);
  $("#s-sunset").textContent = hhmm(d.sunset[0]);
  $("#s-uv").textContent = d.uv_index_max[0] != null ? d.uv_index_max[0].toFixed(1) : "--";
  $("#foot-coords").textContent = `${place.name.toUpperCase()} · ${place.lat.toFixed(2)}, ${place.lon.toFixed(2)}`;

  let idx = h.time.findIndex((t) => t > c.time) - 1;
  if (idx < 0) idx = 0;
  const next = h.precipitation_probability.slice(idx, idx + 12);
  const rainAt = next.findIndex((v) => v >= 50);
  $("#w-note").textContent = rainAt >= 0
    ? `Risque de pluie élevé vers ${hhmm(h.time[idx + rainAt])} (${next[rainAt]}%). Pense au parapluie.`
    : `Pas de pluie significative prévue dans les 12 prochaines heures.`;

  if (!$("#weather").classList.contains("hidden")) wRange === "24h" ? renderHourly(idx) : ($("#w-chart").innerHTML = weekHtml(false));
  if (!$("#week").classList.contains("hidden")) $("#week-full").innerHTML = weekHtml(true);
}

function renderHourly(idx) {
  const h = weather.hourly;
  const temps = h.temperature_2m.slice(idx, idx + 25);
  const rain = h.precipitation_probability.slice(idx, idx + 25);
  const times = h.time.slice(idx, idx + 25);
  const W = Math.max(300, $("#w-chart").clientWidth - 34), H = 180, padT = 18, padB = 26;
  const lo = Math.min(...temps), hi = Math.max(...temps);
  const span = Math.max(hi - lo, 2);
  const x = (i) => (i / (temps.length - 1)) * W;
  const y = (t) => padT + (1 - (t - lo) / span) * (H - padT - padB);
  const pts = temps.map((t, i) => [x(i), y(t)]);
  const line = pts.map((p, i) => (i ? "L" : "M") + p[0].toFixed(1) + " " + p[1].toFixed(1)).join(" ");
  const area = line + ` L ${W} ${H - padB} L 0 ${H - padB} Z`;
  const hiI = temps.indexOf(hi);
  const bars = rain.map((r, i) => {
    const bh = (r / 100) * 30;
    return `<rect x="${x(i) - 3}" y="${H - padB - bh}" width="6" height="${bh}" rx="1" fill="rgba(124,156,255,${0.15 + r / 250})"/>`;
  }).join("");
  const grid = [0, 6, 12, 18, 24].map((i) =>
    `<line x1="${x(i)}" x2="${x(i)}" y1="${padT - 6}" y2="${H - padB}" stroke="rgba(255,255,255,0.06)" stroke-dasharray="2 4"/>
     <text x="${x(i)}" y="${H - 8}" fill="#8a8b94" font-size="11" font-family="Inter" text-anchor="${i === 0 ? "start" : i === 24 ? "end" : "middle"}">${i === 0 ? "Maint." : times[i] ? times[i].slice(11, 13) + "h" : ""}</text>`
  ).join("");

  $("#w-chart").innerHTML = `
    <div class="chart-head"><span>TEMPÉRATURE <b>°C</b> · PLUIE <b style="color:var(--blue)">%</b></span><span>PROCHAINES 24 H</span></div>
    <svg class="chart" viewBox="0 0 ${W} ${H}">
      <defs>
        <linearGradient id="g1" x1="0" x2="0" y1="0" y2="1"><stop offset="0" stop-color="#ffc20e" stop-opacity=".32"/><stop offset="1" stop-color="#ffc20e" stop-opacity="0"/></linearGradient>
        <linearGradient id="g2" x1="0" x2="1"><stop offset="0" stop-color="#ffc20e"/><stop offset=".55" stop-color="#ff8a1e"/><stop offset="1" stop-color="#ffc20e"/></linearGradient>
      </defs>
      ${grid}${bars}
      <path d="${area}" fill="url(#g1)"/>
      <path d="${line}" stroke="url(#g2)" stroke-width="2.2" fill="none"/>
      <circle cx="${pts[0][0]}" cy="${pts[0][1]}" r="4.5" fill="#fff" stroke="#ffc20e" stroke-width="2.2"/>
      <circle cx="${pts[hiI][0]}" cy="${pts[hiI][1]}" r="3.5" fill="#ff8a1e"/>
    </svg>
    <div class="chart-foot"><span>Bas ${Math.round(lo)}°</span><span>Maintenant ${Math.round(temps[0])}°</span><span class="hi">Haut ${Math.round(hi)}° · ${times[hiI].slice(11, 16)}</span></div>`;
}

function weekHtml(full) {
  const d = weather.daily;
  const lo = Math.min(...d.temperature_2m_min), hi = Math.max(...d.temperature_2m_max);
  const span = Math.max(hi - lo, 1);
  const rows = d.time.map((t, i) => {
    const date = new Date(t + "T12:00");
    const inf = wInfo(d.weather_code[i]);
    const name = full
      ? (i === 0 ? "Aujourd'hui" : cap(date.toLocaleDateString("fr-FR", { weekday: "long", day: "numeric" })))
      : (i === 0 ? "Auj." : cap(DAYS[date.getDay()].slice(0, 3)) + ".");
    const a = ((d.temperature_2m_min[i] - lo) / span) * 100;
    const b = ((d.temperature_2m_max[i] - lo) / span) * 100;
    const bar = `<div class="range"><i style="left:${a}%;width:${Math.max(b - a, 3)}%"></i></div>`;
    return full
      ? `<div class="week-row"><span>${name}</span><span class="ico">${ICONS[inf.i]}</span><span class="cond">${inf.l}</span>
          <span class="t lo">${Math.round(d.temperature_2m_min[i])}°</span>${bar}<span class="t">${Math.round(d.temperature_2m_max[i])}°</span>
          <span class="rain">💧 ${d.precipitation_probability_max[i] ?? 0}%</span></div>`
      : `<div class="week-row"><span>${name}</span><span class="ico" title="${inf.l}">${ICONS[inf.i]}</span>
          <span class="t lo">${Math.round(d.temperature_2m_min[i])}°</span>${bar}<span class="t">${Math.round(d.temperature_2m_max[i])}°</span>
          <span class="rain">${d.precipitation_probability_max[i] ?? 0}%</span></div>`;
  }).join("");
  return full ? `<div class="week">${rows}</div>`
    : `<div class="chart-head"><span>PRÉVISIONS MIN / MAX · <b style="color:var(--blue)">PLUIE</b></span><span>7 JOURS</span></div><div class="week">${rows}</div>`;
}

let rT;
window.addEventListener("resize", () => { clearTimeout(rT); rT = setTimeout(renderWeather, 150); });
$("#w-seg").addEventListener("click", (e) => {
  const b = e.target.closest("button"); if (!b) return;
  wRange = b.dataset.range;
  $$("#w-seg button").forEach((x) => x.classList.toggle("on", x === b));
  renderWeather();
});

/* =========================================================
   TASKS
   ========================================================= */
let prio = false;
const CHECK = '<svg viewBox="0 0 24 24"><path d="M5 12l5 5 9-10"/></svg>';
function saveTasks() { renderTasks(); persist("tasks", () => sync.setArr("hb_tasks", tasks)); }
function renderTasks() {
  const list = $("#task-list");
  const shown = tasks
    .filter((t) => taskFilter === "all" || (taskFilter === "done" ? t.done : !t.done))
    .sort((a, b) => (a.done - b.done) || (b.prio - a.prio) || (b.created - a.created));
  list.innerHTML = shown.length
    ? shown.map((t) => `
      <li class="task ${t.done ? "done" : ""} ${t.prio ? "prio" : ""}" data-id="${t.id}">
        <button class="check" data-act="toggle" aria-label="Terminer">${CHECK}</button>
        <span class="txt" data-act="edit">${esc(t.text)}</span>
        <button class="del" data-act="del" aria-label="Supprimer">×</button>
      </li>`).join("")
    : `<li class="task-empty">${taskFilter === "done" ? "Aucune tâche terminée." : "Rien à faire. Profite ✦"}</li>`;
  const done = tasks.filter((t) => t.done).length;
  const open = tasks.length - done;
  $("#t-sub").textContent = open ? `${open} tâche${open > 1 ? "s" : ""} en cours` : "Tout est à jour.";
  $("#t-count").textContent = `${done} / ${tasks.length}`;
  $("#nav-task-count").textContent = open;
  $("#s-task-pct").textContent = `${done} / ${tasks.length}`;
  $("#s-task-bar").style.width = tasks.length ? (done / tasks.length) * 100 + "%" : "0";
  if (page === "taches") renderHeader();
}
$("#t-filter").addEventListener("click", (e) => {
  const b = e.target.closest("button"); if (!b) return;
  taskFilter = b.dataset.f;
  $$("#t-filter button").forEach((x) => x.classList.toggle("on", x === b));
  renderTasks();
});
$("#prio-toggle").addEventListener("click", () => { prio = !prio; $("#prio-toggle").classList.toggle("on", prio); });
$("#task-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const text = $("#task-input").value.trim();
  if (!text) return;
  tasks.push({ id: uid(), text, done: false, prio, created: Date.now() });
  $("#task-input").value = "";
  prio = false; $("#prio-toggle").classList.remove("on");
  saveTasks();
});
$("#task-list").addEventListener("click", (e) => {
  const el = e.target.closest("[data-act]");
  if (!el || el.dataset.act === "edit") return;
  const id = el.closest(".task").dataset.id;
  if (el.dataset.act === "toggle") { const t = tasks.find((x) => x.id === id); t.done = !t.done; }
  if (el.dataset.act === "del") tasks = tasks.filter((x) => x.id !== id);
  saveTasks();
});
$("#task-list").addEventListener("dblclick", (e) => {
  const span = e.target.closest(".txt");
  if (!span) return;
  const t = tasks.find((x) => x.id === span.closest(".task").dataset.id);
  span.contentEditable = "true"; span.focus();
  document.getSelection().selectAllChildren(span);
  const finish = () => { span.contentEditable = "false"; const v = span.textContent.trim(); if (v) t.text = v; saveTasks(); };
  span.addEventListener("blur", finish, { once: true });
  span.addEventListener("keydown", (k) => {
    if (k.key === "Enter") { k.preventDefault(); span.blur(); }
    if (k.key === "Escape") { span.textContent = t.text; span.blur(); }
  });
});
$("#clear-done").addEventListener("click", () => { tasks = tasks.filter((t) => !t.done); saveTasks(); });

/* =========================================================
   SHORTCUTS
   ========================================================= */
function favicon(url) {
  if (HAS_CHROME && chrome.runtime?.getURL) {
    const u = new URL(chrome.runtime.getURL("/_favicon/"));
    u.searchParams.set("pageUrl", url);
    u.searchParams.set("size", "32");
    return u.toString();
  }
  try { return `https://www.google.com/s2/favicons?domain=${new URL(url).hostname}&sz=64`; } catch { return ""; }
}
const hostOf = (url) => { try { return new URL(url).hostname.replace(/^www\./, ""); } catch { return url; } };
const groups = () => [...new Set(shortcuts.map((s) => s.group).filter(Boolean))];
const visibleShortcuts = () => shortcuts.filter((s) => activeGroup === "Tous" || s.group === activeGroup);
function saveShortcuts() { renderShortcuts(); persist("shortcuts", () => sync.setArr("hb_shortcuts", shortcuts)); }

function renderShortcuts() {
  const gs = groups();
  if (activeGroup !== "Tous" && !gs.includes(activeGroup)) activeGroup = "Tous";
  $("#sc-groups").innerHTML = ["Tous", ...gs].map((g) => `<button class="${g === activeGroup ? "on" : ""}" data-g="${esc(g)}">${esc(g)}</button>`).join("");
  $("#nav-groups").innerHTML = gs.map((g) => `<button data-g="${esc(g)}" class="${page === "raccourcis" && g === activeGroup ? "on" : ""}">${esc(g)}</button>`).join("");
  $("#sc-group-list").innerHTML = gs.map((g) => `<option value="${esc(g)}">`).join("");

  $("#sc-grid").classList.toggle("editing", editMode);
  $("#sc-grid").innerHTML = visibleShortcuts().map((s, i) => `
    <a class="sc" href="${esc(s.url)}" data-id="${s.id}" draggable="${editMode}">
      <div class="sc-top">
        <div class="fav"><img src="${esc(favicon(s.url))}" alt="" data-letter="${esc(s.name[0] || "?")}"></div>
        <span class="idx">${pad(i + 1)}</span>
      </div>
      <div><div class="name">${esc(s.name)}</div><div class="host">${esc(hostOf(s.url))}</div></div>
      <button class="rm" data-rm="${s.id}" title="Supprimer">×</button>
    </a>`).join("") + `<div class="sc add" id="sc-add"><span>+</span>Ajouter</div>`;
  $("#sc-grid").querySelectorAll("img").forEach((img) => {
    img.addEventListener("error", () => img.replaceWith(Object.assign(document.createElement("span"), { className: "letter", textContent: img.dataset.letter.toUpperCase() })));
  });
  if (page === "raccourcis") renderHeader();
}

$("#sc-groups").addEventListener("click", (e) => {
  const b = e.target.closest("button"); if (!b) return;
  activeGroup = b.dataset.g; renderShortcuts();
});
$("#nav-groups").addEventListener("click", (e) => {
  const b = e.target.closest("button"); if (!b) return;
  activeGroup = b.dataset.g;
  if (page !== "raccourcis") go("raccourcis"); else renderShortcuts();
});
$("#sc-edit").addEventListener("click", () => {
  editMode = !editMode;
  $("#sc-edit").textContent = editMode ? "Terminé" : "Modifier";
  $("#sc-edit").classList.toggle("on", editMode);
  renderShortcuts();
});
$("#sc-grid").addEventListener("click", (e) => {
  if (e.target.closest("#sc-add")) {
    $("#sc-form").classList.remove("hidden");
    $("#sc-group").value = activeGroup !== "Tous" ? activeGroup : "";
    $("#sc-name").focus();
    return;
  }
  const rm = e.target.closest("[data-rm]");
  if (rm) { e.preventDefault(); shortcuts = shortcuts.filter((s) => s.id !== rm.dataset.rm); saveShortcuts(); return; }
  if (editMode && e.target.closest(".sc")) e.preventDefault();
});
let dragId = null;
$("#sc-grid").addEventListener("dragstart", (e) => { const a = e.target.closest(".sc[data-id]"); if (!a || !editMode) return; dragId = a.dataset.id; a.classList.add("dragging"); });
$("#sc-grid").addEventListener("dragend", (e) => e.target.closest(".sc")?.classList.remove("dragging"));
$("#sc-grid").addEventListener("dragover", (e) => { if (editMode) e.preventDefault(); });
$("#sc-grid").addEventListener("drop", (e) => {
  e.preventDefault();
  const target = e.target.closest(".sc[data-id]");
  if (!target || !dragId || target.dataset.id === dragId) return;
  const [item] = shortcuts.splice(shortcuts.findIndex((s) => s.id === dragId), 1);
  shortcuts.splice(shortcuts.findIndex((s) => s.id === target.dataset.id), 0, item);
  dragId = null; saveShortcuts();
});
$("#sc-form").addEventListener("submit", (e) => {
  e.preventDefault();
  let url = $("#sc-url").value.trim();
  if (!/^[a-z]+:\/\//i.test(url)) url = "https://" + url;
  shortcuts.push({ id: uid(), name: $("#sc-name").value.trim(), url, group: $("#sc-group").value.trim() });
  $("#sc-form").reset(); $("#sc-form").classList.add("hidden");
  saveShortcuts();
});
$("#sc-cancel").addEventListener("click", () => { $("#sc-form").reset(); $("#sc-form").classList.add("hidden"); });

/* =========================================================
   SETTINGS
   ========================================================= */
function openSettings() {
  $("#set-base").value = settings.baseName || "";
  $("#settings").classList.remove("hidden");
  $("#set-base").focus();
}
const closeSettings = () => $("#settings").classList.add("hidden");
$("#open-settings").addEventListener("click", openSettings);
$("#open-settings-top").addEventListener("click", openSettings);
$("#set-cancel").addEventListener("click", closeSettings);
$("#settings").addEventListener("click", (e) => { if (e.target.id === "settings") closeSettings(); });
$("#set-base").addEventListener("keydown", (e) => { if (e.key === "Enter") $("#set-save").click(); });
$("#set-save").addEventListener("click", async () => {
  settings = { ...settings, baseName: $("#set-base").value.trim() || DEFAULT_SETTINGS.baseName };
  renderBaseName(); renderHeader(); closeSettings();
  await sync.setObj("hb_settings", settings);
});

/* =========================================================
   KEYBOARD
   ========================================================= */
document.addEventListener("keydown", (e) => {
  const a = document.activeElement;
  const typing = ["INPUT", "SELECT", "TEXTAREA"].includes(a.tagName) || a.isContentEditable;
  if (e.key === "Escape") { closeSettings(); a.blur(); return; }
  if (e.altKey && /^[1-9]$/.test(e.key)) {
    const s = visibleShortcuts()[+e.key - 1];
    if (s) { e.preventDefault(); location.href = s.url; }
    return;
  }
  if (typing) return;
  if (e.key === "/") { e.preventDefault(); if (page !== "overview") go("overview"); setTimeout(() => $("#search-input").focus(), 0); }
  if (e.key.toLowerCase() === "t") {
    e.preventDefault();
    if ($("#tasks").classList.contains("hidden")) go("taches");
    setTimeout(() => $("#task-input").focus(), 0);
  }
});

/* =========================================================
   SYNC entre onglets / appareils
   ========================================================= */
async function loadSynced() {
  settings = { ...DEFAULT_SETTINGS, ...(await sync.getObj("hb_settings", {})) };
  tasks = (await sync.getArr("hb_tasks")) ?? null;
  shortcuts = (await sync.getArr("hb_shortcuts")) ?? null;
}
if (HAS_CHROME) {
  let sT;
  chrome.storage.onChanged.addListener((changes, area) => {
    if (area !== "sync" || !Object.keys(changes).some((k) => k.startsWith("hb_"))) return;
    clearTimeout(sT);
    sT = setTimeout(async () => {
      if (document.activeElement?.isContentEditable) return;
      await loadSynced();
      tasks ??= []; shortcuts ??= [];
      renderBaseName(); renderHeader(); renderTasks(); renderShortcuts();
    }, 500);
  });
}

/* =========================================================
   BOOT
   ========================================================= */
(async function init() {
  await loadSynced();

  // Migration depuis l'ancienne version (données stockées en local)
  if (HAS_CHROME && (tasks === null || shortcuts === null)) {
    const old = await chrome.storage.local.get(["hb_tasks", "hb_shortcuts"]);
    if (tasks === null && old.hb_tasks) { tasks = old.hb_tasks; await sync.setArr("hb_tasks", tasks); }
    if (shortcuts === null && old.hb_shortcuts) { shortcuts = old.hb_shortcuts; await sync.setArr("hb_shortcuts", shortcuts); }
  }
  if (tasks === null) {
    tasks = [
      { id: uid(), text: "Double-clique sur une tâche pour la modifier", done: false, prio: false, created: Date.now() - 2 },
      { id: uid(), text: "Renomme ta base dans Réglages", done: false, prio: true, created: Date.now() - 1 },
    ];
    sync.setArr("hb_tasks", tasks);
  }
  if (shortcuts === null) { shortcuts = DEFAULT_SHORTCUTS; sync.setArr("hb_shortcuts", shortcuts); }

  renderBaseName();
  renderProfile();
  tick(); setInterval(tick, 1000);
  renderTasks();
  route();
  loadWeather();
})();
