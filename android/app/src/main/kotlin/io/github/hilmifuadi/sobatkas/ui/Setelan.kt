package io.github.hilmifuadi.sobatkas.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.*
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

const val REPO = "https://github.com/hilmifuadi/money-tracker"
const val VIDEO = "https://hilmifuadi.github.io/money-tracker/#video"
fun lihat(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u))
fun setelanApp(a: Utama) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${a.packageName}"))

val JANJI = listOf(
    "Catatanmu disimpan di HP-mu, bukan di server kami. Kami tidak bisa melihatnya.",
    "Gambar baru dikirim ke AI setelah kamu mengetuk Catat atau membagikannya. Penerimanya penyedia AI pilihanmu, dan aturan mereka berlaku untuk gambar itu.",
    "Kalau kamu mengundang anggota, mereka melihat isi Buku, dan HP mereka menyimpan salinannya yang terkunci.",
    "Gambar dari anggota dibaca memakai key pemilik, dengan aturan AI yang sama.",
    "Penghubung antar HP tidak bisa membaca isi pesan. Yang terlihat hanya alamat internet, waktu, dan ukuran pesan.",
    "Tidak ada iklan dan tidak ada pelacak.",
    "SobatKas tidak meminta izin membaca notifikasi atau SMS-mu.")

@Composable fun HalamanSetelan(a: Utama, b: Buku, h: String, v: Int) {
    val kembali = { Nav.kembali() }
    key(h) { when (h) {
        "setelan" -> Halaman("Setelan", kembali) { Menu(a, b, v) }
        "akun" -> Halaman("Akun", kembali) { SetelAkun(b) }
        "kategori" -> Halaman("Kategori", kembali) { SetelKategori(b) }
        "anggaran" -> Halaman("Anggaran", kembali) { SetelAnggaran(b) }
        "lanjutan" -> Halaman("Advanced settings", kembali) { SetelLanjutan(b, v) }
        "kirim" -> Halaman("Kirim catatan ke alamat milikku", kembali) { SetelKirim(a, b, v) }
        "penghubung" -> Halaman("Alamat penghubung", kembali) { SetelPenghubung(b) }
        "ai" -> Halaman("Kunci AI", kembali) { SetelAi(a, b, v) }
        "anggota" -> Halaman("Anggota", kembali) { SetelAnggota(a, b, v) }
        "cadangan" -> Halaman("Cadangan dan ekspor", kembali) { SetelCadangan(a, b, v) }
        "impor" -> Halaman("Impor dari app lain", kembali) { SetelImpor(a, b) }
        "status" -> Halaman("Status pop-up", kembali) { SetelStatus(a, v) }
        "sampah" -> Halaman("Tempat sampah", kembali) { b.sampah.forEach { (id, t, r) -> Baris(t.nama, rupiah(t.nominal), "Dihapus ${Gudang.namaOrang(r.oleh)}, ${r.hapus!!.tanggal().sebut().lowercase()}") { Nav.kabar("${t.nama} dikembalikan.", Gudang.simpan(id to t)) }; Garis() }
            if (b.sampah.isEmpty()) T("Kosong. Catatan yang dihapus tersimpan 30 hari di sini.") else { Kecil("Ketuk untuk mengembalikan."); if (Hp.pemilik) { var yakin by remember { mutableStateOf(false) }; Tombol(if (yakin) "Yakin, hapus selamanya" else "Kosongkan sekarang", utama = yakin) { if (yakin) { Gudang.kosongkanSampah(); yakin = false } else yakin = true } } } }
        "bincang" -> Halaman("Percakapan dengan Soka", kembali) { val l by Gudang.bincang.collectAsState(); if (l.isEmpty()) T("Belum ada percakapan."); l.asReversed().forEach { x -> Kecil("${if (x.soka) "Soka" else Gudang.namaOrang(x.siapa)}, ${x.waktu.tanggal().pendek()} ${jam(x.waktu)}", Modifier.padding(top = 8.dp)); T(x.teks) }
            if (l.isNotEmpty()) { Tombol("Hapus percakapan", utama = false) { Gudang.hapusBincang() }; Kecil(if (Hp.anggota) "Hanya terhapus di HP ini. Pemilik Buku tetap menyimpannya." else "Catatan transaksinya tidak ikut terhapus.") } }
        "janji" -> Halaman("Janji privasi", kembali) { JANJI.forEachIndexed { i, s -> Row(Modifier.padding(vertical = 8.dp)) { T("${i + 1}", Modifier.width(30.dp), 20.sp, 800); T(s, Modifier.weight(1f)) } }; Kecil("SobatKas menghubungi GitHub paling sering sekali sehari untuk mengecek versi baru, tanpa data catatan. Bisa dimatikan di Advanced settings."); Kecil("Kalau pemilik Buku menyalakan Kirim catatan ke alamat milikku, isi catatan juga dikirim ke alamat yang ia isi sendiri. Bawaannya mati.", Modifier.padding(top = 8.dp)); Kartu(Modifier.padding(top = 12.dp)) { T("SobatKas tidak pernah meminta PIN, OTP, atau kata sandi bankmu.", tebal = 800) }; Tombol("Kebijakan privasi lengkap", utama = false) { a.buka(lihat("$REPO/blob/main/PRIVASI.md")) } }
    } }
}

