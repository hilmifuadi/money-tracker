package io.github.hilmifuadi.sobatkas.inti

import okhttp3.*
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

/** Pemilik dan anggota sungguhan; bila PENGHUBUNG terisi, pesannya benar-benar lewat penghubung. */
class SinkronTest {
    private fun tx(n: Long) = Transaksi(Jenis.KELUAR, n, 0, "Kopi", "tunai", bagian = listOf(Bagian(KAT_LAIN, n)))

    class Induk : GudangPemilik {
        val rekam = LinkedHashMap<String, Pair<Rekam, Long>>(); var rev = 0L; var undangan = listOf<Undangan>(); val minta = CopyOnWriteArrayList<Triple<String, String, String>>(); val ai = CopyOnWriteArrayList<Pesan.MintaAi>()
        @Synchronized fun simpan(r: Rekam) { rekam.remove(r.id); rekam[r.id] = r to ++rev }
        @Synchronized override fun sejak(rev: Long, batas: Int): Potongan { val s = rekam.values.filter { it.second > rev }; val a = s.take(batas); return Potongan(a.map { it.first }, a.lastOrNull()?.second ?: this.rev, s.size > batas) }
        @Synchronized override fun terapkan(p: List<Perubahan>, oleh: String) = p.associate { x -> val g = gabung(rekam[x.rekam.id]?.first, x.rekam.copy(oleh = oleh), x.dasar); simpan(g); g.id to g.ubah }
        @Synchronized override fun anggota() = rekam.values.mapNotNull { (r, _) -> (r.isi as? Anggota)?.let { r to it } }
        override fun undangan() = undangan
        override fun mintaGabung(sid: String, nama: String, kode: String) { minta += Triple(sid, nama, kode) }
        override fun mintaAi(sid: String, anggota: String, p: Pesan.MintaAi) { ai += p }
    }

    class Anak : GudangAnggota {
        val rekam = HashMap<String, Rekam>(); override var rev = 0L; var tunda = listOf<Perubahan>(); var id: String? = null; var keluar = false; var aiTunda = listOf<Pesan.MintaAi>(); var jawab: Pesan.JawabAi? = null
        override fun terimaData(d: Pesan.Data) { d.rekam.forEach { rekam[it.id] = it }; rev = d.rev }
        override fun tunda() = tunda
        override fun sampai(id: Map<String, Long>) { tunda = tunda.filter { it.rekam.id !in id } }
        override fun aiTunda() = aiTunda
        override fun aiJawab(p: Pesan.JawabAi) { jawab = p }
        override fun diterima(id: String) { this.id = id }
        override fun ditolak() {}
        override fun dikeluarkan() { keluar = true }
    }

    private fun tunggu(apa: String, f: () -> Boolean) { repeat(100) { if (f()) return; Thread.sleep(50) }; fail("tidak pernah terjadi: $apa") }

    @Test fun lewatMemori() {
        lateinit var pel: Pelayan; val peserta = HashMap<String, Peserta>(); val lalu = ArrayList<String>()
        val kp = KunciHp.baru(); val ka = KunciHp.baru(); val induk = Induk(); val anak = Anak()
        pel = Pelayan(kp, induk) { sid, s -> lalu += s; peserta[sid]?.terima(s) }
        val u = Undangan("https://x", "0".repeat(32), kp.umum.b64(), "tiket", "Buku", 0); induk.undangan = listOf(u)
        fun sambung(sid: String, und: Undangan?) = Peserta(ka, kp.umum, anak, 1, und, "Dimas", "karcis") { lalu += it; pel.terima(sid, it) }.also { peserta[sid] = it; it.mulai() }
        repeat(400) { induk.simpan(Rekam("r$it", tx(it + 1L), 1, "p")) }
        sambung("s1", u)
        val (sid, nama, kode) = induk.minta.single(); assertEquals("Dimas", nama); assertEquals(kodeCocok(ka.umum, kp.umum, "tiket"), kode)
        assertTrue("belum disetujui, belum ada data", anak.rekam.isEmpty())
        val (a, _) = pel.terimaGabung(sid, "a1", 5)!!; induk.simpan(Rekam("a1", a, 5, "p")); induk.undangan = emptyList(); assertEquals("a1", anak.id)
        anak.tunda = listOf(Perubahan(Rekam("baru", tx(7), 9, "a1"), 0), Perubahan(Rekam("rencana", Rencana(total = 1), 9, "a1"), 0)); anak.aiTunda = listOf(Pesan.MintaAi("q", "halo"))
        val s = sambung("s2", null)
        assertEquals(402, anak.rekam.size); assertNotNull(induk.rekam["baru"]); assertNull("pengaturan bukan hak anggota", induk.rekam["rencana"]); assertTrue(anak.tunda.isEmpty())
        assertEquals("halo", induk.ai.single().teks); pel.jawabAi("s2", Pesan.JawabAi("q", kabar = "ok")); assertEquals("ok", anak.jawab?.kabar)
        induk.simpan(Rekam("r0", tx(99), 50, "p")); pel.siarkan(); assertEquals(99L, (anak.rekam["r0"]!!.isi as Transaksi).nominal)
        s.dorong(); assertTrue("isi tidak pernah terlihat", lalu.none { "Kopi" in it || "Dimas" in it })
        pel.keluarkan("a1"); assertTrue(anak.keluar)
        val asing = Anak(); val k2 = KunciHp.baru(); peserta["s3"] = Peserta(k2, kp.umum, asing, 1, null, "X", "") { pel.terima("s3", it) }.also { it.mulai() }; assertTrue(asing.rekam.isEmpty())
    }

