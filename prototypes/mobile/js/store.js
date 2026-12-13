(function () {
  const KEY = "bcds-wms-prototype";

  function fresh() {
    return {
      email: "",
      password: "",
      attempts: 0,
      locked: false,
      notice: "",
      code: "",
      user: null,
      online: true,
      receiptId: "33001482",
      note: "",
      query: "",
      proximity: 0,
      ignored: 0,
      tagsInRange: 0,
      unique: 0,
      raw: 0,
      textCode: "",
      log: [],
      contrast: false,
      power: 27,
      receipts: {
        "33001482": {
          supplier: "Pacific Textiles",
          status: "Pending",
          lines: [
            { sku: "TEE-NVY-M", desc: "Navy tee, medium", expected: 24, scanned: 0 },
            { sku: "TEE-NVY-L", desc: "Navy tee, large", expected: 18, scanned: 0 },
            { sku: "CAP-BLK", desc: "Black cap", expected: 40, scanned: 12 }
          ]
        },
        "33001501": {
          supplier: "Harbour Freight",
          status: "In progress",
          lines: [
            { sku: "BOX-A4", desc: "Archive box", expected: 10, scanned: 10 },
            { sku: "TAPE-48", desc: "Packing tape 48mm", expected: 30, scanned: 28 }
          ]
        },
        "33001490": {
          supplier: "Metro Cartons",
          status: "Submitted",
          lines: [
            { sku: "LBL-50", desc: "Shelf label roll", expected: 6, scanned: 6 }
          ]
        }
      },
      stock: [
        { sku: "TEE-NVY-M", desc: "Navy tee, medium", expected: 80, counted: 80 },
        { sku: "TEE-NVY-L", desc: "Navy tee, large", expected: 54, counted: 51 },
        { sku: "CAP-BLK", desc: "Black cap", expected: 20, counted: 23 }
      ],
      outbox: [
        { id: "r-1", op: "Submit receipt 33001490", status: "pending", when: "09:12" },
        { id: "s-1", op: "Submit stocktake MAIN", status: "conflict", when: "08:40" }
      ]
    };
  }

  function load() {
    try {
      const saved = JSON.parse(localStorage.getItem(KEY) || "null");
      if (!saved || !saved.receipts) return fresh();
      return Object.assign(fresh(), saved);
    } catch (e) {
      return fresh();
    }
  }

  let data = load();

  window.Store = {
    get: function () { return data; },
    save: function (patch) {
      if (patch) Object.assign(data, patch);
      localStorage.setItem(KEY, JSON.stringify(data));
    },
    reset: function () {
      data = fresh();
      localStorage.removeItem(KEY);
    },
    pending: function () {
      return data.outbox.filter(function (e) {
        return e.status === "pending" || e.status === "failed" || e.status === "conflict";
      }).length;
    }
  };
})();
