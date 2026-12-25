package io.github.hilmifuadi.sobatkas.inti

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.concurrent.ConcurrentHashMap

@Serializable data class Perubahan(val rekam: Rekam, val dasar: Long)
class Potongan(val rekam: List<Rekam>, val rev: Long, val lagi: Boolean)

@Serializable sealed interface Pesan {
    @Serializable @SerialName("halo") data class Halo(val sejak: Long, val versi: Int) : Pesan
    @Serializable @SerialName("gabung") data class MintaGabung(val nama: String, val karcis: String) : Pesan
    @Serializable @SerialName("diterima") data class Diterima(val id: String) : Pesan
    @Serializable @SerialName("ditolak") data object Ditolak : Pesan
    @Serializable @SerialName("keluar") data object Keluar : Pesan
    @Serializable @SerialName("data") data class Data(val rekam: List<Rekam>, val rev: Long, val lagi: Boolean, val jam: Long) : Pesan
    @Serializable @SerialName("ubah") data class Ubahan(val isi: List<Perubahan>) : Pesan
    @Serializable @SerialName("sampai") data class Sampai(val id: Map<String, Long>) : Pesan
    @Serializable @SerialName("ai") data class MintaAi(val id: String, val teks: String = "", val gambar: String = "", val waktu: Long = 0) : Pesan
    @Serializable @SerialName("aijawab") data class JawabAi(val id: String, val niat: String = "", val kabar: String = "", val tx: List<String> = emptyList(), val selesai: Boolean = true) : Pesan
}

private fun Pesan.teks() = JSON.encodeToString(Pesan.serializer(), this)
private fun pesan(s: String) = JSON.decodeFromString(Pesan.serializer(), s)

/** Undangan: satu orang, 24 jam. `tiket` ikut mengunci saluran, jadi penghubung tidak bisa menyamar. */
@Serializable data class Undangan(val alamat: String, val ruang: String, val kunci: String, val tiket: String, val buku: String, val habis: Long, val salinan: Boolean = false) {
    fun teks() = "SOBATKAS:" + JSON.encodeToString(serializer(), this).toByteArray().b64()
    companion object {
        fun baca(s: String): Undangan? = runCatching { JSON.decodeFromString(serializer(), String(Regex("SOBATKAS:([\\w-]+)").find(s)!!.groupValues[1].dariB64())) }.getOrNull()
            ?.takeIf { Regex("[0-9a-f]{32}").matches(it.ruang) && it.alamat.startsWith("https://") || it.alamat.startsWith("http://127.0.0.1") }
    }
}

fun karcisUndangan(tiket: String) = sha256("masuk$tiket").hex()
fun kodeCocok(anggota: ByteArray, pemilik: ByteArray, tiket: String): String =
    sha256(anggota + pemilik + tiket.toByteArray()).let { ((it[0].toInt() and 127 shl 24) or (it[1].toInt() and 255 shl 16) or (it[2].toInt() and 255 shl 8) or (it[3].toInt() and 255)) % 1_000_000 }.toString().padStart(6, '0').chunked(3).joinToString(" ")

private const val UKURAN = 150

interface GudangPemilik {
    fun sejak(rev: Long, batas: Int): Potongan
    /** Mengembalikan versi yang akhirnya berlaku untuk tiap id. */
    fun terapkan(p: List<Perubahan>, oleh: String): Map<String, Long>
    fun anggota(): List<Pair<Rekam, Anggota>>
    fun undangan(): List<Undangan>
    fun mintaGabung(sid: String, nama: String, kode: String)
    fun mintaAi(sid: String, anggota: String, p: Pesan.MintaAi)
}

/** Sisi HP pemilik: menjawab setiap HP anggota yang tersambung lewat penghubung. */
class Pelayan(private val kunci: KunciHp, private val gudang: GudangPemilik, private val kirim: (sid: String, String) -> Unit) {
    private class Sesi(val umum: ByteArray, val saluran: Saluran, val undangan: Undangan?) { var id: String? = null; var rev = -1L; var karcis = ""; var nama = "" }
    private val sesi = ConcurrentHashMap<String, Sesi>()
    val tersambung: Set<String> get() = sesi.values.mapNotNull { it.id }.toSet()

    fun putus(sid: String) { sesi.remove(sid) }
    fun putusSemua() = sesi.clear()
    private fun ke(sid: String, p: Pesan) { sesi[sid]?.let { synchronized(it) { kirim(sid, "c|" + it.saluran.tutup(p.teks())) } } }

    fun terima(sid: String, s: String) {
        try {
            if (s.startsWith("h|")) salam(sid, s.split("|")) else sesi[sid]?.let { tangani(sid, it, pesan(it.saluran.buka(s.removePrefix("c|")))) }
        } catch (_: Exception) { sesi.remove(sid) } // pesan rusak atau palsu: sambungannya tidak dipercaya lagi
    }

    private fun salam(sid: String, h: List<String>) {
        val umum = h[1].dariB64(); val nonce = h[2].dariB64()
        val a = gudang.anggota().firstOrNull { it.second.kunci == h[1] }
        val u = if (a == null) gudang.undangan().firstOrNull { sha256("cari" + it.tiket).hex() == h[3] } ?: return else null
        val balas = acak(16)
        // Identitasnya dipasang sebelum membalas: anggota bisa langsung mengirim begitu balasan sampai.
        sesi[sid] = Sesi(umum, Saluran.buat(kunci, umum, nonce + balas + (u?.tiket ?: "").toByteArray(), true), u).apply { if (a?.first?.hapus == null) id = a?.first?.id }
        kirim(sid, "h|" + balas.b64())
        if (a?.first?.hapus != null) ke(sid, Pesan.Keluar)
    }

