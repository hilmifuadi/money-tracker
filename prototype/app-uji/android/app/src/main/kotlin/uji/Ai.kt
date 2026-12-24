// PROTOTIPE, SEKALI PAKAI. Menguji tiga cara menyambungkan AI. Key dan token hanya di memori, tidak pernah disimpan atau dicatat.
package uji

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.util.Base64
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val PERINTAH = "Salin nominal total dan nama toko dari bukti bayar ini. Jangan menghitung sendiri."
private const val NOMINAL_BENAR = 23500

class Ai(private val c: Context, private val catat: (String) -> Unit, private val buka: (Uri) -> Unit) {
    private val http = OkHttpClient.Builder().callTimeout(90, TimeUnit.SECONDS).readTimeout(90, TimeUnit.SECONDS).build()
    @Volatile var berhenti = false

    private val skema = JSONObject("""{"type":"object","properties":{"nominal":{"type":"integer"},"toko":{"type":"string"}},"required":["nominal","toko"],"additionalProperties":false}""")

    /** Bukti bayar karangan, supaya tidak ada data asli yang terkirim. */
    private val gambar: String by lazy {
        val b = Bitmap.createBitmap(540, 760, Bitmap.Config.ARGB_8888)
        val k = Canvas(b).apply { drawColor(Color.WHITE) }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        listOf("Pembayaran Berhasil" to 40f, "Kopi Contoh" to 34f, "24 Des 2026, 09.15" to 26f, "Es kopi susu   Rp22.000" to 28f, "Biaya layanan  Rp1.500" to 28f, "Total  Rp23.500" to 44f)
            .forEachIndexed { i, (s, u) -> p.textSize = u; k.drawText(s, 40f, 110f + i * 105f, p) }
        val o = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }

    private class Jawab(val kode: Int, val isi: String)

    private fun kirim(r: Request) = http.newCall(r).execute().use { Jawab(it.code, it.body.string()) }
    private fun json(o: JSONObject) = o.toString().toRequestBody("application/json".toMediaType())

    private fun nilai(teks: String, ms: Long) {
        val n = runCatching { JSONObject(teks.substring(teks.indexOf('{'), teks.lastIndexOf('}') + 1)).getInt("nominal") }.getOrNull()
        catat("${if (n == NOMINAL_BENAR) "BENAR" else "SALAH"} dalam ${ms / 1000.0} detik: ${teks.take(300)}")
    }

    // ---------- Gemini ----------
    private fun gemini(key: String, model: String): Jawab {
        val isi = JSONObject().put("model", model)
            .put("input", JSONArray()
                .put(JSONObject().put("type", "text").put("text", PERINTAH))
                .put(JSONObject().put("type", "image").put("data", gambar).put("mime_type", "image/png")))
            .put("response_format", JSONObject().put("type", "text").put("mime_type", "application/json").put("schema", skema))
        return kirim(Request.Builder().url("https://generativelanguage.googleapis.com/v1beta/interactions")
            .header("x-goog-api-key", key).header("Api-Revision", "2026-05-20").post(json(isi)).build())
    }

    /** Letak teks di jawaban REST tidak tertulis di dokumentasi, jadi dicari di langkah "model_output". */
    private fun teksGemini(isi: String): String {
        val o = JSONObject(isi)
        val s = StringBuilder(o.optString("output_text"))
        val langkah = o.optJSONArray("steps") ?: JSONArray()
        if (s.isEmpty()) for (i in 0 until langkah.length()) langkah.getJSONObject(i).takeIf { it.optString("type") == "model_output" }?.optJSONArray("content")
            ?.let { a -> for (j in 0 until a.length()) s.append(a.getJSONObject(j).optString("text")) }
        return s.toString().ifEmpty { "bentuk jawaban tidak dikenal: ${isi.take(1200)}" }
    }

    fun geminiSekali(key: String, model: String) {
        val t = System.currentTimeMillis()
        val j = gemini(key, model)
        if (j.kode == 200) nilai(teksGemini(j.isi), System.currentTimeMillis() - t) else catat("Gemini menolak, kode ${j.kode}: ${j.isi.take(900)}")
    }

