// Penghubung SobatKas: meneruskan pesan terkunci antara HP pemilik dan HP anggota.
// Tidak menyimpan isi pesan dan tidak bisa membacanya. Yang disimpan per ruang hanya sidik karcis dan hitungan harian.
import { DurableObject } from "cloudflare:workers";

const MAKS_PESAN = 3_000_000; // cukup untuk satu gambar bukti yang sudah dikecilkan
const hash = async (s) => [...new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s)))].map((b) => b.toString(16).padStart(2, "0")).join("");
const tolak = (status) => new Response(null, { status });

export default {
  fetch(req, env) {
    const m = new URL(req.url).pathname.match(/^\/([0-9a-f]{32})\/(pemilik|anggota)$/);
    if (!m) return new Response("Penghubung SobatKas. Isi pesan terkunci dari HP ke HP.", { status: new URL(req.url).pathname === "/" ? 200 : 404 });
    if (req.headers.get("Upgrade") !== "websocket") return tolak(426);
    if ((env.BLOKIR ?? "").split(",").includes(m[1])) return tolak(403);
    return env.RUANG.get(env.RUANG.idFromName(m[1]), { locationHint: "apac" }).fetch(req);
  },
};

export class Ruang extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.kv = ctx.storage.kv;
    this.jatah = Number(env.JATAH_HARIAN ?? 20000);
    this.hitung = 0;
    ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
  }

  ws(tag) { return this.ctx.getWebSockets(tag).filter((w) => w.readyState === WebSocket.OPEN); }
  pemilik() { return this.ws("pemilik")[0]; }
  siar(s) { for (const w of this.ws("anggota")) w.send(s); }

  async fetch(req) {
    const peran = new URL(req.url).pathname.split("/")[2];
    const karcis = await hash((req.headers.get("Authorization") ?? "").replace(/^Bearer /, ""));
    const masa = Number(req.headers.get("X-Masa")) || 0;
    if (peran === "pemilik") {
      const milik = this.kv.get("pemilik");
      if (milik && milik !== karcis) return tolak(403);
      if (masa < (this.kv.get("masa") ?? 0)) return tolak(409);
      if (!milik) this.kv.put("pemilik", karcis);
    } else if (!(this.kv.get("izin") ?? []).includes(karcis)) return tolak(403);
    else if (this.ws("anggota").length >= 200) return tolak(429);

    const [klien, server] = Object.values(new WebSocketPair());
    const sid = crypto.randomUUID().slice(0, 8);
    if (peran === "anggota") {
      this.ctx.acceptWebSocket(server, ["anggota", sid]);
      server.serializeAttachment({ peran, sid });
      const p = this.pemilik();
      server.send(`pemilik|${p ? 1 : 0}`);
      p?.send(`+${sid}`);
    } else {
      const lama = this.pemilik();
      const ambil = lama && masa > (this.kv.get("masa") ?? 0);
      this.ctx.acceptWebSocket(server, [ambil ? "calon" : "pemilik"]);
      server.serializeAttachment({ peran: ambil ? "calon" : "pemilik", masa });
      if (ambil) { lama.send("ambil"); server.send("tunggu"); }
      else this.angkat(server, masa, lama);
    }
    return new Response(null, { status: 101, webSocket: klien });
  }

  /** Menjadikan sebuah sambungan satu-satunya pemilik. */
  angkat(ws, masa, lama) {
    const naik = masa > (this.kv.get("masa") ?? 0);
    lama?.close(naik ? 4009 : 4000, "diganti");
    this.kv.put("masa", masa);
    ws.send("siap");
    this.siar("pemilik|1");
  }

  boleh() {
    if (this.hitung === 0) { const h = this.kv.get("hari"); const kini = Math.floor(Date.now() / 86400e3); this.hari = kini; this.hitung = h?.kini === kini ? h.n : 0; }
    // shortcut: hitungan ditulis tiap 50 pesan, jadi bisa kurang sampai 50 saat ruang tertidur
    if (++this.hitung % 50 === 0) this.kv.put("hari", { kini: this.hari, n: this.hitung });
    if (Math.floor(Date.now() / 86400e3) !== this.hari) this.hitung = 0;
    return this.hitung <= this.jatah;
  }

  webSocketMessage(ws, s) {
    if (typeof s !== "string" || s.length > MAKS_PESAN) return ws.close(1009, "terlalu besar");
    if (!this.boleh()) return ws.close(4029, "jatah harian habis");
    const a = ws.deserializeAttachment();
    if (a.peran === "anggota") return this.pemilik()?.send(`${a.sid}|${s}`);
    if (a.peran !== "pemilik" || ws !== this.pemilik()) return;
    if (s.startsWith("izin|")) return this.kv.put("izin", s.slice(5).split(",").filter((x) => /^[0-9a-f]{64}$/.test(x)).slice(0, 1000));
    if (s.startsWith("ambil|")) {
      const calon = this.ws("calon")[0];
      if (!calon) return;
      if (s !== "ambil|ya") return calon.close(4010, "ditolak");
      const { masa } = calon.deserializeAttachment();
      this.kv.put("masa", masa);
      ws.close(4009, "diganti");
      return calon.close(4011, "sambung lagi"); // label sambungan tidak bisa diubah, jadi HP baru menyambung ulang
    }
    const i = s.indexOf("|");
    this.ws(s.slice(0, i))[0]?.send(s.slice(i + 1));
  }

  webSocketClose(ws, kode) {
    const a = ws.deserializeAttachment();
    try { ws.close(kode === 1005 || kode === 1006 ? 1000 : kode); } catch {}
    if (a.peran === "anggota") this.pemilik()?.send(`-${a.sid}`);
    if (a.peran === "pemilik" && !this.pemilik()) this.siar("pemilik|0");
  }
  webSocketError(ws) { this.webSocketClose(ws, 1011); }
}
