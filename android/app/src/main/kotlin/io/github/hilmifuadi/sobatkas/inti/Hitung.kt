package io.github.hilmifuadi.sobatkas.inti

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

data class Punya<T : Isi>(val id: String, val isi: T, val rekam: Rekam)

data class Periode(val awal: LocalDate, val akhir: LocalDate) {
    operator fun contains(t: LocalDate) = t in awal..akhir
    val kunci: Long get() = awal.toEpochDay()
}

data class HitungAman(val sisaPagi: Long, val tagihan: Long, val hari: Int, val hariIni: Long, val aman: Long)

/** Seluruh Buku di memori, tidak pernah berubah; tiap perubahan membuat Buku baru. */
class Buku(val rekam: Map<String, Rekam> = emptyMap()) {
    private inline fun <reified T : Isi> semua(hapus: Boolean = false) =
        rekam.values.mapNotNull { r -> (r.isi as? T)?.takeIf { (r.hapus != null) == hapus }?.let { Punya(r.id, it, r) } }

    val akun = semua<Akun>().sortedBy { it.isi.urut }
    val kategori = semua<Kategori>().sortedBy { it.isi.urut }
    private val txSemua = semua<Transaksi>().sortedWith(compareByDescending<Punya<Transaksi>> { it.isi.waktu }.thenByDescending { it.rekam.ubah })
    val tanya = txSemua.filter { it.isi.tanya != null }
    val tx = txSemua.filter { it.isi.tanya == null }
    val sampah = semua<Transaksi>(true).sortedByDescending { it.rekam.hapus }
    val tagihan = semua<Tagihan>().sortedBy { it.isi.jatuh }
    val anggota = semua<Anggota>().sortedBy { it.isi.gabung }
    val rencana = rekam["rencana"]?.isi as? Rencana ?: Rencana()
    val info = rekam["info"]?.isi as? Info

    fun namaAkun(id: String?) = (rekam[id]?.isi as? Akun)?.nama ?: (if (id.isNullOrEmpty()) "akun belum dipilih" else "Akun terhapus")
    fun namaKategori(id: String) = if (id == BELUM) "Belum dirinci" else (rekam[id]?.isi as? Kategori)?.nama ?: "Lainnya"

    val saldo: Map<String, Long> by lazy {
        val s = akun.associateTo(HashMap()) { it.id to (it.isi.saldoAwal ?: 0L) }
        fun gerak(id: String?, n: Long) { if (id != null && id in s) s[id] = s.getValue(id) + n }
        for ((_, t) in tx) if (!t.lama) when (t.jenis) {
            Jenis.KELUAR -> gerak(t.akun, -t.nominal)
            Jenis.MASUK, Jenis.KEMBALI, Jenis.SESUAI -> gerak(t.akun, t.nominal)
            Jenis.PINDAH -> { gerak(t.akun, -t.nominal); gerak(t.ke, t.nominal) }
        }
        s
    }
    val totalSaldo get() = saldo.values.sum()
    val uangBebas get() = totalSaldo - rencana.tabungan

    // ---------- Periode dan anggaran
    fun periode(t: LocalDate): Periode {
        val b = rencana.berlaku?.let(LocalDate::ofEpochDay)
        if (b != null && t < b) return mentah(t, rencana.mulaiLama ?: rencana.mulai).let { if (it.akhir >= b) it.copy(akhir = b.minusDays(1)) else it }
        return mentah(t, rencana.mulai).let { if (b != null && it.awal < b) it.copy(awal = b) else it }
    }

    private fun mentah(t: LocalDate, hari: Int): Periode {
        fun mulai(m: YearMonth) = m.atDay(minOf(hari, m.lengthOfMonth()))
        val m = YearMonth.from(t)
        val awal = if (t >= mulai(m)) m else m.minusMonths(1)
        return Periode(mulai(awal), mulai(awal.plusMonths(1)).minusDays(1))
    }

    fun jatah(p: Periode): Map<String, Long> {
        val t = rencana.tambahan[p.kunci].orEmpty()
        return (rencana.jatah.keys + t.keys).associateWith { (rencana.jatah[it] ?: 0) + (t[it] ?: 0) }
    }

    /** Null bila anggaran belum diatur sama sekali. */
    fun anggaran(p: Periode): Long? {
        val tambah = rencana.tambahan[p.kunci].orEmpty().values.sum()
        return rencana.total?.plus(tambah) ?: jatah(p).values.sum().takeIf { rencana.jatah.isNotEmpty() }
    }

    fun belanja(p: Periode): Map<String, Long> {
        val h = HashMap<String, Long>()
        for ((_, t) in tx) if (t.waktu.tanggal() in p) t.belanja().forEach { h.merge(it.kategori, it.nominal, Long::plus) }
        return h
    }

    fun sisaAnggaran(p: Periode) = anggaran(p)?.minus(belanja(p).values.sum())

    fun perHari(p: Periode): Map<LocalDate, Long> {
        val h = HashMap<LocalDate, Long>()
        for ((_, t) in tx) { val d = t.waktu.tanggal(); if (d in p) t.belanja().forEach { h.merge(d, it.nominal, Long::plus) } }
        return h
    }

