package io.github.hilmifuadi.sobatkas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.hilmifuadi.sobatkas.*
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.sqrt

val ID: Locale = Locale.forLanguageTag("id")
private val HARI = DateTimeFormatter.ofPattern("EEEE, d MMM", ID)
val BULAN: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM", ID)
fun LocalDate.sebut(hari: LocalDate = LocalDate.now()): String = when (this) { hari -> "Hari ini"; hari.minusDays(1) -> "Kemarin"; else -> if (year == hari.year) format(HARI) else format(DateTimeFormatter.ofPattern("d MMM yyyy", ID)) }
fun jam(t: Long): String = Instant.ofEpochMilli(t).atZone(ZONA).format(Tidur.JAM)
fun Periode.nama(): String = if (awal.dayOfMonth == 1) awal.format(BULAN) else "${awal.pendek()} - ${akhir.pendek()}"

/** Letak bagian layar yang ditunjuk Soka saat tur. */
val SOROT = mutableStateMapOf<String, Rect>()
fun Modifier.sorot(nama: String) = onGloballyPositioned { if (Hp.tur >= 0) SOROT[nama] = it.boundsInRoot() }

@Composable fun Rumah(a: Utama) {
    val b by Gudang.buku.collectAsState()
    val v by Hp.versi.collectAsState()
    if (v >= 0 && Hp.terkunci in setOf("ambil", "ditolak")) return Terkunci()
    Box(Modifier.fillMaxSize().background(w.alas)) {
        val hal = Nav.halaman.lastOrNull()
        if (hal != null) HalamanSetelan(a, b, hal, v) else Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).statusBarsPadding()) {
                when (Nav.tab) { "utama" -> LayarUtama(a, b, v); "catatan" -> LayarCatatan(b); "tagihan" -> LayarTagihan(b); else -> LayarLaporan(b) }
            }
            TabBawah(b)
        }
        LembarNav(a, b, v)
        Tur(a, v)
        PermintaanMasuk()
        Nav.toast?.let { t ->
            LaunchedEffect(t) { delay(6000); if (Nav.toast === t) Nav.toast = null }
            Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp, 0.dp, 16.dp, 96.dp).fillMaxWidth().background(w.pita, RoundedCornerShape(10.dp)).padding(16.dp, 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
                T(t.teks, Modifier.weight(1f).padding(vertical = 10.dp), warna = w.diPita)
                t.urung?.let { u -> T("Urungkan", Modifier.clickable { u(); Nav.toast = null }.padding(12.dp), tebal = 800, warna = w.diPita) }
            }
        }
    }
}

/** Buku ini sudah punya pemilik lain, atau pemilik lamanya menolak HP ini. */
@Composable private fun Terkunci() = Column(Modifier.fillMaxSize().background(w.alas).systemBarsPadding().verticalScroll(rememberScrollState()).padding(22.dp, 32.dp)) {
    val ditolak = Hp.terkunci == "ditolak"; var yakin by remember { mutableStateOf(false) }
    Soka("kaget", 116.dp); T(if (ditolak) "Pemilik lama menolak" else "Buku ini pindah ke HP lain", Modifier.padding(vertical = 12.dp), 28.sp, 800)
    T(if (ditolak) "HP yang lama masih menjadi pemilik. Setujui di HP itu, lalu coba lagi. Kalau HP itu bukan milikmu, minta undangan baru." else "Ada HP lain yang memakai Kode pemulihan dan sekarang menjadi pemilik. HP ini berhenti mencatat supaya catatannya tidak bercabang. Kalau itu bukan kamu, segera hubungi anggota Bukumu.", ukuran = 17.sp)
    Spacer(Modifier.height(12.dp)); if (ditolak) Tombol("Coba lagi") { Hp.terkunci = ""; Jembatan.sambungUlang() }
    Tombol(if (yakin) "Yakin, hapus catatan di HP ini" else "Mulai ulang HP ini", utama = yakin) { if (yakin) mulaiUlang() else yakin = true }
}

fun rasa(b: Buku): String = when { Hp.anggota && Jembatan.keadaan.value == Sambungan.PEMILIK_MATI -> "tidur"; b.tanya.isNotEmpty() -> "mikir"; b.sisaBagi(LocalDate.now()) != null -> "senang"; else -> "biasa" }

