(function () {
  const s = Store.get();
  const lines = s.stock.map(function (l, i) {
    const v = Shell.variance(l.expected, l.counted);
    return '<div class="card"><div class="row"><div><div class="sku">' + l.sku + '</div><div class="muted">' + l.desc +
      "</div></div>" + Shell.badge(v) + '</div><div class="row" style="margin-top:10px"><span class="muted">Book ' +
      l.expected + "</span><strong>Counted " + l.counted +
      '</strong><button class="btn ghost" style="width:auto" data-i="' + i + '">+ Count</button></div></div>';
  }).join("");
  Shell.mount({
    screen: "stocktake",
    title: "Stocktake",
    sub: "MAIN · in progress",
    back: "home",
    html:
      '<div class="stack"><div class="banner">Unknown tags are ignored. Ignored scans: <strong>' + s.ignored +
      "</strong></div>" + lines +
      '<button class="btn ghost" id="unknown">Scan unknown item</button>' +
      '<button class="btn" id="review">Review variances</button></div>'
  });
  document.querySelectorAll("[data-i]").forEach(function (el) {
    el.addEventListener("click", function () {
      Store.get().stock[+el.getAttribute("data-i")].counted += 1;
      Store.save();
      location.reload();
    });
  });
  document.getElementById("unknown").addEventListener("click", function () {
    const next = Store.get().ignored + 1;
    Store.save({ ignored: next });
    document.querySelector(".banner strong").textContent = String(next);
    Shell.toast("Not on stock on hand. Ignored.");
  });
  document.getElementById("review").addEventListener("click", function () { Shell.go("review"); });
})();
