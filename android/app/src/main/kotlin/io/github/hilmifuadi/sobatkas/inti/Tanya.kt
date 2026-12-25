package io.github.hilmifuadi.sobatkas.inti

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pertanyaan yang sudah dipahami. Angkanya selalu dihitung app dari catatan di HP. */
data class Pertanyaan(val ukuran: String, val kategori: String? = null, val akun: String? = null, val nama: String = "", val dari: LocalDate? = null, val sampai: LocalDate? = null)

private val TGL = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id"))
fun LocalDate.pendek(): String = format(TGL)

private val SINGKATAN = mapOf("brp" to "berapa", "brapa" to "berapa", "yg" to "yang", "tgl" to "tanggal", "sampe" to "sampai", "smp" to "sampai", "sd" to "sampai", "s/d" to "sampai", "hingga" to "sampai", "hr" to "hari", "perhari" to "per hari", "/hari" to "per hari",
    "bln" to "bulan", "mgg" to "minggu", "kmrn" to "kemarin", "kemaren" to "kemarin", "budget" to "jatah", "anggaran" to "jatah", "duit" to "uang", "abis" to "habis", "pake" to "pakai", "dipake" to "dipakai", "kepake" to "terpakai", "kepakai" to "terpakai", "pengeluaranku" to "pengeluaran")
private val BULAN = listOf("jan", "feb", "mar", "apr", "mei", "jun", "jul", "agu", "sep", "okt", "nov", "des")
private const val HARI_BULAN = """(\d{1,2})(?: (jan|feb|mar|apr|mei|jun|jul|agu|sep|okt|nov|des)[a-z]*)?"""
/** Sebutan sehari-hari untuk kategori bawaan. Bagian dari nama kategori ("internet") dikenali sendiri. */
private val SEBUTAN = mapOf(idKategori("Makan") to "makanan", idKategori("Transportasi") to "transport|ongkos|transpor", idKategori("Biaya admin") to "admin", idKategori("Lainnya") to "lain-lain")
/** Kata yang tidak mengubah arti pertanyaan. Kata yang mengubah arti (kenapa, rata-rata, setelah) sengaja tidak ada di sini. */
private val PENGISI = Regex("""\b(berapa|total|jumlah|semua|seluruh|sih|ya|dong|deh|nih|aku|saya|gue|gw|kita|untuk|buat|di|ke|dari|yang|itu|ada|udah|sudah|telah|rp|rupiah|uang|kategori|akun|rekening|sekarang|saat ini|tolong|coba|cek|lihat|soka|masih|punya|bayar|tinggal|lagi)\b""")

