package io.github.hilmifuadi.sobatkas.ui

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.*
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable fun LembarNav(a: Utama, b: Buku, v: Int) {
    val l = Nav.lembar ?: return
    val tutup = { Nav.lembar = null }
    val hari = LocalDate.now(); val p = b.periode(hari)
    key(l) {
        when {
            l == "bicara" -> Bicara(a, b, tutup)
            l.startsWith("tx:") -> LembarTx(b, l.drop(3), tutup)
            l.startsWith("tagihan:") -> LembarTagihan(b, l.drop(8), tutup)
            l.startsWith("bayar:") -> b.tagihan.firstOrNull { it.id == l.drop(6) }?.let { (id, t) -> LembarBayar(b, id, t, tutup) }
            l.startsWith("kat:") -> { val k = l.drop(4); val j = b.jatah(p)[k] ?: 0; val n = b.belanja(p)[k] ?: 0
                Lembar(tutup, if (n > j) "kaget" else "biasa", b.namaKategori(k)) { Baris("Jatah ${p.nama()}", rupiah(j)); Baris("Terpakai", rupiah(n)); Baris(if (n > j) "Lewat" else "Sisa", rupiah(kotlin.math.abs(j - n)), warnaKanan = if (n > j) w.merah else w.ink); Garis()
                    b.tx.filter { x -> x.isi.waktu.tanggal() in p && x.isi.belanja().any { it.kategori == k } }.take(6).forEach { BarisTx(b, it) }; if (Hp.pemilik) Tombol("Atur jatah", utama = false) { Nav.ke("anggaran") } } }
            l == "akun" -> Lembar(tutup, "biasa", "Uangmu ada di sini") {
                b.akun.filter { !it.isi.sembunyi }.forEach { (id, x) -> Baris(x.nama, rupiah(b.saldo[id] ?: 0), if (x.saldoAwal == null) "Saldo belum diisi" else "") { if (Hp.pemilik) Nav.lembar = "cocok" } }; Garis()
                Baris("Tabungan, tidak dipakai", "-" + rupiah(b.rencana.tabungan)); Baris("Uang bebas", rupiah(b.uangBebas))
                if (Hp.pemilik) { Tombol("Cocokkan saldo") { Nav.lembar = "cocok" }; Tombol("Atur tabungan", utama = false) { Nav.lembar = "tabung" } } }
            l == "tabung" -> LembarTabung(b, tutup)
            l == "cocok" -> LembarCocok(b, tutup)
            l == "jatah" -> Lembar(tutup, if (b.jatah(p).any { (k, j) -> (b.belanja(p)[k] ?: 0) > j }) "kaget" else "biasa", "Anggaran ${p.nama()}") { BatangJatah(b, p); if (Hp.pemilik) Tombol("Atur anggaran", utama = b.anggaran(p) == null) { Nav.ke("anggaran") } }
            l == "aman" -> b.aman(hari)?.let { x -> Lembar(tutup, "senang", "Dari mana angka ini?") { Baris("Sisa anggaran tadi pagi", rupiah(x.sisaPagi)); Baris("Tagihan yang belum dibayar", "-" + rupiah(x.tagihan)); Baris("Dibagi", "${x.hari} hari"); Baris("Sudah dipakai hari ini", "-" + rupiah(x.hariIni)); Garis(); Baris("Aman dipakai lagi", rupiah(x.aman)); Kecil("Dibulatkan ke bawah per Rp500."); Tombol("Paham", klik = tutup) } }
            l == "tema" -> Lembar(tutup, "senang", "Pilih warnamu") { PilihTema(v); Tombol("Selesai", klik = tutup) }
            l == "bagi" -> LembarBagi(b, tutup)
            l == "terlewat" -> LembarTerlewat(tutup)
        }
    }
}

