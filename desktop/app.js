const APPS = [
  ["explorer", "File Explorer", "📁", "#ffb900"],
  ["edge", "Edge", "🌐", "#0f7bdb"],
  ["settings", "Settings", "⚙", "#6b6b6b"],
  ["store", "Store", "🛍", "#0078d4"],
  ["notepad", "Notepad", "📝", "#4a90d9"],
  ["calculator", "Calculator", "∑", "#107c10"],
  ["calendar", "Calendar", "📅", "#0078d4"],
  ["clock", "Clock", "🕐", "#0078d4"],
  ["paint", "Paint", "🖌", "#0f7b0f"],
  ["terminal", "Terminal", ">_", "#1a1a1a"],
  ["taskmgr", "Task Manager", "▤", "#0078d4"],
  ["weather", "Weather", "☀", "#4cc2ff"],
  ["mail", "Mail", "✉", "#0f6cbd"],
  ["stickies", "Sticky Notes", "📒", "#f7d547"],
  ["security", "Windows Security", "🛡", "#107c10"],
];
const WALLS = ["Bloom", "Sunrise", "Midnight", "Aurora", "Coast"];
const ACCENTS = ["#0067c0", "#6b4eff", "#e3008c", "#e81123", "#ff8c00", "#107c10", "#00b7c3"];

const $ = (id) => document.getElementById(id);
let state = load();
let windows = [];
let z = 10;
let selectedIcon = null;
let calc = { display: "0", acc: null, op: null, fresh: true };
let termLog = "Winlator Terminal\nType help.\n";
let termCwd = "Desktop";

function defaults() {
  return {
    user: "User",
    pin: "",
    dark: false,
    accent: 0,
    wall: 0,
    night: 0,
    centered: true,
    hour24: false,
    pinned: ["explorer", "edge", "settings", "store", "notepad", "calculator", "mail", "weather"],
    notes: [{ id: "n1", name: "Welcome.txt", text: "Welcome to Winlator.\nThis desktop runs on Linux, Windows, and macOS.\n" }],
    activeNote: "n1",
    mail: [
      { id: "m1", from: "Winlator", subject: "Welcome to your desktop", body: "Files and notes stay in this browser profile on this computer.", unread: true },
    ],
    events: [],
    todos: [{ id: "t1", text: "Open Start and look around", done: false }],
    stickies: [{ id: "s1", text: "Drag is not required. Edit me.", x: 62, y: 8 }],
    fs: {
      Desktop: { "Welcome.txt": "Welcome to Winlator.\nYour files stay in this browser profile.\n", "Edge.url": "https://duckduckgo.com" },
      Documents: { "Notes.txt": "Notes" },
      Downloads: {},
      Pictures: {},
      Music: {},
    },
    cwd: "Desktop",
  };
}
function load() {
  try {
    const saved = JSON.parse(localStorage.getItem("winlator-desktop") || "null");
    return saved ? Object.assign(defaults(), saved) : defaults();
  } catch (e) {
    return defaults();
  }
}
function save() {
  localStorage.setItem("winlator-desktop", JSON.stringify(state));
}
function appInfo(id) { return APPS.find((a) => a[0] === id) || APPS[0]; }
function osName() {
  const ua = navigator.userAgent;
  if (/Windows/i.test(ua)) return "Windows";
  if (/Android/i.test(ua)) return "Android";
  if (/iPhone|iPad/i.test(ua)) return "iPhone / iPad";
  if (/Mac/i.test(ua)) return "macOS";
  if (/CrOS/i.test(ua)) return "ChromeOS";
  if (/Linux/i.test(ua)) return "Linux";
  return "This computer";
}
function clock(d = new Date()) {
  let h = d.getHours();
  const m = String(d.getMinutes()).padStart(2, "0");
  if (state.hour24) return String(h).padStart(2, "0") + ":" + m;
  const ap = h < 12 ? "AM" : "PM";
  h = h % 12 || 12;
  return h + ":" + m + " " + ap;
}
function longDate(d = new Date()) {
  return d.toLocaleDateString(undefined, { weekday: "long", month: "long", day: "numeric" });
}
function uid() { return Math.random().toString(36).slice(2, 9); }
function el(html) {
  const t = document.createElement("template");
  t.innerHTML = html.trim();
  return t.content.firstChild;
}
function glyph(id) {
  const a = appInfo(id);
  return `<div class="glyph" style="background:${a[3]}22;color:${a[3]}">${a[2]}</div>`;
}

function applyTheme() {
  document.body.classList.toggle("dark", state.dark);
  document.documentElement.style.setProperty("--accent", ACCENTS[state.accent] || ACCENTS[0]);
  $("wallpaper").className = "w" + state.wall;
  $("night").style.opacity = String(state.night * 0.38);
}

