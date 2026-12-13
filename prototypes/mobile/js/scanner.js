(function () {
  const s = Store.get();
  const log = s.log.length
    ? s.log.map(function (l) {
      return '<div class="log"><strong>' + Shell.escapeHtml(l.code) + '</strong><div class="muted">' + l.type +
        (l.rssi != null ? " · RSSI " + l.rssi + " dBm" : "") + "</div></div>";
    }).join("")
    : '<p class="muted">No scans yet.</p>';
  Shell.mount({
    screen: "scanner",
    title: "Scanner test panel",
    sub: "Mock reader",
    back: "home",
    html:
      '<div class="stack"><h3>RFID</h3><div class="row">' +
      '<button class="btn ghost" id="place">Place demo tags</button>' +
      '<button class="btn ghost" id="remove">Remove tags</button></div>' +
      '<div class="muted"><span id="range">' + s.tagsInRange + '</span> tags in range</div>' +
      '<button class="btn hold" id="hold">Hold to read</button>' +
      '<div>Unique tags: <strong id="unique">' + s.unique + '</strong> &nbsp; Raw reads: <strong id="raw">' + s.raw + "</strong></div>" +
      "<h3>Barcode and text</h3>" +
      '<button class="btn ghost" id="barcode">Scan demo barcode</button>' +
      '<div class="row"><input id="textcode" placeholder="Product code" value="' + Shell.escapeHtml(s.textCode) + '">' +
      '<button class="btn" id="save" style="width:auto">Save</button></div>' +
      "<h3>Scan log</h3>" +
      '<div class="card" id="logbox" style="padding-top:4px;padding-bottom:4px">' + log + "</div>" +
      '<button class="btn ghost" id="clear">Clear log and counts</button></div>'
  });

  let reading = false;
  let timer = null;

  function stop() {
    if (!reading) return;
    reading = false;
    clearInterval(timer);
    const hold = document.getElementById("hold");
    if (hold) { hold.classList.remove("reading"); hold.textContent = "Hold to read"; }
  }
  window.addEventListener("pointerup", stop);

  document.getElementById("place").addEventListener("click", function () {
    Store.save({ tagsInRange: 5 });
    document.getElementById("range").textContent = "5";
    Shell.toast("5 demo tags placed in range.");
  });
  document.getElementById("remove").addEventListener("click", function () {
    stop();
    Store.save({ tagsInRange: 0 });
    document.getElementById("range").textContent = "0";
  });
  document.getElementById("hold").addEventListener("pointerdown", function (e) {
    e.preventDefault();
    if (reading) return;
    if (!Store.get().tagsInRange) { Shell.toast("No tags in range. Place demo tags first."); return; }
    reading = true;
    const hold = document.getElementById("hold");
    hold.classList.add("reading");
    hold.textContent = "Reading…";
    timer = setInterval(function () {
      const state = Store.get();
      state.raw += 1;
      if (state.unique < state.tagsInRange && state.raw % 3 === 0) {
        state.unique += 1;
        const code = "E2801160" + String(state.unique).padStart(4, "0");
        const rssi = -45 - state.unique;
        state.log.unshift({ code: code, type: "rfid", rssi: rssi });
        const box = document.getElementById("logbox");
        if (state.unique === 1) box.innerHTML = "";
        box.insertAdjacentHTML("afterbegin", '<div class="log"><strong>' + code + '</strong><div class="muted">rfid · RSSI ' + rssi + " dBm</div></div>");
      }
      Store.save();
      document.getElementById("unique").textContent = String(state.unique);
      document.getElementById("raw").textContent = String(state.raw);
    }, 180);
  });
  document.getElementById("barcode").addEventListener("click", function () {
    const state = Store.get();
    state.log.unshift({ code: "9300601000017", type: "barcode" });
    Store.save();
    location.reload();
  });
  const text = document.getElementById("textcode");
  text.addEventListener("input", function () { Store.save({ textCode: text.value }); });
  document.getElementById("save").addEventListener("click", function () {
    const value = text.value.trim();
    if (!value) return;
    const state = Store.get();
    state.log.unshift({ code: value, type: "text" });
    Store.save({ textCode: "" });
    location.reload();
  });
  document.getElementById("clear").addEventListener("click", function () {
    stop();
    Store.save({ log: [], unique: 0, raw: 0 });
    location.reload();
  });
})();
