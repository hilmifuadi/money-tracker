package io.github.hilmifuadi.sobatkas.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.*
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Membuat Buku baru di HP ini. */
fun buatBuku(pemilik: String, akun: List<String>) {
    Hp.namaku = pemilik; Hp.ruang = acak(16).hex(); Hp.token = acak(24).b64(); Hp.kunciHp = KunciHp.baru(); Hp.kodePemulihan = kodeBaru(); Hp.masa = 1; Hp.saya = PEMILIK
    Gudang.simpan(listOf("info" to Info("Buku $pemilik", pemilik, Hp.kini()), "rencana" to Rencana()) + KATEGORI_AWAL.mapIndexed { i, n -> idKategori(n) to Kategori(n, i) } + akun.mapIndexed { i, n -> "akun:" + n.lowercase() to Akun(n, urut = i) })
    Antrean.kerja.launch { segarkanPeti(Gudang.buku.value) }
}

@Composable fun Awal(a: Utama) {
    val v by Hp.versi.collectAsState(); val b by Gudang.buku.collectAsState(); val l = v.let { Hp.langkah }
    val balik = mapOf("nama" to "sambut", "gabung" to "sambut", "pulih" to "sambut")
    BackHandler(l in balik) { Hp.langkah = balik.getValue(l) }
    Column(Modifier.fillMaxSize().background(w.alas).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp, 24.dp)) {
        key(l) { when (l) {
            "sambut" -> Sambut()
            "nama" -> Nama()
            "gabung" -> Gabung()
            "tunggu" -> Tunggu(b)
            "pulih" -> Pulih(a)
            "kabar" -> Izin("senang", "Boleh kirim notifikasi?", "Supaya aku bisa menawarkan \"Catat yang ini?\" begitu kamu screenshot bukti bayar.", if (Build.VERSION.SDK_INT >= 33) arrayOf(android.Manifest.permission.POST_NOTIFICATIONS) else emptyArray(), "foto")
            "foto" -> Izin("biasa", "Boleh lihat semua foto?", "Supaya aku tahu ada screenshot baru. Aku nggak mengirim apa pun sebelum kamu mengetuk Catat.\n\nPilih \"Izinkan semua\". Kalau cuma foto tertentu, screenshot barumu nggak kelihatan.", IZIN_FOTO, "baterai")
            "baterai" -> Baterai(a)
            "merek" -> Merek(a)
            "akun" -> PilihAkunAwal(b)
            "ai" -> { Kepala("senang", "Pasang mataku"); T("Dengan kunci AI, aku bisa membaca screenshot dan menjawab pertanyaanmu. Gratis, sekitar 2 menit. Tanpa kunci, catat manual tetap jalan.", Modifier.padding(bottom = 12.dp)); SetelAi(a, b, v, true, ::tamat); if (Hp.ai.isEmpty()) Tombol("Nanti saja", utama = false, klik = ::tamat) }
        } }
    }
}

private fun tamat() { Hp.langkah = "selesai"; Hp.tur = 0; Siaga.nyalakan(Antrean.konteks); Jembatan.periksa() }
@Composable private fun Kepala(e: String, s: String) { val t = rememberInfiniteTransition(); val g by t.animateFloat(-3f, 3f, infiniteRepeatable(tween(1400), RepeatMode.Reverse)); Column(Modifier.padding(bottom = 12.dp)) { Box(Modifier.rotate(g)) { Soka(e, 116.dp) }; T(s, Modifier.padding(top = 14.dp).semantics { heading() }, 30.sp, 800) } }

@Composable private fun Sambut() { Kepala("senang", "Hai, aku Soka!"); T("Screenshot bukti bayarmu, aku yang catat. Catatannya cuma ada di HP-mu.", ukuran = 18.sp); Spacer(Modifier.height(20.dp))
    if (Hp.terkunci == "keluar") Kartu { T("Kamu sudah tidak di Buku itu lagi. Salinannya di HP ini sudah dihapus.") }
    Tombol("Mulai Buku baru") { Hp.langkah = "nama" }; Tombol("Punya undangan", utama = false) { Hp.langkah = "gabung" }; Tombol("Pulihkan cadangan", utama = false) { Hp.langkah = "pulih" }
    Kecil("SobatKas untuk 18 tahun ke atas. Aku nggak pernah minta PIN, OTP, atau kata sandi bank.", Modifier.padding(top = 16.dp)) }

@Composable private fun Nama() { var n by rememberSaveable { mutableStateOf(Hp.namaku) }; Kepala("biasa", "Siapa namamu?"); T("Dipakai untuk nama Buku dan kalau nanti kamu mengundang orang."); Isian("", n, { n = it.take(30) }, contoh = "Nama panggilan", huruf = KeyboardCapitalization.Words); Tombol("Lanjut", aktif = n.isNotBlank()) { buatBuku(n.trim(), listOf("Tunai")); Hp.langkah = "kabar" } }

