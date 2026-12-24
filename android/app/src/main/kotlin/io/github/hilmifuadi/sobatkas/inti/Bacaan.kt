package io.github.hilmifuadi.sobatkas.inti

import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import kotlin.math.abs

/** Bentuk jawaban AI untuk satu gambar. Semua isian dianggap bisa salah dan diperiksa di sini. */
@Serializable data class Bacaan(val transaksi: List<BacaanTx> = emptyList(), val alasan: String = "")

@Serializable data class BacaanTx(
    val jenis: String = "", val status: String = "berhasil", val total: Long = 0, val waktu: String = "", val nama: String = "",
    val akun: String = "", val akun_tujuan: String = "", val biaya_admin: Long = 0, val ref: String = "", val empat_angka: String = "",
    val barang: List<Barang> = emptyList(), val pajak_ongkir: Long = 0, val diskon: Long = 0, val kategori: String = "", val ragu: List<String> = emptyList(),
)

@Serializable data class Barang(val nama: String = "", val harga: Long = 0, val kategori: String = "")

class HasilBaca(val catat: List<Transaksi>, val sudahAda: List<String>, val ditolak: List<String>)

private const val SEPULUH_MENIT = 10 * 60_000L

fun periksa(b: Buku, bacaan: Bacaan, waktuGambar: Long, siapa: String, akunHp: Set<String> = emptySet(), gambar: String? = null): HasilBaca {
    val catat = ArrayList<Transaksi>(); val ada = ArrayList<String>(); val tolak = ArrayList<String>()
    for (x in bacaan.transaksi.take(50)) {
        if (x.status != "berhasil") { tolak += "${x.nama.ifBlank { "Transaksi" }} ${if (x.status == "tertunda") "masih tertunda" else "tidak berhasil"}"; continue }
        val ref = x.ref.trim().take(80)
        if (ref.length >= 5) {
            val lama = (b.tx.asSequence() + b.tanya.asSequence()).firstOrNull { it.isi.ref == ref }
            if (lama != null) ada += lama.id
            if (lama != null || catat.any { it.ref == ref }) continue
        }

        val waktu = runCatching { LocalDateTime.parse(x.waktu.take(16)).atZone(ZONA).toInstant().toEpochMilli() }.getOrNull()
            ?.takeIf { it <= waktuGambar + SEPULUH_MENIT && it > waktuGambar - 3650L * 86_400_000 } ?: waktuGambar
        val dari = cariAkun(b, x.akun, x.empat_angka, akunHp)
        val ke = cariAkun(b, x.akun_tujuan, "", akunHp)
        val jenis = when {
            x.jenis == "pindah" && dari != null && ke != null && dari != ke -> Jenis.PINDAH
            x.jenis == "masuk" -> Jenis.MASUK
            x.jenis == "kembali" -> Jenis.KEMBALI
            x.jenis == "keluar" || x.jenis == "pindah" -> Jenis.KELUAR
            else -> null
        }
        val akun = if (jenis == Jenis.MASUK || jenis == Jenis.KEMBALI) ke ?: dari else dari
        val nama = x.nama.trim().take(80).ifEmpty { "Tanpa nama" }
        val nominal = x.total.takeIf { it in 1..999_999_999_999 }
        val bagian = if (jenis == Jenis.KELUAR || jenis == Jenis.KEMBALI || jenis == null) pecah(b, x, nama, nominal ?: 0) else emptyList()
        val kembar = if (nominal == null) null else (b.tx.asSequence() + b.tanya.asSequence()).firstOrNull { (_, t) ->
            t.nominal == nominal && t.akun == akun && abs(t.waktu - waktu) <= SEPULUH_MENIT && (t.ref.isEmpty() || ref.isEmpty())
        }
        val tanya = when {
            nominal == null || "nominal" in x.ragu || "total" in x.ragu -> Tanya.NOMINAL
            jenis == null || "jenis" in x.ragu -> Tanya.JENIS
            akun == null || (x.jenis == "pindah" && ke == null && x.akun_tujuan.isBlank()) -> Tanya.AKUN
            kembar != null -> Tanya.KEMBAR
            jenis == Jenis.KELUAR && diLuarKebiasaan(b, bagian, waktuGambar) -> Tanya.BESAR
            else -> null
        }
        catat += Transaksi(jenis ?: Jenis.KELUAR, nominal ?: 0, waktu, nama, akun ?: "", if (jenis == Jenis.PINDAH) ke else null, bagian, siapa, ref, tanya, kembar?.id, gambar = gambar)
        if (x.biaya_admin in 1..1_000_000 && akun != null && jenis != Jenis.MASUK && tanya == null)
            catat += Transaksi(Jenis.KELUAR, x.biaya_admin, waktu, "Biaya admin $nama", akun, bagian = listOf(Bagian(KAT_ADMIN, x.biaya_admin)), siapa = siapa, gambar = gambar)
    }
    return HasilBaca(catat, ada, tolak)
}

