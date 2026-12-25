package io.github.hilmifuadi.sobatkas.inti

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false; classDiscriminator = "t"; coerceInputValues = true }

/** Penanda bagian yang tujuannya belum diketahui. */
const val BELUM = "?"

enum class Jenis { KELUAR, MASUK, PINDAH, KEMBALI, SESUAI }
enum class Ulang { MINGGUAN, BULANAN, TAHUNAN }

/** Alasan Soka bertanya. Selama terisi, transaksinya belum dihitung. */
enum class Tanya { NOMINAL, AKUN, JENIS, BESAR, KEMBAR }

@Serializable data class Bagian(val kategori: String, val nominal: Long)

@Serializable sealed interface Isi

@Serializable @SerialName("akun")
data class Akun(val nama: String, val saldoAwal: Long? = null, val urut: Int = 0, val digit: String = "", val sembunyi: Boolean = false) : Isi

@Serializable @SerialName("kategori")
data class Kategori(val nama: String, val urut: Int = 0, val sembunyi: Boolean = false) : Isi

@Serializable @SerialName("tx")
data class Transaksi(
    val jenis: Jenis,
    val nominal: Long,
    val waktu: Long,
    val nama: String,
    val akun: String,
    val ke: String? = null,
    val bagian: List<Bagian> = emptyList(),
    val siapa: String = "",
    val ref: String = "",
    val tanya: Tanya? = null,
    val mirip: String? = null,
    val lama: Boolean = false,
    val impor: String? = null,
    val gambar: String? = null,
    val tagihan: String? = null,
) : Isi

@Serializable @SerialName("tagihan")
data class Tagihan(val nama: String, val nominal: Long, val kategori: String, val akun: String, val ulang: Ulang = Ulang.BULANAN, val jatuh: Long, val tanggal: Int = 0) : Isi

@Serializable @SerialName("rencana")
data class Rencana(
    val total: Long? = null,
    val jatah: Map<String, Long> = emptyMap(),
    val tambahan: Map<Long, Map<String, Long>> = emptyMap(),
    val selesai: Set<Long> = emptySet(),
    val tabungan: Long = 0,
    val mulai: Int = 1,
    val mulaiLama: Int? = null,
    val berlaku: Long? = null,
    val cocokTiap: Int = 7,
    val cocokAkhir: Long = 0,
) : Isi

/** Identitas Buku. `peti` berisi kunci pemilik, terkunci dengan Kode pemulihan. `salinan`: pemilik mengirim catatan ke alamat lain. */
@Serializable @SerialName("info")
data class Info(val nama: String, val pemilik: String, val dibuat: Long, val peti: String = "", val salinan: Boolean = false) : Isi

@Serializable @SerialName("anggota")
data class Anggota(val nama: String, val kunci: String, val karcis: String, val gabung: Long) : Isi

@Serializable @SerialName("toko")
data class Toko(val kategori: String) : Isi

@Serializable data class Rekam(val id: String, val isi: Isi, val ubah: Long, val oleh: String, val hapus: Long? = null)

fun idBaru(): String = UUID.randomUUID().toString()
val ZONA: ZoneId get() = ZoneId.systemDefault()
fun Long.tanggal(): LocalDate = Instant.ofEpochMilli(this).atZone(ZONA).toLocalDate()
fun kunciToko(nama: String) = "toko:" + nama.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

val KATEGORI_AWAL = listOf("Makan", "Belanja", "Transportasi", "Rumah", "Pulsa & internet", "Kesehatan", "Pendidikan", "Hiburan", "Keluarga", "Ibadah & donasi", "Biaya admin", "Lainnya")
fun idKategori(nama: String) = "kat:" + nama.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
val KAT_ADMIN = idKategori("Biaya admin")
val KAT_LAIN = idKategori("Lainnya")
