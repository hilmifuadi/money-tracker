// PROTOTIPE, SEKALI PAKAI. Menguji apakah HP bisa tersambung ke penghubung semalaman.
package uji

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.net.*
import android.os.*
import okhttp3.*
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object Log {
    private val jam = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss")
    private fun file(c: Context) = File(c.filesDir, "log.txt")
    @Synchronized fun catat(c: Context, s: String) = file(c).appendText("${LocalDateTime.now().format(jam)}  $s\n")
    @Synchronized fun baca(c: Context) = file(c).takeIf { it.exists() }?.readText().orEmpty()
    @Synchronized fun hapus(c: Context) { file(c).delete() }
}

class Siaga : Service() {
    companion object {
        @Volatile var aktif: Siaga? = null
        private fun alarm(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, Denyut::class.java), PendingIntent.FLAG_IMMUTABLE)
        fun pref(c: Context): SharedPreferences = c.getSharedPreferences("uji", MODE_PRIVATE)
    }

    private val utama = Handler(Looper.getMainLooper())
    private val http = OkHttpClient.Builder().readTimeout(0, TimeUnit.SECONDS).build()
    private var ws: WebSocket? = null
    private var tersambung = false
    private var menungguPong = false
    private var coba = 0
    private val sambungUlang = Runnable { sambung() }
    private val byteAwal = byteKu()
    private lateinit var kunci: PowerManager.WakeLock

    private fun byteKu() = Process.myUid().let { TrafficStats.getUidRxBytes(it) + TrafficStats.getUidTxBytes(it) }
    private fun bangun() = kunci.acquire(20_000)
    private fun catat(s: String) = Log.catat(this, s)

    private val pantauJaringan = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(n: Network) { utama.post { catat("jaringan tersedia"); putuskan(); jadwalSambung(1000) } }
        override fun onLost(n: Network) { utama.post { catat("jaringan hilang") } }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        aktif = this
        kunci = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sobatkas:uji").apply { setReferenceCounted(false) }
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("siaga", "Siaga", NotificationManager.IMPORTANCE_LOW))
        // onAvailable langsung dipanggil saat didaftarkan, jadi sambungan pertama juga lewat sini.
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(pantauJaringan)
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        catat(if (i == null) "layanan dihidupkan lagi oleh sistem" else "layanan mulai | ${info()}")
        try {
            val n = Notification.Builder(this, "siaga").setSmallIcon(R.drawable.ikon).setContentTitle("SobatKas Uji siaga")
                .setContentText("Menguji sambungan. Biarkan notifikasi ini.").setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, Utama::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
            if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        } catch (e: Exception) {
            catat("sistem menolak layanan: $e")
            stopSelf()
            return START_NOT_STICKY
        }
        jadwalDenyut()
        return START_STICKY
    }

    private fun jadwalDenyut() = getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
        AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + pref(this).getInt("menit", 9) * 60_000L, alarm(this))

    /** Dipanggil alarm. Kirim ping; kalau 10 detik tidak dijawab, sambungannya dianggap mati. */
    fun denyut() {
        bangun()
        jadwalDenyut()
        val w = ws
        if (w == null || !tersambung) { putuskan(); sambung(); return }
        menungguPong = true
        w.send("ping")
        utama.postDelayed({
            if (menungguPong && ws === w) { catat("ping tidak dijawab, sambungan mati diam-diam"); putuskan(); sambung() }
        }, 10_000)
    }

    private fun putuskan() { ws?.cancel(); ws = null; tersambung = false; menungguPong = false }

    private fun jadwalSambung(ms: Long) { utama.removeCallbacks(sambungUlang); utama.postDelayed(sambungUlang, ms) }

    private fun sambung() {
        if (ws != null || aktif !== this) return
        bangun()
        val mulai = SystemClock.elapsedRealtime()
        val alamat = pref(this).getString("alamat", "")!!
        ws = http.newWebSocket(Request.Builder().url("$alamat/ws").build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) = pada(webSocket) {
                tersambung = true
                coba = 0
                catat("tersambung dalam ${SystemClock.elapsedRealtime() - mulai} ms | ${info()}")
            }
            override fun onMessage(webSocket: WebSocket, text: String) = pada(webSocket) {
                if (text == "pong") menungguPong = false
                else { webSocket.send("$text|${info()}"); catat("menjawab pertanyaan penghubung") }
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); gagal(webSocket, "ditutup $code $reason") }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = gagal(webSocket, "putus: ${response?.code ?: t.message}")
        })
    }

    /** Pindah ke thread utama, dan abaikan kabar dari sambungan yang sudah diganti. */
    private fun pada(w: WebSocket, kerja: () -> Unit) { bangun(); utama.post { if (ws === w) kerja() } }

    private fun gagal(w: WebSocket, s: String) = pada(w) {
        catat(s)
        putuskan()
        jadwalSambung(minOf(5_000L shl minOf(coba++, 6), 300_000L))
    }

    private fun info(): String {
        val b = getSystemService(BatteryManager::class.java)
        val k = getSystemService(ConnectivityManager::class.java).let { it.getNetworkCapabilities(it.activeNetwork) }
        val p = getSystemService(PowerManager::class.java)
        return listOf(
            "baterai ${b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}%" + if (b.isCharging) " (diisi)" else "",
            when {
                k == null -> "tanpa jaringan"
                k.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                k.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "seluler"
                else -> "jaringan lain"
            },
            if (p.isInteractive) "layar nyala" else "layar mati",
            if (p.isDeviceIdleMode) "tidur lelap" else "bangun",
            "kuota ${(byteKu() - byteAwal) / 1024} KB",
            if (p.isIgnoringBatteryOptimizations(packageName)) "baterai bebas" else "baterai dibatasi",
        ).joinToString("|")
    }

    override fun onDestroy() {
        aktif = null
        catat("layanan berhenti")
        getSystemService(AlarmManager::class.java).cancel(alarm(this))
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(pantauJaringan)
        utama.removeCallbacksAndMessages(null)
        putuskan()
        if (kunci.isHeld) kunci.release()
        super.onDestroy()
    }
}

class Denyut : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Siaga.aktif?.let { it.denyut(); return }
        Log.catat(c, "layanan ternyata sudah mati, mencoba menghidupkan")
        try { c.startForegroundService(Intent(c, Siaga::class.java)) } catch (e: Exception) { Log.catat(c, "sistem melarang: $e") }
    }
}