fun cariAkun(b: Buku, nama: String, digit: String, akunHp: Set<String>): String? {
    val aktif = b.akun.filter { !it.isi.sembunyi }
    val d = digit.filter(Char::isDigit).takeLast(4)
    if (d.length == 4) aktif.singleOrNull { it.isi.digit == d }?.let { return it.id }
    val n = nama.trim().lowercase()
    if (n.length < 2) return null
    aktif.singleOrNull { it.isi.nama.lowercase() == n }?.let { return it.id }
    val mirip = aktif.filter { val a = it.isi.nama.lowercase(); n in a || a in n }
    return (mirip.singleOrNull() ?: mirip.singleOrNull { it.id in akunHp })?.id
}

private fun idKat(b: Buku, nama: String) = b.kategori.firstOrNull { it.isi.nama.equals(nama.trim(), true) }?.id

/** Membagi total ke kategori. Total yang dibayar adalah patokan; pajak, ongkir, dan diskon dibagi menurut harga barang. */
fun pecah(b: Buku, x: BacaanTx, nama: String, total: Long): List<Bagian> {
    val ingat = (b.rekam[kunciToko(nama)]?.takeIf { it.hapus == null }?.isi as? Toko)?.kategori?.takeIf { it in b.rekam }
    val utama = ingat ?: idKat(b, x.kategori) ?: tebakKategori(b, nama)
    val barang = x.barang.filter { it.harga in 1..999_999_999_999 }
    if (barang.isEmpty() || total <= 0) return listOf(Bagian(utama, total))
    val per = LinkedHashMap<String, Long>()
    barang.forEach { per.merge(ingat ?: idKat(b, it.kategori) ?: utama, it.harga, Long::plus) }
    val jumlah = per.values.sum()
    val terbagi = (jumlah + maxOf(0, x.pajak_ongkir) - maxOf(0, x.diskon)).coerceIn(1, total)
    val hasil = per.mapValuesTo(LinkedHashMap()) { (_, n) -> (n.toDouble() * terbagi / jumlah).toLong() }
    val besar = hasil.maxBy { it.value }.key
    hasil[besar] = hasil.getValue(besar) + terbagi - hasil.values.sum()
    if (terbagi < total) hasil[BELUM] = total - terbagi
    return hasil.filterValues { it > 0 }.map { Bagian(it.key, it.value) }
}

fun diLuarKebiasaan(b: Buku, bagian: List<Bagian>, kini: Long): Boolean {
    val sejak = kini - 90L * 86_400_000
    return bagian.any { g ->
        val lalu = b.tx.asSequence().filter { it.isi.jenis == Jenis.KELUAR && it.isi.waktu >= sejak }.flatMap { it.isi.bagian }.filter { it.kategori == g.kategori }.maxOfOrNull { it.nominal }
        if (lalu == null) g.nominal >= 2_000_000 else g.nominal >= 500_000 && g.nominal > lalu * 3
    }
}
