package io.github.hilmifuadi.sobatkas

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Hp.mulai(this); Kabar.mulai(this); Antrean.mulai(this); Gudang.mulai(this)
        Gudang.setelahUbah = { Jembatan.adaUbahan(); Pengingat.anggaran() }; Gudang.setelahAntreKirim = Kirim::dorong
        Siaga.nyalakan(this)
        Pekerja.pasang(this)
        Jembatan.periksa()
        Antrean.dorong(); Kirim.dorong()
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { Jembatan.sambungUlang(); Kirim.dorong(); if (Gudang.antre.value.any { it.status == "offline" }) { Gudang.bangunkanAntre(); Antrean.dorong() } }
        })
    }
}

/** Semua notifikasi SobatKas. */
object Kabar {
    private lateinit var c: Context
    private val nm get() = c.getSystemService(NotificationManager::class.java)
    fun mulai(app: Context) {
        c = app
        nm.createNotificationChannels(listOf(
            NotificationChannel("siaga", "Soka siaga", NotificationManager.IMPORTANCE_MIN),
            NotificationChannel("tawar", "Catat yang ini?", NotificationManager.IMPORTANCE_HIGH).apply { description = "Muncul setelah screenshot" },
            // Tingkat saluran yang sudah pernah dibuat tidak bisa dinaikkan app, jadi hasil punya saluran baru dan "kabar" tinggal untuk pengingat.
            NotificationChannel("hasil", "Hasil Catat", NotificationManager.IMPORTANCE_HIGH).apply { description = "Muncul setelah kamu mengetuk Catat"; setSound(null, null) },
            NotificationChannel("kabar", "Pengingat", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel("penting", "Butuh perhatianmu", NotificationManager.IMPORTANCE_HIGH)))
    }

    private fun dasar(saluran: String, judul: String, isi: String, tujuan: String = "") = Notification.Builder(c, saluran).setSmallIcon(R.drawable.ikon_kecil).setColor(0xFFFFD23F.toInt())
        .setContentTitle(judul).setContentText(isi).setStyle(Notification.BigTextStyle().bigText(isi)).setAutoCancel(true).setContentIntent(buka(tujuan))
    private fun buka(tujuan: String) = PendingIntent.getActivity(c, tujuan.hashCode(), Intent(c, Utama::class.java).setAction("buka:$tujuan").putExtra("tujuan", tujuan).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun tombol(teks: String, aksi: String, vararg x: Pair<String, String>) = Notification.Action.Builder(null as Icon?, teks, PendingIntent.getBroadcast(c, (aksi + x.joinToString { it.second }).hashCode(),
        Intent(c, Tindakan::class.java).setAction(aksi + "#" + x.joinToString("#") { it.second }).putExtra("aksi", aksi).apply { x.forEach { putExtra(it.first, it.second) } }, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
    private fun tombolBuka(teks: String, tujuan: String) = Notification.Action.Builder(null as Icon?, teks, buka(tujuan)).build()
    private fun kirim(tag: String, b: Notification.Builder, nomor: Int = 1) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        // Android menumpuk sendiri notifikasi yang tidak berkelompok (mulai yang keempat; di Android 16 lebih cepat), dan pop-up yang sedang tampil bisa ikut tertarik. Jadi kelompoknya dibuat sendiri.
        b.setGroup(INDUK).setGroupAlertBehavior(Notification.GROUP_ALERT_CHILDREN)
        // Sebelum Android 16, kelompok tanpa induk tetap tampil satu per satu.
        if (Build.VERSION.SDK_INT >= 36) nm.notify(INDUK, 1, dasar("kabar", "SobatKas", "Ada kabar dari Soka.").setGroup(INDUK).setGroupSummary(true).setGroupAlertBehavior(Notification.GROUP_ALERT_CHILDREN).build())
        nm.notify(tag, nomor, b.build())
    }
    /** Kabar tentang gambar yang sama saling menggantikan, tetapi nomornya selalu baru. Nomor yang dipakai ulang saat pop-up lamanya sedang ditutup membuat Android ikut menutup pop-up barunya. */
    private val nomor = HashMap<String, Int>()
    /** Tiap kabar tampil minimal 1 detik supaya sempat terbaca. Karena itu jangan dipanggil dua kali beruntun dari benang layar. */
    private val tampil = HashMap<String, Long>()
    private fun ganti(tag: String, b: Notification.Builder, diam: Boolean = false) {
        val sisa = synchronized(this) { (tampil[tag] ?: 0) + 1_000 - SystemClock.elapsedRealtime() }; if (sisa > 0) Thread.sleep(sisa)
        synchronized(this) { tampil[tag] = SystemClock.elapsedRealtime(); pasang(tag, b, diam) }
    }
    private fun pasang(tag: String, b: Notification.Builder, diam: Boolean) {
        val lama = nomor[tag] ?: nm.activeNotifications.firstOrNull { it.tag == tag }?.id ?: 0
        if (diam && lama > 0) return kirim(tag, b.setOnlyAlertOnce(true), lama)
        kirim(tag, b, lama + 1); nm.cancel(tag, lama); nomor[tag] = lama + 1
    }
    private const val INDUK = "soka"
    @Synchronized fun tutup(tag: String) {
        (nm.activeNotifications.filter { it.tag == tag }.map { it.id } + listOfNotNull(nomor.remove(tag))).toSet().forEach { nm.cancel(tag, it) }; tampil.remove(tag)
        if (nm.activeNotifications.none { it.notification.group == INDUK && it.tag != INDUK && it.tag != tag }) nm.cancel(INDUK, 1)
    }
    /** Bukunya sudah tidak ada di HP ini, jadi kabarnya juga. */
    @Synchronized fun bersih() { nm.cancelAll(); nomor.clear(); tampil.clear() }
    private val rame get() = Hp.soka == "rame"

    fun siaga(): Notification = Notification.Builder(c, "siaga").setSmallIcon(R.drawable.ikon_kecil).setContentTitle(if (Hp.jedaSampai > System.currentTimeMillis()) "Soka istirahat dulu" else "Soka siaga")
        .setContentText("Screenshot bukti bayarmu, nanti kutawari buat dicatat.").setOngoing(true).setContentIntent(buka(""))
        .apply { if (Hp.jedaSampai > System.currentTimeMillis()) addAction(tombol("Lanjut", "jeda", "sampai" to "0")) else { addAction(tombol("Jeda 1 jam", "jeda", "sampai" to "jam")); addAction(tombol("Sampai besok", "jeda", "sampai" to "besok")) } }.build()

    /** `id` dipakai terus dari tawaran, antrean, sampai hasilnya. */
    fun tawar(uri: Uri, waktu: Long, id: String = idBaru()) = ganti(id, dasar("tawar", if (Hp.soka == "mati") "Catat screenshot ini?" else "Catat yang ini?", if (rame) "Kalau ini bukti bayar, sekali ketuk langsung kucatat." else "Ketuk Catat bila ini bukti bayar.")
        .setTimeoutAfter(10 * 60_000).addAction(tombol("Catat", "catat", "tag" to id, "uri" to uri.toString(), "waktu" to "$waktu")).addAction(tombol("Bukan", "bukan", "tag" to id)))
    /** Bertahan sampai ada hasilnya. Di HP anggota, gambarnya dibaca lewat HP pemilik yang belum tentu menyala. */
    fun membaca(id: String) = ganti(id, (if (Hp.anggota) Gudang.namaOrang(PEMILIK).let { dasar("hasil", "Sudah masuk, tunggu HP $it", "Gambarnya kusimpan di sini dan dibaca lewat HP $it. Hasilnya nanti kukabari.") }
        else dasar("hasil", "Sebentar, kubaca dulu", "Gambarnya sedang dibaca AI.").setProgress(0, 0, true)).setAutoCancel(false))
    /** Gambarnya masih menunggu. `diam` bila alasannya sudah pernah dikabarkan. */
    fun belum(id: String, isi: String, diam: Boolean, kunci: Boolean = false) = ganti(id, dasar("hasil", "Belum bisa kubaca", isi, if (kunci) "ai" else "utama").setAutoCancel(false).apply { if (kunci) addAction(tombolBuka("Cek kunci AI", "ai")); addAction(tombolBuka("Tulis sendiri", "tulis")) }, diam)

    fun hasil(id: String, judul: String, isi: String, tx: List<String>, tulis: Boolean = false) = ganti(id, dasar("hasil", judul, isi, if (tulis) "tulis" else tx.singleOrNull()?.let { "tx:$it" } ?: if (tx.isEmpty()) "" else "catatan").apply {
        if (tx.isNotEmpty()) { addAction(tombolBuka(if (tx.size == 1) "Ubah" else "Lihat", tx.singleOrNull()?.let { "tx:$it" } ?: "catatan")); addAction(tombol("Urungkan", "urung", "tx" to tx.joinToString(","), "tag" to id)) }
        if (tulis) addAction(tombolBuka("Tulis sendiri", "tulis"))
    })
    fun soal(tag: String, id: String, t: Transaksi, lain: String = "") = ganti(tag, dasar("tawar", judulSoal(t), "Belum kuhitung sampai dijawab. $lain".trim(), "").apply {
        pilihanSoal(id, t).take(3).forEach { (teks, j) -> addAction(tombol(teks, "jawab", "id" to id, "jawaban" to j, "tag" to tag)) }
        if (t.tanya == Tanya.NOMINAL) addAction(tombolBuka("Isi nominalnya", "tx:$id"))
    })
    fun kunciAi(isi: String) = kirim("kunci", dasar("penting", "Kunci AI perlu dicek", isi, "ai"))
    fun penting(judul: String, isi: String, tujuan: String = "") = kirim(judul, dasar("penting", judul, isi, tujuan))
    fun ingat(tag: String, judul: String, isi: String, tujuan: String) = kirim(tag, dasar("kabar", judul, isi, tujuan))
}

fun judulSoal(t: Transaksi): String = when (t.tanya) {
    Tanya.AKUN -> "${rupiah(t.nominal)} ${t.nama}, pakai akun apa?"
    Tanya.JENIS -> "${rupiah(t.nominal)} ${t.nama}, uang keluar atau masuk?"
    Tanya.BESAR -> "${rupiah(t.nominal)} ${t.nama}, lebih besar dari biasanya. Betul?"
    Tanya.KEMBAR -> "${rupiah(t.nominal)} ${t.nama}, ini yang tadi?"
    else -> "Berapa nominal ${t.nama}?"
}
fun pilihanSoal(id: String, t: Transaksi): List<Pair<String, String>> = when (t.tanya) {
    Tanya.AKUN -> Gudang.buku.value.akun.filter { !it.isi.sembunyi }.sortedByDescending { it.id in Hp.akunHp }.map { it.isi.nama to "akun:${it.id}" }
    Tanya.JENIS -> listOf("Keluar" to "keluar", "Masuk" to "masuk")
    Tanya.BESAR -> listOf("Betul" to "ya", "Jangan catat" to "lewati")
    Tanya.KEMBAR -> listOf("Iya, lewati" to "lewati", "Beda, catat" to "ya")
    else -> emptyList()
}

/** Tombol di notifikasi. */
class Tindakan : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val tunggu = goAsync()
        fun s(k: String) = i.getStringExtra(k).orEmpty()
        Antrean.kerja.launch {
            try {
                when (s("aksi")) {
                    "catat" -> Antrean.gambar(Uri.parse(s("uri")), s("waktu").toLong(), s("tag").ifEmpty { idBaru() })
                    "bukan" -> Kabar.tutup(s("tag"))
                    "urung" -> { Gudang.simpan(s("tx").split(",").map { it to null }); Kabar.tutup(s("tag")) }
                    "jawab" -> { Antrean.jawabSoal(s("id"), s("jawaban")); val t = Gudang.buku.value.rekam[s("id")]; val x = t?.isi as? Transaksi
                        if (t == null || t.hapus != null || x == null) Kabar.tutup(s("tag")) else if (x.tanya != null) Kabar.soal(s("tag"), t.id, x) else Kabar.hasil(s("tag"), "Tercatat!", "${rupiah(x.nominal)}, ${x.nama}, ${Antrean.rincian(x)}", listOf(t.id)) }
                    "jeda" -> { Hp.jedaSampai = when (s("sampai")) { "jam" -> System.currentTimeMillis() + 3_600_000; "besok" -> LocalDate.now().plusDays(1).atTime(6, 0).atZone(ZONA).toInstant().toEpochMilli(); else -> 0 }; Siaga.nyalakan(c) }
                }
            } finally { tunggu.finish() }
        }
    }
}

/** Layanan yang menjaga pop-up screenshot dan, di HP pemilik yang punya anggota, sambungan ke penghubung. */
class Siaga : Service() {
    companion object {
        @Volatile var hidup = false
        fun izinFoto(c: Context) = c.checkSelfPermission(if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        fun izinKabar(c: Context) = c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        fun bebasBaterai(c: Context) = c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
        fun popupSiap(c: Context) = Hp.saya.isNotEmpty() && Hp.popup && izinFoto(c) && izinKabar(c)
        private fun melayani() = Hp.pemilik && (Gudang.buku.value.anggota.isNotEmpty() || Hp.undangan.isNotEmpty())

        fun nyalakan(c: Context): Boolean {
            val i = Intent(c, Siaga::class.java)
            if (!popupSiap(c) && !melayani()) { c.stopService(i); return false }
            return runCatching { c.startForegroundService(i) }.isSuccess // dari latar, Android bisa menolak
        }

        private val GAMBAR_URI: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        class Foto(val id: Long, val waktu: Long) { val uri: Uri get() = ContentUris.withAppendedId(GAMBAR_URI, id) }

        /** Screenshot baru sejak pemeriksaan terakhir. */
        @Synchronized fun fotoBaru(c: Context): List<Foto> {
            if (!izinFoto(c)) return emptyList()
            val k = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.DISPLAY_NAME)
            if (Hp.fotoTerakhir == 0L) { Hp.fotoTerakhir = c.contentResolver.query(GAMBAR_URI, k, null, null, "_id DESC")?.use { if (it.moveToFirst()) it.getLong(0) else 1L } ?: 1L; return emptyList() }
            val h = ArrayList<Foto>(); var akhir = Hp.fotoTerakhir
            c.contentResolver.query(GAMBAR_URI, k, "_id > ? AND is_pending = 0", arrayOf("$akhir"), "_id ASC")?.use {
                while (it.moveToNext()) { akhir = it.getLong(0); val n = "${it.getString(2)}/${it.getString(3)}".lowercase(); if ("screenshot" in n || "tangkapan" in n) h += Foto(akhir, it.getLong(1) * 1000) }
            }
            if (akhir != Hp.fotoTerakhir) Hp.fotoTerakhir = akhir
            return h
        }

        fun periksaFoto(c: Context) {
            val f = fotoBaru(c)
            if (popupSiap(c) && Hp.jedaSampai < System.currentTimeMillis()) f.takeLast(3).forEach { Kabar.tawar(it.uri, it.waktu) }
        }
    }

