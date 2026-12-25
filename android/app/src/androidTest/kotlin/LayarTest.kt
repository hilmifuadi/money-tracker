package io.github.hilmifuadi.sobatkas

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.luminance
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import io.github.hilmifuadi.sobatkas.inti.*
import io.github.hilmifuadi.sobatkas.ui.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.time.LocalDate

/** Memakai app seperti orang, dengan data karangan, dan memotret layarnya untuk diperiksa. */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class LayarTest {
    private val ins = InstrumentationRegistry.getInstrumentation()
    private val c = ins.targetContext
    private val hp = UiDevice.getInstance(ins)
    private val hari = LocalDate.now()

    @Before fun siapkan() {
        hp.executeShellCommand("mkdir -p /data/local/tmp/uji")
        (if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.READ_MEDIA_IMAGES) else listOf(Manifest.permission.READ_EXTERNAL_STORAGE)).forEach { ins.uiAutomation.grantRuntimePermission(c.packageName, it) }
        ins.runOnMainSync { mulaiUlang(); Hp.tema = "kuning" }
    }
    @After fun tutup() { hp.pressHome() }

    private fun buka(tujuan: String = "utama") {
        // Emulator yang baru menyala kadang menampilkan "Pixel Launcher tidak merespons" di atas app, jadi dialog milik app lain ditutup dulu.
        repeat(3) { if (!hp.hasObject(By.textContains("SobatKas isn't responding"))) hp.findObject(By.res("android", "aerr_wait"))?.click()
            c.startActivity(Intent(c, Utama::class.java).putExtra("tujuan", tujuan).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); if (hp.wait(Until.hasObject(By.pkg(c.packageName)), 15_000)) return }
        fail("app tidak terbuka")
    }
    private fun potret(nama: String) { Thread.sleep(900); hp.executeShellCommand("screencap -p /data/local/tmp/uji/${Build.VERSION.SDK_INT}-$nama.png") }
    private fun ada(s: BySelector, apa: String): UiObject2 { repeat(6) { i -> hp.wait(Until.findObject(s), if (i == 0) 6_000 else 700)?.let { return it }; hp.swipe(hp.displayWidth / 2, hp.displayHeight * 3 / 5, hp.displayWidth / 2, hp.displayHeight * 2 / 5, 20) }; potret("gagal"); fail("tidak ada di layar: $apa"); error("") }
    private fun ketuk(s: String) = ada(By.text(s), s).click()
    private fun ikon(s: String) = ada(By.desc(s), s).click()
    private fun ketik(s: String, ke: Int = 0) { ada(By.clazz("android.widget.EditText"), "isian"); hp.findObjects(By.clazz("android.widget.EditText"))[ke].text = s }
    private fun tunggu(apa: String, f: () -> Boolean) { repeat(150) { if (f()) return; Thread.sleep(100) }; fail("tidak pernah terjadi: $apa") }

    private fun contoh() {
        buatBuku("Rani", listOf("Tunai", "BCA", "GoPay", "SeaBank"))
        Gudang.simpan(listOf("Tunai" to 412_000L, "BCA" to 6_850_000L, "GoPay" to 385_500L, "SeaBank" to 2_400_000L).mapIndexed { i, (n, s) -> "akun:" + n.lowercase() to Akun(n, s, i) })
        val p = Gudang.buku.value.periode(hari)
        fun t(mundur: Long, jam: Int, n: Long, nama: String, kat: String, akun: String) = idBaru() to Transaksi(Jenis.KELUAR, n, hari.minusDays(mundur).atTime(jam, 12).atZone(ZONA).toInstant().toEpochMilli(), nama, "akun:$akun", bagian = listOf(Bagian(if (kat == BELUM) BELUM else idKategori(kat), n)), siapa = PEMILIK)
        Gudang.simpan(listOf(t(0, 7, 18_000, "Bubur Pak Min", "Makan", "tunai"), t(0, 9, 23_500, "Kopi Tuku", "Makan", "gopay"), t(0, 10, 12_000, "Parkir", "Transportasi", "tunai"), t(1, 12, 32_000, "Nasi Padang", "Makan", "gopay"), t(1, 18, 214_500, "Superindo", "Belanja", "bca"), t(2, 8, 50_000, "Bensin", "Transportasi", "tunai"),
            t(3, 19, 185_000, "Sate Senayan", "Makan", "bca"), t(4, 13, 45_000, "Apotek K24", "Kesehatan", "gopay"), t(6, 11, 329_000, "Sepatu anak", "Belanja", "bca"), t(9, 20, 96_000, "Tiket bioskop", "Hiburan", "gopay"), t(12, 9, 100_000, "Tarik tunai habis", BELUM, "tunai"), t(35, 9, 640_000, "Belanja bulanan", "Belanja", "bca")))
        Gudang.simpan(idBaru() to Transaksi(Jenis.MASUK, 7_500_000, hari.minusDays(5).atTime(8, 0).atZone(ZONA).toInstant().toEpochMilli(), "Gaji", "akun:bca", siapa = PEMILIK),
            idBaru() to Transaksi(Jenis.KELUAR, 75_000, Hp.kini(), "Warung Bu Tini", "", bagian = listOf(Bagian(idKategori("Makan"), 75_000)), tanya = Tanya.AKUN, siapa = PEMILIK),
            idBaru() to Tagihan("Listrik", 312_000, idKategori("Rumah"), "akun:bca", jatuh = hari.plusDays(2).toEpochDay()), idBaru() to Tagihan("Internet", 285_000, idKategori("Rumah"), "akun:bca", jatuh = hari.plusDays(6).toEpochDay()), idBaru() to Tagihan("Air", 96_000, idKategori("Rumah"), "akun:bca", jatuh = hari.minusDays(1).toEpochDay()),
            "rencana" to Rencana(4_800_000, mapOf(idKategori("Makan") to 1_500_000L, idKategori("Belanja") to 500_000L, idKategori("Transportasi") to 400_000L, idKategori("Hiburan") to 300_000L), tabungan = 1_250_000, selesai = setOf(Gudang.buku.value.periode(p.awal.minusDays(1)).kunci)))
        Hp.langkah = "selesai"; Hp.kodeDisimpan = true
    }

    @Test fun a_pertamaBuka() {
        buka(); potret("a1-sambut"); ketuk("Mulai Buku baru"); ketik("Rani"); potret("a2-nama"); ketuk("Lanjut")
        ada(By.text("Boleh kirim notifikasi?"), "izin notifikasi"); potret("a3-izin"); ketuk("Lanjut"); ada(By.text("Boleh lihat semua foto?"), "izin foto"); ketuk("Lanjut"); ada(By.text("Biar aku nggak ketiduran"), "baterai"); potret("a4-baterai"); ketuk("Lewati")
        ketuk("BCA"); potret("a5-akun"); ketuk("Lanjut"); ada(By.text("Pasang mataku"), "AI"); potret("a6-ai"); ketuk("Nanti saja")
        for (i in 1..4) { ada(By.text("$i dari 4"), "tur $i"); potret("a7-tur$i"); ketuk(if (i == 4) "Selesai" else "Lanjut") }
        potret("a8-kosong"); ikon("Bilang ke Soka"); ketik("kopi 20 ribu"); ikon("Kirim"); ada(By.textContains("Tercatat Rp20.000"), "tercatat"); potret("a9-tercatat")
        assertEquals(20_000L, Gudang.buku.value.tx.single().isi.nominal); assertEquals(-20_000L, Gudang.buku.value.saldo["akun:tunai"])
        ketuk("Urungkan"); tunggu("urung") { Gudang.buku.value.tx.isEmpty() }
    }

    @Test fun a_warnaTerbaca() {
        fun beda(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Float { val (x, y) = listOf(a.luminance(), b.luminance()).sortedDescending(); return (x + .05f) / (y + .05f) }
        for (x in WARNA.values) for ((s, a, b) in listOf(Triple("tulisan di latar", x.ink, x.alas), Triple("tulisan di kartu", x.ink, x.kertas), Triple("tulisan kecil", x.abu, x.alas), Triple("tulisan kecil di kartu", x.abu, x.kertas), Triple("amplop", x.ink, x.isi), Triple("tombol", x.diAksi, x.aksi), Triple("pita", x.diPita, x.pita), Triple("pilihan", x.ink, x.pil), Triple("merah", x.merah, x.kertas), Triple("hijau", x.hijau, x.alas)))
            assertTrue("${x.nama}, $s: ${beda(a, b)}", beda(a, b) >= 4.5f)
    }

    @Test fun b_semuaLayar() {
        contoh(); buka()
        for (t in WARNA.keys) { ins.runOnMainSync { Hp.tema = t }; Hp.mode = "amplop"; Nav.tab = "utama"; potret("b1-amplop-$t"); if (t in setOf("kuning", "baja")) for (l in listOf("catatan", "tagihan", "laporan")) { Nav.tab = l; potret("b2-$l-$t") }; Nav.tab = "utama"; Hp.mode = "kalender"; potret("b3-kalender-$t") }
        Hp.tema = "kuning"
        val b = Gudang.buku.value
        for (l in listOf("bicara", "akun", "tabung", "cocok", "jatah", "aman", "tema", "kat:" + idKategori("Makan"), "tx:" + b.tx[0].id, "tx:" + b.tanya[0].id, "tx:" + b.belumDirinci()[0].id, "tx:baru", "bayar:" + b.tagihan[0].id, "tagihan:baru")) { ins.runOnMainSync { Nav.lembar = l }; potret("c-" + l.replace(Regex("[^a-z]"), "").take(12) + if (l == "tx:" + b.tanya[0].id) "tanya" else if (l == "tx:" + b.belumDirinci()[0].id) "rinci" else ""); ins.runOnMainSync { Nav.lembar = null }; Thread.sleep(400) }
        for (h in listOf("setelan", "akun", "kategori", "anggaran", "ai", "anggota", "cadangan", "impor", "status", "sampah", "bincang", "janji", "lanjutan", "kirim", "penghubung")) { ins.runOnMainSync { Nav.halaman.clear(); Nav.halaman.add(h) }; potret("d-$h") }
        ins.runOnMainSync { Nav.halaman.clear() }
        // Menjawab pertanyaan Soka lewat layar.
        val n = b.tanya.size; Hp.mode = "amplop"; ketuk("Jangan catat"); tunggu("dijawab") { Gudang.buku.value.tanya.size == n - 1 }
    }

    @Test fun b_modeSoka() {
        contoh(); buka(); ikon("Bilang ke Soka"); ketuk("AI"); ada(By.text("Mode itu butuh kunci AI."), "ajakan kunci"); potret("c2-mode-tanpa-kunci")
        ketik("uang makan per hari sampai akhir periode berapa"); ikon("Kirim"); ada(By.textContains("per hari sampai"), "jatah per hari"); ada(By.text("Cepat, tanpa AI"), "penjawab"); potret("c2-mode-jawab")
        // Kunci palsu: mode Cepat tidak boleh memakainya sama sekali.
        ins.runOnMainSync { Hp.ai = listOf(KunciAi("gemini", "palsu", "palsu")) }; ketuk("Cepat"); tunggu("mode tersimpan") { Hp.modeSoka == "cepat" }
        ketik("kenapa makan bulan ini boros?"); ikon("Kirim"); ada(By.text("Tanyakan ke AI"), "tawaran AI"); potret("c2-mode-cepat"); assertTrue("mode Cepat tidak mengantre", Gudang.antre.value.isEmpty())
    }

    @Test fun c_popupScreenshot() {
        // Android 15 ke atas menahan semua pop-up selama 2 menit setelah HP menyala.
        Thread.sleep(maxOf(0, 260_000 - android.os.SystemClock.elapsedRealtime()))
        contoh(); buka(); ins.runOnMainSync { Siaga.nyalakan(c) }; tunggu("siaga hidup") { Siaga.hidup }; tunggu("foto terakhir diingat") { Hp.fotoTerakhir > 0 }; hp.pressHome()
        val u = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "Screenshot_uji.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg"); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Screenshots"); put(MediaStore.Images.Media.IS_PENDING, 1) })!!
        c.contentResolver.openOutputStream(u)!!.use { it.write(Ai.contoh) }; c.contentResolver.update(u, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        if (runCatching { melayang("Catat yang ini?") }.isFailure) {
            potret("e1-gagal"); val n = hp.executeShellCommand("dumpsys notification --noredact").lines().filter { "sobatkas" in it || "HeadsUp" in it }.take(12).joinToString("\n")
            fail("pop-up tidak muncul. id foto ${u.lastPathSegment}, terakhir dilihat ${Hp.fotoTerakhir}, siaga ${Siaga.hidup}, siap ${Siaga.popupSiap(c)}, jeda ${Hp.jedaSampai}\n$n")
        }
        hp.executeShellCommand("screencap -p /data/local/tmp/uji/${Build.VERSION.SDK_INT}-e1-popup.png")
        if (Build.VERSION.SDK_INT >= 36) { Thread.sleep(2_500); hp.executeShellCommand("screencap -p /data/local/tmp/uji/36-e2-masih.png") }
        // Tombolnya dijalankan dari notifikasinya, karena pop-up bergerak dan mengetuknya jadi balapan.
        val tag = kabar().last { it.notification.extras.getString("android.title") == "Catat yang ini?" }.tag; tekan(tag, "Catat")
        tunggu("masuk antrean") { Gudang.antre.value.any { it.id == tag && it.status == "kunci" } }; melayang("Belum bisa kubaca"); potret("e3-tanpa-kunci")
        assertEquals("satu gambar, satu notifikasi", 1, kabar().count { it.tag == tag }); c.contentResolver.delete(u, null, null)
        buka(); ada(By.textContains("1 gambar menunggu kunci AI"), "gambar yang menunggu di layar utama"); potret("e3-utama")
        assertTrue("tidak ada yang tercatat tanpa dibaca", Gudang.buku.value.tx.none { it.isi.nominal == 23_500L && it.isi.gambar != null })
    }

    private fun kabar() = c.getSystemService(android.app.NotificationManager::class.java).activeNotifications.toList()
    private fun tekan(tag: String, tombol: String) = kabar().first { k -> k.tag == tag && k.notification.actions.orEmpty().any { it.title == tombol } }.notification.actions.first { it.title == tombol }.actionIntent.send()
    /** Mengetuk tombol di pop-up seperti orang. Pop-up-nya bergerak, jadi bila ketukannya meleset, tombolnya dijalankan dari notifikasinya. */
    private fun sentuh(tag: String, tombol: String, jadi: () -> Boolean) {
        // Tanpa menunggu layar diam: di Android 14 menunggunya lebih lama daripada umur pop-up-nya.
        val atur = androidx.test.uiautomator.Configurator.getInstance(); val diam = atur.waitForIdleTimeout; atur.waitForIdleTimeout = 0
        try { runCatching { Thread.sleep(700); hp.wait(Until.findObject(By.text(tombol)), 2_000)?.click() } } finally { atur.waitForIdleTimeout = diam }
        repeat(30) { if (jadi()) { android.util.Log.i("UJI", "$tombol: kena sentuhan"); return }; Thread.sleep(100) }
        android.util.Log.i("UJI", "$tombol: meleset"); tekan(tag, tombol)
    }
    /** Catatan sistem tentang pop-up yang benar-benar dipasang (true) dan dilepas (false) di layar: waktu, kunci notifikasi, lalu keadaannya. */
    private val barisPopup = Regex("""^\s*(\d+)\.(\d{3}).*\[(.*sobatkas.*),([01])]""")
    private fun catatanPopup() = hp.executeShellCommand("logcat -b events -d -v epoch -s sysui_heads_up_status").lines().mapNotNull { b -> barisPopup.find(b)?.groupValues?.let { Triple((it[1] + it[2]).toLong(), it[3], it[4] == "1") } }
    private fun pernahMelayang(teks: String): Boolean { val c = catatanPopup(); return kabar().any { k -> teks in k.notification.extras.getString("android.title").orEmpty() && c.any { (w, kunci, ya) -> ya && kunci == k.key && w >= k.postTime - 100 } } }
    /** Notifikasinya melayang tanpa laci dibuka, menurut catatan sistem sendiri. Mencari teksnya di layar tidak bisa dipercaya: di Android 14 pencariannya telat sampai pop-up-nya hilang, dan di Android 12 isi laci yang tertutup ikut terbaca. */
    private fun melayang(teks: String) {
        val batas = System.currentTimeMillis() + 10_000; while (System.currentTimeMillis() < batas) { if (pernahMelayang(teks)) return; Thread.sleep(100) }
        catatanPopup().takeLast(12).forEach { android.util.Log.i("UJI", "$it") }; hp.executeShellCommand("logcat -b events -d -v epoch").lines().filter { "heads_up" in it }.takeLast(5).forEach { android.util.Log.i("UJI", it) }
        for (b in listOf("NotifHeadsUpLog", "NotifInterruptLog")) hp.executeShellCommand("dumpsys activity service com.android.systemui/.SystemUIService $b").lines().filter { "sobatkas|" in it && "importance < HIGH" !in it }.takeLast(14).forEach { android.util.Log.i("UJI", it.trim().take(300)) }
        potret("gagal"); fail("tidak melayang: $teks\n" + kabar().joinToString("\n") { "${it.tag} ${it.id} ${it.notification.channelId} ${it.notification.extras.getString("android.title")}" })
    }

    /** Tawaran, "kubaca dulu", dua pertanyaan, lalu hasilnya: semuanya harus melayang sendiri. */
    @Test fun c_rantaiPopup() {
        Thread.sleep(maxOf(0, 260_000 - android.os.SystemClock.elapsedRealtime()))
        contoh(); buka(); hp.pressHome(); Thread.sleep(1_500)
        // Lacinya sudah berisi beberapa kabar lama, seperti di HP yang dipakai sehari-hari: Android lalu ingin menumpuknya.
        repeat(3) { Kabar.ingat("lama$it", "Pengingat lama $it", "Sudah ada di laci.", "laporan") }; Thread.sleep(3_000)
        val id = idBaru(); Gudang.simpan(id to Transaksi(Jenis.KELUAR, 64_000, Hp.kini(), "Struk Uji", "", tanya = Tanya.JENIS, siapa = PEMILIK)); fun kini() = Gudang.buku.value.rekam.getValue(id).isi as Transaksi
        // Beruntun secepat mungkin: tiap kabar harus sempat tampil.
        repeat(6) { i -> Kabar.tawar(Uri.parse("content://uji/cepat"), Hp.kini(), "cepat$i"); melayang("Catat yang ini?"); Kabar.membaca("cepat$i"); melayang("Sebentar, kubaca dulu"); Kabar.hasil("cepat$i", "Tercatat ke-$i", "Rp1.000, Uji", emptyList()); melayang("Tercatat ke-$i"); Thread.sleep(1_000); Kabar.tutup("cepat$i"); Thread.sleep(700) }
        Kabar.tawar(Uri.parse("content://uji/rantai"), Hp.kini(), "rantai"); melayang("Catat yang ini?")
        Kabar.membaca("rantai"); melayang("Sebentar, kubaca dulu"); potret("e4-membaca")
        // Pembanding: pengingat memang tidak boleh melayang. Lalu tunggu pop-up sebelumnya masuk ke laci, supaya yang dites benar-benar muncul lagi.
        assertFalse("pengingat ikut melayang", pernahMelayang("Pengingat lama")); Thread.sleep(8_000); Kabar.soal("rantai", id, kini()); melayang("Struk Uji, uang keluar atau masuk?"); potret("e5-tanya-jenis")
        sentuh("rantai", "Keluar") { kini().tanya == Tanya.AKUN }; melayang("Struk Uji, pakai akun apa?"); potret("e6-tanya-akun")
        sentuh("rantai", "Tunai") { kini().tanya == null }; melayang("Tercatat!"); potret("e7-tercatat")
        assertEquals("akun:tunai", kini().akun); tunggu("tinggal satu notifikasi") { kabar().count { it.tag == "rantai" } == 1 }
    }

    @Test fun d_cadangan() {
        contoh(); val b = Gudang.buku.value; val kode = Hp.kodePemulihan; val file = kunciDenganKode(kode, Gudang.isiCadangan(Hp.peti())); val ruang = Hp.ruang; val umum = Hp.kunciHp.umum.b64()
        assertNull(bukaDenganKode(kodeBaru(), file)); mulaiUlang(); assertTrue(Gudang.buku.value.rekam.isEmpty())
        pulihkan(JSON.decodeFromString(IsiCadangan.serializer(), String(bukaDenganKode(kode.lowercase().replace("-", " "), file)!!)), kode)
        val a = Gudang.buku.value; assertEquals(b.tx, a.tx); assertEquals(b.saldo, a.saldo); assertEquals(b.rencana, a.rencana); assertEquals(ruang, Hp.ruang); assertEquals(umum, Hp.kunciHp.umum.b64()); assertTrue(Hp.pemilik)
        val db = c.getDatabasePath("buku.db").readBytes().copyOf(16); assertNotEquals("database harus terkunci", "SQLite format 3", String(db).take(15))
    }

    private val http = OkHttpClient()
    private fun ws(alamat: String, karcis: String, teks: (WebSocket, String) -> Unit) = http.newWebSocket(Request.Builder().url(alamat).header("Authorization", "Bearer $karcis").header("X-Masa", "1").build(), object : WebSocketListener() { override fun onMessage(webSocket: WebSocket, text: String) = teks(webSocket, text) })
    private val alamat = "http://10.0.2.2:8799"

    /** App sebagai pemilik, tes sebagai HP anggota, lewat penghubung sungguhan. */
    @Test fun e_bukuBersamaPemilik() {
        contoh(); Hp.alamat = alamat; Hp.kirimNyala = true; buka(); val u = Jembatan.undang(); val ka = KunciHp.baru(); val rekam = HashMap<String, Rekam>(); var diterima = ""; var keluar = false; var tunda = emptyList<Perubahan>()
        val g = object : GudangAnggota { override val rev = 0L; override fun terimaData(d: Pesan.Data) { d.rekam.forEach { rekam[it.id] = it } }; override fun tunda() = tunda; override fun sampai(id: Map<String, Long>) { tunda = emptyList() }; override fun aiTunda() = emptyList<Pesan.MintaAi>(); override fun aiJawab(p: Pesan.JawabAi) {}; override fun diterima(id: String) { diterima = id }; override fun ditolak() {}; override fun dikeluarkan() { keluar = true } }
        fun masuk(karcis: String, und: Undangan?): WebSocket { var p: Peserta? = null; return ws("$alamat/${u.ruang}/anggota", karcis) { w, s -> if (s == "pemilik|1") p = Peserta(ka, u.kunci.dariB64(), g, 1, und, "Dimas", sha256("rahasia").hex()) { w.send(it) }.also { it.mulai() } else p?.terima(s) } }
        tunggu("pemilik tersambung") { Jembatan.keadaan.value == Sambungan.TERSAMBUNG }; Thread.sleep(500)
        val w1 = masuk(karcisUndangan(u.tiket), u); ada(By.text("Dimas ingin bergabung"), "permintaan"); potret("f1-calon"); ketuk("Kodenya sama, terima"); tunggu("diterima") { diterima.isNotEmpty() }; Thread.sleep(500); w1.close(1000, null)
        tunda = listOf(Perubahan(Rekam("dariDimas", Transaksi(Jenis.KELUAR, 7_000, Hp.kini(), "Es teh", "akun:tunai", bagian = listOf(Bagian(idKategori("Makan"), 7_000))), Hp.kini(), diterima), 0))
        // Penghubung baru mengenal karcisnya setelah pemilik mengabari, jadi dicoba ulang seperti app.
        for (i in 1..5) { val w = masuk("rahasia", null); Thread.sleep(3000); if (rekam.isNotEmpty()) break; w.cancel() }; tunggu("salinan sampai") { rekam.size >= Gudang.buku.value.rekam.size - 1 }; tunggu("catatan anggota masuk") { "dariDimas" in Gudang.buku.value.rekam }; assertEquals("Dimas", Gudang.namaOrang((Gudang.buku.value.rekam["dariDimas"]!!.isi as Transaksi).siapa)); assertEquals("catatan anggota ikut antre kirim", listOf("dariDimas"), Gudang.antreKirim(100).map { it.id })
        ins.runOnMainSync { Nav.halaman.add("anggota") }; potret("f2-anggota"); Jembatan.keluarkan(diterima); tunggu("dikeluarkan") { keluar }
    }

    /** App sebagai anggota, tes sebagai HP pemilik. */
    @Test fun f_bukuBersamaAnggota() {
        val kp = KunciHp.baru(); val ruang = acak(16).hex(); val u = Undangan(alamat, ruang, kp.umum.b64(), "tiketuji", "Buku Budi", System.currentTimeMillis() + 3_600_000)
        val rekam = LinkedHashMap<String, Rekam>(); listOf("info" to Info("Buku Budi", "Budi", 1, salinan = true), "rencana" to Rencana(), "akun:tunai" to Akun("Tunai", 100_000), idKategori("Makan") to Kategori("Makan"), "t1" to Transaksi(Jenis.KELUAR, 15_000, Hp.kini(), "Bakso", "akun:tunai", bagian = listOf(Bagian(idKategori("Makan"), 15_000)), siapa = PEMILIK)).forEach { (id, i) -> rekam[id] = Rekam(id, i, 1, PEMILIK) }
        var minta: Pair<String, String>? = null; lateinit var wp: WebSocket
        val pel = Pelayan(kp, object : GudangPemilik { override fun sejak(rev: Long, batas: Int) = Potongan(rekam.values.toList().drop(rev.toInt()), rekam.size.toLong(), false); override fun terapkan(p: List<Perubahan>, oleh: String) = p.associate { rekam[it.rekam.id] = it.rekam; it.rekam.id to it.rekam.ubah }; override fun anggota() = rekam.values.mapNotNull { r -> (r.isi as? Anggota)?.let { r to it } }; override fun undangan() = listOf(u); override fun mintaGabung(sid: String, nama: String, kode: String) { minta = sid to kode }; override fun mintaAi(sid: String, anggota: String, p: Pesan.MintaAi) {} }) { sid, s -> wp.send("$sid|$s") }
        wp = ws("$alamat/$ruang/pemilik", "tokenbudi") { _, s -> if (s != "siap" && !s.startsWith("+")) { if (s.startsWith("-")) pel.putus(s.drop(1)) else pel.terima(s.substringBefore('|'), s.substringAfter('|')) } }
        fun izin() = wp.send("izin|" + (listOf(sha256(karcisUndangan(u.tiket)).hex()) + rekam.values.mapNotNull { (it.isi as? Anggota)?.karcis }).joinToString(","))
        izin(); Thread.sleep(800)
        // Alamat uji bukan https, jadi undangannya dipasang langsung tanpa lewat kotak tempel.
        Hp.namaku = "Sari"; Hp.token = ""; Hp.kunciHp = KunciHp.baru(); Hp.gabung = u; Hp.langkah = "tunggu"; buka(); Jembatan.sambungUlang(); tunggu("minta gabung") { minta != null }; ada(By.text(minta!!.second), "kode yang sama"); potret("g1-tunggu")
        val (a, _) = pel.terimaGabung(minta!!.first, "org:sari", 5)!!; rekam["org:sari"] = Rekam("org:sari", a, 5, PEMILIK); izin()
        ada(By.text("Kamu sudah masuk!"), "masuk"); tunggu("salinan") { "t1" in Gudang.buku.value.rekam }; assertEquals(85_000L, Gudang.buku.value.saldo["akun:tunai"]); Hp.langkah = "selesai"; Hp.tur = -1; potret("g2-anggota")
        ins.runOnMainSync { Nav.halaman.add("anggota") }; ada(By.text(SALINAN_ANGGOTA), "pemberitahuan salinan"); potret("g2-salinan"); ins.runOnMainSync { Nav.halaman.clear() }
        // Gambar anggota dibaca lewat HP pemilik: selama belum dijawab, nasibnya tetap terlihat.
        val foto = java.io.File(c.cacheDir, "uji.jpg").apply { writeBytes(Ai.contoh) }; Antrean.gambar(Uri.fromFile(foto), Hp.kini(), "ujigambar"); melayang("Sudah masuk, tunggu HP Budi"); ada(By.textContains("1 gambar sedang dibaca lewat HP Budi"), "gambar yang menunggu"); potret("g2-gambar")
        Antrean.jawabanPemilik(Pesan.JawabAi("ujigambar", kabar = "Rp15.000, Bakso, Makan, Tunai", tx = listOf("t1"))); melayang("Tercatat!"); assertTrue(hp.wait(Until.gone(By.textContains("1 gambar")), 5_000)); foto.delete()
        Antrean.bilang("es teh 5 ribu"); tunggu("sampai ke pemilik") { rekam.values.any { (it.isi as? Transaksi)?.nama?.contains("es teh", true) == true } }; tunggu("antrean kosong") { Gudang.idTunda.isEmpty() }
        rekam["org:sari"] = rekam.getValue("org:sari").copy(hapus = 9); pel.keluarkan("org:sari"); tunggu("salinan dihapus") { Gudang.buku.value.rekam.isEmpty() && Hp.saya.isEmpty() }; potret("g3-keluar")
    }

    /** Kirim catatan ke server tiruan: uji sambungan, catatan lama, gangguan, token ditolak, isi ditolak, lalu tanpa internet. */
    @Test fun h_kirimCatatan() {
        val terima = java.util.concurrent.CopyOnWriteArrayList<JsonObject>(); val karcis = java.util.concurrent.CopyOnWriteArrayList<String?>()
        val gagal = java.util.concurrent.ConcurrentLinkedQueue<Int>(); var racun = ""
        val s = MockWebServer(); s.dispatcher = object : Dispatcher() { override fun dispatch(request: RecordedRequest): MockResponse {
            val b = JSON.parseToJsonElement(request.body!!.utf8()).jsonObject; karcis += request.headers["Authorization"]; gagal.poll()?.let { return MockResponse.Builder().code(it).body("").build() }
            val e = b.getValue("events").jsonArray.map { it.jsonObject }; if (racun.isNotEmpty() && e.any { it["id"]!!.jsonPrimitive.content == racun }) return MockResponse.Builder().code(400).body("isi aneh").build()
            terima += b; return MockResponse.Builder().code(200).body(buildJsonObject { put("ok", true); putJsonArray("results") { e.forEach { x -> addJsonObject { put("id", x.getValue("id")); put("status", if (x["op"]!!.jsonPrimitive.content == "delete") "deleted" else "created") } } } }.toString()).build() } }
        s.start()
        fun kejadian() = terima.flatMap { it.getValue("events").jsonArray }.map { it.jsonObject }
        fun punya(id: String) = kejadian().filter { it["id"]!!.jsonPrimitive.content == id }
        fun catat(id: String, nama: String) = Gudang.simpan(id to Transaksi(Jenis.KELUAR, 9_000, Hp.kini(), nama, "akun:tunai", bagian = listOf(Bagian(idKategori("Makan"), 9_000)), siapa = PEMILIK))
        fun internet(ya: Boolean) = listOf("wifi", "data").forEach { hp.executeShellCommand("svc $it ${if (ya) "enable" else "disable"}") }
        try {
            contoh(); assertFalse(Kirim.alamatSah("http://contoh.example/kas")); assertTrue(Kirim.alamatSah("https://contoh.example/kas"))
            Thread.sleep(500); assertEquals("mati sejak awal", 0, Gudang.jumlahKirim)
            // Alamat uji bukan https, jadi dipasang langsung tanpa lewat layarnya.
            Hp.kirimAlamat = s.url("/kas").toString(); Hp.kirimToken = "token-uji"
            assertTrue(runBlocking { Kirim.uji() }.startsWith("Tersambung")); assertEquals(0, terima.single().getValue("events").jsonArray.size); assertEquals("Bearer token-uji", karcis.single())
            val b = Gudang.buku.value; Kirim.nyalakan(Long.MIN_VALUE); tunggu("catatan lama terkirim") { Gudang.jumlahKirim == 0 && kejadian().size >= b.tx.size }
            assertEquals(b.tx.map { it.id }.toSet(), kejadian().map { it["id"]!!.jsonPrimitive.content }.toSet()); assertTrue(Gudang.buku.value.info!!.salinan); assertEquals(JsonNull, kejadian().first()["tx"]!!.jsonObject["recorded_by"])
            // Server gangguan: ditahan, lalu terkirim saat waktunya tiba.
            gagal += 500; catat("uji-500", "Es kopi"); tunggu("ditahan") { Hp.kirimCoba == 1L }; assertEquals(1, Gudang.jumlahKirim); assertTrue(punya("uji-500").isEmpty())
            Hp.kirimBerikut = 0; Kirim.dorong(); tunggu("dikirim ulang") { Gudang.jumlahKirim == 0 }; assertEquals(1, punya("uji-500").size); assertEquals(0L, Hp.kirimCoba)
            // Token ditolak: berhenti total dan memberi tahu.
            gagal += 401; catat("uji-401", "Donat"); tunggu("berhenti") { Hp.kirimTahan }; tunggu("diberi tahu") { kabar().any { it.notification.extras.getString("android.title") == "Token ditolak alamat tujuan" } }
            val n = karcis.size; catat("uji-402", "Teh"); Thread.sleep(1_500); assertEquals("masih mengirim padahal tokennya ditolak", n, karcis.size); assertEquals(2, Gudang.jumlahKirim)
            buka("kirim"); ada(By.text("Uji sambungan"), "layar kirim"); potret("i1-ditolak"); hp.pressHome()
            runBlocking { Kirim.atur(Hp.kirimAlamat, "token-baru") }; tunggu("lanjut setelah token diganti") { Gudang.jumlahKirim == 0 }; assertEquals("Bearer token-baru", karcis.last())
            // Satu catatan yang ditolak isinya tidak menghalangi yang lain.
            Hp.kirimTahan = true; racun = "uji-c"; listOf("uji-a", "uji-b", "uji-c", "uji-d", "uji-e").forEach { catat(it, "Uji $it") }; Hp.kirimTahan = false; Kirim.dorong(); tunggu("dibelah") { Gudang.jumlahKirim == 0 }
            assertEquals(listOf("Uji uji-c"), Gudang.gagalKirim().map { it.first }); assertTrue(listOf("uji-a", "uji-b", "uji-d", "uji-e").all { punya(it).size == 1 })
            // Tanpa internet: dicatat lalu dihapus, jadi cukup kabar hapusnya yang terkirim begitu internet kembali.
            internet(false); tunggu("internet mati") { c.getSystemService(android.net.ConnectivityManager::class.java).activeNetwork == null }
            catat("uji-hapus", "Salah catat"); Gudang.simpan("uji-hapus" to null); catat("uji-luring", "Roti"); Thread.sleep(1_000); assertEquals(2, Gudang.jumlahKirim)
            internet(true); repeat(4) { if (Gudang.jumlahKirim > 0) runCatching { tunggu("terkirim setelah internet kembali") { Gudang.jumlahKirim == 0 } } }; assertEquals(0, Gudang.jumlahKirim)
            assertEquals(listOf("delete"), punya("uji-hapus").map { it["op"]!!.jsonPrimitive.content }); assertEquals(1, punya("uji-luring").size)
            Kirim.matikan(true); assertFalse(Gudang.buku.value.info!!.salinan); catat("uji-mati", "Tidak terkirim"); assertEquals(0, Gudang.jumlahKirim)
        } finally { internet(true); s.close() }
    }

    /** Penghubung yang menerima sambungan tetapi diam saja, seperti jaringan yang memblokirnya tanpa kabar. */
    @Test fun g_jaringanMacet() {
        val diam = java.net.ServerSocket(0); val masuk = java.util.concurrent.CopyOnWriteArrayList<java.net.Socket>(); kotlin.concurrent.thread { runCatching { while (true) masuk += diam.accept() } }
        Hp.namaku = "Sari"; Hp.kunciHp = KunciHp.baru(); Hp.gabung = Undangan("http://127.0.0.1:${diam.localPort}", acak(16).hex(), KunciHp.baru().umum.b64(), "tiketmacet", "Buku Budi", System.currentTimeMillis() + 3_600_000); Hp.langkah = "tunggu"; buka(); Jembatan.sambungUlang()
        ada(By.textContains("Sedang menyambung"), "sedang menyambung"); assertTrue("alasannya tidak muncul", hp.wait(Until.hasObject(By.textContains("Penghubung belum bisa dijangkau")), 40_000)); potret("h1-macet")
        val n = masuk.size; tunggu("dicoba lagi sendiri") { masuk.size > n }; assertTrue("alasannya hilang saat dicoba lagi", hp.hasObject(By.textContains("Penghubung belum bisa dijangkau")))
        ketuk("Batal"); tunggu("berhenti mencoba") { Jembatan.keadaan.value == Sambungan.MATI && !Jembatan.terhalang.value }; diam.close(); masuk.forEach { it.close() }
    }
}