@Composable fun PilihTema(v: Int) = WARNA.toList().chunked(2).forEach { r -> Row(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(10.dp)) { r.forEach { (id, x) -> val ya = v >= 0 && Hp.tema == id
    Row(Modifier.weight(1f).heightIn(min = 58.dp).clip(RoundedCornerShape(10.dp)).border(if (ya) w.tebal * 2 else w.tebal, if (ya) w.aksi else w.garis, RoundedCornerShape(10.dp)).clickable { Hp.tema = id }.padding(10.dp, 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(if (x.gelap) Brush.horizontalGradient(0f to x.alas, .34f to x.alas, .341f to x.isi, .67f to x.isi, .671f to x.u, 1f to x.u) else Brush.horizontalGradient(listOf(x.u, x.u))).border(w.tebal, w.garis, CircleShape)); T(x.nama, tebal = if (ya) 800 else 600) } } } }

@Composable fun BatangJatah(b: Buku, p: Periode) {
    val pakai = b.belanja(p); val total = b.anggaran(p)
    if (total == null) T("Anggarannya belum diatur. Isi total saja boleh, per kategori juga boleh.")
    else (listOf(Triple("Total", total, pakai.values.sum())) + b.jatah(p).map { (k, j) -> Triple(b.namaKategori(k), j, pakai[k] ?: 0L) }).forEach { (nama, j, n) -> Batang(nama, if (n > j) "Lewat ${rupiah(n - j)}" else "Sisa ${rupiah(j - n)}", if (j > 0) n.toFloat() / j else 1f, n > j) }
}
@Composable fun Batang(kiri: String, kanan: String, bagian: Float, lewat: Boolean = false, klik: (() -> Unit)? = null) = Column(Modifier.fillMaxWidth().then(if (klik != null) Modifier.clickable(onClick = klik) else Modifier).padding(vertical = 8.dp)) {
    Row { T(kiri, Modifier.weight(1f), tebal = 500); T(kanan, tebal = 600, warna = if (lewat) w.merah else w.ink) }
    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).border(w.tebal, w.garis, RoundedCornerShape(4.dp))) { Box(Modifier.fillMaxHeight().fillMaxWidth(bagian.coerceIn(0f, 1f)).background(if (lewat) w.merah else w.u).border(w.tebal, w.garis, RoundedCornerShape(4.dp))) }
}