    private val latar = HandlerThread("siaga").apply { start() }
    private val h = Handler(latar.looper)
    private val cek = Runnable { periksaFoto(this) }
    private val pengamat = object : ContentObserver(h) { override fun onChange(selfChange: Boolean) { h.removeCallbacks(cek); h.postDelayed(cek, 400) } }

    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        hidup = true
        contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, pengamat)
        h.post { Tidur.periksa(this); periksaFoto(this) }
    }
    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(1, Kabar.siaga(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, Kabar.siaga())
        } catch (_: Exception) { stopSelf(); return START_NOT_STICKY }
        h.post { periksaFoto(this) }
        Denyut.jadwal(this)
        return START_STICKY
    }
    override fun onDestroy() {
        hidup = false
        if (!popupSiap(this)) Hp.detak = 0 // dimatikan pemakainya, bukan ketiduran
        contentResolver.unregisterContentObserver(pengamat); latar.quitSafely()
        super.onDestroy()
    }
}

/** Membangunkan HP sebentar tiap 9 menit supaya sambungan ke penghubung tidak mati diam-diam. */
class Denyut : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { Jembatan.denyut(); if (!Siaga.hidup) Siaga.nyalakan(c); jadwal(c) }
    companion object {
        fun jadwal(c: Context) {
            Hp.detak = System.currentTimeMillis()
            if (Gudang.buku.value.anggota.isEmpty() || !Hp.pemilik) return
            c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 9 * 60_000, PendingIntent.getBroadcast(c, 1, Intent(c, Denyut::class.java), PendingIntent.FLAG_IMMUTABLE))
        }
    }
}