@Composable private fun TabBawah(b: Buku) = Column(Modifier.background(w.kertas)) {
    Box(Modifier.fillMaxWidth().height(w.tebal).background(w.garis))
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(6.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
        @Composable fun RowScope.tab(id: String, nama: String) = Box(Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Tab) { Nav.tab = id }.sorot("tab-$id").semantics { selected = Nav.tab == id }, Alignment.Center) { T(nama, ukuran = 13.sp, tebal = if (Nav.tab == id) 800 else 600, warna = if (Nav.tab == id) w.ink else w.abu) }
        tab("utama", "Utama"); tab("catatan", "Catatan")
        Box(Modifier.offset(y = (-14).dp).size(62.dp).clip(CircleShape).background(w.u).border(if (w.gelap) 4.dp else 2.5.dp, if (w.gelap) w.alas else w.ink, CircleShape).clickable(role = Role.Button) { Nav.lembar = "bicara" }.sorot("soka").semantics { contentDescription = "Bilang ke Soka" }, Alignment.Center) { Soka(rasa(b), 40.dp, HITAM) }
        tab("tagihan", "Tagihan"); tab("laporan", "Laporan")
    }
}

// ---------- Layar utama
@Composable private fun LayarUtama(a: Utama, b: Buku, v: Int) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 28.dp)) {
    val sambung by Jembatan.keadaan.collectAsState(); val halang by Jembatan.terhalang.collectAsState(); val antre by Gudang.antre.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) { T(b.info?.nama ?: "Buku", Modifier.weight(1f), 17.sp, 800); Ikon("setel", "Setelan") { Nav.ke("setelan") } }
    if (Hp.anggota && sambung != Sambungan.TERSAMBUNG && Hp.salinan > 0) Info("tidur", (if (sambung == Sambungan.PEMILIK_MATI) "HP ${b.info?.pemilik} sedang tidak tersambung." else if (halang) "Penghubung belum bisa dijangkau dari jaringan ini. Coba Wi-Fi atau data seluler lain." else "Belum tersambung ke HP ${b.info?.pemilik}.") + " Ini salinan ${Hp.salinan.tanggal().sebut().lowercase()} pukul ${jam(Hp.salinan)}. Catatanmu aman dan dikirim nanti.")
    kalimatAntre(antre, if (Hp.anggota) Gudang.namaOrang(PEMILIK) else "", sambung)?.let { s -> Info("mikir", s) { if (Hp.pemilik && Hp.ai.isEmpty()) Nav.tujuan("ai") else { Gudang.bangunkanAntre(); Antrean.dorong() } } }
    KartuKabar(a, b, v)

    val r = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(r).background(if (w.gelap) w.dalam else w.kertas).border(w.tebal, w.garis, r)) {
        for ((id, nama) in listOf("amplop" to "Amplop", "kalender" to "Kalender")) { val ya = Hp.mode == id
            Row(Modifier.weight(1f).heightIn(min = 48.dp).background(if (ya) w.pita else Color.Transparent).clickable(role = Role.Tab) { Hp.mode = id }.sorot(id).semantics { selected = ya }, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Gambar(id, 20.dp, if (ya) w.diPita else w.ink); T(nama, tebal = 800, warna = if (ya) w.diPita else w.ink) }
        }
    }
    if (Hp.mode == "kalender") ModeKalender(b) else ModeAmplop(b)
}

@Composable private fun Info(e: String, s: String, klik: (() -> Unit)? = null) = Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).background(w.pita, RoundedCornerShape(10.dp)).then(if (klik != null) Modifier.clickable(onClick = klik) else Modifier).padding(12.dp, 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Soka(e, 44.dp, w.diPita); T(s, ukuran = 14.sp, warna = w.diPita) }

@Composable private fun KartuKabar(a: Utama, b: Buku, v: Int) {
    @Composable fun kartu(judul: String, isi: String, ya: String, klik: () -> Unit, tidak: String, tutup: () -> Unit) = Kartu { T(judul, tebal = 800); Kecil(isi); Pilihan { Pil(ya, true, klik); Pil(tidak, klik = tutup) } }
    if (v >= 0 && Hp.versiBaru.isNotEmpty() && lebihBaru(Hp.versiBaru, BuildConfig.VERSION_NAME)) kartu("SobatKas ${Hp.versiBaru} sudah ada", "Unduh dari halaman resminya di GitHub.", "Perbarui", { a.buka(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(HALAMAN_RILIS))) }, "Nanti") { Hp.versiBaru = "" }
    if (Hp.popup && Hp.kartuPopup && !Siaga.popupSiap(a)) kartu("Nyalakan pop-up", "Supaya aku bisa menawari mencatat setiap habis screenshot.", "Nyalakan", { Nav.halaman.add("setelan"); Nav.ke("status") }, "Tutup") { Hp.kartuPopup = false }
    if (Hp.pemilik && Hp.kirimTawar) kartu("Kirim catatan sedang mati", "Di HP sebelumnya, catatan dikirim ke alamat milikmu. Di HP ini perlu dinyalakan lagi.", "Atur", { Hp.kirimTawar = false; Nav.tujuan("kirim") }, "Tidak usah") { Hp.kirimTawar = false }
    val lewat = Tidur.daftar()
    if (Hp.tidurInfo.isNotEmpty()) kartu("Aku sempat ketiduran", Hp.tidurInfo.substringBefore('\n'), if (lewat.isEmpty()) "Cara mencegah" else "Lihat yang terlewat", { if (lewat.isEmpty()) { Hp.tidurInfo = ""; Nav.halaman.add("setelan"); Nav.ke("status") } else Nav.lembar = "terlewat" }, "Tutup") { Hp.tidurInfo = ""; Hp.terlewat = "" }
    val kini = System.currentTimeMillis()
    if (Hp.pemilik && !Hp.kodeDisimpan && Hp.kodeNanti < kini && (b.tx.size >= 10 || kini - (b.info?.dibuat ?: kini) > 3 * 86_400_000L)) kartu("Simpan Kode pemulihanmu", "Kalau HP ini hilang, cuma kode itu yang bisa membuka cadanganmu.", "Lihat kodenya", { Nav.halaman.add("setelan"); Nav.ke("cadangan") }, "Besok") { Hp.kodeNanti = kini + 86_400_000 }
}