    /** Untuk satu kategori bila disebut, dan dibagi sampai `sampai` atau akhir periode, mana yang lebih dulu. Tagihan disisihkan untuk seluruh periode. */
    fun aman(hari: LocalDate, kategori: String? = null, sampai: LocalDate? = null): HitungAman? {
        val p = periode(hari); val ujung = maxOf(minOf(sampai ?: p.akhir, p.akhir), hari)
        val sisa = (if (kategori == null) sisaAnggaran(p) else jatah(p)[kategori]?.minus(belanja(p)[kategori] ?: 0L)) ?: return null
        val kini = tx.sumOf { (_, t) -> if (t.waktu.tanggal() == hari) t.belanja().sumOf { if (kategori == null || it.kategori == kategori) it.nominal else 0L } else 0L }
        val tag = tagihan.sumOf { if (LocalDate.ofEpochDay(it.isi.jatuh) <= p.akhir && (kategori == null || it.isi.kategori == kategori)) it.isi.nominal else 0L }
        val n = (ujung.toEpochDay() - hari.toEpochDay()).toInt() + 1
        return HitungAman(sisa + kini, tag, n, kini, maxOf(0, Math.floorDiv(sisa + kini - tag, n.toLong()) / 500 * 500 - kini))
    }

    /** Periode lalu yang sisanya belum diputuskan, beserta sisa yang boleh dibagi. */
    fun sisaBagi(hari: LocalDate): Pair<Periode, Long>? {
        val lalu = periode(periode(hari).awal.minusDays(1))
        if (lalu.kunci in rencana.selesai || (info?.dibuat ?: 0).tanggal() > lalu.akhir) return null
        val total = sisaAnggaran(lalu) ?: return null
        val pakai = belanja(lalu)
        val perKat = jatah(lalu).entries.sumOf { it.value - (pakai[it.key] ?: 0) }
        return (if (jatah(lalu).isEmpty()) total else minOf(total, perKat)).takeIf { it > 0 }?.let { lalu to it }
    }

    fun belumDirinci() = tx.filter { t -> t.isi.jenis == Jenis.KELUAR && !t.isi.lama && t.isi.bagian.any { it.kategori == BELUM } }

    /** Pembayaran yang muncul di 3 bulan berbeda dengan nominal mirip, tetapi belum jadi Tagihan. */
    fun calonTagihan(): Punya<Transaksi>? = tx.asSequence().filter { it.isi.jenis == Jenis.KELUAR && it.isi.tagihan == null }
        .groupBy { kunciToko(it.isi.nama) }.values.firstOrNull { g ->
            val k = g.first()
            val mirip = g.filter { abs(it.isi.nominal - k.isi.nominal) * 10 <= k.isi.nominal }
            mirip.size in 3..12 && mirip.groupBy { YearMonth.from(it.isi.waktu.tanggal()) }.let { m -> m.size >= 3 && m.values.all { it.size == 1 } } &&
                tagihan.none { kunciToko(it.isi.nama) == kunciToko(k.isi.nama) }
        }?.first()
}

fun Transaksi.belanja(): List<Bagian> = when (jenis) {
    Jenis.KELUAR -> bagian
    Jenis.KEMBALI -> bagian.map { it.copy(nominal = -it.nominal) }
    else -> emptyList()
}

fun Tagihan.berikut(): Tagihan {
    val d = LocalDate.ofEpochDay(jatuh)
    val tgl = if (tanggal > 0) tanggal else d.dayOfMonth
    fun geser(m: YearMonth) = m.atDay(minOf(tgl, m.lengthOfMonth()))
    val n = when (ulang) {
        Ulang.MINGGUAN -> d.plusWeeks(1)
        Ulang.BULANAN -> geser(YearMonth.from(d).plusMonths(1))
        Ulang.TAHUNAN -> geser(YearMonth.from(d).plusYears(1))
    }
    return copy(jatuh = n.toEpochDay(), tanggal = tgl)
}

/** Tagihan yang dibayar oleh transaksi ini: nama saling memuat, dekat jatuh tempo, nominal terpaut paling jauh 20%. */
fun Buku.cocokTagihan(t: Transaksi): Punya<Tagihan>? {
    if (t.jenis != Jenis.KELUAR || t.tagihan != null) return null
    val n = kunciToko(t.nama).removePrefix("toko:")
    return tagihan.firstOrNull { (_, g) ->
        val m = kunciToko(g.nama).removePrefix("toko:")
        n.length >= 3 && m.length >= 3 && (m in n || n in m) && abs(t.waktu.tanggal().toEpochDay() - g.jatuh) <= 10 && abs(t.nominal - g.nominal) * 5 <= g.nominal
    }
}

/** Menggabungkan perubahan yang dibuat dari versi `dasar`. Hapus kalah dari ubah bila keduanya terjadi bersamaan. */
fun gabung(kini: Rekam?, baru: Rekam, dasar: Long): Rekam = when {
    kini == null || kini.ubah == dasar -> baru
    (kini.hapus == null) != (baru.hapus == null) -> if (kini.hapus == null) kini else baru
    baru.ubah > kini.ubah -> baru
    else -> kini
}