@Composable private fun Menu(a: Utama, b: Buku, v: Int) {
    fun ke(s: String) = { Nav.ke(s) }
    Kartu { Judul("Warna"); PilihTema(v) }
    if (Hp.pemilik) Kartu { Baris("Akun", kecil = "${b.akun.count { !it.isi.sembunyi }} akun", klik = ke("akun")); Garis(); Baris("Kategori", klik = ke("kategori")); Garis(); Baris("Anggaran", kecil = "Jatah, tanggal mulai, dan pengingat", klik = ke("anggaran")); Garis(); Baris("Kunci AI", kecil = Hp.ai.firstOrNull()?.let { "${if (it.penyedia == "gemini") "Gemini" else "OpenRouter"}, ...${it.key.takeLast(4)}" } ?: "Belum dipasang", klik = ke("ai")); Garis(); Baris("Anggota", kecil = if (b.anggota.isEmpty()) "Pakai Buku ini bersama" else b.anggota.joinToString { it.isi.nama }, klik = ke("anggota")) }
    else Kartu { Baris("Anggota", kecil = "Kamu anggota Buku ${b.info?.pemilik}", klik = ke("anggota")) }
    Kartu { Baris("Status pop-up", kecil = if (Siaga.popupSiap(a)) "Siaga" else "Mati", seru = Hp.popup && !Siaga.popupSiap(a), klik = ke("status")); Garis(); if (Hp.pemilik) { Baris("Cadangan dan ekspor", klik = ke("cadangan")); Garis(); Baris("Impor dari app lain", kecil = "Dari file CSV", klik = ke("impor")); Garis() }; Baris("Tempat sampah", kecil = "${b.sampah.size} catatan", klik = ke("sampah")); Garis(); Baris("Percakapan dengan Soka", klik = ke("bincang")) }
    Kartu { Judul("Soka"); Pilihan { listOf("rame" to "Rame", "seperlunya" to "Seperlunya", "mati" to "Mati").forEach { (id, s) -> Pil(s, Hp.soka == id) { Hp.soka = id } } }
        T("Akun di HP ini", tebal = 600); Kecil("Dipilih kalau ada dua akun yang namanya mirip, misalnya GoPay milik dua orang."); Pilihan { b.akun.filter { !it.isi.sembunyi }.forEach { (id, x) -> Pil(x.nama, id in Hp.akunHp) { Hp.akunHp = if (id in Hp.akunHp) Hp.akunHp - id else Hp.akunHp + id } } }
        Baris("Ulangi tur") { Nav.halaman.clear(); Nav.tab = "utama"; Hp.tur = 0 }; Garis(); Baris("Tonton video perkenalan", kecil = "Nggak sampai 2 menit, dibuka di browser") { a.buka(lihat(VIDEO)) } }
    Kartu { Baris("Janji privasi", klik = ke("janji")); Garis(); Baris("Advanced settings", kecil = if (Hp.pemilik) "Kirim catatan, penghubung, model AI, cek versi" else "Cek versi baru", klik = ke("lanjutan")); Garis(); Baris("Laporkan masalah", kecil = "Lihat dulu isinya sebelum dibagikan") { a.bagikan("SobatKas ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\nPop-up: ${if (Siaga.popupSiap(a)) "siaga" else "mati"}, baterai ${if (Siaga.bebasBaterai(a)) "bebas" else "dibatasi"}\n${Hp.tidurInfo.substringAfter('\n', "")}\nCerita masalahnya: ") }; Garis(); Baris("Kode sumber", kecil = "Versi ${BuildConfig.VERSION_NAME}, terbuka di GitHub") { a.buka(lihat(REPO)) } }
}