@Composable private fun Pertanyaan(b: Buku) {
    b.tanya.firstOrNull()?.let { (id, t) -> Kartu(Modifier.clickable { Nav.lembar = "tx:$id" }) {
        T(judulSoal(t), tebal = 800); Kecil("Belum dihitung sampai dijawab." + if (b.tanya.size > 1) " Masih ada ${b.tanya.size - 1} lagi." else "")
        Pilihan { if (t.tanya == Tanya.NOMINAL) Pil("Isi nominalnya", true) { Nav.lembar = "tx:$id" } else pilihanSoal(id, t).forEachIndexed { i, (s, j) -> Pil(s, i == 0) { Antrean.jawabSoal(id, j) } }; if (t.tanya != Tanya.KEMBAR && t.tanya != Tanya.BESAR) Pil("Jangan catat") { Antrean.jawabSoal(id, "lewati") } }
    } }
    if (Hp.pemilik) b.sisaBagi(LocalDate.now())?.let { (p, n) -> Kartu { T("${p.nama().replaceFirstChar(Char::uppercase)} sisa ${rupiah(n)}. Mau diapakan?", tebal = 800); Pilihan { Pil("Bagi sisanya", true) { Nav.lembar = "bagi" }; Pil("Biarkan") { Nav.kabar("Sisanya dibiarkan.", Gudang.simpan("rencana" to b.rencana.copy(selesai = b.rencana.selesai + p.kunci))) } } } }
}

@Composable private fun Kosong(s: String) = Column(Modifier.fillMaxWidth().background(w.kertas, RoundedCornerShape(10.dp)).border(w.tebal, w.garis, RoundedCornerShape(10.dp)).padding(16.dp, 18.dp), horizontalAlignment = Alignment.CenterHorizontally) { Soka("senang", 88.dp); T(s, ukuran = 18.sp, tebal = 800); T("Screenshot bukti bayarnya, atau ketuk aku di bawah lalu ketik \"kopi 20 ribu\".", Modifier.padding(top = 4.dp), rata = TextAlign.Center) }

@Composable private fun ModeAmplop(b: Buku) {
    val hari = LocalDate.now(); val p = b.periode(hari); val pakai = b.belanja(p); val jatah = b.jatah(p)
    Column(Modifier.fillMaxWidth().clickable { Nav.lembar = "akun" }) { T("Uang bebas"); Angka(b.uangBebas) }
    Kecil(listOfNotNull(if (b.rencana.tabungan > 0) "Tabungan ${rupiah(b.rencana.tabungan)} disegel terpisah." else null, b.sisaAnggaran(p)?.let { "Sisa anggaran ${p.nama()} ${rupiah(it)}." }, if (b.akun.any { it.isi.saldoAwal == null && !it.isi.sembunyi }) "Ada saldo yang belum diisi." else null).joinToString(" "))
    val isi: List<Pair<String, Long?>> = jatah.toList().ifEmpty { listOf("Makan", "Belanja", "Transportasi", "Rumah").map { idKategori(it) to null } }
    val belum = b.belumDirinci()
    Column(Modifier.padding(top = 14.dp, bottom = 18.dp), Arrangement.spacedBy(14.dp)) {
        (isi.map { (k, j) -> @Composable { m: Modifier -> Amplop(m, b.namaKategori(k), j, pakai[k] ?: 0) { if (j == null) { if (Hp.pemilik) Nav.ke("anggaran") } else Nav.lembar = "kat:$k" } } } +
            (if (belum.isEmpty()) emptyList() else listOf<@Composable (Modifier) -> Unit>({ m -> Kusut(m, belum.sumOf { t -> t.isi.bagian.filter { it.kategori == BELUM }.sumOf { it.nominal } }) { Nav.lembar = "tx:${belum[0].id}" } })))
            .chunked(2).forEach { baris -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { baris.forEach { it(Modifier.weight(1f)) }; if (baris.size == 1) Spacer(Modifier.weight(1f)) } }
    }
    Pertanyaan(b)
    if (b.tagihan.isNotEmpty()) { Judul("Tagihan berikutnya"); Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 16.dp), Arrangement.spacedBy(10.dp)) { b.tagihan.take(8).forEach { (id, t) -> val n = t.jatuh - hari.toEpochDay(); val r = RoundedCornerShape(8.dp)
        Column(Modifier.width(144.dp).clip(r).background(w.muda).border(w.tebal, w.garis, r).clickable { Nav.lembar = "bayar:$id" }.padding(12.dp, 10.dp)) { T(t.nama, tebal = 800, baris = 1); T(rupiah(t.nominal)); Kecil(if (n < 0) "Lewat ${-n} hari" else if (n == 0L) "Hari ini" else "$n hari lagi", warna = if (n < 0) w.merah else w.abu) } } } }
    if (b.tx.isEmpty()) Kosong("Amplopnya masih kosong") else { Judul("Terakhir dicatat"); b.tx.take(4).forEachIndexed { i, t -> if (i > 0) Garis(); BarisTx(b, t) } }
}