    private val http = OkHttpClient()
    private fun ws(alamat: String, karcis: String, masa: Int, teks: (WebSocket, String) -> Unit, tutup: (Int) -> Unit = {}) = http.newWebSocket(
        Request.Builder().url(alamat).header("Authorization", "Bearer $karcis").header("X-Masa", "$masa").build(), object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) = teks(webSocket, text)
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); tutup(code) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { tutup(response?.code ?: -1) }
        })

    @Test fun lewatPenghubung() {
        val alamat = System.getenv("PENGHUBUNG"); assumeNotNull(alamat)
        val ruang = acak(16).hex(); val kp = KunciHp.baru(); val ka = KunciHp.baru(); val induk = Induk(); val anak = Anak()
        induk.simpan(Rekam("x", tx(5), 1, "p"))
        val u = Undangan(alamat, ruang, kp.umum.b64(), "tiket", "Buku", 0); induk.undangan = listOf(u)
        lateinit var wp: WebSocket
        val pel = Pelayan(kp, induk) { sid, s -> wp.send("$sid|$s") }
        val kode = CopyOnWriteArrayList<Int>(); var ambil = false
        fun terima(s: String) { val sid = s.substringBefore('|'); val isi = s.substringAfter('|'); when { s == "ambil" -> ambil = true; s.startsWith("-") -> pel.putus(s.drop(1)); s.startsWith("+") || s == "siap" -> {}; else -> pel.terima(sid, isi) } }
        wp = ws("$alamat/$ruang/pemilik", "tokenpemilik", 1, { _, s -> terima(s) }, { kode += it })
        fun izin() = wp.send("izin|" + (listOf(sha256(karcisUndangan("tiket")).hex()) + induk.anggota().map { it.second.karcis }).joinToString(","))
        izin(); Thread.sleep(700)
        val tolak = CopyOnWriteArrayList<Int>(); ws("$alamat/$ruang/anggota", "asal", 0, { _, _ -> }, { tolak += it }); tunggu("karcis asal ditolak") { 403 in tolak }
        ws("$alamat/$ruang/pemilik", "palsu", 9, { _, _ -> }, { tolak += it }); tunggu("pemilik palsu ditolak") { tolak.count { it == 403 } == 2 }
        var ps: Peserta? = null
        fun masuk(karcis: String, und: Undangan?) = ws("$alamat/$ruang/anggota", karcis, 0, { w, s ->
            if (s == "pemilik|1") { ps = Peserta(ka, kp.umum, anak, 1, und, "Dimas", sha256("karcisku").hex()) { w.send(it) }; ps!!.mulai() } else if (!s.startsWith("pemilik|")) ps!!.terima(s) })
        val w1 = masuk(karcisUndangan("tiket"), u); tunggu("minta gabung") { induk.minta.isNotEmpty() }
        val (a, _) = pel.terimaGabung(induk.minta[0].first, "a1", 5)!!; induk.simpan(Rekam("a1", a, 5, "p")); izin(); tunggu("diterima") { anak.id == "a1" }; w1.close(1000, null)
        anak.tunda = listOf(Perubahan(Rekam("baru", tx(7), 9, "a1"), 0)); masuk("karcisku", null)
        tunggu("salinan sampai") { "x" in anak.rekam }; tunggu("catatan anggota sampai") { "baru" in induk.rekam && anak.tunda.isEmpty() }
        // Ambil alih: HP lama yang masih tersambung harus menyetujui, lalu tidak bisa masuk lagi.
        var baru = ""; ws("$alamat/$ruang/pemilik", "tokenpemilik", 2, { _, s -> baru = s }, { tolak += it }); tunggu("HP lama ditanya") { ambil && baru == "tunggu" }
        wp.send("ambil|ya"); tunggu("HP baru diminta menyambung lagi") { 4011 in tolak }
        ws("$alamat/$ruang/pemilik", "tokenpemilik", 2, { _, s -> if (s == "siap") baru = s }); tunggu("HP baru jadi pemilik") { baru == "siap" }; tunggu("HP lama diputus") { 4009 in kode }
        ws("$alamat/$ruang/pemilik", "tokenpemilik", 1, { _, _ -> }, { tolak += it }); tunggu("HP lama terkunci") { 409 in tolak }
    }
}
