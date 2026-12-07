// Dwarpal friends' blocklist — Cloudflare Worker + SQLite-backed Durable Object.
//
//   POST /report      {"number":"919876543210","category":"spam"}   report (category "valid" = withdraw)
//   GET  /check?number=919876543210                                 {"reports":2,"spam":true,...}
//   GET  /list.csv                                                  numbers reported by >= MIN_REPORTS people
//   GET  /stats                                                     totals
//
// Every request needs the header  X-Group-Key: <GROUP_KEY>.
// Reports also send X-Device: <random id per phone>, so one phone counts once per number.
// Only numbers and categories are stored — nothing about who the reporter is.

import { DurableObject } from "cloudflare:workers";

const MAX_REPORTS_PER_DEVICE_PER_DAY = 100;

export class Store extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.sql = ctx.storage.sql;
    this.sql.exec(`CREATE TABLE IF NOT EXISTS reports (
      number TEXT NOT NULL, device TEXT NOT NULL, category TEXT NOT NULL, ts INTEGER NOT NULL,
      PRIMARY KEY (number, device))`);
    this.sql.exec(`CREATE TABLE IF NOT EXISTS quota (
      device TEXT NOT NULL, day TEXT NOT NULL, n INTEGER NOT NULL, PRIMARY KEY (device, day))`);
  }

  report(number, device, category) {
    const day = new Date().toISOString().slice(0, 10);
    const q = this.sql.exec("SELECT n FROM quota WHERE device = ? AND day = ?", device, day).toArray();
    if (q.length && q[0].n >= MAX_REPORTS_PER_DEVICE_PER_DAY) return { ok: false, error: "daily limit reached" };
    this.sql.exec(
      "INSERT INTO quota (device, day, n) VALUES (?, ?, 1) ON CONFLICT(device, day) DO UPDATE SET n = n + 1",
      device, day);
    if (category === "valid") {
      this.sql.exec("DELETE FROM reports WHERE number = ? AND device = ?", number, device);
      return { ok: true, withdrawn: true };
    }
    this.sql.exec(
      `INSERT INTO reports (number, device, category, ts) VALUES (?, ?, ?, ?)
       ON CONFLICT(number, device) DO UPDATE SET category = excluded.category, ts = excluded.ts`,
      number, device, category, Date.now());
    return { ok: true };
  }

  check(number, min) {
    const rows = this.sql.exec(
      "SELECT category, COUNT(*) AS c FROM reports WHERE number = ? GROUP BY category ORDER BY c DESC",
      number).toArray();
    const reports = rows.reduce((s, r) => s + r.c, 0);
    return { number, reports, spam: reports >= min, category: rows.length ? rows[0].category : "" };
  }

  list(min) {
    return this.sql.exec(
      "SELECT number FROM reports GROUP BY number HAVING COUNT(*) >= ? ORDER BY number", min
    ).toArray().map((r) => r.number);
  }

  stats(min) {
    const total = this.sql.exec("SELECT COUNT(DISTINCT number) AS n FROM reports").one().n;
    const listed = this.sql.exec(
      "SELECT COUNT(*) AS n FROM (SELECT number FROM reports GROUP BY number HAVING COUNT(*) >= ?)", min
    ).one().n;
    const phones = this.sql.exec("SELECT COUNT(DISTINCT device) AS n FROM reports").one().n;
    return { numbersReported: total, numbersOnList: listed, reportingPhones: phones, minReports: min };
  }
}

const json = (obj, status = 200) =>
  new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json" } });

// Keep digits only; drop a leading "00" international prefix. Expect country code included (e.g. 91...).
function normalize(n) {
  let d = String(n || "").replace(/\D/g, "");
  if (d.startsWith("00")) d = d.slice(2);
  return d.length >= 8 && d.length <= 15 ? d : null;
}

function sameKey(a, b) {
  if (!a || !b || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === "/") return new Response("Dwarpal friends' list is running.\n");

    if (!sameKey(request.headers.get("X-Group-Key") || "", env.GROUP_KEY || "")) {
      return json({ ok: false, error: "wrong or missing group key" }, 401);
    }

    const store = env.STORE.get(env.STORE.idFromName("main"));
    const min = Math.max(1, parseInt(env.MIN_REPORTS || "2", 10) || 2);

    if (url.pathname === "/report" && request.method === "POST") {
      let body;
      try { body = await request.json(); } catch { return json({ ok: false, error: "body must be JSON" }, 400); }
      const number = normalize(body.number);
      const device = (request.headers.get("X-Device") || "").slice(0, 64);
      const category = String(body.category || "spam").toLowerCase().slice(0, 32) || "spam";
      if (!number) return json({ ok: false, error: "invalid number" }, 400);
      if (device.length < 8) return json({ ok: false, error: "missing X-Device" }, 400);
      const r = await store.report(number, device, category);
      return json(r, r.ok ? 200 : 429);
    }

    if (url.pathname === "/check" && request.method === "GET") {
      const number = normalize(url.searchParams.get("number"));
      if (!number) return json({ ok: false, error: "invalid number" }, 400);
      return json(await store.check(number, min));
    }

    if (url.pathname === "/list.csv" && request.method === "GET") {
      const numbers = await store.list(min);
      return new Response("pattern\n" + numbers.join("\n") + (numbers.length ? "\n" : ""), {
        headers: { "content-type": "text/csv; charset=utf-8" },
      });
    }

    if (url.pathname === "/stats" && request.method === "GET") {
      return json(await store.stats(min));
    }

    return json({ ok: false, error: "not found" }, 404);
  },
};
