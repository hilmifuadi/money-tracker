package io.github.hilmifuadi.sobatkas

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.time.LocalDate

/** Perubahan yang baru diusulkan Soka; tidak berlaku sebelum disetujui. */
class Usul(val judul: String, val sebelum: String, val sesudah: String, val terapkan: () -> (() -> Unit))
/** `ulang` berisi kalimat yang belum dipahami mode Cepat, supaya bisa ditanyakan ke AI. */
class Balasan(val teks: String, val urung: (() -> Unit)? = null, val usul: Usul? = null, val ulang: String? = null) { var lewatAi: Boolean? = null }

object Antrean {
    val kerja = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kunci = Mutex()
    private lateinit var app: Context
    /** Sedang latihan screenshot: hasilnya ditampilkan tetapi tidak disimpan. */
    val latihan = MutableStateFlow(false)
    val hasilLatihan = MutableStateFlow("")
    val balasan = MutableStateFlow<Balasan?>(null)

    val konteks: Context get() = app
    fun mulai(c: Context) { app = c }

    fun kecilkan(c: Context, uri: Uri): ByteArray {
        val b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, i, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // Struk panjang tetap terbaca: yang dibatasi lebar 1080 dan tinggi 3200.
            val s = minOf(1f, 1080f / i.size.width, 3200f / i.size.height)
            d.setTargetSize((i.size.width * s).toInt().coerceAtLeast(1), (i.size.height * s).toInt().coerceAtLeast(1))
        }
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
    }

    /** Null bila gambarnya tidak bisa dibuka. `id` sama dengan tanda notifikasinya, jadi ketukan kedua tidak mencatat dua kali. */
    fun gambar(uri: Uri, waktu: Long, id: String = idBaru()): String? {
        if (Gudang.antre.value.any { it.id == id }) return id
        Kabar.membaca(id)
        val g = runCatching { kecilkan(app, uri) }.getOrNull() ?: run { Kabar.hasil(id, "Gambarnya nggak kebuka", "Mungkin sudah dihapus. Kamu bisa menulisnya sendiri.", emptyList(), true); return null }
        return gambar(g, waktu, id)
    }
    fun gambar(g: ByteArray, waktu: Long, id: String): String {
        Gudang.antrekan(Antre(id, GAMBAR, if (latihan.value) "latihan" else "", waktu, "", "antre", 0, 0, ""), g)
        dorong()
        return id
    }

    fun dorong() { if (Hp.anggota) { Jembatan.adaUbahan(); jadwalkan(60_000) } else kerja.launch { proses() } }

    fun dariAnggota(anggota: String, p: Pesan.MintaAi) {
        val lama = Gudang.antre.value.firstOrNull { it.id == p.id }
        if (lama?.status == "selesai") { Jembatan.jawabAi(anggota, JSON.decodeFromString(Pesan.JawabAi.serializer(), lama.hasil)); return }
        if (lama != null) return
        val g = p.gambar.takeIf { it.isNotEmpty() && it.length < 3_000_000 }?.dariB64()
        if (g == null && p.teks.isBlank()) return
        Gudang.antrekan(Antre(p.id, if (g != null) GAMBAR else KALIMAT, p.teks.take(500), p.waktu, anggota, "antre", 0, 0, ""), g)
        if (g == null) Gudang.ucap(anggota, p.teks.take(500), false)
        kerja.launch { proses() }
    }

    suspend fun proses() = kunci.withLock {
        if (!Hp.pemilik) return@withLock
        val siap = Gudang.antre.value.filter { it.status !in setOf("selesai", "batal") && it.berikut <= System.currentTimeMillis() }
        for ((i, a) in siap.withIndex()) { val g = (if (Hp.ai.isEmpty()) Gagal.KUNCI.also { tandai(a, it) } else satu(a)) ?: continue
            siap.drop(i + 1).forEach { tandai(it, g) }; break // sisanya terhalang hal yang sama, jadi ikut dikabari
        }
        Gudang.antre.value.filter { it.status in setOf("gangguan", "habis", "offline") }.minOfOrNull { it.berikut }?.let { jadwalkan(maxOf(5_000, it - System.currentTimeMillis())) }
    }

    /** Mengembalikan alasannya bila sisa antrean pasti terhalang juga. */
    private fun satu(a: Antre): Gagal? {
        var akhir = Gagal.GANGGUAN
        for (k in Hp.ai) try {
            Gudang.catatPakai(a.asal.ifEmpty { PEMILIK })
            if (a.jenis == GAMBAR) {
                val g = Gudang.gambar(a.id) ?: run { Gudang.ubahAntre(a.id, "batal"); Kabar.tutup(a.id); return null }
                hasilGambar(a, Ai.bacaGambar(k, Gudang.buku.value, g))
            } else {
                val n = Ai.pahami(k, Gudang.buku.value, a.teks, ingatan(Gudang.bincang.value, a.asal.ifEmpty { PEMILIK }, a.teks))
                if (a.asal.isEmpty()) { selesai(a, ""); sampaikan(jalankan(n), true) }
                else { Gudang.ucap(a.asal, n.balasan.ifEmpty { "(${n.aksi})" }, true); selesai(a, "", JSON.encodeToString(Niat.serializer(), n)) }
            }
            return null
        } catch (e: GagalAi) { akhir = e.jenis; if (akhir == Gagal.OFFLINE) break } catch (_: Exception) { akhir = Gagal.GANGGUAN } // jawaban AI yang tidak sesuai skema
        tandai(a, akhir)
        return akhir.takeIf { it != Gagal.GANGGUAN }
    }
    private fun tandai(a: Antre, g: Gagal) {
        val status = g.name.lowercase()
        val jeda = when (g) { Gagal.GANGGUAN -> if (a.coba == 0) 60_000L else minOf(900_000L * a.coba, 6 * 3_600_000L); Gagal.HABIS -> 3_600_000L; Gagal.OFFLINE -> 30_000L; Gagal.KUNCI -> Long.MAX_VALUE / 2 }
        Gudang.ubahAntre(a.id, status, a.coba + 1, if (g == Gagal.KUNCI) Long.MAX_VALUE else System.currentTimeMillis() + jeda)
        if (a.status != status) tunda(a, g)
    }

    private fun kalimatTunda(g: Gagal, pemilik: Boolean) = when (g) {
        Gagal.HABIS -> "Jatah AI hari ini habis. Sudah kusimpan, nanti kubaca sendiri."
        Gagal.GANGGUAN -> "AI-nya lagi gangguan, nanti kubaca lagi."
        Gagal.OFFLINE -> "Lagi nggak ada internet. Kubaca begitu tersambung."
        Gagal.KUNCI -> if (!pemilik) "AI sedang berhenti, pemilik sudah dikabari." else if (Hp.ai.isEmpty()) "Aku belum punya kunci AI, jadi gambarnya kusimpan dulu." else "Kunci AI-nya ditolak penyedia. Yuk dicek."
    }
    private fun tunda(a: Antre, g: Gagal) {
        val sendiri = a.asal.isEmpty() && a.jenis == GAMBAR
        if (g == Gagal.KUNCI && !sendiri) Kabar.kunciAi(kalimatTunda(g, true))
        if (a.asal.isNotEmpty()) Jembatan.jawabAi(a.asal, Pesan.JawabAi(a.id, kabar = kalimatTunda(g, false), selesai = false))
        else if (sendiri) Kabar.belum(a.id, kalimatTunda(g, true), a.coba > 0, g == Gagal.KUNCI)
        else balasan.value = Balasan(kalimatTunda(g, true))
    }
    private fun selesai(a: Antre, kabar: String, niat: String = "", tx: List<String> = emptyList()) {
        val j = Pesan.JawabAi(a.id, niat, kabar, tx)
        Gudang.ubahAntre(a.id, "selesai", hasil = JSON.encodeToString(Pesan.JawabAi.serializer(), j))
        if (a.asal.isNotEmpty()) Jembatan.jawabAi(a.asal, j)
    }

    private fun hasilGambar(a: Antre, b: Bacaan) {
        val siapa = a.asal.ifEmpty { PEMILIK }
        val h = periksa(Gudang.buku.value, b, a.waktu, siapa, if (a.asal.isEmpty()) Hp.akunHp else emptySet(), a.id)
        if (a.teks == "latihan") {
            Gudang.buangGambar(a.id); selesai(a, "")
            hasilLatihan.value = h.catat.firstOrNull()?.let { "${rupiah(it.nominal)}, ${it.nama}" } ?: "Aku nggak nemu transaksinya."
            return Kabar.hasil(a.id, "Latihan berhasil", hasilLatihan.value + ". Ini cuma latihan, jadi nggak kusimpan.", emptyList())
        }
        val catat = h.catat.mapIndexed { i, t -> "${a.id}-$i" to t }
        if (catat.isNotEmpty()) Gudang.simpan(catat, siapa) else Gudang.buangGambar(a.id)
        val kabar = ringkas(h, b.alasan)
        selesai(a, kabar, tx = catat.map { it.first })
        if (a.asal.isEmpty()) tampilkan(a.id, kabar, catat.map { it.first })
    }

    private fun ringkas(h: HasilBaca, alasan: String): String {
        val jelas = h.catat.filter { it.tanya == null }
        return listOfNotNull(
            jelas.singleOrNull()?.let { t -> "${rupiah(t.nominal)}, ${t.nama}, ${rincian(t)}" } ?: jelas.takeIf { it.size > 1 }?.let { "${it.size} transaksi, total ${rupiah(it.sumOf { t -> t.nominal })}" },
            h.catat.count { it.tanya != null }.takeIf { it > 0 }?.let { "$it perlu kutanyakan" },
            h.sudahAda.size.takeIf { it > 0 }?.let { if (it == 1) "sudah tercatat sebelumnya" else "$it sudah tercatat sebelumnya" },
            h.ditolak.firstOrNull()?.let { "$it, jadi nggak kucatat" },
        ).joinToString(". ").ifEmpty { "Ini bukan transaksi, jadi nggak ada yang kucatat. ${alasan.take(120)}".trim() }
    }
    fun rincian(t: Transaksi): String { val b = Gudang.buku.value; return if (t.jenis == Jenis.PINDAH) "${b.namaAkun(t.akun)} ke ${b.namaAkun(t.ke)}" else listOf(when (t.jenis) { Jenis.MASUK -> "Pemasukan"; Jenis.SESUAI -> "Penyesuaian"; else -> t.bagian.joinToString(" + ") { b.namaKategori(it.kategori) } }, b.namaAkun(t.akun)).filter { it.isNotEmpty() }.joinToString(", ") }

    private fun tampilkan(id: String, kabar: String, tx: List<String>) {
        val soal = Gudang.buku.value.tanya.firstOrNull { it.id in tx }
        if (soal != null) Kabar.soal(id, soal.id, soal.isi, if (tx.size > 1) "Dari gambar ini: $kabar." else "") else Kabar.hasil(id, if (tx.isEmpty()) "Nggak ada yang baru" else "Tercatat!", kabar, tx)
    }

    /** Di HP anggota: balasan dari HP pemilik. */
    fun jawabanPemilik(p: Pesan.JawabAi) {
        val a = Gudang.antre.value.firstOrNull { it.id == p.id } ?: return
        if (!p.selesai) { Gudang.ubahAntre(a.id, "menunggu"); if (a.jenis == GAMBAR) Kabar.belum(a.id, p.kabar, a.status == "menunggu") else balasan.value = Balasan(p.kabar); return }
        Gudang.ubahAntre(a.id, "selesai")
        if (a.jenis == GAMBAR) tampilkan(a.id, p.kabar, p.tx) else sampaikan(jalankan(JSON.decodeFromString(Niat.serializer(), p.niat)), true)
    }

    fun jadwalkan(jeda: Long) { app.getSystemService(JobScheduler::class.java).schedule(JobInfo.Builder(2, ComponentName(app, Pekerja::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(jeda).build()) }

    // ---------- Percakapan
    fun bilang(kalimat: String, mode: String = if (Hp.adaAi) Hp.modeSoka else "cepat") {
        val s = kalimat.trim().take(500); if (s.isEmpty()) return
        Gudang.ucap(Hp.saya, s, false)
        balasan.value = null
        val b = Gudang.buku.value
        if (mode != "ai") {
            bacaKalimat(b, s, Hp.kini(), Hp.saya)?.let { return sampaikan(catat(it), false) }
            bacaPertanyaan(b, s, LocalDate.now())?.let { return sampaikan(Balasan(jawab(b, it, LocalDate.now())), false) }
        }
        if (mode == "cepat") return sampaikan(Balasan(if (sepertiTanya(s)) "Pertanyaan itu belum kupahami tanpa AI. Coba \"berapa makan minggu ini\" atau \"uang makan per hari sampai tanggal 25\"." else if (bacaNominal(s) == null) "Berapa harganya? Coba \"kopi 20 ribu\"." else "Kalimat itu belum kupahami tanpa AI. Coba yang lebih singkat, misalnya \"kopi 20 ribu bca\".", ulang = s.takeIf { Hp.adaAi }), false)
        balasan.value = Balasan("Sebentar, kupikirkan…")
        Gudang.antrekan(Antre(idBaru(), KALIMAT, s, Hp.kini(), "", "antre", 0, 0, ""))
        dorong()
    }
    private fun sampaikan(b: Balasan, lewatAi: Boolean? = null) { b.lewatAi = lewatAi; Gudang.ucap(Hp.saya, b.teks, true); balasan.value = b }

    fun catat(l: List<Transaksi>): Balasan {
        val id = l.map { idBaru() to it }
        val urung = Gudang.simpan(id)
        val jelas = l.filter { it.tanya == null }
        val teks = if (jelas.isEmpty()) "Ada yang perlu kutanyakan dulu. Lihat di layar utama, ya." else if (jelas.size == 1) "Tercatat ${rupiah(jelas[0].nominal)}, ${jelas[0].nama}, ${rincian(jelas[0])}." else "${jelas.size} tercatat, total ${rupiah(jelas.sumOf { it.nominal })}."
        return Balasan(teks, urung)
    }

    /** Menjalankan maksud dari AI. Selain mencatat, semuanya hanya diusulkan. */
    private fun jalankan(n: Niat): Balasan {
        val b = Gudang.buku.value; val hari = LocalDate.now()
        fun kat(s: String) = b.kategori.firstOrNull { it.isi.nama.equals(s.trim(), true) }?.id
        val r = b.rencana
        return when (n.aksi) {
            "catat" -> periksa(b, Bacaan(n.transaksi.map { it.copy(akun = it.akun.ifBlank { if (it.jenis == "masuk") "" else "Tunai" }, akun_tujuan = it.akun_tujuan.ifBlank { if (it.jenis == "masuk") it.akun.ifBlank { "Tunai" } else "" }) }), Hp.kini(), Hp.saya, Hp.akunHp).catat
                .takeIf { it.isNotEmpty() }?.let { l -> if (l.all { it.nominal == 0L }) Balasan("Berapa harganya? Coba \"kopi 20 ribu\".") else catat(l.filter { it.nominal > 0 }) } ?: Balasan("Aku belum nangkap yang mau dicatat.")
            "tanya" -> { val k = kat(n.kategori); val akun = cariAkun(b, n.akun, "", Hp.akunHp); val asing = n.kategori.trim().takeIf { k == null && it.isNotEmpty() }
                if (akun == null && n.akun.isNotBlank()) Balasan("Aku nggak nemu akun ${n.akun.trim()}.")
                else if (asing != null && n.ukuran in setOf("per_hari", "sisa_anggaran")) Balasan("Aku nggak nemu kategori $asing.")
                else Balasan(jawab(b, Pertanyaan(n.ukuran, k, akun, n.nama.ifBlank { asing.orEmpty() }, bacaTanggal(n.dari), bacaTanggal(n.sampai)), hari)) }
            "ubah", "hapus" -> {
                val x = b.tx.firstOrNull { (_, t) -> (n.cari_nama.isBlank() || t.nama.contains(n.cari_nama.trim(), true)) && (n.cari_nominal == 0L || t.nominal == n.cari_nominal) && (bacaTanggal(n.cari_tanggal)?.let { it == t.waktu.tanggal() } ?: true) }
                if (x == null || (n.cari_nama.isBlank() && n.cari_nominal == 0L)) Balasan("Aku nggak nemu catatannya. Coba sebut nama dan harganya.")
                else {
                    val t = x.isi; fun baris(t: Transaksi) = "${t.nama}, ${rupiah(t.nominal)}, ${rincian(t)}, ${t.waktu.tanggal().pendek()}"
                    if (n.aksi == "hapus") Balasan("Yang ini mau dihapus?", usul = Usul("Hapus catatan", baris(t), "Pindah ke tempat sampah, 30 hari") { Gudang.simpan(x.id to null) })
                    else {
                        val nominal = n.nominal.takeIf { it > 0 } ?: t.nominal; val k = kat(n.kategori)
                        val baru = t.copy(nominal = nominal, nama = n.nama.trim().ifEmpty { t.nama }, akun = cariAkun(b, n.akun, "", Hp.akunHp) ?: t.akun, bagian = if (t.bagian.isEmpty()) t.bagian else if (k != null) listOf(Bagian(k, nominal)) else skala(t.bagian, nominal),
                            waktu = bacaTanggal(n.tanggal)?.let { t.waktu + (it.toEpochDay() - t.waktu.tanggal().toEpochDay()) * 86_400_000 } ?: t.waktu)
                        if (baru == t) Balasan("Apa yang mau diubah dari ${baris(t)}?") else Balasan("Begini jadinya?", usul = Usul("Ubah catatan", baris(t), baris(baru)) { Gudang.simpan(x.id to baru) })
                    }
                }
            }
            "anggaran", "tabungan", "tagihan" -> if (!Hp.pemilik) Balasan("Yang mengatur itu pemilik Buku.") else when (n.aksi) {
                "anggaran" -> { val k = kat(n.kategori)
                    if (n.nominal <= 0) Balasan("Berapa jatahnya?") else if (k == null) Balasan("Begini jadinya?", usul = Usul("Anggaran total", r.total?.let(::rupiah) ?: "Belum diatur", rupiah(n.nominal)) { Gudang.simpan("rencana" to r.copy(total = n.nominal)) })
                    else Balasan("Begini jadinya?", usul = Usul("Jatah ${b.namaKategori(k)}", r.jatah[k]?.let(::rupiah) ?: "Belum diatur", rupiah(n.nominal)) { Gudang.simpan("rencana" to r.copy(jatah = r.jatah + (k to n.nominal))) }) }
                "tabungan" -> (r.tabungan + n.nominal).let { j -> if (n.nominal == 0L || j < 0) Balasan("Berapa yang mau ditabung? Tabunganmu sekarang ${rupiah(r.tabungan)}.") else Balasan("Begini jadinya?", usul = Usul("Tabungan", rupiah(r.tabungan), rupiah(j)) { Gudang.simpan("rencana" to r.copy(tabungan = j)) }) }
                else -> { val j = bacaTanggal(n.tanggal) ?: hari.plusMonths(1); val akun = cariAkun(b, n.akun, "", Hp.akunHp) ?: b.akun.firstOrNull()?.id
                    if (n.nominal <= 0 || n.nama.isBlank() || akun == null) Balasan("Tagihan apa, dan berapa?") else Balasan("Begini jadinya?", usul = Usul("Tagihan baru", "Belum ada", "${n.nama}, ${rupiah(n.nominal)}, tiap bulan mulai ${j.pendek()}") { Gudang.simpan(idBaru() to Tagihan(n.nama.trim(), n.nominal, kat(n.kategori) ?: KAT_LAIN, akun, jatuh = j.toEpochDay(), tanggal = j.dayOfMonth)) }) }
            }
            else -> Balasan(n.balasan.take(300).ifEmpty { "Aku cuma jago ngurus catatan uang, hehe." })
        }
    }

    fun terapkanUsul(u: Usul) { sampaikan(Balasan("Beres, ${u.judul.lowercase()} diperbarui.", u.terapkan())) }

    // ---------- Menjawab pertanyaan Soka
    fun jawabSoal(id: String, jawaban: String) {
        val t = Gudang.buku.value.rekam[id]?.takeIf { it.hapus == null }?.isi as? Transaksi ?: return
        val b = Gudang.buku.value
        val baru = when {
            jawaban == "lewati" -> null
            jawaban.startsWith("akun:") -> t.copy(akun = jawaban.drop(5), tanya = null)
            jawaban == "masuk" -> t.copy(jenis = Jenis.MASUK, bagian = emptyList(), tanya = null)
            jawaban == "keluar" -> t.copy(jenis = Jenis.KELUAR, bagian = t.bagian.ifEmpty { listOf(Bagian(tebakKategori(b, t.nama), t.nominal)) }, tanya = null)
            else -> t.copy(tanya = null)
        }
        // Satu jawaban bisa membuka pertanyaan berikutnya: jenisnya jelas, tetapi akunnya belum.
        Gudang.simpan(id to baru?.let { if (it.nominal <= 0) it.copy(tanya = Tanya.NOMINAL) else if (it.akun.isEmpty()) it.copy(tanya = Tanya.AKUN) else it })
    }
}

/**
 * Pertanyaan orang ini sebelum `kalimat`, supaya lanjutan seperti "kalau transport?" dipahami AI. Kalimat catatan tidak ikut supaya tidak tercatat dua kali, dan jawaban Soka tidak ikut karena berisi saldo.
 * shortcut: di HP pemilik, pertanyaan anggota yang dijawab cepat di HP-nya sendiri tidak diketahui; kirim lewat Pesan.MintaAi bila lanjutan anggota sering gagal.
 */
fun ingatan(l: List<Bincang>, siapa: String, kalimat: String): List<String> {
    val punya = l.filter { it.siapa == siapa && !it.soka }; val i = punya.indexOfLast { it.teks == kalimat }; if (i < 0) return emptyList()
    return punya.take(i).filter { it.waktu > punya[i].waktu - 30 * 60_000 && it.teks != kalimat && sepertiTanya(it.teks) }.takeLast(3).map { it.teks }
}

/** Nasib yang masih menunggu dibaca di HP ini, untuk layar utama. `pemilik` kosong bila HP ini pemiliknya. Null bila tidak ada. */
fun kalimatAntre(l: List<Antre>, pemilik: String, sambung: Sambungan): String? {
    val t = l.filter { it.asal.isEmpty() && it.status !in setOf("selesai", "batal") }.ifEmpty { return null }
    val apa = t.map { it.jenis }.distinct().singleOrNull() ?: "gambar atau kalimat"; val s = t.map { it.status }.toSet()
    val nasib = if (pemilik.isNotEmpty()) when { sambung == Sambungan.PEMILIK_MATI -> "menunggu HP $pemilik tersambung"; sambung != Sambungan.TERSAMBUNG -> "menunggu sambungan ke HP $pemilik"; "antre" in s -> "sedang dibaca lewat HP $pemilik"; else -> "menunggu AI di HP $pemilik" }
        else when { "kunci" in s -> "menunggu kunci AI"; "habis" in s -> "menunggu jatah AI terisi lagi"; "offline" in s -> "menunggu internet"; "gangguan" in s -> "menunggu AI pulih"; else -> "sedang kubaca" }
    return "${t.size} $apa $nasib. Belum dihitung ke saldo."
}

/** Menyesuaikan bagian ke nominal baru tanpa mengubah perbandingannya. */
fun skala(b: List<Bagian>, total: Long): List<Bagian> {
    val lama = b.sumOf { it.nominal }; if (b.size <= 1 || lama <= 0) return b.take(1).map { it.copy(nominal = total) }
    val h = b.map { it.copy(nominal = (it.nominal.toDouble() * total / lama).toLong()) }; val i = h.indices.maxBy { h[it].nominal }
    return h.mapIndexed { j, g -> if (j == i) g.copy(nominal = g.nominal + total - h.sumOf { it.nominal }) else g }.filter { it.nominal > 0 }
}