@Composable fun BarisTx(b: Buku, x: Punya<Transaksi>, kertasPutih: Boolean = false) { val t = x.isi; val masuk = t.jenis == Jenis.MASUK || t.jenis == Jenis.KEMBALI || t.jenis == Jenis.SESUAI
    val ink = if (kertasPutih) HITAM else w.ink; val belum = t.bagian.any { it.kategori == BELUM } && t.jenis == Jenis.KELUAR
    Row(Modifier.fillMaxWidth().clickable { Nav.lembar = "tx:${x.id}" }.heightIn(min = 48.dp).padding(vertical = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(t.nama, tebal = 500, warna = ink, baris = 1); Kecil(if (belum && t.bagian.size == 1) "Ketuk untuk merinci" else Antrean.rincian(t) + if (b.anggota.isNotEmpty()) ", ${Gudang.namaOrang(t.siapa)}" else "", warna = if (kertasPutih) Color(0xFF565B66) else w.abu) }
        T((if (masuk) "+" else "") + rupiah(t.nominal), tebal = 600, warna = if (masuk) (if (kertasPutih) Color(0xFF0A6B3D) else w.hijau) else ink)
    }
}

@Composable private fun Amplop(m: Modifier, nama: String, jatah: Long?, pakai: Long, klik: () -> Unit) { val sisa = (jatah ?: 0) - pakai; val kosong = jatah == null; val x = w
    Box(m.height(138.dp).clickable(onClick = klik).semantics { contentDescription = if (kosong) "$nama, belum ada jatah" else if (sisa < 0) "$nama lewat ${rupiah(-sisa)}" else "$nama sisa ${rupiah(sisa)}" }) {
        Canvas(Modifier.fillMaxSize()) { val sx = size.width / 160; val sy = size.height / 138; val g = x.tebal.toPx(); val lipatan = if (x.gelap) x.abu.copy(alpha = .45f) else x.ink
            jalur("M2 46h156v90H2z", sx, sy, isi = x.dalam, garis = x.isiGaris, tebal = g)
            if (!kosong && sisa > 0) { val y = 52 - (sisa.toFloat() / maxOf(1, jatah!!)).coerceIn(0f, 1f) * 46
                for ((kx, d) in listOf(22 to 0, 14 to 5, 8 to 10)) { drawRoundRect(if (x.gelap) { if (d == 5) x.lipat else x.garis } else if (d == 5) x.kertas else x.muda, Offset(kx * sx, (y + d) * sy), Size((160 - 2 * kx) * sx, 80 * sy), CornerRadius(3 * sx)); drawRoundRect(lipatan, Offset(kx * sx, (y + d) * sy), Size((160 - 2 * kx) * sx, 80 * sy), CornerRadius(3 * sx), Stroke(g * .8f)) }
                drawCircle(lipatan, 8 * sx, Offset(80 * sx, (y + 24) * sy), style = Stroke(g * .8f)) }
            val depan = "M2 48L80 88L158 48V130q0 6-6 6H8q-6 0-6-6z"
            jalur(depan, sx, sy, isi = if (kosong) x.kertas else x.isi, garis = if (kosong) x.garis else x.isiGaris, tebal = g)
        }
        if (!kosong && sisa < 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 36.dp, end = 6.dp).rotate(8f).background(w.kertas, RoundedCornerShape(4.dp)).border(2.dp, w.merah, RoundedCornerShape(4.dp)).padding(6.dp, 1.dp)) { T("Lewat", ukuran = 13.sp, tebal = 800, warna = w.merah) }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp, 0.dp, 10.dp, 9.dp)) { T(nama, ukuran = 14.sp, tebal = 600, baris = 1); if (kosong) T("Isi jatah", ukuran = 18.sp, tebal = 800) else Angka(sisa, 20) }
    }
}
@Composable private fun Kusut(m: Modifier, n: Long, klik: () -> Unit) { val x = w
    Box(m.height(138.dp).clickable(onClick = klik).semantics { contentDescription = "Belum dirinci ${rupiah(n)}" }) {
        Canvas(Modifier.fillMaxSize()) { val sx = size.width / 160; val sy = size.height / 138; val g = x.tebal.toPx(); jalur("M10 30l24-10 30 8 34-12 28 10 24-4 6 44-8 30 4 32-40 6-36-4-40 6-28-8 4-36-6-30z", sx, sy, isi = x.kertas, garis = x.garis, tebal = g); jalur("M34 20l12 40-24 30M98 16l-8 46 40 24", sx, sy, garis = x.tipis, tebal = g) }
        Column(Modifier.align(Alignment.BottomStart).padding(24.dp, 0.dp, 8.dp, 18.dp)) { T("Belum dirinci", ukuran = 14.sp, tebal = 600); Angka(n, 20) }
    }
}