    private fun tangani(sid: String, x: Sesi, p: Pesan) {
        if (p is Pesan.MintaGabung && x.undangan != null) {
            x.nama = p.nama.trim().take(30).ifEmpty { "Anggota" }; x.karcis = p.karcis
            return gudang.mintaGabung(sid, x.nama, kodeCocok(x.umum, kunci.umum, x.undangan.tiket))
        }
        val id = x.id ?: return
        when (p) {
            is Pesan.Halo -> { x.rev = p.sejak; susul(sid, x, true) }
            is Pesan.Ubahan -> {
                // Anggota hanya boleh mengubah transaksi; pengaturan Buku milik pemilik.
                ke(sid, Pesan.Sampai(gudang.terapkan(p.isi.filter { it.rekam.isi is Transaksi }, id) + p.isi.filter { it.rekam.isi !is Transaksi }.associate { it.rekam.id to 0L }))
                siarkan()
            }
            is Pesan.MintaAi -> gudang.mintaAi(sid, id, p)
            else -> {}
        }
    }

    /** Setelah pemilik menyetujui. Mengembalikan data anggota baru untuk disimpan. */
    fun terimaGabung(sid: String, id: String, kini: Long): Pair<Anggota, Undangan>? {
        val x = sesi[sid] ?: return null
        val u = x.undangan ?: return null
        ke(sid, Pesan.Diterima(id))
        return Anggota(x.nama, x.umum.b64(), x.karcis, kini) to u
    }
    fun tolakGabung(sid: String) { ke(sid, Pesan.Ditolak); sesi.remove(sid) }
    fun jawabAi(sid: String, p: Pesan.JawabAi) = ke(sid, p)
    fun jawabAnggota(id: String, p: Pesan.JawabAi) = sesi.filterValues { it.id == id }.keys.forEach { ke(it, p) }
    fun keluarkan(id: String) = sesi.filterValues { it.id == id }.keys.forEach { ke(it, Pesan.Keluar); sesi.remove(it) }

    fun siarkan() = sesi.forEach { (sid, x) -> if (x.id != null && x.rev >= 0) susul(sid, x, false) }

    private fun susul(sid: String, x: Sesi, wajib: Boolean) = synchronized(x) {
        var pertama = wajib
        do {
            val d = gudang.sejak(x.rev, UKURAN)
            if (d.rekam.isEmpty() && !pertama) return
            pertama = false
            x.rev = d.rev
            ke(sid, Pesan.Data(d.rekam, d.rev, d.lagi, System.currentTimeMillis()))
        } while (d.lagi)
    }
}

interface GudangAnggota {
    val rev: Long
    fun terimaData(d: Pesan.Data)
    fun tunda(): List<Perubahan>
    fun sampai(id: Map<String, Long>)
    fun aiTunda(): List<Pesan.MintaAi>
    fun aiJawab(p: Pesan.JawabAi)
    fun diterima(id: String)
    fun ditolak()
    fun dikeluarkan()
}

/** Sisi HP anggota. Bila `undangan` terisi, HP ini sedang meminta bergabung. */
class Peserta(private val kunci: KunciHp, private val pemilik: ByteArray, private val gudang: GudangAnggota, private val versi: Int,
              private val undangan: Undangan?, private val nama: String, private val karcis: String, private val kirim: (String) -> Unit) {
    private val nonce = acak(16)
    private var saluran: Saluran? = null
    @Volatile private var siap = false

    fun mulai() = kirim("h|${kunci.umum.b64()}|${nonce.b64()}|${undangan?.let { sha256("cari" + it.tiket).hex() } ?: ""}")
    @Synchronized private fun ke(p: Pesan) { saluran?.let { kirim("c|" + it.tutup(p.teks())) } }

    fun terima(s: String) {
        if (s.startsWith("h|")) {
            if (saluran != null) return
            saluran = Saluran.buat(kunci, pemilik, nonce + s.drop(2).dariB64() + (undangan?.tiket ?: "").toByteArray(), false)
            return ke(if (undangan != null) Pesan.MintaGabung(nama, karcis) else Pesan.Halo(gudang.rev, versi))
        }
        when (val p = pesan(saluran?.buka(s.removePrefix("c|")) ?: return)) {
            is Pesan.Data -> { gudang.terimaData(p); if (!p.lagi && !siap) { siap = true; dorong() } }
            is Pesan.Sampai -> { gudang.sampai(p.id); dorong() }
            is Pesan.JawabAi -> gudang.aiJawab(p)
            is Pesan.Diterima -> gudang.diterima(p.id)
            Pesan.Ditolak -> gudang.ditolak()
            Pesan.Keluar -> gudang.dikeluarkan()
            else -> {}
        }
    }

    private val aiTerkirim = HashSet<String>()

    /** Mengirim semua yang masih antre di HP ini. */
    fun dorong() {
        if (!siap) return
        gudang.tunda().take(UKURAN).takeIf { it.isNotEmpty() }?.let { ke(Pesan.Ubahan(it)) }
        gudang.aiTunda().filter { synchronized(aiTerkirim) { aiTerkirim.add(it.id) } }.forEach(::ke)
    }
}
