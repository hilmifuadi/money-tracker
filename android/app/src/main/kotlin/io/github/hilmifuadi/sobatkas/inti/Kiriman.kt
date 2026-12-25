package io.github.hilmifuadi.sobatkas.inti

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.time.Instant
import java.time.format.DateTimeFormatter

/** Kontrak `sobatkas.tx.v1`: kejadian transaksi yang dikirim ke alamat milik pengguna. */
const val SKEMA_KIRIM = "sobatkas.tx.v1"
const val MAKS_KIRIM = 100

/** `ubah` adalah versi yang diantrekan. `rekam` kosong bila catatannya sudah tidak ada di Buku. Catatan yang sedang ditanyakan belum dihitung, jadi dianggap tidak ada. */
class Kejadian(val id: String, val ubah: Long, val rekam: Rekam?)

/** Milidetiknya ikut, supaya dua perubahan di detik yang sama tetap bisa diurutkan penerima. */
private fun iso(ms: Long): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.ofEpochMilli(ms).atZone(ZONA))

/** Kontrak hanya mengenal satu kategori dan tiga jenis, jadi sisanya ditulis di `note`. */
private fun keterangan(b: Buku, t: Transaksi) = listOfNotNull(
    when (t.jenis) { Jenis.KEMBALI -> "Uang kembali"; Jenis.SESUAI -> "Penyesuaian"; else -> null },
    t.bagian.takeIf { it.size > 1 }?.joinToString(", ", "Rincian: ") { "${b.namaKategori(it.kategori)} ${rupiah(it.nominal)}" }).joinToString(". ")

/** `siapa` mengubah id Pencatat menjadi nama tampilan, atau null bila Buku dipakai sendiri. */
fun badanKirim(b: Buku, l: List<Kejadian>, kini: Long, siapa: (String) -> String?): String = buildJsonObject {
    put("schema", SKEMA_KIRIM)
    put("sent_at", iso(kini))
    putJsonArray("events") {
        for (k in l) addJsonObject {
            val t = (k.rekam?.takeIf { it.hapus == null }?.isi as? Transaksi)?.takeIf { it.tanya == null }
            put("id", k.id); put("op", if (t == null) "delete" else "upsert"); put("updated_at", iso(k.ubah))
            if (t != null) putJsonObject("tx") {
                put("occurred_at", iso(t.waktu))
                put("type", when (t.jenis) { Jenis.KELUAR -> "expense"; Jenis.PINDAH -> "transfer"; Jenis.MASUK, Jenis.KEMBALI, Jenis.SESUAI -> "income" })
                put("amount", t.nominal); put("currency", "IDR")
                put("account", if (t.akun.isEmpty()) "" else b.namaAkun(t.akun))
                put("to_account", if (t.jenis == Jenis.PINDAH) b.namaAkun(t.ke) else null)
                put("category", t.bagian.maxByOrNull { it.nominal }?.let { b.namaKategori(it.kategori) } ?: "")
                put("merchant", t.nama); put("note", keterangan(b, t)); put("recorded_by", siapa(t.siapa))
            }
        }
    }
}.toString()

enum class Tindak { BERES, TOKEN, BELAH, NANTI }
fun tindakKirim(kode: Int): Tindak = when (kode) { 200 -> Tindak.BERES; 401, 403 -> Tindak.TOKEN; 400, 413 -> Tindak.BELAH; else -> Tindak.NANTI }

/** 1 menit, 2 menit, dan seterusnya sampai paling lama 6 jam. */
fun jedaKirim(coba: Int): Long = minOf(60_000L shl coba.coerceIn(0, 9), 6 * 3_600_000L)

private val FINAL = setOf("created", "updated", "linked", "deleted", "unlinked", "absent", "superseded", "invalid")
@Serializable private class HasilKirim(val id: String = "", val status: String = "", val error: String = "")
@Serializable private class JawabKirim(val ok: Boolean = false, val results: List<HasilKirim> = emptyList())

/** Id yang sudah final beserta galatnya (kosong bila beres). Null bila ini bukan jawaban menurut kontrak, misalnya halaman login Wi-Fi. */
fun bacaJawaban(s: String): Map<String, String>? = runCatching { JSON.decodeFromString(JawabKirim.serializer(), s) }.getOrNull()?.takeIf { it.ok }
    ?.results?.filter { it.status in FINAL }?.associate { it.id to if (it.status == "invalid") it.error.take(300).ifEmpty { "Ditolak tanpa penjelasan" } else "" }

fun tokenSah(s: String) = s.isNotEmpty() && s.all { it in '!'..'~' }