// ---------- Kalender
@Composable private fun ModeKalender(b: Buku) {
    val hari = LocalDate.now(); val p = b.periode(hari); val per = b.perHari(p); val maks = per.values.maxOrNull()?.coerceAtLeast(1) ?: 1; var pilih by remember(hari) { mutableStateOf(hari) }
    val aman = b.aman(hari)
    if (aman != null) Column(Modifier.fillMaxWidth().clickable { Nav.lembar = "aman" }) { T("Aman dipakai hari ini"); Angka(aman.aman) } else Column(Modifier.fillMaxWidth().clickable { Nav.lembar = "akun" }) { T("Uang bebas"); Angka(b.uangBebas) }
    val jatuh = b.tagihan.groupBy { LocalDate.ofEpochDay(it.isi.jatuh) }
    Column(Modifier.padding(top = 18.dp, bottom = 14.dp), Arrangement.spacedBy(4.dp)) {
        Row { listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { Kecil(it, Modifier.weight(1f).wrapContentWidth()) } }
        val mulai = p.awal.minusDays(p.awal.dayOfWeek.value - 1L)
        generateSequence(mulai) { it.plusWeeks(1) }.takeWhile { it <= p.akhir }.forEach { senin -> Row(Modifier.zIndex(if (hari in Periode(senin, senin.plusDays(6))) 1f else 0f), Arrangement.spacedBy(4.dp)) { for (i in 0L..6L) { val d = senin.plusDays(i); if (d !in p) Spacer(Modifier.weight(1f)) else Hari(Modifier.weight(1f), d, per[d] ?: 0, maks, d > hari, d == pilih, jatuh[d]?.firstOrNull()?.isi?.nama, if (d == hari) rasa(b) else null) { pilih = d } } } }
    }
    Pertanyaan(b)
    if (b.tx.isEmpty()) return Kosong("Hari pertama kita")
    val r = RoundedCornerShape(8.dp)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 12.dp).clip(r).background(w.kertas).border(w.tebal, w.garis, r)) {
        listOf(Triple("Uang bebas", b.uangBebas, "akun"), Triple("Tabungan", b.rencana.tabungan, "akun"), Triple("Sisa anggaran", b.sisaAnggaran(p) ?: 0, "jatah")).forEachIndexed { i, (s, n, l) -> if (i > 0) Box(Modifier.width(w.tebal).fillMaxHeight().background(w.garis)); Column(Modifier.weight(1f).clickable { Nav.lembar = l }.padding(7.dp, 9.dp)) { T(s, ukuran = 13.sp, baris = 1); Angka(n, 14) } }
    }
    Kartu { val n = per[pilih] ?: 0; T(pilih.sebut(hari) + if (n != 0L) ", ${rupiah(n)}" else "", ukuran = 16.sp, tebal = 800)
        val tag = jatuh[pilih].orEmpty(); val tx = b.tx.filter { it.isi.waktu.tanggal() == pilih }
        tag.forEach { (id, t) -> Baris(t.nama, rupiah(t.nominal), "Tagihan, ketuk kalau sudah dibayar") { Nav.lembar = "bayar:$id" } }
        tx.forEachIndexed { i, t -> if (i > 0) Garis(); BarisTx(b, t) }
        if (tag.isEmpty() && tx.isEmpty()) T(if (pilih > hari) "Belum ada tagihan." else "Tidak ada belanja. Hebat.")
    }
}