    /** Mengulang sampai jatah harian habis, untuk tahu berapa bukti per hari yang benar-benar muat. */
    fun geminiSampaiHabis(key: String, model: String) {
        berhenti = false
        var berhasil = 0
        var ditolak = 0
        while (!berhenti && berhasil < 1000) {
            val j = gemini(key, model)
            when {
                j.kode == 200 -> { berhasil++; ditolak = 0; if (berhasil % 10 == 0) catat("$berhasil bukti berhasil dibaca"); jeda(4) }
                j.kode == 429 && (j.isi.contains("quota_exceeded") || j.isi.contains("PerDay")) -> { catat("JATAH HARIAN HABIS setelah $berhasil bukti: ${j.isi.take(900)}"); return }
                j.kode == 429 && ditolak++ < 5 -> { catat("Batas per menit setelah $berhasil bukti, menunggu 65 detik: ${j.isi.take(300)}"); jeda(65) }
                else -> { catat("Berhenti setelah $berhasil bukti, kode ${j.kode}: ${j.isi.take(900)}"); return }
            }
        }
        catat("Dihentikan setelah $berhasil bukti")
    }

    private fun jeda(detik: Int) { var i = 0; while (i++ < detik && !berhenti) Thread.sleep(1000) }

    // ---------- Login lewat browser ----------
    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    private fun acak() = b64(ByteArray(32).also { SecureRandom().nextBytes(it) })
    private fun tantangan(v: String) = b64(MessageDigest.getInstance("SHA-256").digest(v.toByteArray()))

    /** Membuka pintu di HP ini saja (127.0.0.1), lalu menunggu browser kembali membawa kode. */
    private fun tungguBrowser(port: Int, jalur: String, alamat: (Int) -> Uri): Uri {
        ServerSocket(port, 5, InetAddress.getByName("127.0.0.1")).use { s ->
            buka(alamat(s.localPort))
            catat("Browser dibuka. Selesaikan login di sana (paling lama 5 menit).")
            val batas = System.currentTimeMillis() + 300_000
            while (System.currentTimeMillis() < batas) {
                s.soTimeout = (batas - System.currentTimeMillis()).toInt().coerceAtLeast(1)
                val balasan = try { layani(s, jalur) } catch (e: SocketTimeoutException) { null } // browser kadang membuka sambungan kosong
                if (balasan != null) { catat("Browser berhasil kembali ke app"); return balasan }
            }
        }
        error("browser tidak pernah kembali ke app dalam 5 menit")
    }

    private fun layani(s: ServerSocket, jalur: String): Uri? = s.accept().use { k ->
        k.soTimeout = 3000
        val target = k.getInputStream().bufferedReader().readLine()?.split(" ")?.getOrNull(1).orEmpty()
        val cocok = target.substringBefore('?') == jalur
        val html = if (cocok) "<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width'><body style='font:20px system-ui;padding:32px'><h1>Sudah kembali</h1><p><a href='sobatkasuji://kembali'>Buka SobatKas Uji</a>" else ""
        k.getOutputStream().write("HTTP/1.1 ${if (cocok) "200 OK" else "404 Not Found"}\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\n\r\n$html".toByteArray())
        if (cocok) Uri.parse("http://127.0.0.1$target") else null
    }

    private fun kodeDari(u: Uri, state: String): String {
        u.getQueryParameter("error")?.let { error("ditolak: $it ${u.getQueryParameter("error_description").orEmpty()}") }
        check(u.getQueryParameter("state") == state) { "ditolak: state tidak cocok" }
        return u.getQueryParameter("code") ?: error("browser kembali tanpa kode")
    }