class Bangun : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { Siaga.nyalakan(c); Pekerja.pasang(c) } }

data class Terlewat(val id: Long, val waktu: Long)

/** Ketiduran: HP menutup SobatKas tanpa diminta. Alasannya diambil dari catatan Android sendiri. */
object Tidur {
    val JAM: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm")
    fun periksa(c: Context) {
        val kini = System.currentTimeMillis(); val lalu = Hp.detak
        val boot = Settings.Global.getInt(c.contentResolver, Settings.Global.BOOT_COUNT, 0).toLong(); val pasang = c.packageManager.getPackageInfo(c.packageName, 0).lastUpdateTime
        val wajar = lalu == 0L || boot != Hp.boot || pasang != Hp.pasangan
        Hp.boot = boot; Hp.pasangan = pasang; Hp.detak = kini
        if (wajar || !Siaga.popupSiap(c)) return
        val am = c.getSystemService(ActivityManager::class.java)
        val x = am.getHistoricalProcessExitReasons(c.packageName, 0, 1).firstOrNull()
        val mati = x?.timestamp?.takeIf { it in lalu..kini } ?: lalu
        val foto = Siaga.fotoBaru(c).filter { it.waktu >= mati - 60_000 }
        if (kini - mati < 15 * 60_000 && foto.isEmpty()) return
        val alasan = alasan(x?.reason ?: ApplicationExitInfo.REASON_UNKNOWN, am.isBackgroundRestricted)
        fun jam(t: Long) = Instant.ofEpochMilli(t).atZone(ZONA).format(JAM)
        val isi = "Pop-up mati ${jam(mati)} sampai ${jam(kini)}. $alasan." + if (foto.isEmpty()) "" else " ${foto.size} screenshot terlewat."
        Hp.terlewat = foto.joinToString(",") { "${it.id}:${it.waktu}" }.ifEmpty { Hp.terlewat }
        Hp.tidurInfo = "$isi\n${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, kode ${x?.reason ?: "-"} (${x?.description ?: "tanpa keterangan"}), ${LocalDateTime.now().withNano(0)}"
        if (kini - Hp.tidurKabar > 86_400_000) { Hp.tidurKabar = kini; Kabar.ingat("tidur", "Soka sempat ketiduran", isi, "status") }
    }