// ---------- Akun dan kategori
val AKUN_UMUM = listOf("Tunai", "BCA", "BRI", "Mandiri", "BNI", "BSI", "Jago", "SeaBank", "GoPay", "OVO", "DANA", "ShopeePay")
@Composable private fun SetelAkun(b: Buku) {
    var baru by remember { mutableStateOf("") }; var buka by remember { mutableStateOf<String?>(null) }
    b.akun.forEach { (id, x) -> Kartu { Baris(x.nama, rupiah(b.saldo[id] ?: 0), listOfNotNull(if (x.sembunyi) "Disembunyikan" else null, if (x.saldoAwal == null) "Saldo belum diisi" else null, x.digit.takeIf { it.isNotEmpty() }?.let { "Akhiran $it" }).joinToString(", ")) { buka = if (buka == id) null else id }
        if (buka == id) { var n by remember { mutableStateOf(x.nama) }; var d by remember { mutableStateOf(x.digit) }; Isian("Nama", n, { n = it.take(30) }); Isian("4 angka terakhir rekening (boleh kosong)", d, { d = it.filter(Char::isDigit).take(4) }, tipe = KeyboardType.Number)
            Tombol("Simpan", aktif = n.isNotBlank()) { Gudang.simpan(id to x.copy(nama = n.trim(), digit = d)); buka = null }; Tombol(if (x.sembunyi) "Tampilkan lagi" else "Sembunyikan", utama = false) { Gudang.simpan(id to x.copy(sembunyi = !x.sembunyi)); buka = null } } } }
    Isian("Akun baru", baru, { baru = it.take(30) }, contoh = "Misalnya BCA Rani"); Tombol("Tambah", aktif = baru.isNotBlank() && b.akun.none { it.isi.nama.equals(baru.trim(), true) }) { Gudang.simpan(idBaru() to Akun(baru.trim(), urut = b.akun.size)); baru = "" }
    Tombol("Cocokkan saldo", utama = false) { Nav.lembar = "cocok" }
}
@Composable private fun SetelKategori(b: Buku) { var baru by remember { mutableStateOf("") }; var buka by remember { mutableStateOf<String?>(null) }
    Kartu { b.kategori.forEach { (id, x) -> Baris(x.nama, if (x.sembunyi) "Disembunyikan" else "") { buka = if (buka == id) null else id }; if (buka == id) { var n by remember { mutableStateOf(x.nama) }; Isian("Nama", n, { n = it.take(30) }); Pilihan { Pil("Simpan", true) { if (n.isNotBlank()) Gudang.simpan(id to x.copy(nama = n.trim())); buka = null }; Pil(if (x.sembunyi) "Tampilkan" else "Sembunyikan") { Gudang.simpan(id to x.copy(sembunyi = !x.sembunyi)); buka = null } } }; Garis() } }
    Isian("Kategori baru", baru, { baru = it.take(30) }); Tombol("Tambah", aktif = baru.isNotBlank() && b.kategori.none { it.isi.nama.equals(baru.trim(), true) }) { Gudang.simpan("kat:" + idBaru() to Kategori(baru.trim(), b.kategori.size)); baru = "" }
    val ingatan = b.rekam.values.filter { it.isi is Toko && it.hapus == null }
    if (ingatan.isNotEmpty()) { Judul("Yang kuingat dari koreksimu"); Kartu { ingatan.forEach { r -> Baris(r.id.removePrefix("toko:"), "Lupakan", b.namaKategori((r.isi as Toko).kategori)) { Gudang.simpan(r.id to null) } } } }
}

// ---------- Anggaran
@Composable private fun SetelAnggaran(b: Buku) {
    val r = b.rencana; var total by remember { mutableStateOf(r.total) }; val jatah = remember { mutableStateMapOf<String, Long?>().apply { putAll(r.jatah) } }; var tgl by remember { mutableStateOf("${r.mulai}") }; val p = b.periode(LocalDate.now()); val lalu = b.belanja(b.periode(p.awal.minusDays(1)))
    T("Semuanya boleh kosong. Isi total saja, per kategori saja, atau dua-duanya.")
    IsianUang("Total satu periode", total, { total = it }); val jumlah = jatah.values.sumOf { it ?: 0 }; if (total != null && jumlah > total!!) Kecil("Jumlah per kategori ${rupiah(jumlah)}, lebih besar dari total.", warna = w.merah)
    Judul("Per kategori"); b.kategori.filter { !it.isi.sembunyi }.forEach { (id, x) -> IsianUang(x.nama + (lalu[id]?.takeIf { it > 0 }?.let { ", periode lalu ${rupiah(it)}" } ?: ""), jatah[id], { jatah[id] = it }) }
    Judul("Tanggal mulai periode"); Isian("", tgl, { tgl = it.filter(Char::isDigit).take(2) }, tipe = KeyboardType.Number); val n = tgl.toIntOrNull()?.takeIf { it in 1..31 }; if (n == null) Kecil("Isi 1 sampai 31.", warna = w.merah) else if (n != r.mulai) Kecil("Berlaku mulai ${p.akhir.plusDays(1).pendek()}.")
    Judul("Ingatkan mencocokkan saldo"); Pilihan { listOf(7 to "Mingguan", 14 to "2 minggu", 30 to "Bulanan", 0 to "Tidak").forEach { (h, s) -> Pil(s, r.cocokTiap == h) { Gudang.simpan("rencana" to r.copy(cocokTiap = h)) } } }
    Tombol("Simpan", aktif = n != null) {
        var x = b.rencana.copy(total = total, jatah = jatah.mapNotNull { (k, j) -> j?.takeIf { it > 0 }?.let { k to it } }.toMap())
        if (n != r.mulai) x = x.copy(mulai = n!!, mulaiLama = r.mulai, berlaku = p.akhir.plusDays(1).toEpochDay())
        Nav.kabar("Anggaran disimpan.", Gudang.simpan("rencana" to x)); Nav.kembali()
    }
}

