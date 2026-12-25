package io.github.hilmifuadi.sobatkas

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.net.ConnectivityManager
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

/** Kirim catatan ke alamat milikku. Hanya HP pemilik yang mengirim, supaya catatan anggota tidak terkirim dua kali. */
object Kirim {
    // Pengalihan tidak diikuti: catatan dan token hanya boleh sampai ke alamat yang diisi pengguna.
    private val http = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).connectTimeout(15, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).writeTimeout(15, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build()
    private val kunci = Mutex()
    private val aktif get() = Hp.kirimNyala && Hp.pemilik && Hp.terkunci.isEmpty()
    private val c get() = Antrean.konteks

    fun alamatSah(s: String) = s.toHttpUrlOrNull()?.let { it.isHttps && it.username.isEmpty() && it.password.isEmpty() } == true
    val siap get() = Hp.kirimAlamat.isNotEmpty() && Hp.kirimToken.isNotEmpty()

    /** Mengganti alamat atau token tidak menghapus antrean, dan melepas kiriman yang tertahan. */
    suspend fun atur(alamat: String, token: String) { kunci.withLock { Hp.kirimAlamat = alamat; Hp.kirimToken = token; lepas() }; dorong() }

    /** `sejak` null berarti catatan yang sudah ada tidak dikirim. */
    fun nyalakan(sejak: Long?) { Hp.kirimNyala = true; Hp.kirimTawar = false; if (sejak != null) Gudang.antrekanLama(sejak); tandai(true); dorong() }
    fun matikan(buang: Boolean) { Hp.kirimNyala = false; if (buang) Gudang.buangKirim(); tandai(false); c.getSystemService(JobScheduler::class.java).cancel(PEKERJAAN) }
    /** Ikut Buku, supaya anggota tahu catatannya disalin ke alamat lain. */
    private fun tandai(ya: Boolean) { Gudang.buku.value.info?.let { if (it.salinan != ya) Gudang.simpan("info" to it.copy(salinan = ya)) } }
    /** HP yang baru menjadi pemilik tidak mengirim apa pun sebelum dinyalakan sendiri. */
    fun tawarkanLagi() { if (Gudang.buku.value.info?.salinan == true) Hp.kirimTawar = true; Hp.kirimNyala = false; tandai(false) }
    private fun lepas() { Hp.kirimTahan = false; Hp.kirimCoba = 0; Hp.kirimBerikut = 0; Hp.kirimGalat = "" }

    /** Dipanggil setiap ada catatan yang berubah, app dibuka, atau internet kembali. */
    fun dorong() {
        if (!aktif || Hp.kirimTahan) return
        Antrean.kerja.launch { if (Gudang.antreKirim(1).isNotEmpty()) { jadwalkan(maxOf(60_000, Hp.kirimBerikut - System.currentTimeMillis())); proses() } }
    }
    private fun jadwalkan(jeda: Long) { c.getSystemService(JobScheduler::class.java).schedule(JobInfo.Builder(PEKERJAAN, ComponentName(c, Pekerja::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(jeda).setPersisted(true).build()) }

    suspend fun proses() = kunci.withLock {
        while (aktif && siap && !Hp.kirimTahan && System.currentTimeMillis() >= Hp.kirimBerikut) {
            val l = Gudang.antreKirim(MAKS_KIRIM)
            if (l.isEmpty()) break
            // Tanpa jaringan tidak dihitung gagal: dicoba lagi begitu internet kembali.
            if (c.getSystemService(ConnectivityManager::class.java).activeNetwork == null) { jadwalkan(0); break }
            if (!kirim(l)) break
        }
    }

    /** False bila sisa antrean harus menunggu. */
    private fun kirim(l: List<Kejadian>): Boolean {
        val j = pos(l)
        when (j.tindak) {
            Tindak.BERES -> {
                if (l.none { it.id in j.hasil }) return tunda("Jawabannya tidak menyebut hasil kiriman mana pun.")
                Gudang.selesaiKirim(l, j.hasil); lepas(); Hp.kirimSukses = System.currentTimeMillis()
            }
            Tindak.BELAH -> if (l.size > 1) return l.chunked((l.size + 1) / 2).all(::kirim) else { Gudang.selesaiKirim(l, mapOf(l[0].id to j.pesan)); Hp.kirimGalat = j.pesan }
            Tindak.TOKEN -> { Hp.kirimTahan = true; Hp.kirimGalat = j.pesan; Kabar.penting("Token ditolak alamat tujuan", "Kirim catatan berhenti dulu. Catatanmu tetap aman dan menunggu. Ketuk untuk memperbaiki tokennya.", "kirim"); return false }
            Tindak.NANTI -> return tunda(j.pesan)
        }
        return true
    }
    private fun tunda(pesan: String): Boolean {
        val jeda = jedaKirim(Hp.kirimCoba.toInt()); Hp.kirimCoba++; Hp.kirimBerikut = System.currentTimeMillis() + jeda; Hp.kirimGalat = pesan
        jadwalkan(jeda); return false
    }

    /** Mengirim daftar kejadian kosong. Bila berhasil, kiriman yang tertahan dilepas. */
    suspend fun uji(): String {
        val j = kunci.withLock { pos(emptyList()).also { if (it.tindak == Tindak.BERES) lepas() } }
        if (j.tindak == Tindak.BERES) dorong()
        return if (j.tindak == Tindak.BERES) "Tersambung! Alamat dan tokennya diterima." else j.pesan
    }

    private class Jawab(val tindak: Tindak, val pesan: String, val hasil: Map<String, String> = emptyMap())
    private fun pos(l: List<Kejadian>): Jawab = try {
        val b = Gudang.buku.value
        val badan = badanKirim(b, l, System.currentTimeMillis()) { if (b.anggota.isEmpty() && (it.isEmpty() || it == PEMILIK)) null else Gudang.namaOrang(it.ifEmpty { PEMILIK }) }
        http.newCall(Request.Builder().url(Hp.kirimAlamat).header("Authorization", "Bearer ${Hp.kirimToken}").post(badan.toByteArray().toRequestBody("application/json".toMediaType())).build()).execute().use { r ->
            val s = r.peekBody(1L shl 20).string()
            when (val t = tindakKirim(r.code)) {
                Tindak.BERES -> bacaJawaban(s)?.let { Jawab(t, "", it) } ?: Jawab(Tindak.NANTI, "Alamat itu menjawab, tetapi bukan dengan format yang dikenal SobatKas.")
                Tindak.TOKEN -> Jawab(t, "Token ditolak alamat tujuan (kode ${r.code}).")
                Tindak.BELAH -> Jawab(t, "Alamat tujuan menolak isinya (kode ${r.code}). ${s.take(160)}".trim())
                Tindak.NANTI -> Jawab(t, "Alamat tujuan sedang tidak bisa menerima (kode ${r.code}).")
            }
        }
    } catch (_: InterruptedIOException) { Jawab(Tindak.NANTI, "Alamat tujuan tidak menjawab dalam 15 detik.") }
    catch (_: Exception) { Jawab(Tindak.NANTI, "Alamat tujuan belum bisa dihubungi.") }

    const val PEKERJAAN = 4
}