// ---------- Bilang ke Soka
@Composable private fun Bicara(a: Utama, b: Buku, tutup: () -> Unit) {
    var s by rememberSaveable { mutableStateOf("") }; val v by Hp.versi.collectAsState(); val adaAi = remember(v) { Hp.adaAi }; var ajak by remember { mutableStateOf(false) }
    val balas by Antrean.balasan.collectAsState(); val obrolan by Gudang.bincang.collectAsState()
    DisposableEffect(Unit) { Antrean.balasan.value = null; onDispose { Antrean.balasan.value = null } }
    var foto by remember { mutableStateOf<Uri?>(null) }
    val galeri = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { l -> if (l.isNotEmpty()) { a.bacaGambar(l); tutup() } }
    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> foto?.let { u -> if (ok) { a.bacaGambar(listOf(u), true); tutup() } else runCatching { a.contentResolver.delete(u, null, null) } } }
    fun kirim() { if (s.isNotBlank()) { Antrean.bilang(s); s = "" } }
    Lembar(tutup, if (balas == null) "senang" else if (balas?.usul != null) "mikir" else "senang", if (balas == null) "Habis belanja apa?" else "Soka") {
        if (Hp.anggota) Kecil("Yang kamu tulis di sini terlihat oleh ${b.info?.pemilik}, pemilik Buku.", Modifier.padding(bottom = 6.dp))
        val u = balas
        if (u != null) {
            T(u.teks, ukuran = 17.sp, tebal = 500)
            u.lewatAi?.let { Kecil(if (it) "Lewat AI" else "Cepat, tanpa AI", Modifier.padding(top = 4.dp)) }
            u.ulang?.let { k -> Pilihan { Pil("Tanyakan ke AI", true) { Antrean.bilang(k, "ai") } } }
            u.usul?.let { x -> Kartu(Modifier.padding(top = 8.dp), w.muda) { Kecil("Sebelum"); T(x.sebelum); Kecil("Sesudah", Modifier.padding(top = 6.dp)); T(x.sesudah, tebal = 800) }; Tombol("Ya, terapkan") { Antrean.terapkanUsul(x) }; Tombol("Batal", utama = false) { Antrean.balasan.value = null } }
            u.urung?.let { f -> Pilihan { Pil("Urungkan") { f(); Antrean.balasan.value = Balasan("Sudah kubatalkan.") }; Pil("Selesai", true, tutup) } }
        } else if (obrolan.isEmpty()) T("Tulis \"kopi 20 ribu, parkir 5 ribu\", atau tanya \"berapa makan minggu ini?\".")
        else obrolan.filter { it.siapa == Hp.saya }.takeLast(4).forEach { x -> T((if (x.soka) "Soka: " else "Kamu: ") + x.teks, Modifier.padding(vertical = 2.dp), 14.sp, warna = w.abu, baris = 3) }
        val r = RoundedCornerShape(10.dp); val mode = if (v >= 0 && adaAi) Hp.modeSoka else "cepat"
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(r).background(w.lubang).border(w.tebal, w.garis, r)) {
            for ((id, nama) in listOf("otomatis" to "Otomatis", "cepat" to "Cepat", "ai" to "AI")) { val ya = mode == id
                Box(Modifier.weight(1f).heightIn(min = 44.dp).background(if (ya) w.pita else Color.Transparent).clickable(role = Role.Tab) { if (adaAi) Hp.modeSoka = id else ajak = id != "cepat" }.semantics { selected = ya }, Alignment.Center) { T(nama, tebal = 800, warna = if (ya) w.diPita else w.ink) }
            }
        }
        Kecil(when (mode) { "cepat" -> "Langsung dijawab tanpa AI dan tanpa internet."; "ai" -> "Semua kalimat lewat AI. Lebih paham, tapi lebih lama."; else -> "Yang mudah kujawab langsung, sisanya lewat AI." }, Modifier.padding(top = 4.dp))
        if (ajak && !adaAi) { T("Mode itu butuh kunci AI.", Modifier.padding(top = 6.dp), tebal = 600); Pilihan { Pil("Pasang kunci AI", true) { Nav.tujuan("ai") } } }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Isian("", s, { s = it }, Modifier.weight(1f), "Bilang ke Soka", selesai = ::kirim)
            Box(Modifier.padding(start = 8.dp).size(52.dp).clip(CircleShape).background(w.u).border(w.tebal, w.garis, CircleShape).clickable(onClick = ::kirim).semantics { contentDescription = "Kirim" }, Alignment.Center) { Gambar("kirim", 22.dp, HITAM) }
        }
        Pilihan { Pil("Foto struk") { foto = runCatching { a.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, android.content.ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "sobatkas-${System.currentTimeMillis()}.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg") }) }.getOrNull(); foto?.let { u2 -> runCatching { kamera.launch(u2) }.onFailure { Nav.kabar("Kameranya nggak bisa dibuka.") } } }; Pil("Dari galeri") { galeri.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }; Pil("Tulis sendiri") { Nav.lembar = "tx:baru" } }
    }
}

// ---------- Melihat dan mengubah transaksi
@Composable fun PilihTanggal(t: LocalDate, ubah: (LocalDate) -> Unit) { val c = LocalContext.current; Pil(t.sebut()) { DatePickerDialog(c, { _, y, m, d -> ubah(LocalDate.of(y, m + 1, d)) }, t.year, t.monthValue - 1, t.dayOfMonth).show() } }
@Composable fun PilihAkun(b: Buku, judul: String, pilih: String?, ubah: (String) -> Unit) { T(judul, Modifier.padding(top = 6.dp), 14.sp, 600); Pilihan { b.akun.filter { !it.isi.sembunyi || it.id == pilih }.forEach { (id, x) -> Pil(x.nama, id == pilih) { ubah(id) } } } }
@Composable fun PilihKategori(b: Buku, pilih: String?, ubah: (String) -> Unit) = Pilihan { b.kategori.filter { !it.isi.sembunyi || it.id == pilih }.forEach { (id, x) -> Pil(x.nama, id == pilih) { ubah(id) } } }

