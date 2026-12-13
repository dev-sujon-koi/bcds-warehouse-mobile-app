(function () {
  Shell.mount({
    screen: "lockout",
    bare: true,
    html:
      '<div class="brand"><div class="logo shake" style="background:var(--under);animation:none">!</div>' +
      "<h2 style=\"margin:0\">Account locked</h2>" +
      '<p class="muted">Five failed sign-ins. An administrator must clear the lock before this account can receive stock.</p></div>' +
      '<button class="btn" id="back">Clear lock (demo)</button>'
  });
  document.getElementById("back").addEventListener("click", function () {
    Store.save({ locked: false, attempts: 0 });
    Shell.go("login");
  });
})();
