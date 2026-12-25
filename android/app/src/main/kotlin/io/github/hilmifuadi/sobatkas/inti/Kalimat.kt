package io.github.hilmifuadi.sobatkas.inti

import kotlin.math.abs
import kotlin.math.roundToLong

fun rupiah(n: Long): String = (if (n < 0) "-Rp" else "Rp") + abs(n).toString().reversed().chunked(3).joinToString(".").reversed()

private val NOMINAL = Regex("""(?<![\w.,])(?:rp\.?\s*)?(\d+(?:[.,]\d+)*)\s*(ribu|rb|k|juta|jt)?(?![\w])""")

/** "1,5 jt", "20rb", "Rp1.250.000". Null bila bukan nominal yang masuk akal. */
fun bacaNominal(s: String): Long? = NOMINAL.find(s.lowercase())?.let(::nilai)

private fun nilai(m: MatchResult): Long? {
    val (angka, satuan) = m.destructured
    val ribuan = Regex("""\d{1,3}([.,]\d{3})+""").matches(angka)
    val n = if (satuan.isEmpty() || ribuan) angka.filter(Char::isDigit).toDoubleOrNull() else angka.replace(',', '.').toDoubleOrNull()
    val kali = when (satuan) { "ribu", "rb", "k" -> 1e3; "juta", "jt" -> 1e6; else -> 1.0 }
    return n?.let { (it * kali).roundToLong() }?.takeIf { it in 1..999_999_999_999 }
}

private val TEBAKAN = listOf(
    "Transportasi" to "parkir|bensin|pertalite|pertamax|ojek|gojek|grab|tol|kereta|krl|bus|angkot|taksi",
    "Pulsa & internet" to "pulsa|kuota|paket data|internet|wifi",
    "Rumah" to "listrik|token|pdam|sewa|kontrakan|kos|sampah|galon|gas|laundry",
    "Kesehatan" to "obat|apotek|dokter|vitamin|klinik|rumah sakit",
    "Pendidikan" to "buku|sekolah|spp|kursus|les|kuliah",
    "Hiburan" to "film|nonton|bioskop|game|musik|spotify|netflix",
    "Ibadah & donasi" to "zakat|sedekah|infak|donasi|persembahan",
    "Belanja" to "baju|celana|sabun|swalayan|minimarket|sepatu|sampo|supermarket",
    "Makan" to "kopi|makan|nasi|bakso|ayam|mi|mie|sayur|pasar|jajan|minum|roti|martabak|sate|soto|es|teh|warteg|warung|restoran|kafe|sarapan",
).map { (k, r) -> idKategori(k) to Regex("\\b($r)\\b") }

fun tebakKategori(b: Buku, nama: String): String =
    (b.rekam[kunciToko(nama)]?.takeIf { it.hapus == null }?.isi as? Toko)?.kategori?.takeIf { it in b.rekam }
        ?: TEBAKAN.firstOrNull { it.second.containsMatchIn(nama.lowercase()) }?.first?.takeIf { it in b.rekam }
        ?: KAT_LAIN

/**
 * Membaca kalimat sederhana tanpa AI: "kopi 20 ribu, parkir 5rb bca", "gaji 7,5 jt", "topup 100rb dari BCA ke GoPay".
 * Null bila kalimatnya bukan catatan sederhana; saat itu AI yang memahaminya.
 */
fun bacaKalimat(b: Buku, kalimat: String, kini: Long, siapa: String): List<Transaksi>? {
    val s = kalimat.trim()
    if (s.isEmpty() || s.endsWith("?") || Regex("""\b(berapa|ubah|ganti|hapus|batalkan|anggaran|jatah|tagihan|tabung\w*|nabung|sisa|saldo|kemarin|lusa|tadi malam|minggu|bulan|hari|tanggal|tgl|sampai|sampe|mau|pengin|pengen|ingin|rencana\w*|besok|nanti|kalau|kalo|belum|jangan|nggak|enggak|gak|ga|tidak|bisa|boleh|kenapa|patungan|refund|kembali|kali|x|@)\b""").containsMatchIn(s.lowercase())) return null
    val akun = b.akun.filter { !it.isi.sembunyi }.sortedByDescending { it.isi.nama.length }
    val tunai = akun.firstOrNull { it.isi.nama.equals("Tunai", true) } ?: akun.singleOrNull()
    return s.split(Regex(""",(?!\d)|;|\n|\s+dan\s+""")).filter { it.isNotBlank() }.map { p ->
        val kecil = p.lowercase()
        val angka = NOMINAL.findAll(kecil).toList()
        val n = angka.singleOrNull()?.let(::nilai) ?: return null
        var sisa = kecil.removeRange(angka[0].range)
        val kena = akun.mapNotNull { a ->
            Regex("(?<!\\w)" + Regex.escape(a.isi.nama.lowercase()) + "(?!\\w)").find(sisa)?.let { m -> val di = m.range.first; sisa = sisa.replaceRange(m.range, " ".repeat(m.value.length)); di to a }
        }.sortedBy { it.first }.map { it.second }
        val pindah = Regex("""\b(pindah\w*|transfer|top\s?up|isi|tarik)\b""").containsMatchIn(kecil)
        if (kena.size > 2 || (kena.size == 2) != pindah) return null
        if (pindah) return@map Transaksi(Jenis.PINDAH, n, kini, "Pindah akun", kena[0].id, kena[1].id, siapa = siapa)
        val a = kena.firstOrNull() ?: tunai ?: return null
        val nama = sisa.replace(Regex("""\b(tunai|rp|beli|bayar|pakai|dari|di|ke|seharga)\b"""), " ").replace(Regex("\\s+"), " ").trim().ifEmpty { "Tanpa nama" }.replaceFirstChar(Char::uppercase)
        if (Regex("""\b(gaji|bonus|terima|dapat|thr|honor)\b""").containsMatchIn(kecil)) Transaksi(Jenis.MASUK, n, kini, nama, a.id, siapa = siapa)
        else Transaksi(Jenis.KELUAR, n, kini, nama, a.id, bagian = listOf(Bagian(tebakKategori(b, nama), n)), siapa = siapa)
    }.takeIf { it.isNotEmpty() }
}