function boot() {
  applyTheme();
  setTimeout(() => {
    $("boot").classList.add("hidden");
    if (state.pin) showLock();
    else enter();
  }, 900);
  $("boot").onclick = () => { $("boot").classList.add("hidden"); state.pin ? showLock() : enter(); };
}
function showLock() {
  $("lock").classList.remove("hidden");
  $("shell").classList.add("hidden");
  $("lock-name").textContent = state.user;
  $("lock-avatar").textContent = (state.user || "U").slice(0, 1).toUpperCase();
  tickLock();
}
function tickLock() {
  const now = new Date();
  $("lock-clock").textContent = clock(now);
  $("lock-date").textContent = longDate(now);
}
function enter() {
  $("lock").classList.add("hidden");
  $("boot").classList.add("hidden");
  $("shell").classList.remove("hidden");
  renderIcons();
  renderStickies();
  renderTaskbar();
  tickTray();
}
$("sign-in").onclick = () => {
  if (!state.pin) enter();
  else $("pin-box").classList.remove("hidden");
};
$("pin-ok").onclick = () => {
  if ($("pin-input").value === state.pin) enter();
  else $("pin-error").textContent = "Wrong PIN";
};

function renderIcons() {
  const host = $("icons");
  host.innerHTML = "";
  const items = [["recycle", "Recycle Bin", "🗑"], ...Object.keys(state.fs.Desktop).map((name) => [name, name, name.endsWith(".url") ? "🔗" : "📄"])];
  items.forEach(([key, label, emoji]) => {
    const b = el(`<button class="icon" type="button"><div class="glyph">${emoji}</div><strong></strong></button>`);
    b.querySelector("strong").textContent = label;
    b.classList.toggle("sel", selectedIcon === key);
    b.onclick = (e) => {
      e.stopPropagation();
      selectedIcon = key;
      renderIcons();
      if (key === "recycle") openApp("explorer", "Downloads");
      else if (key.endsWith(".url")) openApp("edge", state.fs.Desktop[key]);
      else {
        state.activeNote = ensureNote("Desktop/" + key, state.fs.Desktop[key]);
        openApp("notepad");
      }
    };
    host.appendChild(b);
  });
}
function renderStickies() {
  const host = $("stickies");
  host.innerHTML = "";
  state.stickies.forEach((note) => {
    const box = el(`<div class="card" style="position:absolute;width:180px;background:#fff4b3;color:#1a1a1a"></div>`);
    box.style.left = note.x + "%";
    box.style.top = note.y + "%";
    const area = document.createElement("textarea");
    area.value = note.text;
    area.style.minHeight = "80px";
    area.style.background = "transparent";
    area.style.border = "0";
    area.oninput = () => { note.text = area.value; save(); };
    const del = el(`<button class="textbtn" type="button" style="color:#1a1a1a">Remove</button>`);
    del.onclick = () => { state.stickies = state.stickies.filter((n) => n.id !== note.id); save(); renderStickies(); };
    box.append(area, del);
    host.appendChild(box);
  });
}

function closePanels() {
  ["widgets", "start", "search", "action", "taskview", "runbox"].forEach((id) => $(id).classList.add("hidden"));
}
function toggle(id) {
  const open = !$(id).classList.contains("hidden");
  closePanels();
  if (!open) {
    $(id).classList.remove("hidden");
    if (id === "start") renderStart();
    if (id === "search") renderSearch();
    if (id === "widgets") renderWidgets();
    if (id === "action") renderAction();
    if (id === "taskview") renderTaskView();
  }
}

function renderTaskbar() {
  const host = $("task-apps");
  host.innerHTML = "";
  host.style.justifyContent = state.centered ? "center" : "flex-start";
  const start = el(`<button type="button" title="Start">${glyph("settings").replace("⚙", "⊞")}</button>`);
  start.innerHTML = `<div class="glyph" style="background:transparent;color:var(--accent)">⊞</div>`;
  start.onclick = () => toggle("start");
  start.oncontextmenu = (e) => { e.preventDefault(); openApp("taskmgr"); };
  host.append(start, taskBtn("search", "Search", () => toggle("search")), taskBtn("taskmgr", "Task view", () => toggle("taskview")), taskBtn("widgets", "Widgets", () => toggle("widgets")));
  const openIds = [...new Set(windows.filter((w) => !w.minimized || true).map((w) => w.app))];
  const ids = [...state.pinned];
  openIds.forEach((id) => { if (!ids.includes(id)) ids.push(id); });
  ids.forEach((id) => {
    if (!APPS.some((a) => a[0] === id) && id !== "widgets") return;
    const info = id === "widgets" ? null : appInfo(id);
    if (!info) return;
    const on = windows.some((w) => w.app === id && !w.minimized);
    const b = el(`<button type="button" class="${on ? "on" : ""}"></button>`);
    b.innerHTML = glyph(id);
    b.title = info[1];
    b.onclick = () => onTask(id);
    host.appendChild(b);
  });
}
function taskBtn(id, title, fn) {
  const b = el(`<button type="button"></button>`);
  b.title = title;
  b.textContent = title === "Search" ? "🔍" : title === "Task view" ? "▢" : "▣";
  b.onclick = fn;
  return b;
}
function onTask(id) {
  const open = windows.filter((w) => w.app === id);
  if (!open.length) openApp(id);
  else if (open.length === 1 && !open[0].minimized && open[0].z === Math.max(...windows.map((w) => w.z))) {
    open[0].minimized = true;
    drawWindows();
  } else {
    open[0].minimized = false;
    focusWin(open[0]);
  }
}
function tickTray() {
  const now = new Date();
  $("tray-clock").textContent = clock(now) + "\n" + now.toLocaleDateString();
  $("tray-net").textContent = navigator.onLine ? "Wi-Fi" : "Off";
  if (!$("lock").classList.contains("hidden")) tickLock();
  setTimeout(tickTray, 1000);
}
$("tray-clock").onclick = () => toggle("action");
$("tray-net").onclick = () => toggle("action");
$("show-desktop").onclick = () => {
  const any = windows.some((w) => !w.minimized);
  windows.forEach((w) => { w.minimized = any; });
  drawWindows();
  renderTaskbar();
};