// ---------- Kunci AI
@Composable fun ColumnScope.SetelAi(a: Utama, b: Buku, v: Int, awal: Boolean = false, selesai: () -> Unit = {}) {
    var tahap by remember { mutableStateOf(if (Hp.ai.isEmpty()) "ingat" else "ada") }; var penyedia by remember { mutableStateOf("gemini") }; var key by remember { mutableStateOf("") }; var kabar by remember { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; val c = rememberCoroutineScope(); var model by remember { mutableStateOf<List<ModelAi>?>(null) }; var semua by remember { mutableStateOf(false) }; var lengkap by remember { mutableStateOf(false) }
    fun coba(f: () -> KunciAi) { sibuk = true; kabar = "Kucoba baca struk contoh dulu…"; c.launch(Dispatchers.IO) {
        try { val k = f(); Hp.ai = (Hp.ai.filter { it.penyedia != k.penyedia } + k); kabar = "Berhasil! Struk contohnya terbaca benar."; key = ""; Gudang.bangunkanAntre(); Antrean.dorong(); tahap = "ada" }
        catch (e: GagalAi) { kabar = when (e.jenis) { Gagal.KUNCI -> "Key-nya ditolak. Cek lagi, mungkin ada huruf yang kurang."; Gagal.HABIS -> "Jatah key ini sedang habis. Coba lagi nanti."; Gagal.OFFLINE -> "Nggak ada internet."; else -> "Penyedianya lagi gangguan. ${e.message}" } } catch (_: Exception) { kabar = "Gagal, coba sekali lagi." } finally { sibuk = false }
    } }
    if (tahap == "ada") {
        if (kabar.isNotEmpty()) Kartu(warna = w.muda) { T(kabar, tebal = 600) }
        Hp.ai.forEachIndexed { i, k -> Kartu { T(if (i == 0) "Dipakai duluan" else "Cadangan", ukuran = 13.sp); Baris(if (k.penyedia == "gemini") "Gemini" else "OpenRouter", "...${k.key.takeLast(4)}", "${k.model}, ${if (k.gratis) "gratis" else "berbayar"}")
            Pilihan { Pil("Ganti model") { a.pastikan("Mengganti model AI") { c.launch(Dispatchers.IO) { penyedia = k.penyedia; model = runCatching { Ai.daftarModel(k.penyedia, k.key) }.getOrElse { kabar = "Daftar modelnya nggak kebuka."; null } } } }; if (i > 0) Pil("Dahulukan") { Hp.ai = listOf(k) + Hp.ai.filter { it != k } }; Pil("Copot") { a.pastikan("Mencopot kunci AI") { Hp.ai = Hp.ai.filter { it != k } } } }
            if (model != null && penyedia == k.penyedia) { val l = model!!.let { if (semua) it else it.filter { m -> m.gratis }.take(6) }; l.forEach { m -> Baris(m.nama, if (m.gratis) "Gratis" else "Berbayar", if (m.id == k.model) "Dipakai sekarang" else "") { Hp.ai = Hp.ai.map { if (it == k) k.copy(model = m.id, gratis = m.gratis) else it }; model = null; kabar = "Sekarang memakai ${m.nama}." } }; if (!semua && model!!.size > l.size) Baris("Tampilkan semua") { semua = true }; if (semua) Kecil("Model berbayar memakai saldo OpenRouter-mu. Pasang batas belanja di sana dulu.") } } }
        val hari = LocalDate.now(); val h = remember(v) { Gudang.pemakaian(hari.toEpochDay()) }; val m = remember(v) { Gudang.pemakaian(hari.withDayOfMonth(1).toEpochDay()) }
        Kartu { T("Pemakaian", tebal = 800); Baris("Hari ini", "${h.values.sum()} kali"); Baris("Bulan ini", "${m.values.sum()} kali"); if (b.anggota.isNotEmpty()) m.forEach { (s, n) -> Baris(Gudang.namaOrang(s), "$n kali", "Bulan ini") } }
        if (awal) Tombol("Lanjut", klik = selesai); if (Hp.ai.size < 2) Tombol("Pasang kunci cadangan", utama = false) { a.pastikan("Memasang kunci AI") { penyedia = if (Hp.ai.firstOrNull()?.penyedia == "gemini") "openrouter" else "gemini"; kabar = ""; tahap = "ingat" } }
        return
    }
    if (tahap == "ingat") {
        T("Penyedia AI gratis bisa memakai gambar dan kalimatmu untuk mengembangkan layanannya.", ukuran = 19.sp, tebal = 800)
        if (lengkap) { T("Yang dikirim: gambar yang kamu setujui dan kalimat yang kamu tulis ke Soka, beserta nama akun, kategori, dan beberapa pertanyaanmu sebelumnya. Kiriman bisa disimpan penyedia, dan di Gemini gratis bisa dibaca peninjau manusia.", Modifier.padding(top = 8.dp)); T("Google meminta orang tidak mengirim data pribadi atau rahasia ke layanan gratisnya. Pilihannya tetap di tanganmu.", Modifier.padding(top = 8.dp)); Baris("Ketentuan Gemini") { a.buka(lihat("https://ai.google.dev/gemini-api/terms")) } }
        Tombol("Aku paham, lanjut") { tahap = "pasang" }; Tombol("Pakai yang berbayar", utama = false) { penyedia = "openrouter"; tahap = "pasang"; kabar = "Sambungkan OpenRouter, isi saldonya di sana, lalu pilih model berbayar lewat Ganti model." }; if (!lengkap) Tombol("Baca selengkapnya", utama = false) { lengkap = true }
        return
    }
    Pilihan { Pil("Gemini, gratis", penyedia == "gemini") { penyedia = "gemini"; kabar = "" }; Pil("OpenRouter", penyedia == "openrouter") { penyedia = "openrouter"; kabar = "" } }
    if (penyedia == "gemini") {
        listOf("Ketuk Ambil key. Halaman Google AI Studio terbuka.", "Masuk dengan akun Google, setujui ketentuannya.", "Kalau belum ada key, ketuk Create API key.", "Salin, kembali ke sini, lalu tempel.").forEachIndexed { i, s -> Row(Modifier.padding(vertical = 5.dp)) { T("${i + 1}", Modifier.width(28.dp), 18.sp, 800); T(s, Modifier.weight(1f)) } }
        Tombol("Ambil key", utama = key.isBlank()) { a.buka(lihat("https://aistudio.google.com/apikey")) }
        Isian("Tempel key di sini", key, { key = it.trim().take(300) }, tipe = KeyboardType.Password, huruf = KeyboardCapitalization.None); Tombol("Pasang dan uji", aktif = key.length > 10 && !sibuk) { coba { Ai.pasangGemini(key, b) { kabar = it } } }
    } else { T("Browser terbuka, kamu masuk dan setuju, lalu kembali ke sini. Model gratisnya kupilihkan."); Tombol("Sambungkan OpenRouter", aktif = !sibuk) { kabar = "Menunggu browser…"; coba { Ai.pasangOpenRouter(Ai.loginOpenRouter { u -> a.runOnUiThread { a.buka(Intent(Intent.ACTION_VIEW, u)) } }, b) } } }
    if (kabar.isNotEmpty()) T(kabar, Modifier.padding(top = 10.dp), tebal = 600)
}

// ---------- Anggota
@Composable private fun SetelAnggota(a: Utama, b: Buku, v: Int) {
    val s by Jembatan.keadaan.collectAsState(); val pesan by Jembatan.pesan.collectAsState(); val halang by Jembatan.terhalang.collectAsState()
    val keadaan = when (s) { Sambungan.TERSAMBUNG -> "Tersambung"; Sambungan.MENYAMBUNG -> "Sedang menyambung"; Sambungan.PEMILIK_MATI -> "HP pemilik sedang tidak tersambung"; else -> "Tidak dipakai" }
    if (pesan.isNotEmpty()) Kartu(warna = w.muda) { T(pesan) }
    if (halang) Kartu(warna = w.muda) { T(SARAN_JARINGAN) }
    if (Hp.anggota && b.info?.salinan == true) Kartu(warna = w.muda) { T(SALINAN_ANGGOTA, tebal = 600); Kecil("Alamatnya dipilih dan dijaga pemilik, bukan oleh SobatKas. Gambar bukti dan percakapan tidak ikut.", warna = w.ink) }
    if (Hp.anggota) { Kartu { Baris("Pemilik", b.info?.pemilik ?: ""); Baris("Sambungan", keadaan); Baris("Salinan terakhir", if (Hp.salinan > 0) "${Hp.salinan.tanggal().sebut()}, ${jam(Hp.salinan)}" else "Belum ada"); Baris("Menunggu terkirim", "${remember(b, v) { Gudang.idTunda.size }}") }
        Judul("HP pemilik hilang?"); AmbilAlih(a, b); Tombol("Kirim salinan ke HP baru pemilik", utama = false) { a.pastikan("Membuat salinan Buku") { Nav.ke("cadangan") } }
        var yakin by remember { mutableStateOf(false) }; Judul("Keluar dari Buku"); T("Salinan di HP ini dihapus. Catatanmu tetap ada di Buku."); Tombol(if (yakin) "Yakin, keluar" else "Keluar", utama = yakin) { if (yakin) mulaiUlang() else yakin = true }; return }
    T("Anggota melihat dan bisa mengubah semua catatan. Anggaran, akun, dan kunci AI tetap kamu yang atur.")
    Kartu(Modifier.padding(top = 10.dp)) { Baris("Sambungan", keadaan); b.anggota.forEach { (id, x) -> var yakin by remember(id) { mutableStateOf(false) }; Baris(x.nama, if (yakin) "Yakin, keluarkan" else "Keluarkan", "Bergabung ${x.gabung.tanggal().sebut().lowercase()}") { if (yakin) Jembatan.keluarkan(id) else yakin = true } } }
    if (b.anggota.isNotEmpty()) Kecil("Salinan di HP yang dikeluarkan dihapus begitu HP itu online. Kalau tidak pernah online lagi, salinannya tetap ada di sana.")
    Tombol("Undang orang") { a.pastikan("Mengundang anggota") { val u = Jembatan.undang(); Siaga.nyalakan(a); a.bagikan("Yuk catat keuangan bareng di Buku \"${u.buku}\". Pasang SobatKas dari $HALAMAN_RILIS, pilih \"Punya undangan\", lalu tempel pesan ini:\n\n${u.teks()}\n\nUndangan ini untuk satu orang dan hangus dalam 24 jam.") } }
    Hp.undangan.takeIf { it.isNotEmpty() }?.let { l -> Baris("${l.size} undangan belum dipakai", "Batalkan") { Hp.undangan = emptyList(); Jembatan.sambungUlang() }; Kecil("Biarkan SobatKas menyala di HP ini supaya permintaannya masuk.") }
}

@Composable fun AmbilAlih(a: Utama, b: Buku) { var kode by remember { mutableStateOf("") }; var kabar by remember { mutableStateOf("") }; val c = rememberCoroutineScope()
    T("Dengan Kode pemulihan, HP ini bisa menjadi pemilik baru. Kamu perlu memasang kunci AI sendiri."); Isian("Kode pemulihan", kode, { kode = it.take(30) }, contoh = "XXXXX-XXXXX-XXXXX-XXXXX", huruf = KeyboardCapitalization.Characters); if (kabar.isNotEmpty()) T(kabar, warna = w.merah)
    Tombol("Ambil alih Buku", aktif = rapikanKode(kode).length == 20) { c.launch(Dispatchers.IO) { val p = b.info?.peti?.takeIf { it.isNotEmpty() }?.let { bukaDenganKode(kode, it.dariB64()) }; if (p == null) kabar = "Kodenya salah." else a.runOnUiThread { a.pastikan("Mengambil alih Buku") { jadiPemilik(JSON.decodeFromString(Peti.serializer(), String(p)), kode); Nav.kabar("HP ini sekarang pemilik Buku. Pasang kunci AI-mu, ya.") } } } }
}

/** HP ini memakai kunci pemilik dari peti. Masanya memakai jam, supaya selalu lebih tinggi dari HP lama walau cadangannya sudah usang. */
fun jadiPemilik(p: Peti, kode: String) { Hp.pakaiPeti(p.copy(masa = maxOf(p.masa + 1, (System.currentTimeMillis() / 1000).toInt()))); Hp.kodePemulihan = kode; Hp.saya = PEMILIK; Hp.terkunci = ""; Hp.kodeDisimpan = true; Kirim.tawarkanLagi(); val i = Gudang.buku.value.info; if (i != null) { Gudang.simpan("info" to i.copy(pemilik = Hp.namaku.ifEmpty { i.pemilik })); segarkanPeti(Gudang.buku.value) }; Jembatan.sambungUlang() }
fun segarkanPeti(b: Buku) { val i = b.info ?: return; Gudang.simpan("info" to i.copy(peti = kunciDenganKode(Hp.kodePemulihan, JSON.encodeToString(Peti.serializer(), Hp.peti()).toByteArray()).b64())) }
fun mulaiUlang() { val t = Hp.tema; Jembatan.sambungUlang(); Gudang.kosongkan(); Kabar.bersih(); val db = Hp.dbKunci; Hp.kosongkan(); Hp.dbKunci = db; Hp.tema = t; Nav.halaman.clear(); Nav.lembar = null; Nav.tab = "utama"; Jembatan.periksa(); Siaga.nyalakan(Antrean.konteks) }

// ---------- Cadangan, ekspor, impor
@Composable private fun SetelCadangan(a: Utama, b: Buku, v: Int) {
    var kode by remember { mutableStateOf(if (Hp.anggota) kodeBaru() else "") }; val c = rememberCoroutineScope(); val hari = LocalDate.now(); var dari by remember { mutableStateOf(b.tx.lastOrNull()?.isi?.waktu?.tanggal() ?: hari) }; var sampai by remember { mutableStateOf(hari) }
    fun tulis(u: Uri?, f: () -> ByteArray) { if (u != null) c.launch(Dispatchers.IO) { val ok = runCatching { a.contentResolver.openOutputStream(u, "wt")!!.use { it.write(f()) } }.isSuccess; Nav.kabar(if (ok) "File tersimpan." else "Filenya gagal disimpan. Coba tempat lain.") ; if (ok && u.toString().isNotEmpty()) Hp.cadanganAkhir = System.currentTimeMillis() } }
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> tulis(u) { kunciDenganKode(if (Hp.anggota) kode else Hp.kodePemulihan, Gudang.isiCadangan(if (Hp.pemilik) Hp.peti() else null)) } }
    val ekspor = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { u -> tulis(u) { tulisCsv(b, dari, sampai, Gudang::namaOrang).toByteArray() } }
    if (Hp.anggota) { T("Buat file salinan Buku untuk HP baru pemilik. Di HP itu, pilih \"Pulihkan cadangan\" lalu masukkan kode ini. Anggota lain perlu diundang ulang."); Angka2(kode.chunked(12).joinToString("\n")); Tombol("Simpan file salinan") { simpan.launch("sobatkas-$hari.sobatkas") }; return }
    Judul("Kode pemulihan"); T("Satu-satunya cara membuka cadanganmu. Tulis di kertas atau simpan di pengelola kata sandi. Kalau kode dan HP-mu hilang, tidak ada yang bisa membukanya, termasuk kami.")
    if (kode.isEmpty()) Tombol("Lihat kode") { a.pastikan("Melihat Kode pemulihan") { kode = Hp.kodePemulihan } } else { Angka2(kode.chunked(12).joinToString("\n") { it.trim('-') }); Tombol("Sudah kusimpan") { Hp.kodeDisimpan = true; kode = "" }; Tombol("Ganti kode", utama = false) { a.pastikan("Mengganti Kode pemulihan") { Hp.kodePemulihan = kodeBaru(); c.launch(Dispatchers.IO) { segarkanPeti(Gudang.buku.value) }; kode = Hp.kodePemulihan; Nav.kabar("Kode baru dibuat. File lama tetap memakai kode lama.") } } }
    Judul("File cadangan"); T(if (Hp.cadanganAkhir > 0) "Terakhir ${Hp.cadanganAkhir.tanggal().sebut().lowercase()}." else "Belum pernah dibuat."); Kecil("Isinya semua catatan dan daftar anggota, terkunci. Kunci AI dan gambar bukti tidak ikut.")
    Tombol("Buat File cadangan") { a.pastikan("Membuat File cadangan") { simpan.launch("sobatkas-$hari.sobatkas") } }
    Judul("Ingatkan mencadangkan"); val tiap = if (Hp.cadanganTiap >= 0) Hp.cadanganTiap.toInt() else if (b.anggota.isEmpty()) 7 else 30; Pilihan { listOf(1 to "Harian", 7 to "Mingguan", 30 to "Bulanan", 0 to "Tidak pernah").forEach { (n, s) -> Pil(s, tiap == n) { Hp.cadanganTiap = n.toLong() } } }
    Judul("Ekspor ke Excel (CSV)"); T("File ini tidak terkunci. Siapa pun yang memegangnya bisa membacanya, dan file ini tidak bisa dipulihkan jadi Buku."); Pilihan { PilihTanggal(dari) { dari = it }; T("sampai", Modifier.padding(top = 10.dp)); PilihTanggal(sampai) { sampai = it } }; Tombol("Ekspor", utama = false) { a.pastikan("Mengekspor catatan") { ekspor.launch("sobatkas-$dari-$sampai.csv") } }
}

