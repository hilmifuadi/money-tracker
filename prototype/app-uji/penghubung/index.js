// PROTOTIPE, SEKALI PAKAI. Berperan sebagai "HP anggota": tiap 30 menit bertanya ke HP pemilik
// dan mencatat apakah serta seberapa cepat HP itu menjawab. Tiap HP membuat kode acaknya sendiri,
// dan kode itulah kunci halaman hasilnya: https://<alamat>/<kode>
import { DurableObject } from "cloudflare:workers";

const LAMA_UJI = 26 * 3600e3;
const aman = (s) => String(s).replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`);

export default {
  fetch(req, env) {
    const kode = new URL(req.url).pathname.split("/")[1];
    if (!/^[0-9a-f]{32}$/.test(kode)) return new Response("Tidak ada apa-apa di sini.", { status: 404 });
    return env.RUANG.get(env.RUANG.idFromName(kode), { locationHint: "apac" }).fetch(req);
  },
};

export class Ruang extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.jeda = Number(env.JEDA_MENIT) * 60e3;
    ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
    ctx.storage.sql.exec("CREATE TABLE IF NOT EXISTS log (t INTEGER, jenis TEXT, ms INTEGER, isi TEXT)");
  }

  catat(jenis, ms = null, isi = "") {
    this.ctx.storage.sql.exec("INSERT INTO log VALUES (?, ?, ?, ?)", Date.now(), jenis, ms, isi);
    this.ctx.storage.sql.exec("DELETE FROM log WHERE rowid <= (SELECT MAX(rowid) FROM log) - 1000"); // penghubungnya terbuka, jadi catatannya dibatasi
  }

  async fetch(req) {
    const aksi = new URL(req.url).pathname.split("/")[2] ?? "";
    if (aksi === "ws") {
      if (req.headers.get("Upgrade") !== "websocket") return new Response("Perlu WebSocket", { status: 426 });
      for (const lama of this.ctx.getWebSockets()) lama.close(4000, "diganti sambungan baru");
      const [klien, server] = Object.values(new WebSocketPair());
      this.ctx.acceptWebSocket(server);
      this.catat("tersambung");
      await this.ctx.storage.put("mulai", Date.now());
      if ((await this.ctx.storage.getAlarm()) === null) await this.ctx.storage.setAlarm(Date.now() + this.jeda);
      return new Response(null, { status: 101, webSocket: klien });
    }
    if (aksi === "hapus" && req.method === "POST") {
      this.ctx.storage.sql.exec("DELETE FROM log");
      await this.ctx.storage.delete("tunggu");
      if (!this.ctx.getWebSockets().length) await this.ctx.storage.deleteAlarm();
      return new Response(null, { status: 303, headers: { Location: new URL(req.url).pathname.replace(/\/hapus$/, "") } });
    }
    return this.hasil(new URL(req.url).pathname.split("/")[1]);
  }

  async alarm() {
    if (await this.ctx.storage.get("tunggu")) this.catat("tidak dijawab");
    await this.ctx.storage.delete("tunggu");
    if (Date.now() - (await this.ctx.storage.get("mulai")) > LAMA_UJI) return this.catat("uji selesai");
    const ws = this.ctx.getWebSockets().find((w) => w.readyState === WebSocket.OPEN);
    if (ws) {
      const id = Date.now();
      await this.ctx.storage.put("tunggu", id);
      ws.send(String(id));
    } else this.catat("tidak tersambung");
    await this.ctx.storage.setAlarm(Date.now() + this.jeda);
  }

  async webSocketMessage(ws, pesan) {
    if (typeof pesan !== "string" || pesan.length > 500) return;
    const [id, ...isi] = pesan.split("|");
    if (Number(id) !== (await this.ctx.storage.get("tunggu"))) return;
    await this.ctx.storage.delete("tunggu");
    this.catat("dijawab", Date.now() - Number(id), isi.join(" · "));
  }

  webSocketClose(ws, kode, alasan) { this.catat("putus", null, `${kode} ${alasan}`); }
  webSocketError(ws, e) { this.catat("putus", null, String(e)); }

  hasil(kode) {
    const log = this.ctx.storage.sql.exec("SELECT * FROM log ORDER BY t DESC LIMIT 1000").toArray();
    const n = (f) => log.filter(f).length;
    const cepat = n((b) => b.jenis === "dijawab" && b.ms <= 10e3), lambat = n((b) => b.jenis === "dijawab" && b.ms > 10e3);
    const gagal = n((b) => b.jenis.startsWith("tidak ")), total = cepat + lambat + gagal;
    const jam = (t) => new Date(t).toLocaleString("id-ID", { timeZone: "Asia/Jakarta", dateStyle: "short", timeStyle: "medium" });
    const baris = log.map((b) => `<tr class="${b.jenis.startsWith("tidak ") ? "g" : ""}"><td>${jam(b.t)}<td>${aman(b.jenis)}<td>${b.ms === null ? "" : (b.ms / 1000).toFixed(1) + " dtk"}<td>${aman(b.isi)}`).join("");
    return new Response(`<!doctype html><html lang="id"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><meta name="robots" content="noindex"><title>Hasil uji</title>
<style>body{font:16px/1.5 system-ui;max-width:760px;margin:auto;padding:16px;color:#14213d}b{font-size:28px}td{padding:6px 10px 6px 0;border-top:1px solid #ddd;font-size:14px}.g{color:#b00020}</style>
<h1>HP pemilik sebagai server</h1><p><b>${total ? Math.round((cepat / total) * 100) : 0}%</b> dijawab dalam 10 detik (${cepat} dari ${total}). Lambat: ${lambat}. Gagal: ${gagal}.</p>
<table>${baris}</table><form method="post" action="/${encodeURIComponent(kode)}/hapus"><p><button>Hapus catatan uji</button></form>`,
      { headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store", "Referrer-Policy": "no-referrer" } });
  }
}
