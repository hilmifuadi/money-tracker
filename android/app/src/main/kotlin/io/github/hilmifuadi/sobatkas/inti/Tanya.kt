package io.github.hilmifuadi.sobatkas.inti

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pertanyaan yang sudah dipahami. Angkanya selalu dihitung app dari catatan di HP. */
data class Pertanyaan(val ukuran: String, val kategori: String? = null, val akun: String? = null, val nama: String = "", val dari: LocalDate? = null, val sampai: LocalDate? = null)

private val TGL = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id"))
fun LocalDate.pendek(): String = format(TGL)

/** "berapa makan minggu ini", "sisa saldo bca berapa?". Null bila bukan pertanyaan sederhana. */
fun bacaPertanyaan(b: Buku, kalimat: String, hari: LocalDate): Pertanyaan? {
    val s = kalimat.lowercase()
    if (!Regex("""\bberapa\b|\btotal\b|\?$""").containsMatchIn(s.trim())) return null
    // "total belanja" berarti semua pengeluaran, bukan kategori Belanja, kecuali kategorinya disebut.
    val umum = !Regex("kategori|jatah|anggaran").containsMatchIn(s)
    val kat = b.kategori.firstOrNull { !(umum && it.isi.nama.equals("belanja", true)) && Regex("\\b" + Regex.escape(it.isi.nama.lowercase()) + "\\b").containsMatchIn(s) }?.id
    val akun = b.akun.firstOrNull { Regex("\\b" + Regex.escape(it.isi.nama.lowercase()) + "\\b").containsMatchIn(s) }?.id
    val p = b.periode(hari)
    val (dari, sampai) = when {
        "hari ini" in s -> hari to hari
        "kemarin" in s -> hari.minusDays(1) to hari.minusDays(1)
        "minggu ini" in s -> hari.minusDays(hari.dayOfWeek.value - 1L) to hari
        "bulan lalu" in s -> b.periode(p.awal.minusDays(1)).let { it.awal to it.akhir }
        else -> p.awal to p.akhir
    }
    val ukuran = when {
        "sisa" in s && ("anggaran" in s || "jatah" in s || kat != null) -> "sisa_anggaran"
        "bebas" in s -> "uang_bebas"
        "saldo" in s || (akun != null && ("uang" in s || "sisa" in s)) -> "saldo"
        "tagihan" in s -> "tagihan"
        "masuk" in s || "pemasukan" in s || "gaji" in s -> "pemasukan"
        kat != null || Regex("belanja|pengeluaran|keluar|habis|abis|jajan").containsMatchIn(s) -> "belanja"
        else -> return null
    }
    return Pertanyaan(ukuran, kat, akun, "", dari, sampai)
}

fun jawab(b: Buku, q: Pertanyaan, hari: LocalDate): String {
    val p = b.periode(hari)
    val dari = q.dari ?: p.awal; val sampai = maxOf(q.sampai ?: p.akhir, dari)
    val kapan = when { dari == hari && sampai == hari -> "Hari ini"; dari == p.awal && sampai == p.akhir -> "Periode ini"; dari == sampai -> dari.pendek(); else -> "${dari.pendek()} sampai ${sampai.pendek()}" }
    fun cocok(t: Transaksi) = t.waktu.tanggal() in dari..sampai && (q.akun == null || t.akun == q.akun) && (q.nama.isBlank() || t.nama.contains(q.nama.trim(), true))
    return when (q.ukuran) {
        "saldo" -> if (q.akun != null) "Saldo ${b.namaAkun(q.akun)} ${rupiah(b.saldo[q.akun] ?: 0)}." else "Total saldomu ${rupiah(b.totalSaldo)}."
        "uang_bebas" -> "Uang bebasmu ${rupiah(b.uangBebas)}" + if (b.rencana.tabungan > 0) ", di luar tabungan ${rupiah(b.rencana.tabungan)}." else "."
        "tagihan" -> b.tagihan.takeIf { it.isNotEmpty() }?.let { l -> "Tagihan berikutnya ${l[0].isi.nama}, ${rupiah(l[0].isi.nominal)}, ${LocalDate.ofEpochDay(l[0].isi.jatuh).pendek()}. Totalnya ada ${l.size}." } ?: "Belum ada tagihan yang dicatat."
        "pemasukan" -> "$kapan, uang masuk ${rupiah(b.tx.sumOf { (_, t) -> if (t.jenis == Jenis.MASUK && cocok(t)) t.nominal else 0L })}."
        "sisa_anggaran" -> if (q.kategori != null) {
            val j = b.jatah(p)[q.kategori]; val n = b.belanja(p)[q.kategori] ?: 0
            if (j == null) "${b.namaKategori(q.kategori)} belum punya jatah. Terpakai ${rupiah(n)}." else if (n > j) "Jatah ${b.namaKategori(q.kategori)} sudah lewat ${rupiah(n - j)}." else "Jatah ${b.namaKategori(q.kategori)} sisa ${rupiah(j - n)} dari ${rupiah(j)}."
        } else b.sisaAnggaran(p)?.let { "Sisa anggaran periode ini ${rupiah(it)}." } ?: "Anggarannya belum diatur."
        else -> {
            val n = b.tx.sumOf { (_, t) -> if (cocok(t)) t.belanja().sumOf { g -> if (q.kategori == null || g.kategori == q.kategori) g.nominal else 0L } else 0L }
            "$kapan, ${listOfNotNull("belanja", q.kategori?.let(b::namaKategori), q.nama.trim().ifEmpty { null }).joinToString(" ")} ${rupiah(n)}."
        }
    }
}