@Composable private fun LembarTx(b: Buku, id: String, tutup: () -> Unit) {
    val lama = b.rekam[id]?.isi as? Transaksi
    if (lama == null && id != "baru") return LaunchedEffect(Unit) { tutup() }
    val awal = lama ?: Transaksi(Jenis.KELUAR, 0, Hp.kini(), "", b.akun.firstOrNull { it.isi.nama == "Tunai" }?.id ?: b.akun.firstOrNull()?.id.orEmpty(), bagian = listOf(Bagian(KAT_LAIN, 0)), siapa = Hp.saya)
    var t by remember { mutableStateOf(awal) }; var buka by remember { mutableStateOf(lama == null || lama.tanya != null) }; var riwayat by remember { mutableStateOf<List<Versi>?>(null) }
    val belum = lama != null && lama.jenis == Jenis.KELUAR && lama.tanya == null && lama.bagian.any { it.kategori == BELUM }
    if (belum && !buka) return Rincikan(b, id, lama!!, tutup) { buka = true }
    Lembar(tutup, if (lama?.tanya != null) "mikir" else "biasa", if (lama == null) "Tulis sendiri" else if (lama.tanya != null) judulSoal(lama) else lama.nama) {
        if (!buka) {
            Baris("Nominal", rupiah(t.nominal)); Garis()
            if (t.bagian.size > 1) t.bagian.forEach { Baris(b.namaKategori(it.kategori), rupiah(it.nominal)) } else Baris("Kategori", when (t.jenis) { Jenis.PINDAH -> "Transfer"; Jenis.MASUK -> "Pemasukan"; Jenis.SESUAI -> "Penyesuaian"; Jenis.KEMBALI -> "Uang kembali, " + b.namaKategori(t.bagian.firstOrNull()?.kategori ?: KAT_LAIN); else -> b.namaKategori(t.bagian.firstOrNull()?.kategori ?: KAT_LAIN) })
            Garis(); Baris("Akun", if (t.jenis == Jenis.PINDAH) "${b.namaAkun(t.akun)} ke ${b.namaAkun(t.ke)}" else b.namaAkun(t.akun), if (t.lama) "Catatan lama, tidak mengubah saldo" else ""); Garis(); Baris("Waktu", "${t.waktu.tanggal().sebut()}, ${jam(t.waktu)}"); Garis(); Baris("Dicatat oleh", Gudang.namaOrang(t.siapa))
            if (t.ref.isNotEmpty()) { Garis(); Baris("Nomor referensi", t.ref) }
            t.gambar?.let { g -> val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null) { value = withContext(Dispatchers.IO) { Gudang.gambar(g)?.let { d -> BitmapFactory.decodeByteArray(d, 0, d.size)?.asImageBitmap() } } }; bmp?.let { Image(it, "Gambar bukti", Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(max = 420.dp).border(w.tebal, w.garis)) } }
            riwayat?.let { l -> Judul("Versi sebelumnya"); if (l.isEmpty()) Kecil("Belum pernah diubah."); l.forEach { x -> val y = x.isi as? Transaksi ?: return@forEach; Baris("${y.nama}, ${rupiah(y.nominal)}", "Pakai ini", "${x.ubah.tanggal().sebut()} ${jam(x.ubah)}, ${Gudang.namaOrang(x.oleh)}") { Nav.kabar("Dikembalikan ke versi itu.", Gudang.simpan(id to y)); tutup() } } }
            Tombol("Ubah") { buka = true }; Pilihan { Pil("Riwayat") { riwayat = Gudang.riwayat(id) }; Pil("Hapus") { Nav.kabar("Pindah ke tempat sampah, 30 hari.", Gudang.simpan(id to null)); tutup() } }
        } else {
            Pilihan { listOf(Jenis.KELUAR to "Keluar", Jenis.MASUK to "Masuk", Jenis.PINDAH to "Pindah akun", Jenis.KEMBALI to "Uang kembali").forEach { (j, s) -> Pil(s, t.jenis == j) { t = t.copy(jenis = j, ke = if (j == Jenis.PINDAH) t.ke else null, bagian = if (j == Jenis.KELUAR || j == Jenis.KEMBALI) t.bagian.ifEmpty { listOf(Bagian(KAT_LAIN, t.nominal)) } else emptyList()) } } }
            IsianUang("Nominal", t.nominal.takeIf { it > 0 }, { n -> t = t.copy(nominal = n ?: 0, bagian = skala(t.bagian, n ?: 0)) })
            Isian(if (t.jenis == Jenis.PINDAH) "Keterangan" else "Nama", t.nama, { s -> t = t.copy(nama = s.take(80), bagian = if (lama == null && t.bagian.size == 1) listOf(Bagian(tebakKategori(b, s), t.nominal)) else t.bagian) }, contoh = "Kopi, sewa, gaji")
            if (t.jenis == Jenis.KELUAR || t.jenis == Jenis.KEMBALI) {
                T(if (t.bagian.size > 1) "Dipecah ke kategori" else "Kategori", Modifier.padding(top = 6.dp), 14.sp, 600)
                if (t.bagian.size <= 1) PilihKategori(b, t.bagian.firstOrNull()?.kategori) { k -> t = t.copy(bagian = listOf(Bagian(k, t.nominal))) }
                else t.bagian.forEachIndexed { i, g -> IsianUang(b.namaKategori(g.kategori), g.nominal, { n -> t = t.copy(bagian = t.bagian.mapIndexed { j, x -> if (j == i) x.copy(nominal = n ?: 0) else x }) }) }
                var pecah by remember { mutableStateOf(false) }
                if (pecah) PilihKategori(b, null) { k -> if (t.bagian.none { it.kategori == k }) t = t.copy(bagian = t.bagian + Bagian(k, 0)); pecah = false } else Pilihan { Pil("Pecah ke kategori lain") { pecah = true }; if (t.bagian.size > 1) Pil("Satukan") { t = t.copy(bagian = listOf(Bagian(t.bagian.maxBy { it.nominal }.kategori, t.nominal))) } }
            }
            PilihAkun(b, if (t.jenis == Jenis.PINDAH) "Dari" else "Akun", t.akun) { t = t.copy(akun = it) }
            if (t.jenis == Jenis.PINDAH) PilihAkun(b, "Ke", t.ke) { t = t.copy(ke = it) }
            T("Tanggal", Modifier.padding(top = 6.dp), 14.sp, 600); Pilihan { PilihTanggal(t.waktu.tanggal()) { d -> t = t.copy(waktu = t.waktu + (d.toEpochDay() - t.waktu.tanggal().toEpochDay()) * 86_400_000) } }
            val selisih = if (t.bagian.size > 1) t.nominal - t.bagian.sumOf { it.nominal } else 0
            if (selisih != 0L) T(if (selisih > 0) "Masih ada ${rupiah(selisih)} yang belum dibagi." else "Pembagiannya kelebihan ${rupiah(-selisih)}.", tebal = 600, warna = w.merah)
            val sah = t.nominal > 0 && t.akun in b.rekam && selisih == 0L && (t.jenis != Jenis.PINDAH || (t.ke != null && t.ke != t.akun))
            Tombol("Simpan", aktif = sah) {
                val baru = t.copy(tanya = null, mirip = null, nama = t.nama.trim().ifEmpty { if (t.jenis == Jenis.PINDAH) "Pindah akun" else "Tanpa nama" }, bagian = if (t.bagian.size == 1) listOf(t.bagian[0].copy(nominal = t.nominal)) else t.bagian.filter { it.nominal > 0 })
                // Kategori yang dikoreksi diingat untuk toko yang sama; catatan lama tidak ikut berubah.
                val ingat = baru.bagian.singleOrNull()?.kategori?.takeIf { Hp.pemilik && lama != null && it != BELUM && it != lama.bagian.firstOrNull()?.kategori && baru.nama != "Tanpa nama" }
                Nav.kabar(if (lama == null) "Tercatat ${rupiah(baru.nominal)}." else "Perubahan disimpan.", Gudang.simpan(listOfNotNull((if (lama == null) idBaru() else id) to baru, ingat?.let { kunciToko(baru.nama) to Toko(it) }))); tutup()
            }
            if (lama?.tanya != null) Tombol("Jangan catat", utama = false) { Antrean.jawabSoal(id, "lewati"); tutup() }
        }
    }
}

