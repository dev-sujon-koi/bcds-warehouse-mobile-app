(function () {
  const s = Store.get();
  const cards = Object.keys(s.receipts).map(function (num) {
    const r = s.receipts[num];
    const scanned = r.lines.reduce(function (a, l) { return a + l.scanned; }, 0);
    const expected = r.lines.reduce(function (a, l) { return a + l.expected; }, 0);
    const tone = r.status === "Pending" ? "pending" : r.status === "Submitted" ? "submitted" : "progress";
    return '<button class="list-btn" data-id="' + num + '"><div class="row"><strong class="mono">' + num +
      '</strong><span class="badge ' + tone + '">' + r.status + "</span></div><div style=\"margin-top:6px\">" +
      r.supplier + '</div><div class="muted" style="margin-top:4px">' + scanned + " scanned of " + expected +
      " expected · MAIN</div></button>";
  }).join("");
  Shell.mount({
    screen: "inbound",
    title: "Inbound",
    sub: "Pending deliveries",
    back: "home",
    html: '<div class="stack">' + cards + "</div>"
  });
  document.querySelectorAll("[data-id]").forEach(function (el) {
    el.addEventListener("click", function () {
      Store.save({ receiptId: el.getAttribute("data-id"), note: "" });
      Shell.go("receipt");
    });
  });
})();
