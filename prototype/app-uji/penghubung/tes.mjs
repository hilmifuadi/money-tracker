// Jalankan: npx wrangler dev --port 8799 --var JEDA_MENIT:0.03   lalu   node tes.mjs
import assert from "node:assert";
const A = "http://127.0.0.1:8799", K = "0123456789abcdef".repeat(2), tidur = (d) => new Promise((r) => setTimeout(r, d));
assert.equal((await fetch(A + "/salah")).status, 404);
const lain = await (await fetch(`${A}/${"f".repeat(32)}`)).text(); // HP lain tidak ikut melihat
await fetch(`${A}/${K}/hapus`, { method: "POST" });
const ws = new WebSocket(`${A.replace("http", "ws")}/${K}/ws`);
let pong = 0, uji = 0;
ws.onmessage = (e) => { if (e.data === "pong") pong++; else { uji++; if (uji === 1) ws.send(`${e.data}|baterai 80%|<b>seluler`); } };
await new Promise((r, x) => { ws.onopen = r; ws.onerror = x; });
ws.send("ping");
await tidur(5500);
assert.equal(pong, 1); assert.ok(uji >= 2);
ws.close(); await tidur(3000);
const h = await (await fetch(`${A}/${K}`)).text();
for (const s of ["dijawab", "tidak dijawab", "tidak tersambung", "putus", "baterai 80%", "&#60;b"]) assert.ok(h.includes(s), s);
assert.ok(!lain.includes("<td>"));
console.log("lulus");
process.exit(); // sambungan WebSocket bisa menahan Node tetap hidup