    fun alasan(kode: Int, dibatasi: Boolean): String = when (kode) {
        ApplicationExitInfo.REASON_LOW_MEMORY -> "Android menutup SobatKas karena memori HP penuh"
        ApplicationExitInfo.REASON_USER_REQUESTED, ApplicationExitInfo.REASON_USER_STOPPED -> "SobatKas ditutup lewat Paksa berhenti atau dibersihkan dari daftar aplikasi terbaru"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "Android menutup SobatKas karena dianggap memakai terlalu banyak daya atau memori"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "SobatKas tertutup karena izinnya diubah"
        ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_ANR -> "SobatKas error. Ini salah app, bukan HP-mu"
        else -> if (dibatasi) "Baterai SobatKas diatur \"Dibatasi\", jadi tidak boleh jalan di latar" else "HP menutup SobatKas tanpa menyebut alasan. Biasanya karena penghemat baterai"
    }

    fun daftar(): List<Terlewat> = Hp.terlewat.split(",").mapNotNull { s -> s.split(":").takeIf { it.size == 2 }?.let { (a, b) -> Terlewat(a.toLongOrNull() ?: return@mapNotNull null, b.toLongOrNull() ?: return@mapNotNull null) } }.filter { it.waktu > System.currentTimeMillis() - 7L * 86_400_000 }

