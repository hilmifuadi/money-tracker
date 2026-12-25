package io.github.hilmifuadi.sobatkas

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

const val GAMBAR = "gambar"
const val KALIMAT = "kalimat"

/** Yang menunggu dibaca AI. `asal` berisi id anggota bila datang dari HP lain. */
data class Antre(val id: String, val jenis: String, val teks: String, val waktu: Long, val asal: String, val status: String, val coba: Int, val berikut: Long, val hasil: String)
data class Bincang(val id: Long, val siapa: String, val teks: String, val soka: Boolean, val waktu: Long)
class Versi(val isi: Isi, val ubah: Long, val oleh: String, val hapus: Long?)
@Serializable data class IsiCadangan(val versi: Int, val dibuat: Long, val rekam: List<Rekam>, val peti: Peti? = null)

/** Satu-satunya pintu ke database. Buku dimuat utuh ke memori dan dibaca layar dari sana. */
object Gudang {
    private lateinit var db: SupportSQLiteDatabase
    val buku = MutableStateFlow(Buku())
    val antre = MutableStateFlow<List<Antre>>(emptyList())
    val bincang = MutableStateFlow<List<Bincang>>(emptyList())
    /** Dipanggil setelah catatan berubah di HP ini. */
    var setelahUbah: () -> Unit = {}
    var setelahAntreKirim: () -> Unit = {}

    fun mulai(c: Context) {
        System.loadLibrary("sqlcipher")
        val helper = SupportOpenHelperFactory("x'${Hp.kunciDb()}'".toByteArray()).create(SupportSQLiteOpenHelper.Configuration.builder(c).name("buku.db").callback(object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE rekam (id TEXT PRIMARY KEY, isi TEXT NOT NULL, ubah INTEGER NOT NULL, oleh TEXT NOT NULL, hapus INTEGER, rev INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX rekam_rev ON rekam(rev)")
                db.execSQL("CREATE TABLE riwayat (id TEXT NOT NULL, isi TEXT NOT NULL, ubah INTEGER NOT NULL, oleh TEXT NOT NULL, hapus INTEGER)")
                db.execSQL("CREATE INDEX riwayat_id ON riwayat(id)")
                db.execSQL("CREATE TABLE tunda (id TEXT PRIMARY KEY, dasar INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE antre (id TEXT PRIMARY KEY, jenis TEXT NOT NULL, teks TEXT NOT NULL, waktu INTEGER NOT NULL, asal TEXT NOT NULL, status TEXT NOT NULL, coba INTEGER NOT NULL, berikut INTEGER NOT NULL, hasil TEXT NOT NULL)")
                db.execSQL("CREATE TABLE gambar (id TEXT PRIMARY KEY, data BLOB NOT NULL)")
                db.execSQL("CREATE TABLE bincang (id INTEGER PRIMARY KEY AUTOINCREMENT, siapa TEXT NOT NULL, teks TEXT NOT NULL, soka INTEGER NOT NULL, waktu INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE pakai (hari INTEGER NOT NULL, siapa TEXT NOT NULL, n INTEGER NOT NULL, PRIMARY KEY (hari, siapa))")
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }).build())
        db = helper.writableDatabase
        // Hanya menambah tabel, jadi nomor versi database tetap dan versi app yang lama masih bisa membukanya.
        db.execSQL("CREATE TABLE IF NOT EXISTS kirim (id TEXT PRIMARY KEY, ubah INTEGER NOT NULL, galat TEXT NOT NULL)")
        bersihkan()
        muat()
    }

    private fun bersihkan() {
        val kini = System.currentTimeMillis()
        // Hanya transaksi yang dibuang setelah 30 hari; anggota yang dikeluarkan perlu tetap dikenali.
        val lama = kini - 30L * 86_400_000
        db.execSQL("DELETE FROM rekam WHERE hapus IS NOT NULL AND hapus < $lama AND isi LIKE '{\"t\":\"tx\"%' AND id NOT IN (SELECT id FROM tunda)")
        db.execSQL("DELETE FROM riwayat WHERE ubah < ${kini - 180L * 86_400_000}")
        db.execSQL("DELETE FROM antre WHERE status IN ('selesai','batal') AND waktu < ${kini - 7L * 86_400_000}")
    }

