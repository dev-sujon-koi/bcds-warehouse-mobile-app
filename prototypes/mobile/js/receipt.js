(function () {
  const s = Store.get();
  const r = s.receipts[s.receiptId];
  const mismatch = r.lines.some(function (l) { return l.scanned !== l.expected; });
  const lines = r.lines.map(function (l, i) {
    const v = Shell.variance(l.expected, l.scanned);
    return '<div class="card"><div class="row"><div><div class="sku">' + l.sku + '</div><div class="muted">' + l.desc +
      "</div></div>" + Shell.badge(v) + '</div><div class="row" style="margin-top:10px"><span class="muted">Expected ' +
      l.expected + "</span><strong>Scanned " + l.scanned +
      '</strong><button class="btn ghost" style="width:auto" data-line="' + i + '">+ Scan</button></div></div>';
  }).join("");
  const done = r.status === "Submitted";
  const note = mismatch
    ? '<label class="field">Exception note<textarea id="note" placeholder="Missing, damaged, or extra">' +
      Shell.escapeHtml(s.note) + "</textarea></label>" +
      '<p class="error">Scanned quantity does not match expected. Submit stays off until a note is entered.</p>'
    : '<p class="ok">Every line matches. Ready to submit.</p>';
  const can = !mismatch || s.note.trim().length > 0;
  Shell.mount({
    screen: "receipt",
    title: "Receipt " + s.receiptId,
    sub: r.supplier,
    back: "inbound",
    html: '<div class="stack">' + lines + (done ? '<div class="banner">Already submitted. Waiting in the sync queue.</div>' : note) +
      '<button class="btn" id="submit"' + (!done && can ? "" : " disabled") + ">" +
      (done ? "Submitted" : "Submit receipt") + "</button></div>"
  });
  document.querySelectorAll("[data-line]").forEach(function (el) {
    el.addEventListener("click", function () {
      const state = Store.get();
      const rec = state.receipts[state.receiptId];
      rec.lines[+el.getAttribute("data-line")].scanned += 1;
      rec.status = "In progress";
      Store.save();
      location.reload();
    });
  });
  const noteEl = document.getElementById("note");
  if (noteEl) {
    noteEl.addEventListener("input", function () {
      Store.save({ note: noteEl.value });
      document.getElementById("submit").disabled = !noteEl.value.trim();
    });
  }
  const submit = document.getElementById("submit");
  if (submit && !done) {
    submit.addEventListener("click", function () {
      const state = Store.get();
      state.receipts[state.receiptId].status = "Submitted";
      state.outbox.unshift({
        id: "r-" + Date.now(),
        op: "Submit receipt " + state.receiptId,
        status: "pending",
        when: "now"
      });
      Store.save();
      Shell.toast(state.online ? "Queued. Sync will send this receipt." : "Saved offline in the outbox.");
      Shell.go("sync");
    });
  }
})();
