(function () {
  const rows = Store.get().stock.map(function (l) {
    const v = Shell.variance(l.expected, l.counted);
    const diff = l.counted - l.expected;
    const signed = (diff > 0 ? "+" : "") + diff;
    return '<div class="card row"><div><div class="sku">' + l.sku + '</div><div class="muted">Expected ' + l.expected +
      " · counted " + l.counted + " · " + signed + "</div></div>" + Shell.badge(v) + "</div>";
  }).join("");
  Shell.mount({
    screen: "review",
    title: "Variance review",
    sub: "Expected vs counted",
    back: "stocktake",
    html:
      '<div class="stack"><p class="muted" style="margin:0">Red under, green match, purple over. The symbol and the word travel with the colour.</p>' +
      rows + '<button class="btn" id="submit">Submit stocktake</button></div>'
  });
  document.getElementById("submit").addEventListener("click", function () {
    const s = Store.get();
    s.outbox.unshift({ id: "s-" + Date.now(), op: "Submit stocktake MAIN", status: "pending", when: "now" });
    Store.save();
    Shell.toast("Stocktake queued with your user, device and time.");
    Shell.go("sync");
  });
})();
