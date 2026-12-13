(function () {
  const s = Store.get();
  Shell.mount({
    screen: "settings",
    title: "Settings",
    sub: "This handheld",
    back: "home",
    html:
      '<div class="stack">' +
      '<div class="card"><div class="row"><div><div class="sku">High contrast</div><div class="muted">Darker status colours</div></div>' +
      '<button class="switch' + (s.contrast ? " on" : "") + '" id="contrast" aria-label="High contrast"><i></i></button></div></div>' +
      '<div class="card"><div class="row"><div class="sku">RFID power</div><strong id="power-val">' + s.power + "</strong></div>" +
      '<input id="power" type="range" min="10" max="30" value="' + s.power + '"></div>' +
      '<div class="card"><div class="sku">Session</div><div class="muted">Signs out after 15 minutes idle.</div>' +
      '<button class="btn ghost" id="idle" style="margin-top:10px">Simulate idle timeout</button></div>' +
      '<button class="btn ghost" id="reset">Reset demo data</button></div>'
  });
  document.getElementById("contrast").addEventListener("click", function () {
    Store.save({ contrast: !Store.get().contrast });
    location.reload();
  });
  document.getElementById("power").addEventListener("input", function (e) {
    document.getElementById("power-val").textContent = e.target.value;
    Store.save({ power: Number(e.target.value) });
  });
  document.getElementById("idle").addEventListener("click", function () {
    Store.save({ user: null, notice: "Signed out after 15 minutes idle." });
    Shell.go("login");
  });
  document.getElementById("reset").addEventListener("click", function () {
    Store.reset();
    Shell.toast("Demo data restored.");
    setTimeout(function () { Shell.go("login"); }, 400);
  });
})();