/** Mengisi tujuan uang yang belum dirinci, boleh sebagian. */
@Composable private fun Rincikan(b: Buku, id: String, t: Transaksi, tutup: () -> Unit, ubah: () -> Unit) {
    val sisa = t.bagian.filter { it.kategori == BELUM }.sumOf { it.nominal }; var n by remember { mutableStateOf<Long?>(sisa) }
    Lembar(tutup, "mikir", "${rupiah(sisa)} ini ke mana?") {
        T("${t.nama}, ${b.namaAkun(t.akun)}. Rinci semua atau sebagian, lalu pilih kategorinya."); IsianUang("Yang mau dirinci", n, { n = it })
        val sah = (n ?: 0) in 1..sisa
        PilihKategori(b, null) { k -> if (sah) { val x = n!!; val per = LinkedHashMap<String, Long>(); (t.bagian.filter { it.kategori != BELUM } + Bagian(k, x) + Bagian(BELUM, sisa - x)).forEach { per.merge(it.kategori, it.nominal, Long::plus) }
            Nav.kabar("${rupiah(x)} dirinci ke ${b.namaKategori(k)}.", Gudang.simpan(id to t.copy(bagian = per.filterValues { it > 0 }.map { Bagian(it.key, it.value) }))); tutup() } }
        if (!sah) Kecil("Isi antara Rp1 dan ${rupiah(sisa)}.", warna = w.merah); Tombol("Ubah catatannya", utama = false, klik = ubah); Tombol("Nanti saja", utama = false, klik = tutup)
    }
}