    fun openRouter(model: String) {
        val v = acak()
        val state = acak()
        val u = tungguBrowser(0, "/callback") { port ->
            Uri.parse("https://openrouter.ai/auth").buildUpon()
                .appendQueryParameter("callback_url", "http://localhost:$port/callback")
                .appendQueryParameter("code_challenge", tantangan(v)).appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("state", state).appendQueryParameter("key_label", "SobatKas Uji")
                .appendQueryParameter("limit", "1").appendQueryParameter("expiration", "1-day").build()
        }
        val j = kirim(Request.Builder().url("https://openrouter.ai/api/v1/auth/keys")
            .post(json(JSONObject().put("code", kodeDari(u, state)).put("code_verifier", v).put("code_challenge_method", "S256"))).build())
        if (j.kode != 200) return catat("OpenRouter menolak kode, ${j.kode}: ${j.isi.take(500)}")
        val key = JSONObject(j.isi).getString("key")
        catat("OpenRouter tersambung. Mencoba membaca bukti…")
        val isi = JSONObject().put("model", model).put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", JSONArray()
            .put(JSONObject().put("type", "text").put("text", "$PERINTAH Jawab hanya JSON: {\"nominal\": angka, \"toko\": teks}"))
            .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/png;base64,$gambar"))))))
        val t = System.currentTimeMillis()
        val h = kirim(Request.Builder().url("https://openrouter.ai/api/v1/chat/completions").header("Authorization", "Bearer $key").post(json(isi)).build())
        val teks = runCatching { JSONObject(h.isi).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content") }.getOrNull()
        if (teks != null) nilai(teks, System.currentTimeMillis() - t) else catat("OpenRouter gagal membaca, kode ${h.kode}: ${h.isi.take(900)}")
    }

    fun chatGpt() {
        val pref = Siaga.pref(c)
        val host = pref.getString("host", null) ?: "urn:uuid:${UUID.randomUUID()}".also { pref.edit().putString("host", it).apply() }
        val lama = pref.getString("chatgpt_client", null)
        val v = acak()
        val state = acak()
        val kembali = "http://127.0.0.1:1455/auth/callback"
        val api = "https://api.openai.com/v1"
        val u = tungguBrowser(1455, "/auth/callback") {
            Uri.parse("https://auth.openai.com/api/accounts/authorize").buildUpon()
                .appendQueryParameter("client_id", lama ?: "dynamic_agent_client")
                .apply { if (lama == null) appendQueryParameter("agent_name_hint", "SobatKas Uji") }
                .appendQueryParameter("ext_agent_host_id", host).appendQueryParameter("response_type", "code").appendQueryParameter("redirect_uri", kembali)
                .appendQueryParameter("scope", "openid profile email offline_access resource.invoke chatgpt.tokens.use.direct")
                .appendQueryParameter("resource", api).appendQueryParameter("state", state).appendQueryParameter("nonce", acak())
                .appendQueryParameter("code_challenge_method", "S256").appendQueryParameter("code_challenge", tantangan(v)).build()
        }
        val kode = kodeDari(u, state)
        val klien = u.getQueryParameter("client_id") ?: lama ?: error("client_id tidak dikirim balik")
        check(lama == null || lama == klien) { "client_id berubah, ditolak" }
        pref.edit().putString("chatgpt_client", klien).apply()
        val j = kirim(Request.Builder().url("https://auth.openai.com/api/accounts/oauth/token").post(FormBody.Builder().add("grant_type", "authorization_code")
            .add("client_id", klien).add("code", kode).add("code_verifier", v).add("redirect_uri", kembali).add("resource", api).build()).build())
        if (j.kode != 200) return catat("ChatGPT menolak kode, ${j.kode}: ${j.isi.take(500)}")
        val token = JSONObject(j.isi)
        // shortcut: id_token tidak diperiksa karena identitasnya tidak dipakai; wajib diperiksa di app sungguhan
        if (!token.optString("scope").contains("chatgpt.tokens.use.direct")) return catat("Login berhasil, tetapi izin memakai jatah ChatGPT tidak diberikan. Izin: ${token.optString("scope")}")
        val auth = "Bearer ${token.getString("access_token")}"

        val m = kirim(Request.Builder().url("$api/models").header("Authorization", auth).build())
        val daftar = runCatching { JSONObject(m.isi).let { it.optJSONArray("models") ?: it.getJSONArray("data") } }.getOrNull() ?: JSONArray()
        val model = (0 until daftar.length()).map { daftar.getJSONObject(it) }.filter { it.optString("visibility", "list") == "list" }
            .map { it.optString("slug").ifEmpty { it.optString("id") } }
        if (model.isEmpty()) return catat("Login berhasil, tetapi daftar model gagal, kode ${m.kode}: ${m.isi.take(700)}")
        catat("ChatGPT tersambung. Model tersedia: ${model.joinToString()}")

        val isi = JSONObject().put("model", model.first()).put("store", false).put("stream", true)
            .put("input", JSONArray().put(JSONObject().put("role", "user").put("content", JSONArray()
                .put(JSONObject().put("type", "input_text").put("text", PERINTAH))
                .put(JSONObject().put("type", "input_image").put("image_url", "data:image/png;base64,$gambar")))))
            .put("text", JSONObject().put("format", JSONObject().put("type", "json_schema").put("name", "bukti").put("strict", true).put("schema", skema)))
        val t = System.currentTimeMillis()
        val h = kirim(Request.Builder().url("$api/responses").header("Authorization", auth).post(json(isi)).build())
        val kejadian = h.isi.lineSequence().filter { it.startsWith("data: {") }.mapNotNull { runCatching { JSONObject(it.substring(6)) }.getOrNull() }.toList()
        if (kejadian.any { it.optString("type") == "response.completed" })
            nilai(kejadian.filter { it.optString("type") == "response.output_text.delta" }.joinToString("") { it.optString("delta") }, System.currentTimeMillis() - t)
        else catat("ChatGPT gagal membaca, kode ${h.kode}: ${(kejadian.lastOrNull()?.toString() ?: h.isi).take(900)}")
    }
}