@Composable private fun Hari(m: Modifier, d: LocalDate, n: Long, maks: Long, nanti: Boolean, dipilih: Boolean, tagihan: String?, soka: String?, klik: () -> Unit) { val x = w
    Box(m.height(48.dp).zIndex(if (soka != null) 2f else 0f)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(if (nanti) Color.Transparent else x.kertas).clickable(onClick = klik).drawBehind {
            if (n > 0) { val t = size.height * sqrt(minOf(1f, n.toFloat() / maks)).coerceAtLeast(.12f); drawRect(x.isi, Offset(0f, size.height - t), Size(size.width, t)) }
            val g = x.tebal.toPx() * if (dipilih) 2 else 1
            drawRoundRect(if (dipilih) x.aksi else if (nanti && !x.gelap) x.abu else x.garis, Offset(g / 2, g / 2), Size(size.width - g, size.height - g), CornerRadius(5.dp.toPx()), Stroke(g, pathEffect = if (nanti) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null))
        }.semantics { selected = dipilih; contentDescription = "${d.sebut()}, ${if (n > 0) "belanja ${rupiah(n)}" else tagihan?.let { "tagihan $it" } ?: "tidak ada belanja"}" }) { T("${d.dayOfMonth}", Modifier.padding(5.dp, 2.dp).clearAndSetSemantics {}, 14.sp, 600) }
        if (tagihan != null) Box(Modifier.align(Alignment.BottomEnd).background(w.pita, RoundedCornerShape(4.dp)).padding(3.dp, 0.dp)) { T("Rp", Modifier.clearAndSetSemantics {}, 11.sp, 800, w.diPita) }
        if (soka != null) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-24).dp)) { Soka(soka, 36.dp) }
    }
}

// ---------- Catatan: semua transaksi tercetak di badan Soka
@Composable private fun LayarCatatan(b: Buku) {
    val hari = LocalDate.now(); var cari by remember { mutableStateOf("") }; var bukaCari by remember { mutableStateOf(false) }
    val daftar = remember(b, cari) { (b.tanya + b.tx).filter { cari.isBlank() || it.isi.nama.contains(cari.trim(), true) || Antrean.rincian(it.isi).contains(cari.trim(), true) || it.isi.nominal.toString().contains(cari.filter(Char::isDigit).ifEmpty { "x" }) } }
    val per = remember(daftar) { daftar.groupBy { it.isi.waktu.tanggal() }.toSortedMap(compareByDescending { it }).toList() }
    val p = b.periode(hari); val total = b.belanja(p).values.sum(); val e = rasa(b); val u = w.u; val garis = w.garis; val kontur = w.kontur; val struk = w.struk
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(38.dp, 12.dp, 38.dp, 40.dp)) {
        item { val topi = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp); Box(Modifier.fillMaxWidth().height(30.dp).background(u, topi).border(2.5.dp, garis, topi)) }
        item { Column(Modifier.kertas(garis, struk)) {
            Canvas(Modifier.fillMaxWidth().height(100.dp).padding(top = 12.dp)) { val s = size.height / 44; val dx = (size.width - 64 * s) / 2 - 28 * s
                drawContext.transform.translate(dx, -24 * s); mataSoka(e, s); pipiSoka(s, u, 35, 85); drawContext.transform.translate(-dx, 24 * s)
                val t = 3.dp.toPx(); val lt = 40.dp.toPx()
                for (k in listOf(-1, 1)) { val x0 = if (k < 0) 0f else size.width; val naik = if (e == "senang") -1 else 1; val q = androidx.compose.ui.graphics.Path().apply { moveTo(x0, lt); quadraticTo(x0 + k * 24.dp.toPx(), lt + naik * 6.dp.toPx(), x0 + k * 20.dp.toPx(), lt + naik * 38.dp.toPx()) }; drawPath(q, kontur, style = Stroke(t, cap = androidx.compose.ui.graphics.StrokeCap.Round)) } }
            T("Belanja ${p.nama()}", Modifier.fillMaxWidth(), warna = HITAM, rata = TextAlign.Center); Angka(total, 36, HITAM, Modifier.align(Alignment.CenterHorizontally))
            Kecil("${daftar.size} catatan", Modifier.fillMaxWidth().wrapContentWidth(), HITAM)
            Row(Modifier.fillMaxWidth(), Arrangement.Center) { T(if (bukaCari) "Tutup pencarian" else "Cari", Modifier.clickable { bukaCari = !bukaCari; cari = "" }.padding(12.dp), 14.sp, 800, HITAM); T("Tulis sendiri", Modifier.clickable { Nav.lembar = "tx:baru" }.padding(12.dp), 14.sp, 800, HITAM) }
        } }
        if (bukaCari) item { Box(Modifier.kertas(garis, struk).padding(horizontal = 14.dp)) { Isian("", cari, { cari = it }, contoh = "Nama, kategori, atau nominal") } }
        if (daftar.isEmpty()) item { Column(Modifier.kertas(garis, struk).padding(16.dp)) { Sobek("Hari ini", ""); T(if (cari.isEmpty()) "Badanku masih pendek. Screenshot bukti bayarmu, atau ketuk aku di bawah lalu ketik \"kopi 20 ribu\". Nanti kucetak di sini." else "Nggak ketemu.", Modifier.padding(top = 10.dp), warna = HITAM) } }
        per.forEach { (d, l) ->
            item("h$d") { Column(Modifier.kertas(garis, struk).padding(horizontal = 16.dp)) { val n = l.filter { it.isi.tanya == null }.sumOf { x -> x.isi.belanja().sumOf { it.nominal } }; Sobek(d.sebut(hari), if (n != 0L) rupiah(n) else "") } }
            items(l, { it.id }) { x -> Box(Modifier.kertas(garis, struk).padding(horizontal = 16.dp)) { Column { if (x !== l[0]) Garis(Color(0xFFCFD3DA)); BarisTx(b, x, true); if (x.isi.tanya != null) Kecil("Menunggu jawabanmu, belum dihitung", Modifier.padding(bottom = 6.dp), Color(0xFFB3001E)) } } }
        }
        item { Canvas(Modifier.fillMaxWidth().height(60.dp)) { val n = 10; val lb = size.width / n; val t = 14.dp.toPx(); val g = 2.5.dp.toPx()
            val q = androidx.compose.ui.graphics.Path().apply { moveTo(g / 2, 0f); for (i in 0 until n) { lineTo(lb * i + lb / 2, t); lineTo(lb * (i + 1) - if (i == n - 1) g / 2 else 0f, 0f) } }
            drawPath(q, struk); drawPath(q, garis, style = Stroke(g, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            val c = size.width / 2; for (k in listOf(-1, 1)) { val x = c + k * 18.dp.toPx(); drawLine(kontur, Offset(x, t), Offset(x, 48.dp.toPx()), g * 1.3f); drawLine(kontur, Offset(x, 48.dp.toPx()), Offset(x + k * 14.dp.toPx(), 48.dp.toPx()), g * 1.3f) } } }
    }
}
/** Selembar kertas dengan garis di kiri dan kanan; kertas struk tetap terang di tema gelap, hanya diredupkan sedikit. */
private fun Modifier.kertas(garis: Color, struk: Color) = fillMaxWidth().background(struk).drawBehind { val g = 2.5.dp.toPx(); drawLine(garis, Offset(g / 2, 0f), Offset(g / 2, size.height), g); drawLine(garis, Offset(size.width - g / 2, 0f), Offset(size.width - g / 2, size.height), g) }
@Composable private fun Sobek(a: String, n: String) = Row(Modifier.fillMaxWidth().drawBehind { drawLine(HITAM, Offset(-16.dp.toPx(), 12.dp.toPx()), Offset(size.width + 16.dp.toPx(), 12.dp.toPx()), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))) }.padding(top = 20.dp, bottom = 2.dp)) { T(a, Modifier.weight(1f), 14.sp, 800, HITAM); T(n, ukuran = 14.sp, tebal = 800, warna = HITAM) }