// ---------- Tagihan
@Composable private fun LembarBayar(b: Buku, id: String, t: Tagihan, tutup: () -> Unit) { var n by remember { mutableStateOf<Long?>(t.nominal) }; var akun by remember { mutableStateOf(t.akun) }; val j = LocalDate.ofEpochDay(t.jatuh)
    Lembar(tutup, "biasa", "${t.nama} sudah dibayar?") { Baris("Jatuh tempo", j.sebut()); IsianUang("Nominal", n, { n = it }); PilihAkun(b, "Pakai akun", akun) { akun = it }
        Tombol("Sudah, catat", aktif = (n ?: 0) > 0 && akun in b.rekam) {
            val tx = Transaksi(Jenis.KELUAR, n!!, Hp.kini(), t.nama, akun, bagian = listOf(Bagian(t.kategori, n!!)), siapa = Hp.saya, tagihan = if (Hp.pemilik) id else null)
            Nav.kabar("${t.nama} lunas.", if (Hp.pemilik) Gudang.simpan(idBaru() to tx, id to t.berikut()) else Gudang.simpan(idBaru() to tx)); tutup() }
        if (Hp.pemilik) Tombol("Ubah tagihan", utama = false) { Nav.lembar = "tagihan:$id" }; Tombol("Belum", utama = false, klik = tutup) }
}