    /** Setelan yang perlu dibuka per merek, dari riset. Nama menunya bisa berbeda antar versi. */
    fun panduan(merek: String = Build.MANUFACTURER): List<String>? = when (merek.lowercase()) {
        "xiaomi", "redmi", "poco" -> listOf("Nyalakan Autostart untuk SobatKas", "Baterai: pilih Tanpa batasan", "Di daftar aplikasi terbaru, tahan SobatKas lalu ketuk gembok")
        "oppo", "oneplus" -> listOf("Nyalakan Mulai otomatis", "Izinkan aktivitas latar", "Kunci SobatKas di daftar aplikasi terbaru")
        "realme" -> listOf("Izinkan aktivitas depan, latar, dan mulai otomatis", "Kunci SobatKas di daftar aplikasi terbaru")
        "vivo" -> listOf("Nyalakan Autostart", "Izinkan konsumsi daya latar tinggi", "Kunci SobatKas di daftar aplikasi terbaru")
        "tecno", "infinix", "itel" -> listOf("Matikan optimasi baterai untuk SobatKas", "Izinkan mulai otomatis di Phone Master", "Kunci SobatKas di daftar aplikasi terbaru")
        "samsung" -> listOf("Masukkan SobatKas ke daftar aplikasi yang tidak pernah tidur")
        else -> null
    }
}

/** Pekerjaan terjadwal: cadangan bila layanan siaga mati, antrean AI, dan pengingat harian. */
class Pekerja : JobService() {
    override fun onStartJob(p: JobParameters): Boolean {
        Antrean.kerja.launch {
            when (p.jobId) {
                1 -> { if (!Siaga.hidup && !Siaga.nyalakan(this@Pekerja)) Siaga.periksaFoto(this@Pekerja); pasangFoto(this@Pekerja) }
                2 -> { Antrean.proses(); if (Hp.anggota) Jembatan.adaUbahan() }
                3 -> { if (!Siaga.hidup) Siaga.nyalakan(this@Pekerja); Pengingat.harian(); Antrean.proses(); Kirim.proses() }
                Kirim.PEKERJAAN -> Kirim.proses()
            }
            jobFinished(p, false)
        }
        return true
    }
    override fun onStopJob(p: JobParameters) = true