// ---------- Permintaan yang harus dijawab pemilik sekarang
@Composable private fun PermintaanMasuk() {
    val calon by Jembatan.calon.collectAsState(); val ambil by Jembatan.mintaAmbil.collectAsState()
    calon.firstOrNull()?.let { c -> Lembar({ Jembatan.tolakCalon(c) }, "kaget", "${c.nama} ingin bergabung") {
        T("Cocokkan kode ini dengan yang tampil di HP ${c.nama}. Kalau beda, tolak."); Angka2(c.kode)
        T("Setelah diterima, ${c.nama} melihat semua catatan di Buku ini."); Tombol("Kodenya sama, terima") { Jembatan.terimaCalon(c) }; Tombol("Tolak", utama = false) { Jembatan.tolakCalon(c) }
    } }
    if (ambil) Lembar({ Jembatan.jawabAmbil(false) }, "kaget", "HP lain mau jadi pemilik") {
        T("Ada HP yang memasukkan Kode pemulihanmu dan ingin menjadi pemilik Buku ini. Kalau itu bukan kamu atau orangmu, tolak, lalu ganti Kode pemulihanmu."); Tombol("Tolak") { Jembatan.jawabAmbil(false) }; Tombol("Izinkan, HP ini berhenti jadi pemilik", utama = false) { Jembatan.jawabAmbil(true) }
    }
}
@Composable fun Angka2(s: String) = T(s, Modifier.fillMaxWidth().padding(vertical = 14.dp), 38.sp, 800, rata = TextAlign.Center)