function renderStart() {
  const q = "";
  $("start").innerHTML = `
    <input id="start-q" type="search" placeholder="Search for apps, settings, and documents">
    <div class="row"><strong>Pinned</strong><span style="flex:1"></span><button class="textbtn" id="all-apps" type="button">All apps</button></div>
    <div class="grid" id="start-grid"></div>
    <div class="row" style="margin-top:auto">
      <button class="textbtn" id="acct" type="button">${state.user}</button>
      <span style="flex:1"></span>
      <button class="textbtn" id="power" type="button">Power</button>
    </div>
    <div id="power-menu" class="card hidden">
      <button class="linkrow" data-p="lock">Sleep</button>
      <button class="linkrow" data-p="restart">Restart</button>
      <button class="linkrow" data-p="off">Shut down</button>
    </div>`;
  const grid = $("start-grid");
  state.pinned.forEach((id) => {
    const a = appInfo(id);
    const b = el(`<button class="icon" type="button" style="color:var(--text);text-shadow:none">${glyph(id)}<strong></strong></button>`);
    b.querySelector("strong").textContent = a[1];
    b.onclick = () => openApp(id);
    grid.appendChild(b);
  });
  $("all-apps").onclick = () => {
    grid.innerHTML = "";
    APPS.forEach((a) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = a[2] + "  " + a[1];
      b.onclick = () => openApp(a[0]);
      grid.appendChild(b);
    });
  };
  $("start-q").oninput = (e) => {
    const hits = search(e.target.value);
    grid.innerHTML = "";
    hits.forEach((hit) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = hit.title + " — " + hit.sub;
      b.onclick = () => activate(hit);
      grid.appendChild(b);
    });
  };
  $("acct").onclick = () => openApp("settings", "accounts");
  $("power").onclick = () => $("power-menu").classList.toggle("hidden");
  $("power-menu").onclick = (e) => {
    const p = e.target.dataset.p;
    if (p === "lock") { closePanels(); showLock(); }
    if (p === "restart") location.reload();
    if (p === "off") { closePanels(); showLock(); $("boot-label").textContent = "Shutting down"; }
  };
}
function search(q) {
  const n = q.trim().toLowerCase();
  if (!n) return [];
  const hits = [];
  APPS.forEach((a) => { if (a[1].toLowerCase().includes(n)) hits.push({ title: a[1], sub: "App", kind: "app", key: a[0] }); });
  Object.entries(state.fs).forEach(([folder, files]) => {
    Object.keys(files).forEach((name) => {
      if (name.toLowerCase().includes(n)) hits.push({ title: name, sub: folder, kind: "file", key: folder + "/" + name });
    });
  });
  hits.push({ title: "Search the web for “" + q.trim() + "”", sub: "Edge", kind: "web", key: q.trim() });
  return hits.slice(0, 20);
}
function activate(hit) {
  if (hit.kind === "app") openApp(hit.key);
  else if (hit.kind === "file") openApp("notepad", hit.key);
  else openApp("edge", "https://duckduckgo.com/?q=" + encodeURIComponent(hit.key));
}
function renderSearch() {
  $("search").innerHTML = `<input id="sq" type="search" placeholder="Type here to search"><div class="list" id="sres"></div>`;
  $("sq").focus();
  $("sq").oninput = () => {
    $("sres").innerHTML = "";
    search($("sq").value).forEach((hit) => {
      const b = el(`<button type="button"></button>`);
      b.textContent = hit.title;
      b.onclick = () => activate(hit);
      $("sres").appendChild(b);
    });
  };
}
function renderWidgets() {
  $("widgets").innerHTML = `<h2>Widgets</h2><div class="card" id="w-weather">Loading weather…</div><div class="card"><h3>To Do</h3><div id="todos"></div><div class="row"><input id="todo-in" type="text" placeholder="Add a task"><button id="todo-add" class="primary" type="button">Add</button></div></div><div class="card"><h3>Tips</h3><p class="muted">This same desktop runs on Linux, Windows, macOS, and in any browser.</p></div>`;
  renderTodos();
  $("todo-add").onclick = () => {
    const text = $("todo-in").value.trim();
    if (!text) return;
    state.todos.unshift({ id: uid(), text, done: false });
    save();
    renderWidgets();
  };
  fetch("https://api.open-meteo.com/v1/forecast?latitude=23.81&longitude=90.41&current=temperature_2m,weather_code&timezone=auto")
    .then((r) => r.json())
    .then((j) => {
      const t = Math.round(j.current.temperature_2m);
      $("w-weather").innerHTML = `<h3>Dhaka</h3><div style="font-size:42px">${t}°</div><p class="muted">Open-Meteo</p>`;
    })
    .catch(() => { $("w-weather").textContent = "Weather is unavailable."; });
}
function renderTodos() {
  const host = $("todos");
  if (!host) return;
  host.innerHTML = "";
  state.todos.forEach((item) => {
    const b = el(`<button class="linkrow" type="button"></button>`);
    b.textContent = (item.done ? "☑ " : "☐ ") + item.text;
    b.onclick = () => { item.done = !item.done; save(); renderTodos(); };
    host.appendChild(b);
  });
}
function renderAction() {
  $("action").innerHTML = `
    <div class="row">
      <button class="primary" type="button" id="q-theme">${state.dark ? "Light" : "Dark"}</button>
      <button class="primary" type="button" id="q-night">Night light</button>
    </div>
    <p>Night light</p>
    <input id="night-slider" type="range" min="0" max="100" value="${Math.round(state.night * 100)}">
    <h3>Notifications</h3>
    <p class="muted">${navigator.onLine ? "Connected" : "Offline"} · ${osName()}</p>
    <button class="textbtn" id="open-settings" type="button">All settings</button>`;
  $("q-theme").onclick = () => { state.dark = !state.dark; save(); applyTheme(); renderAction(); };
  $("q-night").onclick = () => { state.night = state.night > 0.05 ? 0 : 0.45; save(); applyTheme(); renderAction(); };
  $("night-slider").oninput = (e) => { state.night = e.target.value / 100; save(); applyTheme(); };
  $("open-settings").onclick = () => openApp("settings");
}
function renderTaskView() {
  $("taskview").innerHTML = "";
  if (!windows.length) $("taskview").append(el(`<p style="color:#fff">No open windows.</p>`));
  windows.forEach((w) => {
    const card = el(`<button class="card" type="button" style="width:220px"></button>`);
    card.textContent = w.title + (w.minimized ? " (minimized)" : "");
    card.onclick = () => { w.minimized = false; focusWin(w); closePanels(); };
    $("taskview").appendChild(card);
  });
}

