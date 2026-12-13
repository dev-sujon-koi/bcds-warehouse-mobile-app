(function () {
  const s = Store.get();
  Shell.mount({
    screen: "search",
    title: "Search",
    sub: "Find a tag or item",
    back: "home",
    html:
      '<div class="stack"><label class="field">EPC, barcode or SKU<input id="query" value="' +
      Shell.escapeHtml(s.query) + '" placeholder="E280116060000000001A2B3C"></label>' +
      '<button class="btn" id="locate">Locate tag</button>' +
      '<div class="card"><div class="row"><strong>Proximity</strong><span id="prox">' + s.proximity +
      '</span></div><div class="meter" style="margin-top:10px"><span id="bar" style="width:' + s.proximity +
      '%"></span></div><p class="muted" style="margin-bottom:0">0 is no signal. 100 means the tag is under the antenna.</p></div>' +
      '<div class="card"><div class="sku">TEE-NVY-M</div><div class="muted">Bin A-14 · on hand 80 · EPC prefix E2801160</div></div></div>'
  });
  document.getElementById("query").addEventListener("input", function (e) {
    Store.save({ query: e.target.value });
  });
  document.getElementById("locate").addEventListener("click", function () {
    clearInterval(window.__locate);
    let value = 8;
    const step = function () {
      value = Math.min(100, value + Math.ceil(Math.random() * 14));
      document.getElementById("prox").textContent = String(value);
      document.getElementById("bar").style.width = value + "%";
      Store.save({ proximity: value });
      if (value >= 100) clearInterval(window.__locate);
    };
    step();
    window.__locate = setInterval(step, 380);
  });
})();
