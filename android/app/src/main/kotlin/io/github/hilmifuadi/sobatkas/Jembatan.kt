package io.github.hilmifuadi.sobatkas

import android.os.Handler
import android.os.HandlerThread
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class Calon(val sid: String, val nama: String, val kode: String)
enum class Sambungan { MATI, MENYAMBUNG, TERSAMBUNG, PEMILIK_MATI }

/** Sebabnya tidak bisa diketahui app, jadi yang disebut hanya yang terlihat dan yang bisa dicoba. */
const val SARAN_JARINGAN = "Penghubung belum bisa dijangkau dari jaringan ini. Coba Wi-Fi atau data seluler lain. Kalau tetap sama, cari \"DNS pribadi\" di setelan HP ini dan isi one.one.one.one. Aku terus mencoba sendiri."
private const val BATAS_SAMBUNG = 20_000L
/** Jeda sebelum percobaan berikutnya: makin lama makin jarang, kecuali saat orangnya sedang menunggu di layar gabung. */
fun jedaUlang(coba: Int, ditunggu: Boolean): Long = minOf(4_000L shl minOf(coba, 6), if (ditunggu) 15_000L else 240_000L)

/** Sambungan ke penghubung, untuk HP pemilik maupun anggota. Semua pekerjaannya di satu benang. */
object Jembatan {
    val keadaan = MutableStateFlow(Sambungan.MATI)
    val calon = MutableStateFlow<List<Calon>>(emptyList())
    /** HP lain membawa Kode pemulihan dan ingin menjadi pemilik; HP ini harus menjawab. */
    val mintaAmbil = MutableStateFlow(false)
    val pesan = MutableStateFlow("")
    /** Percobaan terakhir gagal sebelum penghubung menjawab apa pun. */
    val terhalang = MutableStateFlow(false)

    private val h = Handler(HandlerThread("jembatan").apply { start() }.looper)
    private val http = OkHttpClient.Builder().readTimeout(0, TimeUnit.SECONDS).build()
    private var ws: WebSocket? = null
    private var pelayan: Pelayan? = null
    private var peserta: Peserta? = null
    private var pong = true
    private var coba = 0
    private var dijawab = false
    private val ulang = Runnable { sambung() }
    /** Pencarian alamat dan jabat tangan bisa menggantung tanpa kabar, dan OkHttp tidak bisa memutus pencarian alamatnya. */
    private val macet = Runnable { if (ws != null && !dijawab) tertutup(0) }

    private val perlu get() = Hp.terkunci.isEmpty() && when {
        Hp.gabung != null -> true
        Hp.pemilik -> Gudang.buku.value.anggota.isNotEmpty() || Hp.undangan.isNotEmpty()
        else -> Hp.anggota
    }

    fun periksa() = h.post { if (perlu) sambung() else putus(Sambungan.MATI) }
    fun sambungUlang() = h.post { putus(Sambungan.MENYAMBUNG); coba = 0; if (perlu) sambung() }