@Composable private fun Izin(e: String, judul: String, isi: String, izin: Array<String>, lanjut: String) { val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { Hp.langkah = lanjut }
    Kepala(e, judul); T(isi, ukuran = 17.sp); Spacer(Modifier.height(12.dp)); Tombol("Lanjut") { if (izin.isEmpty()) Hp.langkah = lanjut else minta.launch(izin) }; Tombol("Lewati", utama = false) { Hp.langkah = lanjut } }

private fun setelahIzin() { Hp.langkah = if (Hp.anggota) "selesai".also { tamat() } else if (Gudang.buku.value.akun.size > 1 || Gudang.buku.value.tx.isNotEmpty()) "ai" else "akun" }
@SuppressLint("BatteryLife") @Composable private fun Baterai(a: Utama) { fun lanjut() { if (Tidur.panduan() != null && !Build.MANUFACTURER.equals("samsung", true)) Hp.langkah = "merek" else setelahIzin() }; val buka = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { lanjut() }
    Kepala("tidur", "Biar aku nggak ketiduran"); T("HP suka menutup app yang lama nggak dibuka. Izinkan aku jalan di latar, supaya pop-up tetap muncul saat SobatKas ditutup.", ukuran = 17.sp); Spacer(Modifier.height(12.dp))
    Tombol("Lanjut") { if (Siaga.bebasBaterai(a)) lanjut() else runCatching { buka.launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${a.packageName}"))) }.onFailure { lanjut() } }; Tombol("Lewati", utama = false, klik = ::lanjut) }

@Composable private fun Merek(a: Utama) { Kepala("mikir", "Satu lagi, khusus ${Build.MANUFACTURER.replaceFirstChar(Char::uppercase)}"); T("Merek ini sering menutup app di latar walau sudah diizinkan. Buka setelannya, lalu:"); Tidur.panduan().orEmpty().forEachIndexed { i, s -> Row(Modifier.padding(vertical = 6.dp)) { T("${i + 1}", Modifier.width(30.dp), 20.sp, 800); T(s, Modifier.weight(1f), 17.sp) } }; Tombol("Buka setelan app") { a.buka(setelanApp(a)) }; Tombol("Sudah, lanjut", utama = false, klik = ::setelahIzin) }

@Composable private fun PilihAkunAwal(b: Buku) { val pilih = remember { mutableStateMapOf<String, Long?>("Tunai" to null) }; var lain by remember { mutableStateOf("") }
    Kepala("biasa", "Uangmu ada di mana?"); T("Ketuk yang kamu pakai, lalu isi saldonya. Saldo boleh dilewati dan diisi kapan saja."); Pilihan { (AKUN_UMUM + pilih.keys.filter { it !in AKUN_UMUM }).forEach { n -> Pil(n, n in pilih) { if (n in pilih) pilih.remove(n) else pilih[n] = null } } }
    Row(verticalAlignment = Alignment.CenterVertically) { Isian("", lain, { lain = it.take(30) }, Modifier.weight(1f), "Akun lain"); Spacer(Modifier.width(8.dp)); Pil("Tambah") { if (lain.isNotBlank()) { pilih[lain.trim()] = null; lain = "" } } }
    pilih.keys.toList().forEach { n -> IsianUang("Saldo $n", pilih[n], { pilih[n] = it }) }
    Tombol("Lanjut", aktif = pilih.isNotEmpty()) { val ada = b.akun.associateBy { it.isi.nama }; Gudang.simpan(pilih.toList().mapIndexed { i, (n, s) -> (ada[n]?.id ?: ("akun:" + n.lowercase())) to Akun(n, s, i) } + ada.filter { it.key !in pilih }.map { it.value.id to null }); Hp.langkah = "ai" } }

@Composable private fun Gabung() { var teks by rememberSaveable { mutableStateOf("") }; var n by rememberSaveable { mutableStateOf(Hp.namaku) }; val u = Undangan.baca(teks)
    Kepala("senang", "Gabung ke Buku teman"); Isian("Tempel pesan undangannya", teks, { teks = it.take(4000) }, contoh = "SOBATKAS:...", huruf = KeyboardCapitalization.None); if (teks.isNotBlank() && u == null) Kecil("Undangannya belum lengkap. Tempel seluruh pesannya.", warna = w.merah); if (u != null && u.habis < System.currentTimeMillis()) Kecil("Undangan ini sudah hangus. Minta yang baru.", warna = w.merah)
    Isian("Namamu", n, { n = it.take(30) }, huruf = KeyboardCapitalization.Words)
    Judul("Sebelum bergabung"); listOf("Semua orang di Buku melihat semua catatan. Tidak ada transaksi tersembunyi.", "HP-mu menyimpan salinan Buku yang terkunci.", "Gambarmu dibaca memakai key pemilik, dengan aturan penyedia AI yang ia pilih.", "Percakapanmu dengan Soka terlihat oleh pemilik, dan tetap tersimpan di HP-nya walau kamu hapus di sini.").plus(if (u?.salinan == true) listOf("$SALINAN_ANGGOTA Itu termasuk catatanmu.") else emptyList()).forEach { T("•  $it", Modifier.padding(vertical = 3.dp)) }
    Tombol("Aku setuju, gabung", aktif = u != null && n.isNotBlank() && u.habis > System.currentTimeMillis()) { Hp.namaku = n.trim(); Hp.token = ""; Hp.kunciHp = KunciHp.baru(); Hp.terkunci = ""; Hp.gabung = u; Jembatan.pesan.value = ""; Hp.langkah = "tunggu"; Jembatan.sambungUlang() } }

@Composable private fun Tunggu(b: Buku) { val g = Hp.gabung; val s by Jembatan.keadaan.collectAsState(); val p by Jembatan.pesan.collectAsState(); val halang by Jembatan.terhalang.collectAsState()
    if (Hp.anggota && b.info != null) { Kepala("senang", "Kamu sudah masuk!"); T("${b.info.nama}, ${b.tx.size} catatan."); Tombol("Lanjut") { Hp.langkah = "kabar" }; return }
    Kepala("mikir", "Menunggu disetujui"); if (g != null) { T("Pastikan kode ini sama dengan yang tampil di HP pemilik."); Angka2(kodeCocok(Hp.kunciHp.umum, g.kunci.dariB64(), g.tiket)) }; T(when (s) { Sambungan.TERSAMBUNG -> "Permintaanmu sudah sampai. Minta pemilik membuka SobatKas."; Sambungan.PEMILIK_MATI -> "HP pemilik belum tersambung. Minta pemilik membuka SobatKas."; else -> if (halang) SARAN_JARINGAN else "Sedang menyambung…" }); if (p.isNotEmpty()) T(p, tebal = 600, warna = w.merah)
    Tombol("Batal", utama = false) { Hp.gabung = null; Hp.saya = ""; Jembatan.periksa(); Hp.langkah = "sambut" } }

@Composable private fun Pulih(a: Utama) { var kode by rememberSaveable { mutableStateOf("") }; var file by remember { mutableStateOf<Uri?>(null) }; var kabar by remember { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; val c = rememberCoroutineScope(); val pilih = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file = it ?: file }
    Kepala("biasa", "Pulihkan cadangan"); T("Pilih File cadanganmu, lalu masukkan Kode pemulihannya."); Tombol(if (file == null) "Pilih file" else "File sudah dipilih", utama = file == null) { pilih.launch(arrayOf("*/*")) }; Isian("Kode pemulihan", kode, { kode = it.take(30) }, contoh = "XXXXX-XXXXX-XXXXX-XXXXX", huruf = KeyboardCapitalization.Characters); if (kabar.isNotEmpty()) T(kabar, tebal = 600, warna = w.merah)
    Tombol("Pulihkan", aktif = file != null && rapikanKode(kode).length == 20 && !sibuk) { sibuk = true; c.launch(Dispatchers.IO) {
        val x = runCatching { bukaDenganKode(kode, a.contentResolver.openInputStream(file!!)!!.use { it.readBytes() })?.let { JSON.decodeFromString(IsiCadangan.serializer(), String(it)) } }.getOrNull()
        if (x == null) { kabar = "Kodenya salah, atau filenya rusak."; sibuk = false } else pulihkan(x, kode)
    } } }

/** Dari File cadangan: HP ini meneruskan Buku yang sama. Dari salinan anggota (tanpa peti): Buku yang sama dengan kunci baru. */
fun pulihkan(x: IsiCadangan, kode: String) {
    Gudang.pulihkan(x); val i = Gudang.buku.value.info; Hp.namaku = i?.pemilik ?: "Pemilik"; Hp.cadanganAkhir = x.dibuat
    if (x.peti != null) jadiPemilik(x.peti, kode)
    else { Hp.ruang = acak(16).hex(); Hp.token = acak(24).b64(); Hp.kunciHp = KunciHp.baru(); Hp.kodePemulihan = kodeBaru(); Hp.kodeDisimpan = false; Hp.masa = 1; Hp.saya = PEMILIK; Kirim.tawarkanLagi(); Gudang.simpan(Gudang.buku.value.anggota.map { it.id to null }); segarkanPeti(Gudang.buku.value) }
    Hp.langkah = "kabar"
}