    private fun <T> tanya(sql: String, vararg a: Any, f: (Cursor) -> T): List<T> = db.query(sql, a).use { c -> buildList { while (c.moveToNext()) add(f(c)) } }
    private fun rekam(c: Cursor) = Rekam(c.getString(0), JSON.decodeFromString(Isi.serializer(), c.getString(1)), c.getLong(2), c.getString(3), if (c.isNull(4)) null else c.getLong(4))
    private inline fun <T> bungkus(f: () -> T): T { db.beginTransaction(); try { return f().also { db.setTransactionSuccessful() } } finally { db.endTransaction() } }

    @Synchronized private fun muat() {
        // shortcut: seluruh Buku dimuat sekaligus; pindah ke kueri per periode bila catatannya puluhan ribu
        buku.value = Buku(tanya("SELECT id, isi, ubah, oleh, hapus FROM rekam") { rekam(it) }.associateBy { it.id })
        muatAntre(); muatBincang()
    }
    private fun muatAntre() { antre.value = tanya("SELECT id, jenis, teks, waktu, asal, status, coba, berikut, hasil FROM antre ORDER BY waktu") { Antre(it.getString(0), it.getString(1), it.getString(2), it.getLong(3), it.getString(4), it.getString(5), it.getInt(6), it.getLong(7), it.getString(8)) } }
    private fun muatBincang() { bincang.value = tanya("SELECT id, siapa, teks, soka, waktu FROM bincang ORDER BY id DESC LIMIT 300") { Bincang(it.getLong(0), it.getString(1), it.getString(2), it.getInt(3) == 1, it.getLong(4)) }.reversed() }

    private fun tulis(r: Rekam, riwayat: Rekam?) {
        if (riwayat != null && riwayat.isi is Transaksi && riwayat != r)
            db.execSQL("INSERT INTO riwayat VALUES (?,?,?,?,?)", arrayOf<Any?>(riwayat.id, JSON.encodeToString(Isi.serializer(), riwayat.isi), riwayat.ubah, riwayat.oleh, riwayat.hapus))
        db.execSQL("INSERT OR REPLACE INTO rekam VALUES (?,?,?,?,?,(SELECT COALESCE(MAX(rev),0)+1 FROM rekam))", arrayOf<Any?>(r.id, JSON.encodeToString(Isi.serializer(), r.isi), r.ubah, r.oleh, r.hapus))
    }

    // ---------- Mengubah Buku
    /** Isi null berarti hapus. Mengembalikan cara mengurungkannya. */
    fun simpan(vararg x: Pair<String, Isi?>, oleh: String = Hp.saya): () -> Unit = simpan(x.toList(), oleh)

    fun simpan(x: List<Pair<String, Isi?>>, oleh: String = Hp.saya): () -> Unit {
        val lalu = synchronized(this) {
            val peta = HashMap(buku.value.rekam)
            val semula = x.map { it.first to peta[it.first] }
            bungkus {
                for ((id, isi) in x + tagihanLunas(x)) {
                    val lama = peta[id]
                    if (isi == null && lama == null) continue
                    val ubah = maxOf(Hp.kini(), (lama?.ubah ?: 0) + 1)
                    val r = Rekam(id, isi ?: lama!!.isi, ubah, oleh, if (isi == null) ubah else null)
                    if (Hp.anggota) db.execSQL("INSERT OR IGNORE INTO tunda VALUES (?,?)", arrayOf<Any?>(id, lama?.ubah ?: 0L))
                    tulis(r, lama); antrekanKirim(r, lama); peta[id] = r
                }
            }
            buku.value = Buku(peta)
            semula
        }
        setelahUbah(); setelahAntreKirim()
        return { simpan(lalu.map { (id, r) -> id to r?.takeIf { it.hapus == null }?.isi }, oleh) }
    }

