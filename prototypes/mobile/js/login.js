(function () {
  const s = Store.get();
  Shell.mount({
    screen: "login",
    bare: true,
    html:
      '<div class="brand"><div class="logo">BCDS</div><h2 style="margin:0;color:var(--blue)">BCDS WMS</h2>' +
      '<p class="muted">Sign in with your work account</p></div>' +
      '<div class="stack">' +
      (s.notice ? '<div class="banner">' + Shell.escapeHtml(s.notice) + "</div>" : "") +
      '<label class="field">Email<input id="email" type="email" autocomplete="username" value="' + Shell.escapeHtml(s.email) + '"' + (s.locked ? " disabled" : "") + "></label>" +
      '<label class="field">Password<input id="password" type="password" autocomplete="current-password" value="' + Shell.escapeHtml(s.password) + '"' + (s.locked ? " disabled" : "") + "></label>" +
      (s.locked ? '<p class="error">Account locked. Contact your administrator.</p>' : "") +
      '<button class="btn" id="signin"' + (s.locked ? " disabled" : "") + ">Sign in</button>" +
      '<p class="muted">Demo · worker@bcds.com.au · warehouse</p></div>'
  });

  const email = document.getElementById("email");
  const password = document.getElementById("password");
  email.addEventListener("input", function () { Store.save({ email: email.value }); });
  password.addEventListener("input", function () { Store.save({ password: password.value }); });

  function signIn() {
    const state = Store.get();
    if (state.locked) return;
    const ok = email.value.trim().toLowerCase() === "worker@bcds.com.au" && password.value === "warehouse";
    if (!ok) {
      const attempts = state.attempts + 1;
      if (attempts >= 5) {
        Store.save({ attempts: attempts, locked: true });
        Shell.go("lockout");
        return;
      }
      Store.save({ attempts: attempts });
      Shell.toast("Incorrect email or password. " + (5 - attempts) + " attempts left.");
      document.querySelector(".stack").classList.remove("shake");
      void document.querySelector(".stack").offsetWidth;
      document.querySelector(".stack").classList.add("shake");
      return;
    }
    Store.save({ attempts: 0, code: "", notice: "" });
    Shell.go("mfa");
  }

  document.getElementById("signin").addEventListener("click", signIn);
  password.addEventListener("keydown", function (e) { if (e.key === "Enter") signIn(); });
})();
