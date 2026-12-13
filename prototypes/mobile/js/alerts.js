(function () {
  Shell.mount({
    screen: "alerts",
    title: "Alerts",
    sub: "From the server",
    back: "home",
    html:
      '<div class="stack"><div class="card"><strong>Receipt 33001490 accepted</strong>' +
      '<p class="muted">Server confirmed the goods receipt. It can leave the outbox.</p></div>' +
      '<div class="card"><strong>Stocktake reminder</strong>' +
      '<p class="muted">MAIN is due for a full count this week. Start from Home, then Stocktake.</p></div></div>'
  });
})();