    /** Pembayaran yang cocok dengan sebuah Tagihan memajukan jatuh temponya. Hanya HP pemilik yang mengatur Tagihan. */
    private fun tagihanLunas(x: List<Pair<String, Isi?>>): List<Pair<String, Isi?>> = if (!Hp.pemilik) emptyList() else x.flatMap { (id, isi) ->
        val t = isi as? Transaksi
        if (t == null || t.tanya != null || t.lama || buku.value.rekam[id] != null) emptyList()
        else buku.value.cocokTagihan(t)?.takeIf { g -> x.none { it.first == g.id } }?.let { g -> listOf(id to t.copy(tagihan = g.id), g.id to g.isi.berikut()) }.orEmpty()
    }

    fun riwayat(id: String): List<Versi> = tanya("SELECT isi, ubah, oleh, hapus FROM riwayat WHERE id=? ORDER BY ubah DESC LIMIT 20", id) { Versi(JSON.decodeFromString(Isi.serializer(), it.getString(0)), it.getLong(1), it.getString(2), if (it.isNull(3)) null else it.getLong(3)) }

    @Synchronized fun kosongkanSampah() { bungkus { buku.value.sampah.forEach { db.execSQL("UPDATE rekam SET hapus=1 WHERE id=?", arrayOf<Any?>(it.id)) } }; bersihkan(); muat() }
    @Synchronized fun batalkanImpor(batch: String) {
        bungkus { buku.value.rekam.values.filter { (it.isi as? Transaksi)?.impor == batch }.forEach { antrekanKirim(it.copy(ubah = Hp.kini(), hapus = Hp.kini()), it); db.execSQL("DELETE FROM rekam WHERE id=?", arrayOf<Any?>(it.id)) } }
        muat(); setelahAntreKirim()
    }

    // ---------- Antrean Kirim catatan: satu id satu baris, isinya diambil dari Buku saat dikirim
    private fun antrekanKirim(r: Rekam, lama: Rekam?) {
        val t = r.isi as? Transaksi ?: return
        // Yang belum pernah terjawab belum pernah dikirim. Yang kembali ditanyakan dikabarkan sebagai dihapus sampai dijawab lagi.
        if (!Hp.kirimNyala || !Hp.pemilik || t.tanya != null && (lama?.isi as? Transaksi)?.tanya.let { lama == null || it != null }) return
        antrekanKirim(r.id, maxOf(r.ubah, (lama?.ubah ?: 0) + 1))
    }
    private fun antrekanKirim(id: String, ubah: Long) = db.execSQL("INSERT INTO kirim VALUES (?,?,'') ON CONFLICT(id) DO UPDATE SET ubah=max(ubah, excluded.ubah), galat=''", arrayOf<Any?>(id, ubah))
    @Synchronized fun antrekanLama(sejak: Long) = bungkus { buku.value.tx.forEach { if (it.isi.waktu >= sejak) antrekanKirim(it.id, it.rekam.ubah) } }
    @Synchronized fun antreKirim(batas: Int): List<Kejadian> = tanya("SELECT id, ubah FROM kirim WHERE galat='' ORDER BY ubah LIMIT ?", batas) { Kejadian(it.getString(0), it.getLong(1), buku.value.rekam[it.getString(0)]) }
    /** Yang berubah lagi selama dikirim tetap antre. */
    @Synchronized fun selesaiKirim(l: List<Kejadian>, hasil: Map<String, String>) = bungkus {
        for (k in l) { val galat = hasil[k.id] ?: continue
            if (galat.isEmpty()) db.execSQL("DELETE FROM kirim WHERE id=? AND ubah=?", arrayOf<Any?>(k.id, k.ubah)) else db.execSQL("UPDATE kirim SET galat=? WHERE id=? AND ubah=?", arrayOf<Any?>(galat, k.id, k.ubah)) }
    }
    val jumlahKirim: Int get() = tanya("SELECT COUNT(*) FROM kirim WHERE galat=''") { it.getInt(0) }.single()
    /** Nama catatan dan alasan penolakannya. */
    fun gagalKirim(): List<Pair<String, String>> = tanya("SELECT id, galat FROM kirim WHERE galat<>'' ORDER BY ubah DESC") { ((buku.value.rekam[it.getString(0)]?.isi as? Transaksi)?.nama ?: "Catatan yang dihapus") to it.getString(1) }
    @Synchronized fun ulangiKirim() = db.execSQL("UPDATE kirim SET galat=''")
    @Synchronized fun buangKirim() = db.execSQL("DELETE FROM kirim")

