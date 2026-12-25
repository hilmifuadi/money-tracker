package io.github.hilmifuadi.sobatkas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.Hp
import io.github.hilmifuadi.sobatkas.Nav
import io.github.hilmifuadi.sobatkas.inti.*
import java.time.LocalDate

@Composable private fun Layar(judul: String, isi: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 12.dp, 16.dp, 28.dp)) { T(judul, ukuran = 26.sp, tebal = 800, m = Modifier.padding(bottom = 10.dp)); isi() }

// ---------- Tab Tagihan: potongan karcis yang disobek saat dibayar
@Composable fun LayarTagihan(b: Buku) = Layar("Tagihan") {
    val hari = LocalDate.now(); val p = b.periode(hari)
    val belum = b.tagihan.filter { LocalDate.ofEpochDay(it.isi.jatuh) <= p.akhir }
    if (b.tagihan.isNotEmpty()) { T("Belum dibayar sampai ${p.akhir.pendek()}"); Angka(belum.sumOf { it.isi.nominal }); Spacer(Modifier.height(16.dp)) }
    if (Hp.pemilik) b.calonTagihan()?.let { (id, t) -> Kartu(warna = w.muda) { T("${t.nama} muncul tiap bulan", tebal = 800); T("Sekitar ${rupiah(t.nominal)}. Mau kuingatkan sebelum jatuh tempo?"); Pilihan { Pil("Jadikan tagihan", true) { Nav.lembar = "tagihan:dari:$id" } } } }
    b.tagihan.forEach { (id, t) -> val j = LocalDate.ofEpochDay(t.jatuh); val n = t.jatuh - hari.toEpochDay(); val telat = n < 0; val r = RoundedCornerShape(10.dp); val ink = w.garis
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).height(IntrinsicSize.Min).clip(r).background(w.kertas).border(w.tebal, w.garis, r).clickable { Nav.lembar = "bayar:$id" }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(74.dp).fillMaxHeight().background(if (telat) w.merah else w.isi).padding(vertical = 14.dp), Arrangement.Center, Alignment.CenterHorizontally) { val c = if (telat) w.kertas else w.ink; T("${j.dayOfMonth}", ukuran = 26.sp, tebal = 800, warna = c); T(j.pendek().substringAfter(' '), ukuran = 13.sp, tebal = 600, warna = c) }
            Box(Modifier.width(2.dp).fillMaxHeight().drawBehind { var y = 4f; while (y < size.height) { drawRect(ink, Offset(0f, y), Size(size.width, 10f)); y += 18f } })
            Column(Modifier.weight(1f).padding(12.dp)) { T(t.nama, ukuran = 17.sp, tebal = 800); Kecil(listOf(if (telat) "Lewat ${-n} hari" else if (n == 0L) "Jatuh tempo hari ini" else "$n hari lagi", when (t.ulang) { Ulang.MINGGUAN -> "mingguan"; Ulang.BULANAN -> "bulanan"; Ulang.TAHUNAN -> "tahunan" }).joinToString(", "), warna = if (telat) w.merah else w.abu) }
            T(rupiah(t.nominal), Modifier.padding(end = 14.dp), tebal = 800)
        }
    }
    if (b.tagihan.isEmpty()) Kartu { Row(verticalAlignment = Alignment.CenterVertically) { Soka("biasa", 70.dp); Column(Modifier.padding(start = 12.dp)) { T("Belum ada tagihan", ukuran = 18.sp, tebal = 800); T(if (Hp.pemilik) "Tulis listrik, internet, atau langganan. Kuingatkan 3 hari sebelumnya dan di harinya." else "Pemilik Buku yang mengatur tagihan.") } } }
    if (Hp.pemilik) Tombol("Tambah tagihan", utama = b.tagihan.isEmpty()) { Nav.lembar = "tagihan:baru" }
}

