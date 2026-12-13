(function () {
  const s = Store.get();
  const rows = s.outbox.map(function (e, i) {
    const retry = (e.status === "failed" || e.status === "conflict")
      ? '<button class="btn ghost" style="margin-top:10px" data-retry="' + i + '">Retry now</button>' : "";
    const conflict = e.status === "conflict"
      ? '<p class="error">Server copy changed. Server wins. Review before retry.</p>' : "";
    return '<div class="card"><div class="row"><strong>' + e.op + '</strong><span class="badge ' + e.status + '">' +
      e.status + '</span></div><div class="muted" style="margin-top:6px">Queued ' + e.when +
      " · this device · floor worker</div>" + retry + conflict + "</div>";
  }).join("") || '<p class="muted">Queue is empty.</p>';
  Shell.mount({
    screen: "sync",
    title: "Sync queue",
    sub: s.online ? "Will send when due" : "Offline. Queued on device",
    back: "home",
    html: '<div class="stack"><button class="btn ghost" id="net">' +
      (s.online ? "Go offline" : "Go online and sync") + "</button>" + rows + "</div>"
  });
  document.getElementById("net").addEventListener("click", function () {
    const online = !Store.get().online;
    Store.save({ online: online });
    Shell.toast(online
      ? "Back online. Pending writes will send. A duplicate client id is ignored."
      : "Offline. New submits stay on this device.");
    location.reload();
  });
  document.querySelectorAll("[data-retry]").forEach(function (el) {
    el.addEventListener("click", function () {
      Store.get().outbox[+el.getAttribute("data-retry")].status = "pending";
      Store.save();
      Shell.toast("Retry now. Back-off cleared.");
      location.reload();
    });
  });
})();