    // ---------- Sinkron, sisi pemilik
    @Synchronized fun sejak(rev: Long, batas: Int): Potongan {
        val r = tanya("SELECT id, isi, ubah, oleh, hapus, rev FROM rekam WHERE rev > ? ORDER BY rev LIMIT ?", rev, batas + 1) { rekam(it) to it.getLong(5) }
        val a = r.take(batas)
        return Potongan(a.map { it.first }, a.lastOrNull()?.second ?: rev, r.size > batas)
    }

    @Synchronized fun terapkan(p: List<Perubahan>, oleh: String): Map<String, Long> {
        val b = buku.value; val peta = HashMap(b.rekam)
        bungkus {
            for (x in p) {
                val lama = peta[x.rekam.id]
                if (lama != null && lama.isi !is Transaksi) continue
                var t = x.rekam.isi as Transaksi
                if (lama == null) {
                    t = t.copy(siapa = oleh)
                    if (t.tanya == null && x.rekam.hapus == null) kembaranDari(b, x.rekam.id, t)?.let { t = t.copy(tanya = Tanya.KEMBAR, mirip = it) }
                }
                val hasil = gabung(lama, x.rekam.copy(isi = t, oleh = oleh), x.dasar)
                // Versi yang kalah tetap bisa dikembalikan dari riwayat.
                if (hasil === lama) {
                    db.execSQL("INSERT INTO riwayat VALUES (?,?,?,?,?)", arrayOf<Any?>(x.rekam.id, JSON.encodeToString(Isi.serializer(), t), x.rekam.ubah, oleh, x.rekam.hapus))
                    tulis(lama, null) // disiarkan ulang, supaya HP yang kalah ikut memakai versi yang menang
                } else {
                    tulis(hasil, lama); antrekanKirim(hasil, lama); peta[hasil.id] = hasil
                    if (lama == null && t.tanya == null && hasil.hapus == null) b.cocokTagihan(t)?.let { g ->
                        val r = g.rekam.copy(isi = g.isi.berikut(), ubah = maxOf(Hp.kini(), g.rekam.ubah + 1)); tulis(r, null); peta[r.id] = r
                    }
                }
            }
        }
        buku.value = Buku(peta); setelahAntreKirim()
        return p.associate { it.rekam.id to (peta[it.rekam.id]?.ubah ?: 0) }
    }

    fun kembaranDari(b: Buku, id: String, t: Transaksi): String? = (b.tx + b.tanya).firstOrNull { (i, l) ->
        i != id && l.nominal == t.nominal && l.akun == t.akun && l.jenis == t.jenis && kotlin.math.abs(l.waktu - t.waktu) <= 10 * 60_000 && l.siapa != t.siapa && (l.ref.isEmpty() || t.ref.isEmpty() || l.ref == t.ref)
    }?.id

    // ---------- Sinkron, sisi anggota
    @Synchronized fun terimaData(d: Pesan.Data) {
        val tunda = tanya("SELECT id FROM tunda") { it.getString(0) }.toSet()
        bungkus { d.rekam.forEach { if (it.id !in tunda) tulis(it, null) } }
        Hp.rev = d.rev; Hp.salinan = System.currentTimeMillis(); Hp.selisihJam = d.jam - System.currentTimeMillis()
        if (d.rekam.isNotEmpty()) muat()
    }
    @Synchronized fun tunda(): List<Perubahan> = tanya("SELECT r.id, r.isi, r.ubah, r.oleh, r.hapus, t.dasar FROM tunda t JOIN rekam r ON r.id=t.id ORDER BY r.ubah LIMIT 500") { Perubahan(rekam(it), it.getLong(5)) }
    @Synchronized fun sampai(id: Map<String, Long>, terkirim: Map<String, Long>) {
        // Yang diubah lagi setelah terkirim tetap antre, dengan versi pemilik sebagai dasarnya.
        bungkus { id.forEach { (i, versi) -> if (buku.value.rekam[i]?.ubah == terkirim[i]) db.execSQL("DELETE FROM tunda WHERE id=?", arrayOf<Any?>(i)) else db.execSQL("UPDATE tunda SET dasar=? WHERE id=?", arrayOf<Any?>(versi, i)) } }
    }
    val idTunda: Set<String> get() = tanya("SELECT id FROM tunda") { it.getString(0) }.toSet()