// ---------- Tab Laporan
@Composable fun LayarLaporan(b: Buku) = Layar("Laporan") {
    val hari = LocalDate.now(); var mundur by remember { mutableIntStateOf(0) }
    val p = remember(b, mundur) { var x = b.periode(hari); repeat(mundur) { x = b.periode(x.awal.minusDays(1)) }; x }; val lalu = b.periode(p.awal.minusDays(1))
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Ikon("kiri", "Periode sebelumnya") { mundur++ }; T(p.nama().replaceFirstChar(Char::uppercase) + if (p.awal.year != hari.year) " ${p.awal.year}" else "", Modifier.weight(1f), 18.sp, 800, rata = TextAlign.Center); if (mundur > 0) Ikon("kanan", "Periode berikutnya") { mundur-- } else Spacer(Modifier.width(48.dp)) }
    val pakai = b.belanja(p); val total = pakai.values.sum(); val totalLalu = b.belanja(lalu).values.sum(); val masuk = b.tx.sumOf { (_, t) -> if (t.jenis == Jenis.MASUK && t.waktu.tanggal() in p) t.nominal else 0L }
    T("Belanja"); Angka(total)
    if (totalLalu > 0) { val d = total - totalLalu; Kecil(if (d == 0L) "Sama dengan periode sebelumnya." else "${rupiah(kotlin.math.abs(d))} lebih ${if (d > 0) "banyak" else "sedikit"} dari ${lalu.nama()}" + if (mundur == 0) " (satu periode penuh)." else ".") }
    Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp)) { for ((s, n) in listOf("Uang masuk" to masuk, "Selisih" to masuk - total)) Column(Modifier.weight(1f).background(w.kertas, RoundedCornerShape(10.dp)).border(w.tebal, w.garis, RoundedCornerShape(10.dp)).padding(12.dp, 10.dp)) { T(s, ukuran = 13.sp); Angka(n, 20, if (n < 0) w.merah else w.ink) } }

    if (total > 0) {
        Judul("Per hari", Modifier.padding(top = 12.dp)); val per = b.perHari(p); val maks = per.values.max().coerceAtLeast(1); val n = (p.akhir.toEpochDay() - p.awal.toEpochDay()).toInt() + 1
        val (tgl, besar) = per.maxBy { it.value }; val isi = w.u; val ink = if (w.gelap) w.u else w.ink; val dasar = w.garis; val tipis = w.tipis
        Box(Modifier.fillMaxWidth().height(110.dp).drawBehind { val l = size.width / n; for (i in 0 until n) { val x = (per[p.awal.plusDays(i.toLong())] ?: 0).coerceAtLeast(0); val t = size.height * x / maks; if (x > 0) { drawRect(ink, Offset(l * i + 1, size.height - t), Size(l - 2, t)); if (t > 8 && l > 8) drawRect(isi, Offset(l * i + 4, size.height - t + 3), Size(l - 8, t - 3)) } }; drawRect(if (per.isEmpty()) tipis else dasar, Offset(0f, size.height - 4), Size(size.width, 4f)) }.semantics { contentDescription = "Belanja per hari, terbesar ${tgl.sebut()} ${rupiah(besar)}" })
        Row { Kecil(p.awal.pendek(), Modifier.weight(1f)); Kecil(p.akhir.pendek()) }; T("Terbesar ${tgl.sebut(hari)}, ${rupiah(besar)}.", Modifier.padding(top = 4.dp))

        Judul("Per kategori", Modifier.padding(top = 12.dp)); val pl = b.belanja(lalu); val atas = pakai.values.max().coerceAtLeast(1)
        var buka by remember(p) { mutableStateOf<String?>(null) }
        pakai.toList().filter { it.second != 0L }.sortedByDescending { it.second }.forEach { (k, x) -> Batang(b.namaKategori(k), rupiah(x), x.toFloat() / atas) { buka = if (buka == k) null else k }
            if (buka == k) { pl[k]?.let { Kecil("${lalu.nama().replaceFirstChar(Char::uppercase)}: ${rupiah(it)}") }; b.tx.filter { t -> t.isi.waktu.tanggal() in p && t.isi.belanja().any { it.kategori == k } }.take(10).forEach { BarisTx(b, it) } } }

        Judul("Paling sering dan paling besar", Modifier.padding(top = 12.dp))
        b.tx.filter { it.isi.waktu.tanggal() in p && it.isi.jenis == Jenis.KELUAR && it.isi.bagian.none { g -> g.kategori == BELUM } }.groupBy { kunciToko(it.isi.nama) }.values.map { g -> Triple(g[0].isi.nama, g.size, g.sumOf { it.isi.nominal }) }.sortedByDescending { it.third }.take(5).forEachIndexed { i, (s, x, n2) -> if (i > 0) Garis(); Baris(s, rupiah(n2), "$x kali") }
        if (b.anggaran(p) != null) { Judul("Anggaran", Modifier.padding(top = 12.dp)); BatangJatah(b, p) }
    } else Kartu(Modifier.padding(top = 16.dp)) { T("Belum ada belanja di periode ini.", tebal = 600) }
    if (Hp.pemilik) Tombol("Atur anggaran", utama = false) { Nav.ke("anggaran") }
}