@Composable private fun SetelImpor(a: Utama, b: Buku) {
    var isi by remember { mutableStateOf<List<List<String>>?>(null) }; var k by remember { mutableStateOf(Kolom(-1, -1)) }; val peta = remember { mutableStateMapOf<String, String>() }; val c = rememberCoroutineScope(); val mulai = (b.info?.dibuat ?: Hp.kini()).tanggal(); var kabar by remember { mutableStateOf("") }
    val pilih = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) c.launch { val l = withContext(Dispatchers.IO) { runCatching { bacaCsv(a.contentResolver.openInputStream(u)!!.use { it.reader().readText() }) }.getOrNull() }; if (l == null || l.size < 2) kabar = "File ini tidak terbaca sebagai CSV." else { isi = l; k = tebakKolom(l[0]); kabar = "" } } }
    T("Catatan sebelum ${mulai.pendek()} masuk laporan sebagai riwayat, tanpa mengubah saldo. File Excel disimpan dulu sebagai CSV: File, Simpan sebagai, CSV."); if (kabar.isNotEmpty()) T(kabar, tebal = 600, warna = w.merah)
    val l = isi ?: return Column { Tombol("Pilih file CSV") { pilih.launch(arrayOf("text/*", "application/vnd.ms-excel", "application/octet-stream")) }
        b.tx.mapNotNull { it.isi.impor }.groupingBy { it }.eachCount().forEach { (id, n) -> Kartu(Modifier.padding(top = 10.dp)) { Baris("Impor ${id.toLongOrNull()?.tanggal()?.pendek() ?: ""}", "Batalkan", "$n catatan") { Gudang.batalkanImpor(id); Nav.kabar("Impor dibatalkan.") } } } }
    @Composable fun kolom(nama: String, i: Int, wajib: Boolean, f: (Int) -> Unit) { T(nama, Modifier.padding(top = 8.dp), 14.sp, 600); Pilihan { l[0].forEachIndexed { j, s -> Pil(s.ifEmpty { "Kolom ${j + 1}" }, i == j) { f(j) } }; if (!wajib) Pil("Tidak ada", i < 0) { f(-1) } } }
    Judul("Cocokkan kolomnya"); kolom("Tanggal", k.tanggal, true) { k = k.copy(tanggal = it) }; kolom("Nominal", k.nominal, true) { k = k.copy(nominal = it) }; kolom("Nama", k.nama, false) { k = k.copy(nama = it) }; kolom("Kategori", k.kategori, false) { k = k.copy(kategori = it) }; kolom("Jenis (masuk atau keluar)", k.jenis, false) { k = k.copy(jenis = it) }; kolom("Akun", k.akun, false) { k = k.copy(akun = it) }
    if (k.tanggal < 0 || k.nominal < 0) return
    val lama = remember(l, k.kategori) { if (k.kategori < 0) emptyList() else l.drop(1).map { it.getOrNull(k.kategori).orEmpty() }.filter { it.isNotEmpty() }.distinct().take(60) }
    if (lama.isNotEmpty()) { Judul("Kategori lama masuk ke mana?"); lama.forEach { s -> val kini = peta[s] ?: b.kategori.firstOrNull { it.isi.nama.equals(s, true) }?.id ?: tebakKategori(b, s); var buka by remember(s) { mutableStateOf(false) }; Baris(s, b.namaKategori(kini)) { buka = !buka }; if (buka) PilihKategori(b, kini) { peta[s] = it; buka = false } } }
    val batch = remember(l) { "${Hp.kini()}" }; val h = remember(l, k, peta.toMap(), b) { impor(b, l.drop(1), k, lama.associateWith { s -> peta[s] ?: b.kategori.firstOrNull { it.isi.nama.equals(s, true) }?.id ?: tebakKategori(b, s) }, b.akun.first().id, mulai, Hp.saya, Hp.kini(), batch) }
    Judul("Pratinjau"); h.rekam.take(5).forEach { r -> val t = r.isi as Transaksi; Baris(t.nama, rupiah(t.nominal), "${t.waktu.tanggal().sebut()}, ${if (t.jenis == Jenis.MASUK) "Pemasukan" else b.namaKategori(t.bagian[0].kategori)}") }
    listOf(h.rekam.size to "akan masuk", h.lewatBaru to "dilewati karena sesudah tanggal mulai Buku", h.sudahAda to "sudah pernah diimpor", h.lewatRusak to "tidak terbaca tanggal atau nominalnya").filter { it.first > 0 }.forEach { (n, s) -> Kecil("$n baris $s.") }
    Tombol("Impor ${h.rekam.size} catatan", aktif = h.rekam.isNotEmpty()) { c.launch(Dispatchers.IO) { Gudang.simpan(h.rekam.map { it.id to it.isi }); isi = null; Nav.kabar("${h.rekam.size} catatan lama masuk ke laporan.") } }; Tombol("Pilih file lain", utama = false) { isi = null }
}