    // ---------- Antrean AI, gambar, percakapan
    @Synchronized fun antrekan(a: Antre, gambar: ByteArray? = null) {
        bungkus {
            if (gambar != null) db.insert("gambar", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply { put("id", a.id); put("data", gambar) })
            db.execSQL("INSERT OR IGNORE INTO antre VALUES (?,?,?,?,?,?,?,?,?)", arrayOf<Any?>(a.id, a.jenis, a.teks, a.waktu, a.asal, a.status, a.coba, a.berikut, a.hasil))
        }
        muatAntre()
    }
    @Synchronized fun ubahAntre(id: String, status: String, coba: Int = 0, berikut: Long = 0, hasil: String = "") { db.execSQL("UPDATE antre SET status=?, coba=?, berikut=?, hasil=? WHERE id=?", arrayOf<Any?>(status, coba, berikut, hasil, id)); muatAntre() }
    @Synchronized fun bangunkanAntre() { db.execSQL("UPDATE antre SET status='antre', berikut=0 WHERE status IN ('habis','gangguan','kunci','offline')"); muatAntre() }
    @Synchronized fun gambar(id: String): ByteArray? = tanya("SELECT data FROM gambar WHERE id=?", id) { it.getBlob(0) }.firstOrNull()
    @Synchronized fun buangGambar(id: String) = db.execSQL("DELETE FROM gambar WHERE id=?", arrayOf<Any?>(id))
    @Synchronized fun ucap(siapa: String, teks: String, soka: Boolean) { db.execSQL("INSERT INTO bincang(siapa,teks,soka,waktu) VALUES (?,?,?,?)", arrayOf<Any?>(siapa, teks.take(2000), if (soka) 1 else 0, System.currentTimeMillis())); muatBincang() }
    @Synchronized fun hapusBincang() { db.execSQL("DELETE FROM bincang"); muatBincang() }
    @Synchronized fun catatPakai(siapa: String) { val h = java.time.LocalDate.now().toEpochDay(); db.execSQL("INSERT OR IGNORE INTO pakai VALUES (?,?,0)", arrayOf<Any?>(h, siapa)); db.execSQL("UPDATE pakai SET n=n+1 WHERE hari=? AND siapa=?", arrayOf<Any?>(h, siapa)) }
    fun pemakaian(sejakHari: Long): Map<String, Int> = tanya("SELECT siapa, SUM(n) FROM pakai WHERE hari>=? GROUP BY siapa", sejakHari) { it.getString(0) to it.getInt(1) }.toMap()

    // ---------- Cadangan
    fun isiCadangan(peti: Peti?): ByteArray = JSON.encodeToString(IsiCadangan.serializer(), IsiCadangan(1, Hp.kini(), buku.value.rekam.values.toList(), peti)).toByteArray()

    @Synchronized fun pulihkan(x: IsiCadangan) {
        bungkus { kosong(); x.rekam.forEach { tulis(it, null) } }
        muat()
    }
    private fun kosong() = listOf("rekam", "riwayat", "tunda", "antre", "gambar", "bincang", "pakai", "kirim").forEach { db.execSQL("DELETE FROM $it") }
    @Synchronized fun kosongkan() { bungkus { kosong() }; db.execSQL("VACUUM"); muat() }

    fun namaOrang(id: String): String = when (id) {
        PEMILIK -> buku.value.info?.pemilik ?: "Pemilik"
        else -> (buku.value.rekam[id]?.isi as? Anggota)?.nama ?: if (id == Hp.saya) Hp.namaku else "Seseorang"
    }
}