private fun rapikan(s: String) = s.lowercase().replace("/hari", " /hari").replace(Regex("[?!.,]"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { SINGKATAN[it] ?: it }
    .replace(Regex("""\b(saldo|jatah|tagihan|uang|sisa|belanja|pengeluaran|pemasukan|gaji|total)(ku|nya|mu)\b"""), "$1")

fun sepertiTanya(s: String) = s.trim().endsWith("?") || Regex("""\b(berapa|total|jumlah|sisa|saldo|kalau|kalo)\b""").containsMatchIn(rapikan(s))

/** Tanggal terdekat dengan angka itu, mulai dari `hari`, maju atau mundur. */
private fun cariTanggal(hari: LocalDate, m: Pair<String, String>, maju: Boolean): LocalDate? {
    val bulan = BULAN.indexOf(m.second) + 1
    return generateSequence(hari) { it.plusDays(if (maju) 1 else -1) }.take(366).firstOrNull { it.dayOfMonth == m.first.toInt() && (bulan == 0 || it.monthValue == bulan) }
}

/**
 * "berapa makan minggu ini", "uang makan per hari sampai tgl 25". Tiap kata yang dipahami dicoret;
 * kalau ada yang tersisa, hasilnya null supaya AI yang menjawab, bukan ditebak.
 */
fun bacaPertanyaan(b: Buku, kalimat: String, hari: LocalDate): Pertanyaan? {
    var s = rapikan(kalimat)
    if (!kalimat.trim().endsWith("?") && !Regex("""\b(berapa|total|jumlah|sisa|saldo)\b""").containsMatchIn(s)) return null
    fun ambil(r: String): MatchResult? = Regex("(?<![\\w-])(?:$r)(?![\\w-])").find(s)?.also { s = s.replaceRange(it.range, " ").replace(Regex("\\s+"), " ") }
    fun ada(r: String): Boolean { var kena = false; while (ambil(r) != null) kena = true; return kena }
    val p = b.periode(hari)

    // "total belanja" berarti semua pengeluaran, bukan kategori Belanja, kecuali kategorinya disebut.
    val umum = !Regex("kategori|jatah").containsMatchIn(s)
    val akun = b.akun.sortedByDescending { it.isi.nama.length }.firstOrNull { ambil(Regex.escape(it.isi.nama.lowercase())) != null }?.id
    val kat = b.kategori.filter { !(umum && it.isi.nama.equals("belanja", true)) }.sortedByDescending { it.isi.nama.length }.firstOrNull { (id, k) ->
        val nama = k.nama.lowercase()
        (listOf(nama) + nama.split(Regex("\\s*[&/,]\\s*")).filter { it.length > 2 }).any { ambil(Regex.escape(it)) != null } || SEBUTAN[id]?.let { ambil(it) } != null
    }?.id

    var dari: LocalDate? = null; var sampai: LocalDate? = null
    ambil("sampai (?:hari ini|sekarang)")
    val rentang = ambil("tanggal $HARI_BULAN sampai (?:tanggal )?$HARI_BULAN")?.groupValues
    val batas = ambil("sampai (?:tanggal )?$HARI_BULAN")?.groupValues?.let { it[1] to it[2] }
    val satu = ambil("tanggal $HARI_BULAN")?.groupValues?.let { it[1] to it[2] }
    val depan = ambil("""(?:sampai |untuk )?(\d{1,2}) hari (?:ke depan|lagi)""")?.let { hari.plusDays(it.groupValues[1].toLong() - 1) }
        ?: ambil("sampai akhir bulan")?.let { hari.withDayOfMonth(hari.lengthOfMonth()) } ?: ambil("sampai akhir periode")?.let { p.akhir }
    val harian = ada("per hari|sehari|tiap hari|setiap hari|harian|aman")
    val senin = hari.minusDays(hari.dayOfWeek.value - 1L)
    val hariIni = ada("hari ini")
    when {
        rentang != null -> { val akhir = cariTanggal(hari, rentang[3] to rentang[4], false) ?: return null; dari = cariTanggal(akhir, rentang[1] to rentang[2], false) ?: return null; sampai = akhir }
        hariIni -> { dari = hari; sampai = hari }
        else -> ambil("""(\d{1,3}) hari terakhir""")?.let { dari = hari.minusDays(maxOf(it.groupValues[1].toLong(), 1) - 1); sampai = hari }
            ?: ambil("minggu (?:lalu|kemarin)")?.let { dari = senin.minusDays(7); sampai = senin.minusDays(1) }
            ?: ambil("(?:bulan|periode) (?:lalu|kemarin)")?.let { val l = b.periode(p.awal.minusDays(1)); dari = l.awal; sampai = l.akhir }
            ?: ambil("minggu ini")?.let { dari = senin; sampai = hari }
            ?: ambil("kemarin")?.let { dari = hari.minusDays(1); sampai = dari }
            ?: ambil("(?:bulan|periode) ini")
    }
    val waktu = dari != null

    val kali = ada("kali"); val boleh = ada("bisa|boleh"); val jatah = ada("jatah"); val sisa = ada("sisa"); val uang = "uang" in s
    val soal = listOf("tagihan" to ada("tagihan"), "pemasukan" to ada("masuk|pemasukan"), "uang_bebas" to ada("bebas"), "saldo" to ada("saldo")).filter { it.second }.map { it.first }
    val belanja = ada("belanja|pengeluaran|keluar|habis|jajan|pakai|dipakai|terpakai|digunakan|dihabiskan|dibelanjakan|beli")
    val punyaTotal = Regex("""\b(total|punya)\b""").containsMatchIn(s)
    // Sisanya boleh nama yang memang ada di catatan: "berapa superindo bulan ini", "tagihan listrik".
    val nama = s.replace(PENGISI, " ").replace(Regex("\\s+"), " ").trim()
    val pola = Regex("(?<!\\w)" + Regex.escape(nama) + "(?!\\w)")
    val senama = if (nama.length < 3) emptyList() else b.tx.filter { pola.containsMatchIn(it.isi.nama.lowercase()) }.map { it.isi.jenis }
    if (nama.isNotEmpty() && senama.isEmpty() && (nama.length < 3 || b.tagihan.none { pola.containsMatchIn(it.isi.nama.lowercase()) })) return null

    val ukuran = when {
        soal.size > 1 || (kali && (soal.isNotEmpty() || sisa || jatah || harian || boleh)) -> return null
        harian || boleh || (sisa && hariIni && soal.isEmpty()) -> if (soal.isEmpty()) "per_hari" else return null
        soal.isNotEmpty() -> soal[0]
        jatah || (sisa && (kat != null || belanja)) -> "sisa_anggaran"
        uang && (akun != null || sisa || punyaTotal) && kat == null && !belanja -> "saldo"
        kali -> "kali"
        kat == null && !belanja && senama.isNotEmpty() && senama.all { it == Jenis.MASUK } -> "pemasukan" // "berapa gaji bulan ini"
        kat != null || belanja || nama.isNotEmpty() -> "belanja"
        else -> return null
    }
    when (ukuran) {
        "per_hari" -> { if (akun != null || nama.isNotEmpty() || rentang != null || (waktu && !hariIni)) return null; dari = null; sampai = (batas ?: satu)?.let { cariTanggal(hari, it, true) ?: return null } ?: depan }
        "tagihan" -> { if (satu != null || (waktu && !hariIni)) return null; dari = null; sampai = batas?.let { cariTanggal(hari, it, true) ?: return null } ?: depan ?: hari.takeIf { hariIni } }
        "sisa_anggaran", "saldo", "uang_bebas" -> if (nama.isNotEmpty() || batas != null || satu != null || depan != null || (waktu && !hariIni) || (akun != null && ukuran != "saldo") || (kat != null && ukuran != "sisa_anggaran")) return null
        else -> {
            if (depan != null || (ukuran == "pemasukan" && kat != null)) return null
            if (satu != null) { sampai = cariTanggal(hari, satu, false) ?: return null; dari = sampai }
            if (batas != null) { sampai = cariTanggal(p.awal, batas, true) ?: return null; dari = p.awal }
        }
    }
    return Pertanyaan(ukuran, kat, akun, nama, dari, sampai)
}

fun jawab(b: Buku, q: Pertanyaan, hari: LocalDate): String {
    val p = b.periode(hari)
    val dari = q.dari ?: p.awal; val sampai = maxOf(q.sampai ?: p.akhir, dari)
    val kapan = when { dari == hari && sampai == hari -> "Hari ini"; dari == p.awal && sampai == p.akhir -> "Periode ini"; dari == sampai -> dari.pendek(); else -> "${dari.pendek()} sampai ${sampai.pendek()}" }
    fun cocok(t: Transaksi) = t.waktu.tanggal() in dari..sampai && (q.akun == null || t.akun == q.akun) && (q.nama.isBlank() || t.nama.contains(q.nama.trim(), true))
    val apa = listOfNotNull(q.kategori?.let(b::namaKategori), q.nama.trim().ifEmpty { null }, q.akun?.let { "pakai ${b.namaAkun(it)}" }).joinToString(" ")
    fun milik(t: Transaksi) = t.belanja().filter { q.kategori == null || it.kategori == q.kategori }
    // Saldo dan sisa jatah hanya diketahui untuk saat ini.
    val lampau = if (q.sampai != null && q.sampai < p.awal) "Yang lampau belum bisa kuhitung. Sekarang: " else ""
    return when (q.ukuran) {
        "saldo" -> lampau + if (q.akun != null) "Saldo ${b.namaAkun(q.akun)} ${rupiah(b.saldo[q.akun] ?: 0)}." else "Total saldomu ${rupiah(b.totalSaldo)}."
        "uang_bebas" -> lampau + "Uang bebasmu ${rupiah(b.uangBebas)}" + if (b.rencana.tabungan > 0) ", di luar tabungan ${rupiah(b.rencana.tabungan)}." else "."
        "tagihan" -> {
            val l = b.tagihan.filter { (_, g) -> (q.kategori == null || g.kategori == q.kategori) && (q.akun == null || g.akun == q.akun) && (q.nama.isBlank() || g.nama.contains(q.nama.trim(), true)) }.sortedBy { it.isi.jatuh }
            val batas = maxOf(q.sampai ?: p.akhir, hari); val dekat = l.filter { LocalDate.ofEpochDay(it.isi.jatuh) <= batas }
            fun sebut(g: Tagihan) = "${g.nama}, ${rupiah(g.nominal)}, ${LocalDate.ofEpochDay(g.jatuh).pendek()}"
            if (l.isEmpty()) "Belum ada tagihan${if (apa.isEmpty()) "" else " $apa"} yang dicatat."
            else if (dekat.isEmpty()) "Nggak ada tagihan sampai ${batas.pendek()}. Berikutnya ${sebut(l[0].isi)}."
            else if (dekat.size == 1) "Tagihan sampai ${batas.pendek()} cuma ${sebut(dekat[0].isi)}."
            else "Tagihan sampai ${batas.pendek()} ada ${dekat.size}, total ${rupiah(dekat.sumOf { it.isi.nominal })}. Paling dekat ${sebut(dekat[0].isi)}."
        }
        "pemasukan" -> "$kapan, uang masuk${if (q.nama.isBlank()) "" else " ${q.nama.trim()}"}${q.akun?.let { " ke ${b.namaAkun(it)}" } ?: ""} ${rupiah(b.tx.sumOf { (_, t) -> if (t.jenis == Jenis.MASUK && cocok(t)) t.nominal else 0L })}."
        "sisa_anggaran" -> lampau + if (q.kategori != null) {
            val j = b.jatah(p)[q.kategori]; val n = b.belanja(p)[q.kategori] ?: 0
            if (j == null) "${b.namaKategori(q.kategori)} belum punya jatah. Terpakai ${rupiah(n)}." else if (n > j) "Jatah ${b.namaKategori(q.kategori)} sudah lewat ${rupiah(n - j)}." else "Jatah ${b.namaKategori(q.kategori)} sisa ${rupiah(j - n)} dari ${rupiah(j)}."
        } else b.sisaAnggaran(p)?.let { "Sisa anggaran periode ini ${rupiah(it)}." } ?: "Anggarannya belum diatur."
        "per_hari" -> perHari(b, q, hari, p)
        "kali" -> "$kapan, belanja${if (apa.isEmpty()) "" else " $apa"} ${b.tx.count { (_, t) -> t.jenis == Jenis.KELUAR && cocok(t) && (q.kategori == null || milik(t).isNotEmpty()) }} kali."
        "belanja" -> "$kapan, ${listOf("belanja", apa).filter { it.isNotEmpty() }.joinToString(" ")} ${rupiah(b.tx.sumOf { (_, t) -> if (cocok(t)) milik(t).sumOf { it.nominal } else 0L })}."
        else -> "Yang itu aku belum bisa hitung. Aku bisa jawab soal belanja, uang masuk, saldo, tagihan, sisa jatah, dan jatah per hari."
    }
}

private fun perHari(b: Buku, q: Pertanyaan, hari: LocalDate, p: Periode): String {
    val apa = q.kategori?.let { "Jatah ${b.namaKategori(it)}" } ?: "Anggaranmu"
    if (q.sampai != null && q.sampai < hari) return "Tanggal ${q.sampai.pendek()} sudah lewat. Mau dihitung sampai tanggal berapa?"
    val x = b.aman(hari, q.kategori, q.sampai) ?: return if (q.kategori != null) "${b.namaKategori(q.kategori)} belum punya jatah, jadi belum bisa kubagi per hari. Isi dulu jatahnya di Anggaran." else "Anggarannya belum diatur, jadi belum bisa kubagi per hari."
    val sisih = if (x.tagihan > 0) " Sudah kusisihkan ${rupiah(x.tagihan)} untuk tagihan." else ""
    val potong = if (q.sampai != null && q.sampai > p.akhir) " Periode anggaranmu selesai ${p.akhir.pendek()}, jadi kuhitung sampai situ." else ""
    val jatah = Math.floorDiv(x.sisaPagi - x.tagihan, x.hari.toLong()) / 500 * 500
    if (jatah <= 0) return "$apa sudah habis untuk periode ini.$sisih"
    val kini = if (x.hariIni <= 0) "" else " Hari ini sudah terpakai ${rupiah(x.hariIni)}, " + if (x.hariIni > jatah) "lewat ${rupiah(x.hariIni - jatah)}." else "sisa ${rupiah(jatah - x.hariIni)}."
    return "$apa bisa dipakai ${rupiah(jatah)} per hari sampai ${minOf(q.sampai ?: p.akhir, p.akhir).pendek()}, ${x.hari} hari termasuk hari ini.$kini$sisih$potong"
}