@Composable private fun LembarTagihan(b: Buku, id: String, tutup: () -> Unit) {
    val lama = b.rekam[id]?.isi as? Tagihan; val calon = if (id.startsWith("dari:")) b.rekam[id.drop(5)]?.isi as? Transaksi else null; val hari = LocalDate.now()
    var t by remember { mutableStateOf(lama ?: calon?.let { c -> Tagihan(c.nama, c.nominal, c.bagian.firstOrNull()?.kategori ?: KAT_LAIN, c.akun, jatuh = c.waktu.tanggal().plusMonths(1).toEpochDay(), tanggal = c.waktu.tanggal().dayOfMonth) } ?: Tagihan("", 0, KAT_LAIN, b.akun.firstOrNull()?.id.orEmpty(), jatuh = hari.plusDays(7).toEpochDay())) }
    Lembar(tutup, "biasa", if (lama == null) "Tagihan baru" else "Ubah tagihan") {
        Isian("Nama", t.nama, { t = t.copy(nama = it.take(60)) }, contoh = "Listrik, internet, musik"); IsianUang("Nominal", t.nominal.takeIf { it > 0 }, { t = t.copy(nominal = it ?: 0) }); Kecil("Nominalnya boleh berubah tiap kali bayar.")
        Pilihan { listOf(Ulang.MINGGUAN to "Mingguan", Ulang.BULANAN to "Bulanan", Ulang.TAHUNAN to "Tahunan").forEach { (u, s) -> Pil(s, t.ulang == u) { t = t.copy(ulang = u) } } }
        T("Jatuh tempo berikutnya", ukuran = 14.sp, tebal = 600); Pilihan { PilihTanggal(LocalDate.ofEpochDay(t.jatuh)) { t = t.copy(jatuh = it.toEpochDay(), tanggal = it.dayOfMonth) } }
        T("Kategori", ukuran = 14.sp, tebal = 600); PilihKategori(b, t.kategori) { t = t.copy(kategori = it) }; PilihAkun(b, "Biasanya dari akun", t.akun) { t = t.copy(akun = it) }
        Tombol("Simpan", aktif = t.nama.isNotBlank() && t.nominal > 0) { Nav.kabar("Tagihan disimpan. Kuingatkan 3 hari sebelumnya.", Gudang.simpan((if (lama == null) idBaru() else id) to t.copy(nama = t.nama.trim()))); tutup() }
        if (lama != null) Tombol("Hapus tagihan", utama = false) { Nav.kabar("Tagihan dihapus.", Gudang.simpan(id to null)); tutup() }
    }
}

// ---------- Saldo, tabungan, sisa anggaran
@Composable private fun LembarCocok(b: Buku, tutup: () -> Unit) { val isi = remember { mutableStateMapOf<String, Long?>() }
    Lembar(tutup, "biasa", "Cocokkan saldo") { T("Isi saldo asli dari bank, e-wallet, atau dompetmu. Yang kosong dilewati.")
        b.akun.filter { !it.isi.sembunyi }.forEach { (id, x) -> IsianUang("${x.nama}, tercatat ${rupiah(b.saldo[id] ?: 0)}", isi[id], { isi[id] = it }) }
        Tombol("Cocokkan", aktif = isi.values.any { it != null }) { Nav.kabar("Saldonya sudah cocok.", cocokkan(b, isi.mapNotNull { (k, n) -> n?.let { k to it } }.toMap())); tutup() }
        Kecil("Uang yang kurang masuk Belum dirinci, yang lebih menjadi penyesuaian.")
    }
}
/** Akun yang saldonya belum pernah diisi mendapat saldo awal; sisanya mendapat selisih. */
fun cocokkan(b: Buku, asli: Map<String, Long>): () -> Unit {
    val x = asli.mapNotNull { (id, n) -> val ak = b.rekam[id]?.isi as? Akun ?: return@mapNotNull null; val beda = n - (b.saldo[id] ?: 0)
        if (ak.saldoAwal == null) id to ak.copy(saldoAwal = beda) else if (beda == 0L) null
        else idBaru() to if (beda < 0) Transaksi(Jenis.KELUAR, -beda, Hp.kini(), "Belum dirinci", id, bagian = listOf(Bagian(BELUM, -beda)), siapa = Hp.saya) else Transaksi(Jenis.SESUAI, beda, Hp.kini(), "Penyesuaian saldo", id, siapa = Hp.saya) }
    return Gudang.simpan(x + ("rencana" to b.rencana.copy(cocokAkhir = System.currentTimeMillis())))
}

