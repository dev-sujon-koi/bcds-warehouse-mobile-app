(function () {
  const s = Store.get();
  function boxes(code) {
    let html = "";
    for (let i = 0; i < 6; i++) {
      html += '<span class="' + (code.length > i ? "on" : "") + '">' + (code[i] || "") + "</span>";
    }
    return html;
  }
  Shell.mount({
    screen: "mfa",
    bare: true,
    html:
      '<div class="brand" style="padding-top:18px"><h2 style="margin:0;color:var(--blue)">Verification</h2>' +
      '<p class="muted">Add this key in your authenticator app, then enter the 6-digit code.</p></div>' +
      '<div class="stack"><div class="card"><div class="muted" style="text-align:center">Setup key</div>' +
      '<div class="secret">JBSW Y3DP EHPK 3PXP</div></div>' +
      '<label class="field">Code<input id="code" inputmode="numeric" maxlength="6" autocomplete="one-time-code" value="' + Shell.escapeHtml(s.code) + '" style="position:absolute;opacity:0;height:0;pointer-events:none"></label>' +
      '<button class="codes" id="boxes" type="button">' + boxes(s.code) + "</button>" +
      '<button class="btn" id="verify"' + (s.code.length === 6 ? "" : " disabled") + ">Verify</button>" +
      '<button class="btn ghost" id="back">Back to sign in</button></div>'
  });

  const input = document.getElementById("code");
  const boxesEl = document.getElementById("boxes");
  function paint(code) {
    boxesEl.innerHTML = boxes(code);
    document.getElementById("verify").disabled = code.length !== 6;
    Store.save({ code: code });
  }
  boxesEl.addEventListener("click", function () { input.focus(); });
  input.focus();
  input.addEventListener("input", function () {
    paint(input.value.replace(/\D/g, "").slice(0, 6));
    input.value = Store.get().code;
  });
  document.getElementById("verify").addEventListener("click", function () {
    if (Store.get().code === "000000") {
      Shell.toast("That code was rejected. Try again.");
      paint("");
      input.value = "";
      return;
    }
    Store.save({ user: "Floor worker", notice: "" });
    Shell.go("home");
  });
  document.getElementById("back").addEventListener("click", function () {
    Store.save({ locked: false });
    Shell.go("login");
  });
})();