function openApp(id, arg) {
  closePanels();
  const single = !["explorer", "edge", "notepad"].includes(id);
  if (single) {
    const existing = windows.find((w) => w.app === id);
    if (existing) { existing.arg = arg || existing.arg; existing.minimized = false; focusWin(existing); return; }
  }
  const win = { id: uid(), app: id, title: appInfo(id)[1], arg: arg || "", x: 80 + (windows.length % 6) * 24, y: 48 + (windows.length % 6) * 18, w: 720, h: 480, max: window.innerWidth < 800, minimized: false, z: ++z };
  windows.push(win);
  drawWindows();
  renderTaskbar();
}
function focusWin(win) { win.z = ++z; drawWindows(); renderTaskbar(); }
function drawWindows() {
  const host = $("windows");
  host.innerHTML = "";
  windows.filter((w) => !w.minimized).sort((a, b) => a.z - b.z).forEach((win) => {
    const node = el(`<section class="window ${win.max ? "max" : ""}"><header class="titlebar"><i></i><span></span><button data-a="min" type="button">—</button><button data-a="max" type="button">□</button><button class="close" data-a="close" type="button">×</button></header><div class="body"></div></section>`);
    if (!win.max) { node.style.left = win.x + "px"; node.style.top = win.y + "px"; node.style.width = win.w + "px"; node.style.height = win.h + "px"; }
    node.style.zIndex = String(win.z);
    node.querySelector("i").innerHTML = glyph(win.app);
    node.querySelector("span").textContent = win.title;
    node.querySelector('[data-a="min"]').onclick = () => { win.minimized = true; drawWindows(); renderTaskbar(); };
    node.querySelector('[data-a="max"]').onclick = () => { win.max = !win.max; drawWindows(); };
    node.querySelector('[data-a="close"]').onclick = () => { windows = windows.filter((w) => w.id !== win.id); drawWindows(); renderTaskbar(); };
    const bar = node.querySelector(".titlebar");
    let drag = null;
    bar.onpointerdown = (e) => {
      if (e.target.closest("button")) return;
      focusWin(win);
      drag = { x: e.clientX - win.x, y: e.clientY - win.y };
      bar.setPointerCapture(e.pointerId);
    };
    bar.onpointermove = (e) => {
      if (!drag) return;
      win.max = false;
      win.x = Math.max(0, e.clientX - drag.x);
      win.y = Math.max(0, e.clientY - drag.y);
      node.style.left = win.x + "px";
      node.style.top = win.y + "px";
    };
    bar.onpointerup = () => { drag = null; };
    node.onpointerdown = () => { if (win.z !== Math.max(...windows.map((w) => w.z))) focusWin(win); };
    mount(win, node.querySelector(".body"));
    host.appendChild(node);
  });
}