    companion object {
        fun pasang(c: Context) {
            pasangFoto(c)
            val s = c.getSystemService(JobScheduler::class.java)
            if (s.getPendingJob(3) == null) s.schedule(JobInfo.Builder(3, ComponentName(c, Pekerja::class.java)).setPeriodic(4 * 3_600_000).setPersisted(true).build())
        }
        private fun pasangFoto(c: Context) { c.getSystemService(JobScheduler::class.java).schedule(JobInfo.Builder(1, ComponentName(c, Pekerja::class.java)).addTriggerContentUri(JobInfo.TriggerContentUri(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS)).setTriggerContentUpdateDelay(1000).build()) }
    }
}

object Pengingat {
    /** Tiap pengingat hanya sekali; tandanya disimpan sampai 100 terakhir. */
    private fun sekali(tanda: String, f: () -> Unit) { val l = Hp.peringatan.split("\n"); if (tanda !in l) { Hp.peringatan = (l + tanda).takeLast(100).joinToString("\n"); f() } }

    fun anggaran() {
        if (Hp.saya.isEmpty()) return
        val b = Gudang.buku.value; val p = b.periode(LocalDate.now()); val pakai = b.belanja(p)
        val semua = b.jatah(p).map { Triple(it.key, b.namaKategori(it.key), it.value to (pakai[it.key] ?: 0L)) } + listOfNotNull(b.anggaran(p)?.let { Triple("total", "Anggaran total", it to pakai.values.sum()) })
        for ((id, nama, x) in semua) { val (j, n) = x; if (j <= 0) continue
            if (n >= j) sekali("${p.kunci}/$id/100") { Kabar.ingat("jatah$id", "Jatah $nama habis", "Sudah terpakai ${rupiah(n)} dari ${rupiah(j)}.", "laporan") }
            else if (n * 10 >= j * 8) sekali("${p.kunci}/$id/80") { Kabar.ingat("jatah$id", "$nama tinggal ${rupiah(j - n)}", "Sudah 80% lebih. ${if (Hp.soka == "rame") "Pelan-pelan, ya." else ""}".trim(), "laporan") }
        }
    }

    fun harian() {
        if (Hp.saya.isEmpty()) return
        anggaran()
        val b = Gudang.buku.value; val hari = LocalDate.now(); val kini = System.currentTimeMillis()
        for ((id, t) in b.tagihan) {
            val n = (t.jatuh - hari.toEpochDay()).toInt()
            if (n in 1..3) sekali("t/$id/${t.jatuh}/3") { Kabar.ingat("tagihan$id", "${t.nama} $n hari lagi", "Siapkan ${rupiah(t.nominal)}.", "tagihan") }
            else if (n <= 0) sekali("t/$id/${t.jatuh}/0") { Kabar.ingat("tagihan$id", if (n == 0) "${t.nama} jatuh tempo hari ini" else "${t.nama} sudah lewat jatuh tempo", "${rupiah(t.nominal)}. Ketuk kalau sudah dibayar.", "tagihan") }
        }
        if (!Hp.pemilik) return
        val r = b.rencana
        if (r.cocokTiap > 0 && kini - maxOf(r.cocokAkhir, b.info?.dibuat ?: kini) > r.cocokTiap * 86_400_000L) sekali("cocok/${hari.toEpochDay() / r.cocokTiap}") { Kabar.ingat("cocok", "Cocokkan saldo, yuk", "Samakan angkanya dengan isi bank dan dompetmu.", "cocok") }
        val tiap = if (Hp.cadanganTiap >= 0) Hp.cadanganTiap else if (b.anggota.isEmpty()) 7 else 30
        if (tiap > 0 && b.tx.size >= 10 && kini - maxOf(Hp.cadanganAkhir, b.info?.dibuat ?: kini) > tiap * 86_400_000L) sekali("cadangan/${hari.toEpochDay() / tiap}") { Kabar.ingat("cadangan", "Saatnya mencadangkan Buku", "Simpan File cadangan di luar HP ini.", "cadangan") }
    }
}