@Composable private fun LembarTabung(b: Buku, tutup: () -> Unit) { var n by remember { mutableStateOf<Long?>(b.rencana.tabungan) }
    Lembar(tutup, "senang", "Tabungan") { T("Uang yang ditandai supaya tidak dipakai. Uangnya tetap di akun yang sama."); IsianUang("Jumlah tabungan", n, { n = it })
        if ((n ?: 0) > b.totalSaldo) Kecil("Ini lebih besar dari total saldomu, ${rupiah(b.totalSaldo)}.", warna = w.merah)
        Tombol("Simpan") { Nav.kabar("Tabungan jadi ${rupiah(n ?: 0)}.", Gudang.simpan("rencana" to b.rencana.copy(tabungan = n ?: 0))); tutup() } }
}

@Composable private fun LembarBagi(b: Buku, tutup: () -> Unit) { val hari = LocalDate.now(); val (lalu, sisa) = b.sisaBagi(hari) ?: return LaunchedEffect(Unit) { tutup() }
    var x by remember { mutableFloatStateOf(.5f) }; var kat by remember { mutableStateOf(b.rencana.jatah.keys.firstOrNull() ?: KATEGORI_AWAL[0].let(::idKategori)) }
    val tabung = (sisa * x).toLong() / 1000 * 1000; val tambah = sisa - tabung
    Lembar(tutup, "senang", "Bagi ${rupiah(sisa)}") { T("Geser ke kanan untuk menabung lebih banyak."); Baris("Masuk tabungan", rupiah(tabung)); Baris("Tambah jatah ${b.namaKategori(kat)}", rupiah(tambah))
        Slider(x, { x = it }, Modifier.semantics { contentDescription = "Jumlah ke tabungan" }, colors = SliderDefaults.colors(thumbColor = w.aksi, activeTrackColor = w.aksi, inactiveTrackColor = w.tipis))
        if (tambah > 0) PilihKategori(b, kat) { kat = it }
        Tombol("Simpan") { val r = b.rencana; val p = b.periode(hari).kunci; val t = r.tambahan[p].orEmpty()
            Nav.kabar("Sisanya sudah dibagi.", Gudang.simpan("rencana" to r.copy(tabungan = r.tabungan + tabung, selesai = r.selesai + lalu.kunci, tambahan = if (tambah > 0) r.tambahan + (p to t + (kat to (t[kat] ?: 0) + tambah)) else r.tambahan))); tutup() } }
}

@Composable private fun LembarTerlewat(tutup: () -> Unit) { val l = remember { Tidur.daftar() }; val pilih = remember { mutableStateListOf<Long>() }; val c = LocalContext.current
    Lembar(tutup, "tidur", "Yang terlewat") { T("Centang yang bukti bayar. Sisanya kulupakan, dan nggak ada yang dikirim sebelum kamu pilih.")
        l.chunked(3).forEach { r -> Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp)) { r.forEach { f -> val u = android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, f.id); val ya = f.id in pilih
            val g by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null) { value = withContext(Dispatchers.IO) { runCatching { c.contentResolver.loadThumbnail(u, android.util.Size(300, 500), null).asImageBitmap() }.getOrNull() } }
            Box(Modifier.weight(1f).height(150.dp).border(if (ya) 5.dp else w.tebal, if (ya) w.aksi else w.garis).clickable { if (ya) pilih.remove(f.id) else pilih.add(f.id) }.semantics { contentDescription = "Screenshot ${jam(f.waktu)}${if (ya) ", dipilih" else ""}" }) { g?.let { Image(it, null, Modifier.fillMaxSize()) }; if (ya) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(w.aksi).padding(4.dp), Alignment.Center) { T("Dipilih", ukuran = 13.sp, tebal = 800, warna = w.diAksi) } } }
            repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }
        Tombol(if (pilih.isEmpty()) "Lupakan semua" else "Baca ${pilih.size} gambar") { val x = l.filter { it.id in pilih }; Hp.terlewat = ""; Hp.tidurInfo = ""; x.forEach { f -> Antrean.gambar(android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, f.id), f.waktu) }; tutup() }
    }
}
