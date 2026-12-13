(function () {
  const n = Store.pending();
  const tile = function (id, icon, label, extra) {
    return '<button class="tile" data-go="' + id + '"><span class="glyph">' + Shell.icons[icon] + "</span>" + label + (extra || "") + "</button>";
  };
  Shell.mount({
    screen: "home",
    title: "BCDS WMS",
    sub: (Store.get().user || "Not signed in") + (Store.get().user ? " · MAIN" : ""),
    settings: true,
    signOut: true,
    html:
      '<div class="grid">' +
      tile("inbound", "inbound", "Inbound") +
      tile("search", "search", "Search") +
      tile("stocktake", "count", "Stocktake") +
      '<button class="tile" disabled><span class="glyph">' + Shell.icons.truck + "</span>Outbound<small>Coming soon</small></button>" +
      tile("sync", "sync", "Sync", "<small>" + n + " waiting</small>") +
      tile("alerts", "bell", "Alerts") +
      tile("scanner", "scan", "Scanner test") +
      tile("settings", "gear", "Settings") +
      "</div>" +
      '<p class="muted" style="margin-top:14px">Counts stay on this handheld and leave the outbox when the network returns. Outbound is out of this release.</p>'
  });
  document.querySelectorAll("[data-go]").forEach(function (el) {
    el.addEventListener("click", function () { Shell.go(el.getAttribute("data-go")); });
  });
})();