    private fun sambung() {
        if (ws != null || !perlu) return
        h.removeCallbacks(ulang)
        keadaan.value = Sambungan.MENYAMBUNG; dijawab = false; h.postDelayed(macet, BATAS_SAMBUNG)
        val g = Hp.gabung; val pemilik = g == null && Hp.pemilik
        val alamat = g?.alamat ?: Hp.alamat; val ruang = g?.ruang ?: Hp.ruang
        val karcis = when { g != null -> karcisUndangan(g.tiket); else -> Hp.token }
        val r = Request.Builder().url("$alamat/$ruang/${if (pemilik) "pemilik" else "anggota"}").header("Authorization", "Bearer $karcis").header("X-Masa", "${Hp.masa}").build()
        ws = http.newWebSocket(r, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) = pada(webSocket) { dijawab = true; terhalang.value = false; if (text == "pong") pong = true else if (pemilik) sebagaiPemilik(text) else sebagaiAnggota(webSocket, text, g) }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); pada(webSocket) { tertutup(code) } }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { val k = response?.code ?: 0; pada(webSocket) { tertutup(k) } }
        })
    }

    private fun pada(w: WebSocket, f: () -> Unit) { h.post { if (ws === w) runCatching(f).onFailure { putus(Sambungan.MENYAMBUNG); jadwal() } } }

    private fun putus(s: Sambungan) { h.removeCallbacks(macet); ws?.cancel(); ws = null; pelayan?.putusSemua(); pelayan = null; peserta = null; pong = true; calon.value = emptyList(); terhalang.value = false; keadaan.value = s }

    /** Kode 0 berarti tidak ada jawaban sama sekali. */
    private fun tertutup(kode: Int) {
        putus(Sambungan.MENYAMBUNG); terhalang.value = kode == 0 && !dijawab
        when (kode) {
            4009, 409 -> { Hp.terkunci = "ambil"; keadaan.value = Sambungan.MATI; return } // Buku ini sudah punya pemilik baru
            4010 -> { pesan.value = "Pemilik lama menolak ambil alih."; Hp.terkunci = "ditolak"; keadaan.value = Sambungan.MATI; return }
            4011 -> { coba = 0; h.post(ulang); return }
            4029, 429 -> pesan.value = "Sambungan sedang penuh. Catatanmu aman di sini dan dikirim otomatis nanti."
            403 -> if (Hp.gabung != null) pesan.value = "Undangannya sudah dipakai atau hangus. Minta yang baru, ya."
        }
        jadwal()
    }
    private fun jadwal() { h.removeCallbacks(ulang); h.postDelayed(ulang, jedaUlang(coba++, terhalang.value && Hp.gabung != null)) }

    /** Dipanggil alarm berkala: memastikan sambungan diam tidak mati tanpa kabar. */
    fun denyut() = h.post {
        val w = ws
        if (!perlu) return@post
        if (w == null || keadaan.value == Sambungan.MENYAMBUNG || !pong) { putus(Sambungan.MENYAMBUNG); sambung() } else { pong = false; w.send("ping") }
    }

    // ---------- Pemilik
    private fun sebagaiPemilik(s: String) {
        when {
            s == "siap" -> {
                coba = 0; keadaan.value = Sambungan.TERSAMBUNG
                pelayan = Pelayan(Hp.kunciHp, induk) { sid, t -> ws?.send("$sid|$t") }
                kirimIzin()
            }
            s == "tunggu" -> pesan.value = "HP pemilik lama masih tersambung. Setujui dulu di HP itu."
            s == "ambil" -> { mintaAmbil.value = true; Kabar.penting("HP lain ingin menjadi pemilik Buku ini", "Buka SobatKas untuk menyetujui atau menolak.") }
            s.startsWith("+") -> {}
            s.startsWith("-") -> { pelayan?.putus(s.drop(1)); calon.update { l -> l.filter { it.sid != s.drop(1) } } }
            else -> pelayan?.terima(s.substringBefore('|'), s.substringAfter('|'))
        }
    }
    /** Anggota yang dikeluarkan masih boleh menyambung, supaya HP-nya menerima perintah menghapus salinan. */
    private fun kirimIzin() { ws?.send("izin|" + (Hp.undangan.map { sha256(karcisUndangan(it.tiket)).hex() } + induk.anggota().map { it.second.karcis }).joinToString(",")) }

    private val induk = object : GudangPemilik {
        override fun sejak(rev: Long, batas: Int) = Gudang.sejak(rev, batas)
        override fun terapkan(p: List<Perubahan>, oleh: String) = Gudang.terapkan(p, oleh)
        override fun anggota() = Gudang.buku.value.rekam.values.mapNotNull { r -> (r.isi as? Anggota)?.let { r to it } }
        override fun undangan() = Hp.undangan
        override fun mintaGabung(sid: String, nama: String, kode: String) { calon.update { it + Calon(sid, nama, kode) }; Kabar.penting("$nama ingin bergabung ke Bukumu", "Buka SobatKas dan cocokkan kodenya: $kode") }
        override fun mintaAi(sid: String, anggota: String, p: Pesan.MintaAi) = Antrean.dariAnggota(anggota, p)
    }

    fun undang(): Undangan {
        val u = Undangan(Hp.alamat, Hp.ruang, Hp.kunciHp.umum.b64(), acak(16).b64(), Gudang.buku.value.info?.nama ?: "Buku", System.currentTimeMillis() + 86_400_000, Gudang.buku.value.info?.salinan == true)
        Hp.undangan = Hp.undangan + u
        h.post { if (ws == null) sambung() else kirimIzin() }
        return u
    }
    fun terimaCalon(c: Calon) = h.post {
        val id = "org:" + idBaru()
        pelayan?.terimaGabung(c.sid, id, Hp.kini())?.let { (a, u) -> Hp.undangan = Hp.undangan.filter { it.tiket != u.tiket }; Gudang.simpan(id to a); kirimIzin() }
        calon.update { l -> l - c }
    }
    fun tolakCalon(c: Calon) = h.post { pelayan?.tolakGabung(c.sid); calon.update { l -> l - c } }
    fun keluarkan(id: String) { Gudang.simpan(id to null); h.post { pelayan?.keluarkan(id); kirimIzin() } }
    fun jawabAmbil(ya: Boolean) = h.post { mintaAmbil.value = false; ws?.send(if (ya) "ambil|ya" else "ambil|tidak") }
    fun jawabAi(anggota: String, p: Pesan.JawabAi) = h.post { pelayan?.siarkan(); pelayan?.jawabAnggota(anggota, p) }

    // ---------- Anggota
    private val terkirim = ConcurrentHashMap<String, Long>()
    private fun sebagaiAnggota(w: WebSocket, s: String, g: Undangan?) {
        when (s) {
            "pemilik|0" -> { peserta = null; coba = 0; keadaan.value = Sambungan.PEMILIK_MATI }
            "pemilik|1" -> {
                coba = 0
                if (g != null && Hp.token.isEmpty()) Hp.token = acak(24).b64()
                peserta = Peserta(Hp.kunciHp, (g?.kunci ?: Hp.pemilikUmum).dariB64(), anak, BuildConfig.VERSION_CODE, g, Hp.namaku, sha256(Hp.token).hex()) { w.send(it) }
                peserta?.mulai()
                keadaan.value = Sambungan.TERSAMBUNG
            }
            else -> peserta?.terima(s)
        }
    }

    private val anak = object : GudangAnggota {
        override val rev get() = Hp.rev
        override fun terimaData(d: Pesan.Data) = Gudang.terimaData(d)
        override fun tunda() = Gudang.tunda().onEach { terkirim[it.rekam.id] = it.rekam.ubah }
        override fun sampai(id: Map<String, Long>) = Gudang.sampai(id, terkirim)
        override fun aiTunda() = Gudang.antre.value.filter { it.status != "selesai" && it.status != "batal" }.map { Pesan.MintaAi(it.id, it.teks, if (it.jenis == GAMBAR) Gudang.gambar(it.id)?.b64().orEmpty() else "", it.waktu) }
        override fun aiJawab(p: Pesan.JawabAi) = Antrean.jawabanPemilik(p)
        override fun diterima(id: String) {
            val g = Hp.gabung ?: return
            Hp.alamat = g.alamat; Hp.ruang = g.ruang; Hp.pemilikUmum = g.kunci; Hp.rev = 0; Hp.saya = id; Hp.gabung = null; Hp.terkunci = ""
            sambungUlang()
        }
        override fun ditolak() { pesan.value = "Pemilik belum menerima permintaanmu."; Hp.gabung = null; Hp.token = ""; putus(Sambungan.MATI) }
        override fun dikeluarkan() { Gudang.kosongkan(); Kabar.bersih(); Hp.saya = ""; Hp.token = ""; Hp.ruang = ""; Hp.rev = 0; Hp.terkunci = "keluar"; Hp.langkah = "sambut"; putus(Sambungan.MATI) }
    }

    /** Ada catatan baru di HP ini: siarkan ke anggota, atau kirim ke pemilik. */
    fun adaUbahan() = h.post { pelayan?.siarkan(); if (Hp.anggota) { if (ws == null) sambung() else peserta?.dorong() } }
}
