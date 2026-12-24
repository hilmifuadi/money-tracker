package io.github.hilmifuadi.sobatkas.inti

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun bacaCsv(teks: String): List<List<String>> {
    val s = teks.removePrefix("\uFEFF")
    val kepala = s.lineSequence().firstOrNull { it.isNotBlank() } ?: return emptyList()
    val pisah = listOf(';', '\t', ',').maxBy { c -> kepala.count { it == c } }
    val baris = ArrayList<List<String>>(); var kini = ArrayList<String>(); val b = StringBuilder(); var kutip = false; var i = 0
    fun kolom() { kini.add(b.toString().trim()); b.clear() }
    fun akhir() { kolom(); if (kini.any { it.isNotEmpty() }) baris.add(kini); kini = ArrayList() }
    while (i < s.length) {
        val c = s[i]
        when {
            kutip && c == '"' && s.getOrNull(i + 1) == '"' -> { b.append('"'); i++ }
            c == '"' -> kutip = !kutip
            kutip -> b.append(c)
            c == pisah -> kolom()
            c == '\n' -> akhir()
            c != '\r' -> b.append(c)
        }
        i++
    }
    akhir()
    return baris
}

/** Rumus Excel dimatikan: sel yang diawali = + - @ diberi tanda kutip tunggal. */
private fun sel(s: String) = (if (s.isNotEmpty() && s[0] in "=+-@\t\r" && s.toDoubleOrNull() == null) "'$s" else s).let { if (it.any { c -> c in ";\"\n" }) "\"" + it.replace("\"", "\"\"") + "\"" else it }

fun tulisCsv(b: Buku, dari: LocalDate, sampai: LocalDate, siapa: (String) -> String): String = buildString {
    append("\uFEFFTanggal;Jam;Jenis;Nama;Kategori;Nominal;Akun;Ke akun;Dicatat oleh;Nomor referensi\r\n")
    for ((_, t) in b.tx.asReversed()) {
        val z = java.time.Instant.ofEpochMilli(t.waktu).atZone(ZONA)
        if (z.toLocalDate() < dari || z.toLocalDate() > sampai) continue
        val jenis = when (t.jenis) { Jenis.KELUAR -> "Pengeluaran"; Jenis.MASUK -> "Pemasukan"; Jenis.PINDAH -> "Transfer"; Jenis.KEMBALI -> "Uang kembali"; Jenis.SESUAI -> "Penyesuaian" }
        for (g in t.bagian.ifEmpty { listOf(Bagian("", t.nominal)) })
            append(listOf(z.toLocalDate().toString(), z.toLocalTime().withSecond(0).withNano(0).toString(), jenis, t.nama, if (g.kategori.isEmpty()) "" else b.namaKategori(g.kategori), g.nominal.toString(),
                if (t.akun.isEmpty()) "" else b.namaAkun(t.akun), t.ke?.let(b::namaAkun) ?: "", siapa(t.siapa), t.ref).joinToString(";", transform = ::sel)).append("\r\n")
    }
}

private val TANGGAL = listOf("yyyy-M-d", "d/M/yyyy", "d-M-yyyy", "d.M.yyyy", "yyyy/M/d", "d MMM yyyy", "d MMMM yyyy", "M/d/yyyy").flatMap { p -> listOf(Locale.forLanguageTag("id"), Locale.ENGLISH).map { DateTimeFormatter.ofPattern(p, it) } }
fun bacaTanggal(s: String): LocalDate? { val t = s.trim().substringBefore('T').replace(Regex("""[ ,]+\d{1,2}[:.]\d{2}.*$"""), ""); return TANGGAL.firstNotNullOfOrNull { f -> runCatching { LocalDate.parse(t, f) }.getOrNull() } }

/** Nominal dari CSV; tanda minus atau kurung berarti keluar. "1.500.000,00" dan "1,500,000.00" sama-sama dipahami. */
fun nominalCsv(s: String): Long? {
    val t = s.trim(); val minus = '-' in t || t.startsWith("(")
    var a = t.filter { it.isDigit() || it == '.' || it == ',' }
    Regex("""[.,]\d{1,2}$""").find(a)?.let { a = a.removeRange(it.range) }
    return a.filter(Char::isDigit).toLongOrNull()?.takeIf { it > 0 }?.let { if (minus) -it else it }
}

/** Nomor kolom untuk tiap isian; -1 berarti tidak ada. */
data class Kolom(val tanggal: Int, val nominal: Int, val nama: Int = -1, val kategori: Int = -1, val akun: Int = -1, val jenis: Int = -1)

fun tebakKolom(h: List<String>): Kolom {
    fun c(r: String) = h.indexOfFirst { Regex(r, RegexOption.IGNORE_CASE).containsMatchIn(it) }
    return Kolom(c("tanggal|date|tgl|waktu"), c("nominal|jumlah|amount|total|nilai"), c("nama|catatan|note|keterangan|desc|merchant|judul"), c("kategori|category"), c("^akun|account|dompet|wallet"), c("jenis|tipe|type"))
}

class HasilImpor(val rekam: List<Rekam>, val lewatBaru: Int, val lewatRusak: Int, val sudahAda: Int)

/** Semua hasilnya Catatan lama: masuk laporan, tidak mengubah saldo. */
fun impor(b: Buku, baris: List<List<String>>, k: Kolom, kategori: Map<String, String>, akunUtama: String, mulai: LocalDate, siapa: String, kini: Long, batch: String): HasilImpor {
    var baru = 0; var rusak = 0; var ada = 0
    val kembar = HashMap<String, Int>()
    val hasil = baris.mapNotNull { r ->
        fun s(i: Int) = r.getOrNull(i).orEmpty()
        val t = bacaTanggal(s(k.tanggal)); val n = nominalCsv(s(k.nominal))
        if (t == null || n == null) { rusak++; return@mapNotNull null }
        if (t >= mulai) { baru++; return@mapNotNull null }
        val kunci = r.joinToString("|"); val ke = kembar.merge(kunci, 1, Int::plus)
        val id = "csv:" + sha256("$kunci|$ke").copyOf(16).hex()
        if (b.rekam[id]?.hapus == null && id in b.rekam) { ada++; return@mapNotNull null }
        val jenisTeks = s(k.jenis).lowercase()
        val masuk = if (k.jenis >= 0) Regex("masuk|income|pendapatan|credit").containsMatchIn(jenisTeks) else false
        val a = b.akun.firstOrNull { it.isi.nama.equals(s(k.akun), true) }?.id ?: akunUtama
        val nominal = kotlin.math.abs(n)
        Rekam(id, Transaksi(if (masuk) Jenis.MASUK else Jenis.KELUAR, nominal, t.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            s(k.nama).take(80).ifEmpty { s(k.kategori).ifEmpty { "Catatan lama" } }, a, bagian = if (masuk) emptyList() else listOf(Bagian(kategori[s(k.kategori)] ?: KAT_LAIN, nominal)), siapa = siapa, lama = true, impor = batch), kini, siapa)
    }
    return HasilImpor(hasil, baru, rusak, ada)
}