function mount(win, body) {
  const pages = { explorer: mountExplorer, edge: mountEdge, settings: mountSettings, notepad: mountNotepad, calculator: mountCalc, calendar: mountCalendar, clock: mountClock, paint: mountPaint, terminal: mountTerm, taskmgr: mountTasks, weather: mountWeather, mail: mountMail, stickies: mountStickyApp, security: mountSecurity, store: mountStore };
  (pages[win.app] || mountStore)(win, body);
}
function mountExplorer(win, body) {
  let folder = win.arg || state.cwd || "Desktop";
  if (!state.fs[folder]) folder = "Desktop";
  const draw = () => {
    body.innerHTML = `<div class="row"><button class="textbtn" id="up" type="button">Places</button><strong id="path"></strong><button class="textbtn" id="newf" type="button">New file</button></div><div id="files"></div>`;
    body.querySelector("#path").textContent = "C:\\Users\\User\\" + folder;
    const files = body.querySelector("#files");
    Object.keys(state.fs).forEach((name) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = "▣ " + name;
      b.onclick = () => { folder = name; state.cwd = name; win.arg = name; draw(); };
      files.appendChild(b);
    });
    Object.entries(state.fs[folder]).forEach(([name, content]) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = "▤ " + name;
      b.onclick = () => { state.activeNote = ensureNote(folder + "/" + name, content); openApp("notepad"); };
      files.appendChild(b);
    });
    body.querySelector("#newf").onclick = () => {
      const name = prompt("File name", "New Text Document.txt");
      if (!name) return;
      state.fs[folder][name] = "";
      save();
      draw();
    };
  };
  draw();
}
function ensureNote(path, content) {
  let note = state.notes.find((n) => n.name === path);
  if (!note) { note = { id: uid(), name: path, text: content || "" }; state.notes.push(note); save(); }
  return note.id;
}
function mountEdge(win, body) {
  const url = (win.arg || "").startsWith("http") ? win.arg : "";
  body.innerHTML = `<div class="row"><input id="addr" type="text" placeholder="Search or enter address"><button class="primary" id="go" type="button">Go</button></div><div id="frame"></div>`;
  body.querySelector("#addr").value = url;
  const show = (target) => {
    const frame = body.querySelector("#frame");
    frame.innerHTML = "";
    if (!target) {
      frame.append(el(`<div style="padding:24px"><h1>Edge</h1><p class="muted">Search the web. Pages that allow embedding open here. Others open in your browser.</p></div>`));
      return;
    }
    const iframe = document.createElement("iframe");
    iframe.src = target;
    iframe.style.cssText = "width:100%;height:320px;border:0;background:#fff";
    const open = el(`<p><button class="textbtn" type="button">Open in browser</button></p>`);
    open.querySelector("button").onclick = () => window.open(target, "_blank", "noopener");
    frame.append(iframe, open);
  };
  show(url);
  body.querySelector("#go").onclick = () => {
    const raw = body.querySelector("#addr").value.trim();
    const target = /^https?:/i.test(raw) ? raw : "https://duckduckgo.com/?q=" + encodeURIComponent(raw);
    win.arg = target;
    show(target);
  };
}
function mountNotepad(win, body) {
  const note = state.notes.find((n) => n.id === state.activeNote) || state.notes[0];
  body.innerHTML = `<div class="row"><button class="textbtn" id="nn" type="button">New</button><strong></strong></div>`;
  body.querySelector("strong").textContent = note ? note.name : "Untitled";
  const area = document.createElement("textarea");
  area.value = note ? note.text : "";
  area.oninput = () => { if (note) { note.text = area.value; save(); } };
  body.appendChild(area);
  body.querySelector("#nn").onclick = () => {
    const n = { id: uid(), name: "Document " + (state.notes.length + 1) + ".txt", text: "" };
    state.notes.push(n);
    state.activeNote = n.id;
    save();
    mountNotepad(win, body);
  };
}
function mountCalc(win, body) {
  const keys = ["C", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "±", "0", ".", "="];
  body.innerHTML = `<div id="cdisp" style="font-size:32px;text-align:right">${calc.display}</div><div class="calc" id="ck"></div>`;
  keys.forEach((k) => {
    const b = el(`<button type="button" class="${k === "=" ? "eq" : ""}"></button>`);
    b.textContent = k;
    b.onclick = () => { calcInput(k); body.querySelector("#cdisp").textContent = calc.display; };
    body.querySelector("#ck").appendChild(b);
  });
}
function calcNum() { return parseFloat(calc.display) || 0; }
function calcFmt(n) { if (!isFinite(n)) return "Invalid"; return String(Math.round(n * 1e10) / 1e10); }
function calcInput(k) {
  if (k === "C") { calc = { display: "0", acc: null, op: null, fresh: true }; return; }
  if (k === "⌫") { calc.display = calc.display.length > 1 ? calc.display.slice(0, -1) : "0"; return; }
  if (k === "±") { calc.display = calc.display.startsWith("-") ? calc.display.slice(1) : "-" + calc.display; return; }
  if (k === "%") { calc.display = calcFmt(calcNum() / 100); return; }
  if ("÷×−+".includes(k)) { calc.acc = calcNum(); calc.op = k; calc.fresh = true; return; }
  if (k === "=") {
    if (calc.op == null || calc.acc == null) return;
    const r = calc.acc, n = calcNum();
    const map = { "+": r + n, "−": r - n, "×": r * n, "÷": n === 0 ? NaN : r / n };
    calc.display = calcFmt(map[calc.op]);
    calc.op = null; calc.acc = null; calc.fresh = true;
    return;
  }
  if (calc.fresh || calc.display === "0") { calc.display = k === "." ? "0." : k; calc.fresh = false; }
  else if (calc.display.length < 14) calc.display += k;
}
function mountCalendar(win, body) {
  const now = new Date();
  const y = now.getFullYear(), m = now.getMonth();
  const first = new Date(y, m, 1).getDay();
  const days = new Date(y, m + 1, 0).getDate();
  let html = `<h2>${now.toLocaleString(undefined, { month: "long" })} ${y}</h2><div class="grid" style="grid-template-columns:repeat(7,1fr)">`;
  for (let i = 0; i < first; i++) html += "<div></div>";
  for (let d = 1; d <= days; d++) html += `<button class="textbtn day" data-d="${d}" type="button">${d}</button>`;
  html += `</div><div class="row"><input id="ev" type="text" placeholder="New event"><button id="evadd" class="primary" type="button">Add</button></div><div id="evs"></div>`;
  body.innerHTML = html;
  let picked = now.getDate();
  const show = () => {
    const key = `${y}-${String(m + 1).padStart(2, "0")}-${String(picked).padStart(2, "0")}`;
    const host = body.querySelector("#evs");
    host.innerHTML = "";
    state.events.filter((e) => e.day === key).forEach((e) => {
      const p = document.createElement("p");
      p.textContent = e.title;
      host.appendChild(p);
    });
  };
  body.querySelectorAll(".day").forEach((b) => b.onclick = () => { picked = +b.dataset.d; show(); });
  body.querySelector("#evadd").onclick = () => {
    const title = body.querySelector("#ev").value.trim();
    if (!title) return;
    const key = `${y}-${String(m + 1).padStart(2, "0")}-${String(picked).padStart(2, "0")}`;
    state.events.push({ id: uid(), title, day: key });
    save();
    show();
  };
  show();
}
function mountClock(win, body) {
  body.innerHTML = `<h2 id="big"></h2><p class="muted">${osName()}</p><label class="row"><input id="h24" type="checkbox" ${state.hour24 ? "checked" : ""}> 24-hour clock</label>`;
  const tick = () => { if (body.isConnected) { body.querySelector("#big").textContent = clock(); setTimeout(tick, 500); } };
  tick();
  body.querySelector("#h24").onchange = (e) => { state.hour24 = e.target.checked; save(); };
}
function mountPaint(win, body) {
  body.innerHTML = `<div class="row" id="colors"></div><canvas class="paint" width="800" height="420"></canvas>`;
  ["#1a1a1a", "#c42b1c", "#0067c0", "#107c10", "#ffb900"].forEach((c) => {
    const b = el(`<button class="swatch" type="button"></button>`);
    b.style.background = c;
    b.onclick = () => { color = c; };
    body.querySelector("#colors").appendChild(b);
  });
  const canvas = body.querySelector("canvas");
  const ctx = canvas.getContext("2d");
  ctx.fillStyle = "#fff";
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  let color = "#1a1a1a";
  let drawing = false;
  const pos = (e) => {
    const r = canvas.getBoundingClientRect();
    return [(e.clientX - r.left) * canvas.width / r.width, (e.clientY - r.top) * canvas.height / r.height];
  };
  canvas.onpointerdown = (e) => { drawing = true; const [x, y] = pos(e); ctx.beginPath(); ctx.moveTo(x, y); };
  canvas.onpointermove = (e) => { if (!drawing) return; const [x, y] = pos(e); ctx.strokeStyle = color; ctx.lineWidth = 3; ctx.lineCap = "round"; ctx.lineTo(x, y); ctx.stroke(); };
  canvas.onpointerup = () => { drawing = false; };
}
function mountTerm(win, body) {
  body.innerHTML = `<div class="term" id="tout"></div><div class="row"><input id="tin" type="text" placeholder="help"><button class="primary" type="button" id="trun">Run</button></div>`;
  const out = body.querySelector("#tout");
  out.textContent = termLog;
  const run = () => {
    const line = body.querySelector("#tin").value;
    body.querySelector("#tin").value = "";
    termLog += "\nPS C:\\Users\\User\\" + termCwd + "> " + line + "\n" + exec(line);
    out.textContent = termLog;
    out.scrollTop = out.scrollHeight;
  };
  body.querySelector("#trun").onclick = run;
  body.querySelector("#tin").onkeydown = (e) => { if (e.key === "Enter") run(); };
}
function exec(line) {
  const [cmd, ...rest] = line.trim().split(/\s+/);
  const arg = rest.join(" ");
  if (!cmd) return "";
  if (cmd === "help") return "help, dir, cd, type, echo, ver, date, cls, hostname, whoami, start";
  if (cmd === "cls") { termLog = ""; return ""; }
  if (cmd === "dir" || cmd === "ls") return Object.keys(state.fs[termCwd] || {}).join("\n") || "(empty)";
  if (cmd === "cd") { if (state.fs[arg]) { termCwd = arg; return ""; } return "Path not found. Try Desktop, Documents, Downloads, Pictures, Music."; }
  if (cmd === "type") return (state.fs[termCwd] || {})[arg] || "File not found.";
  if (cmd === "echo") return arg;
  if (cmd === "ver") return "Winlator Desktop 1.1.0 on " + osName();
  if (cmd === "date") return new Date().toString();
  if (cmd === "hostname") return location.hostname || "winlator";
  if (cmd === "whoami") return state.user;
  if (cmd === "start") { openApp(arg || "explorer"); return ""; }
  return "'" + cmd + "' is not recognized. Type help.";
}
function mountTasks(win, body) {
  body.innerHTML = `<h2>Processes</h2><div id="procs"></div><h2>Startup</h2><p class="muted">This desktop is running in ${osName()}.</p>`;
  const host = body.querySelector("#procs");
  windows.forEach((w) => {
    const row = el(`<div class="row"><span style="flex:1"></span><button class="textbtn" type="button">End task</button></div>`);
    row.querySelector("span").textContent = w.title;
    row.querySelector("button").onclick = () => { windows = windows.filter((x) => x.id !== w.id); drawWindows(); mountTasks(win, body); renderTaskbar(); };
    host.appendChild(row);
  });
}
function mountWeather(win, body) {
  body.innerHTML = `<h2>Weather</h2><p id="wx">Loading…</p>`;
  fetch("https://api.open-meteo.com/v1/forecast?latitude=23.81&longitude=90.41&current=temperature_2m,weather_code,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=5")
    .then((r) => r.json())
    .then((j) => {
      const lines = j.daily.time.map((d, i) => `${d}  ${Math.round(j.daily.temperature_2m_max[i])}° / ${Math.round(j.daily.temperature_2m_min[i])}°`).join("\n");
      body.querySelector("#wx").textContent = `Dhaka  ${Math.round(j.current.temperature_2m)}°\n` + lines;
    })
    .catch(() => { body.querySelector("#wx").textContent = "Weather is unavailable."; });
}
function mountMail(win, body) {
  body.innerHTML = `<button class="textbtn" id="compose" type="button">New mail</button><div id="inbox"></div>`;
  const draw = () => {
    const host = body.querySelector("#inbox");
    host.innerHTML = "";
    state.mail.forEach((m) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = (m.unread ? "● " : "") + m.subject + " — " + m.from;
      b.onclick = () => {
        m.unread = false; save();
        host.innerHTML = "";
        const view = el(`<div><h2></h2><p class="muted"></p><p></p></div>`);
        view.querySelector("h2").textContent = m.subject;
        view.querySelector(".muted").textContent = m.from;
        view.querySelector("p:last-child").textContent = m.body;
        host.appendChild(view);
      };
      host.appendChild(b);
    });
  };
  draw();
  body.querySelector("#compose").onclick = () => {
    const subject = prompt("Subject", "Hello");
    if (!subject) return;
    const text = prompt("Message", "") || "";
    state.mail.unshift({ id: uid(), from: state.user, subject, body: text, unread: false });
    save();
    draw();
  };
}
function mountStickyApp(win, body) {
  body.innerHTML = `<button class="primary" id="add" type="button">New note</button><p class="muted">${state.stickies.length} notes on the desktop</p>`;
  body.querySelector("#add").onclick = () => {
    state.stickies.push({ id: uid(), text: "", x: 20 + state.stickies.length * 4, y: 12 });
    save();
    renderStickies();
    mountStickyApp(win, body);
  };
}
function mountSecurity(win, body) {
  body.innerHTML = `<h2>Windows Security</h2><p class="muted">Winlator summarizes this session. It does not scan the computer for malware.</p>
    <div class="card"><h3>Account</h3><p>${state.pin ? "A sign-in PIN is on." : "Sign-in PIN is off."}</p></div>
    <div class="card"><h3>Network</h3><p>${navigator.onLine ? "The browser is online." : "The browser is offline."}</p></div>
    <div class="card"><h3>Device</h3><p>${osName()} · ${navigator.language}</p></div>`;
}
function mountStore(win, body) {
  body.innerHTML = `<h2>Store</h2><p class="muted">Apps included with Winlator.</p><div id="store"></div>`;
  APPS.forEach((a) => {
    const row = el(`<div class="row card"><span style="flex:1"></span><button class="primary" type="button">Open</button></div>`);
    row.querySelector("span").textContent = a[2] + "  " + a[1];
    row.querySelector("button").onclick = () => openApp(a[0]);
    body.querySelector("#store").appendChild(row);
  });
}
function mountSettings(win, body) {
  const page = win.arg || "home";
  const home = [
    ["personalization", "Personalization"],
    ["accounts", "Accounts"],
    ["time", "Time"],
    ["about", "About"],
  ];
  if (page === "home") {
    body.innerHTML = `<h2>Settings</h2><div id="set"></div>`;
    home.forEach(([id, label]) => {
      const b = el(`<button class="linkrow" type="button"></button>`);
      b.textContent = label;
      b.onclick = () => { win.arg = id; mountSettings(win, body); };
      body.querySelector("#set").appendChild(b);
    });
    return;
  }
  body.innerHTML = `<button class="textbtn" id="back" type="button">Back</button><h2></h2><div id="set"></div>`;
  body.querySelector("#back").onclick = () => { win.arg = "home"; mountSettings(win, body); };
  const host = body.querySelector("#set");
  body.querySelector("h2").textContent = page[0].toUpperCase() + page.slice(1);
  if (page === "personalization") {
    host.innerHTML = `<p>Wallpaper</p><div class="row" id="walls"></div><p>Accent</p><div class="row" id="accents"></div><label class="row"><input id="dark" type="checkbox"> Dark mode</label><label class="row"><input id="center" type="checkbox"> Center taskbar icons</label>`;
    WALLS.forEach((name, i) => {
      const b = el(`<button class="textbtn" type="button"></button>`);
      b.textContent = name + (state.wall === i ? " ✓" : "");
      b.onclick = () => { state.wall = i; save(); applyTheme(); mountSettings(win, body); };
      host.querySelector("#walls").appendChild(b);
    });
    ACCENTS.forEach((c, i) => {
      const b = el(`<button class="swatch" type="button"></button>`);
      b.style.background = c;
      b.onclick = () => { state.accent = i; save(); applyTheme(); };
      host.querySelector("#accents").appendChild(b);
    });
    host.querySelector("#dark").checked = state.dark;
    host.querySelector("#center").checked = state.centered;
    host.querySelector("#dark").onchange = (e) => { state.dark = e.target.checked; save(); applyTheme(); };
    host.querySelector("#center").onchange = (e) => { state.centered = e.target.checked; save(); renderTaskbar(); };
  } else if (page === "accounts") {
    host.innerHTML = `<input id="name" type="text"><div class="row"><input id="pin" type="password" placeholder="New PIN"><button class="primary" id="setpin" type="button">Set PIN</button><button class="textbtn" id="clearpin" type="button">Remove PIN</button></div>`;
    host.querySelector("#name").value = state.user;
    host.querySelector("#name").onchange = (e) => { state.user = e.target.value || "User"; save(); };
    host.querySelector("#setpin").onclick = () => { const p = host.querySelector("#pin").value; if (p.length >= 4) { state.pin = p; save(); } };
    host.querySelector("#clearpin").onclick = () => { state.pin = ""; save(); };
  } else if (page === "time") {
    host.innerHTML = `<label class="row"><input id="h24" type="checkbox"> 24-hour clock</label><p>${longDate()} ${clock()}</p>`;
    host.querySelector("#h24").checked = state.hour24;
    host.querySelector("#h24").onchange = (e) => { state.hour24 = e.target.checked; save(); };
  } else {
    host.innerHTML = `<p>Winlator Desktop 1.1.0</p><p>Running on ${osName()}</p><p class="muted">Independent desktop shell. Not Windows, and not affiliated with Microsoft.</p>`;
  }
}

document.addEventListener("keydown", (e) => {
  if (e.key === "Escape") closePanels();
  if (e.ctrlKey && e.shiftKey && e.key === "Escape") openApp("taskmgr");
});
$("icons").onclick = (e) => { if (e.target.id === "icons") { selectedIcon = null; closePanels(); renderIcons(); } };
$("run-cancel").onclick = () => $("runbox").classList.add("hidden");
$("runform").onsubmit = (e) => {
  e.preventDefault();
  const text = $("run-text").value.trim();
  $("runbox").classList.add("hidden");
  const known = APPS.find((a) => a[1].toLowerCase() === text.toLowerCase() || a[0] === text.toLowerCase());
  if (known) openApp(known[0]);
  else if (/^https?:/i.test(text)) openApp("edge", text);
  else if (text) openApp("edge", "https://duckduckgo.com/?q=" + encodeURIComponent(text));
};
window.addEventListener("online", renderTaskbar);
window.addEventListener("offline", renderTaskbar);
boot();
