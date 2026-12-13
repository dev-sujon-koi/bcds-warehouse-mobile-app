(function () {
  const ICONS = {
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M15 6l-6 6 6 6"/></svg>',
    out: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M10 7V5a2 2 0 0 1 2-2h7v18h-7a2 2 0 0 1-2-2v-2"/><path d="M15 12H3m0 0 3-3m-3 3 3 3"/></svg>',
    gear: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="3"/><path d="M12 3v2m0 14v2M3 12h2m14 0h2M5.6 5.6l1.4 1.4m10 10 1.4 1.4m0-12.8-1.4 1.4M7 16.4 5.6 17.8"/></svg>',
    inbound: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 7h16v10H4z"/><path d="M12 7v10M4 12h16"/></svg>',
    search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="6"/><path d="M16 16l4 4"/></svg>',
    count: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 6h12M8 12h12M8 18h12"/><path d="M4 6h.01M4 12h.01M4 18h.01"/></svg>',
    truck: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 7h11v8H3zM14 10h4l3 3v2h-7z"/><circle cx="7" cy="18" r="2"/><circle cx="17" cy="18" r="2"/></svg>',
    sync: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 12a8 8 0 0 1-14 5l-2 1v-5h5"/><path d="M4 12a8 8 0 0 1 14-5l2-1v5h-5"/></svg>',
    bell: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M6 16V11a6 6 0 1 1 12 0v5l1 2H5z"/><path d="M10 19a2 2 0 0 0 4 0"/></svg>',
    scan: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M4 8V5h3M16 5h3v3M20 16v3h-3M8 19H5v-3"/><path d="M7 12h10"/></svg>'
  };

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c];
    });
  }

  function variance(expected, counted) {
    if (counted < expected) return { key: "under", text: "Under", symbol: "▼" };
    if (counted > expected) return { key: "over", text: "Over", symbol: "▲" };
    return { key: "match", text: "Match", symbol: "✓" };
  }

  function badge(v) {
    return '<span class="badge ' + v.key + '">' + v.symbol + " " + v.text + "</span>";
  }

  function go(screen, params) {
    const q = params ? "?" + new URLSearchParams(params).toString() : "";
    const file = screen + ".html" + q;
    if (window.parent !== window) {
      window.parent.postMessage({ type: "bcds-nav", screen: screen, url: "screens/" + file }, "*");
    } else {
      location.href = file;
    }
  }

  function toast(msg) {
    const el = document.getElementById("toast");
    if (!el) return;
    el.textContent = msg;
    el.classList.add("show");
    clearTimeout(toast._t);
    toast._t = setTimeout(function () { el.classList.remove("show"); }, 2200);
  }

  function paintChrome(opts) {
    const s = Store.get();
    const root = document.getElementById("root");
    root.style.position = "relative";
    const back = opts.back
      ? '<button class="icon-btn" id="nav-back" aria-label="Back">' + ICONS.back + "</button>"
      : "";
    let actions = "";
    if (opts.settings) {
      actions += '<button class="icon-btn" id="nav-settings" aria-label="Settings">' + ICONS.gear + "</button>";
    }
    if (opts.signOut) {
      actions += '<button class="icon-btn" id="nav-out" aria-label="Sign out">' + ICONS.out + "</button>";
    }
    const bar = opts.bare ? "" : (
      '<header class="appbar">' + back +
      '<div style="flex:1"><h2>' + opts.title + '</h2><div class="sub">' + (opts.sub || "") + "</div></div>" +
      actions + "</header>"
    );
    const n = Store.pending();
    let pillClass = "pill";
    let pillText = "Synced";
    if (!s.online) { pillClass = "pill off live"; pillText = "Offline" + (n ? " · " + n : ""); }
    else if (n) { pillClass = "pill off"; pillText = n + " to sync"; }
    root.innerHTML =
      '<div class="statusbar"><span id="clock">09:41</span><span>' + (s.online ? "Online" : "Offline") + "</span></div>" +
      bar +
      '<main class="screen" id="screen">' + opts.html + "</main>" +
      '<footer class="foot"><span>' + (s.user ? s.user + " · MAIN" : "Not signed in") + "</span>" +
      '<span class="' + pillClass + '">' + pillText + "</span></footer>" +
      '<div class="toast" id="toast"></div>';
    const tick = function () {
      const node = document.getElementById("clock");
      if (node) node.textContent = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
    };
    tick();
    clearInterval(window.__bcdsClock);
    window.__bcdsClock = setInterval(tick, 15000);
    const backBtn = document.getElementById("nav-back");
    if (backBtn) backBtn.addEventListener("click", function () { go(opts.back); });
    const setBtn = document.getElementById("nav-settings");
    if (setBtn) setBtn.addEventListener("click", function () { go("settings"); });
    const outBtn = document.getElementById("nav-out");
    if (outBtn) outBtn.addEventListener("click", function () {
      Store.save({ user: null, notice: "Signed out." });
      go("login");
    });
    if (s.contrast) document.documentElement.style.setProperty("--blue", "#0d47a1");
    if (window.parent !== window) {
      window.parent.postMessage({ type: "bcds-screen", screen: opts.screen }, "*");
    }
  }

  if (window.parent === window) document.body.classList.add("solo");

  window.Shell = {
    icons: ICONS,
    escapeHtml: escapeHtml,
    variance: variance,
    badge: badge,
    go: go,
    toast: toast,
    mount: paintChrome
  };
})();