// ---------- Status pop-up
@Composable fun ColumnScope.SetelStatus(a: Utama, v: Int) {
    var segar by remember { mutableIntStateOf(0) }; val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { segar++; Siaga.nyalakan(a) }; val lain = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { segar++; Siaga.nyalakan(a) }
    key(segar, v) {
        val siap = Siaga.popupSiap(a); Kartu(warna = if (siap) w.muda else w.kertas) { Row { Soka(if (siap) "biasa" else "tidur", 60.dp); Column(Modifier.padding(start = 12.dp).weight(1f)) { T(if (siap) "Aku siaga" else "Pop-up mati", ukuran = 20.sp, tebal = 800); T(if (siap) "Screenshot bukti bayarmu, nanti kutawari." else "Bagikan gambar, foto struk, dan tulis sendiri tetap jalan.") } } }
        Kartu { Saklar("Pop-up setelah screenshot", "", Hp.popup) { Hp.popup = it; Siaga.nyalakan(a) }; Garis()
            Baris("Notifikasi", if (Siaga.izinKabar(a)) "Diizinkan" else "Izinkan", seru = Hp.popup && !Siaga.izinKabar(a)) { if (Build.VERSION.SDK_INT >= 33 && !Siaga.izinKabar(a) && a.shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)) izin.launch(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS)) else lain.launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.packageName)) }; Garis()
            Baris("Semua foto", if (Siaga.izinFoto(a)) "Diizinkan" else "Izinkan", if (Siaga.izinFoto(a)) "" else "Pilih \"Izinkan semua\", bukan foto tertentu", seru = Hp.popup && !Siaga.izinFoto(a)) { if (Siaga.izinFoto(a)) lain.launch(setelanApp(a)) else izin.launch(IZIN_FOTO) }; Garis()
            Baris("Baterai", if (Siaga.bebasBaterai(a)) "Bebas" else "Izinkan", if (Siaga.bebasBaterai(a)) "" else "Supaya aku nggak ditutup HP", seru = Hp.popup && !Siaga.bebasBaterai(a)) { @android.annotation.SuppressLint("BatteryLife") val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${a.packageName}")); if (!Siaga.bebasBaterai(a)) runCatching { lain.launch(i) } }; Garis()
            Baris("Terakhir hidup", if (Hp.detak > 0) "${Hp.detak.tanggal().sebut()}, ${jam(Hp.detak)}" else "Belum pernah") }
        Tombol("Uji pop-up", aktif = siap) { Antrean.kerja.launch { Kabar.hasil("uji", "Pop-up-nya jalan!", "Kalau ini muncul sendiri di layar, pop-up-ku tidak diblokir.", emptyList()) } }
        Tidur.panduan()?.let { l -> Judul("Khusus HP ${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)}"); T("Merek ini suka menutup app di latar. Supaya aku nggak ketiduran:"); l.forEachIndexed { i, s -> Row(Modifier.padding(vertical = 5.dp)) { T("${i + 1}", Modifier.width(28.dp), 18.sp, 800); T(s, Modifier.weight(1f)) } }; Kecil("Nama menunya bisa sedikit beda di HP-mu."); Tombol("Buka setelan app", utama = false) { a.buka(setelanApp(a)) } }
        if (Hp.tidurInfo.isNotEmpty()) { Judul("Rincian ketiduran terakhir"); T(Hp.tidurInfo); Tombol("Bagikan rincian", utama = false) { a.bagikan(Hp.tidurInfo) } }
    }
}
val IZIN_FOTO = if (Build.VERSION.SDK_INT >= 34) arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) else if (Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES) else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