// ---------- Tur di layar asli
private class Langkah(val sorot: String, val judul: String, val isi: String)
@Composable private fun Tur(a: Utama, v: Int) {
    if (v < 0 || Hp.tur < 0) return
    val ai = Hp.pemilik && Hp.ai.isNotEmpty(); val popup = ai && Siaga.popupSiap(a)
    val l = listOfNotNull(
        Langkah("soka", "Ketuk aku buat mencatat", "Tulis \"kopi 20 ribu\", langsung kucatat. Boleh dicoba sekarang, boleh juga lanjut."),
        Langkah("amplop", "Mode Amplop", "Tiap kategori punya amplop. Uang yang menyembul itu sisa jatahnya."),
        Langkah("kalender", "Mode Kalender", "Lihat belanja per hari dan berapa yang masih aman dipakai hari ini."),
        Langkah("tab-catatan", "Semua tercetak di badanku", "Makin banyak catatan, makin panjang aku."),
        if (ai) Langkah("soka", "Aku juga bisa ditanya", "Coba \"berapa makan minggu ini?\" atau \"ubah kopi tadi jadi 25 ribu\".") else null,
        if (popup) Langkah("latihan", "Latihan screenshot", "") else null)
    val i = Hp.tur.toInt(); if (i >= l.size) { LaunchedEffect(i) { Hp.tur = -1 }; return }
    val x = l[i]
    LaunchedEffect(i) { when (x.sorot) { "amplop", "kalender" -> { Nav.tab = "utama"; Hp.mode = x.sorot }; "tab-catatan" -> Nav.tab = "catatan"; "latihan" -> { Antrean.hasilLatihan.value = ""; Antrean.latihan.value = true } } }
    fun lanjut() { Antrean.latihan.value = false; if (i == l.size - 1) { Hp.tur = -1; Nav.tab = "utama"; Hp.mode = "amplop"; Nav.kabar("Selesai! Punya catatan dari app lain? Impor CSV ada di setelan.") } else Hp.tur = i + 1L }
    if (x.sorot == "latihan") return Latihan(::lanjut)
    val r = SOROT[x.sorot] ?: return
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) { drawRect(HITAM.copy(alpha = .62f)); val g = 6.dp.toPx(); drawRoundRect(Color.Black, Offset(r.left - g, r.top - g), Size(r.width + 2 * g, r.height + 2 * g), CornerRadius(14.dp.toPx()), blendMode = BlendMode.Clear) }
        Column(Modifier.align(Alignment.Center).padding(20.dp).fillMaxWidth().background(w.kertas, RoundedCornerShape(14.dp)).border(if (w.gelap) 1.dp else 2.5.dp, w.garis, RoundedCornerShape(14.dp)).padding(16.dp)) {
            Row(Modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Soka("senang", 62.dp); Column { T(x.judul, ukuran = 19.sp, tebal = 800); T(x.isi) } }
            Kecil("${i + 1} dari ${l.size}", Modifier.padding(top = 6.dp)); Tombol(if (i == l.size - 1) "Selesai" else "Lanjut", klik = ::lanjut); Tombol("Lewati tur", utama = false) { Hp.tur = -1 }
        }
    }
}

@Composable private fun Latihan(selesai: () -> Unit) { val h by Antrean.hasilLatihan.collectAsState()
    DisposableEffect(Unit) { onDispose { Antrean.latihan.value = false } }
    Column(Modifier.fillMaxSize().background(w.alas).clickable(enabled = false) {}.systemBarsPadding().padding(20.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
        T(if (h.isEmpty()) "Screenshot halaman ini" else "Kebaca!", ukuran = 26.sp, tebal = 800); T(if (h.isEmpty()) "Lalu ketuk Catat di pop-up yang muncul. Ini struk contoh, hasilnya nggak masuk Bukumu." else "$h. Gampang, kan?")
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp).background(Color.White).border(2.dp, HITAM).padding(22.dp), Arrangement.spacedBy(8.dp)) { T("Pembayaran Berhasil", ukuran = 22.sp, tebal = 800, warna = HITAM); T("Kopi Contoh", ukuran = 18.sp, warna = HITAM); T("Tunai, ${LocalDate.now().pendek()}, 09.15", warna = HITAM); T("Es kopi susu   Rp22.000", warna = HITAM); T("Biaya layanan   Rp1.500", warna = HITAM); T("Total   Rp23.500", ukuran = 24.sp, tebal = 800, warna = HITAM) }
        Tombol(if (h.isEmpty()) "Lewati" else "Selesai", utama = h.isNotEmpty(), klik = selesai)
    }
}

const val HALAMAN_RILIS = "https://github.com/hilmifuadi/money-tracker/releases"
fun lebihBaru(a: String, b: String): Boolean { 
    fun p(s: String) = s.split(Regex("\\D+")).filter { it.isNotEmpty() }.map { it.toInt() }
    val x = p(a); val y = p(b)
    for (i in 0 until maxOf(x.size, y.size)) { val d = (x.getOrNull(i) ?: 0) - (y.getOrNull(i) ?: 0); if (d != 0) return d > 0 }
    return false
}
