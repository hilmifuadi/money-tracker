package io.github.hilmifuadi.sobatkas

import android.app.KeyguardManager
import android.content.Intent
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import io.github.hilmifuadi.sobatkas.ui.*
import kotlinx.coroutines.launch

/** Letak pengguna sekarang: tab, halaman bertumpuk, dan lembar bawah. */
object Nav {
    var tab by mutableStateOf("utama")
    val halaman: SnapshotStateList<String> = mutableStateListOf()
    var lembar by mutableStateOf<String?>(null)
    var toast by mutableStateOf<Balasan?>(null)
    fun ke(s: String) { lembar = null; halaman.add(s) }
    fun kembali() { halaman.removeLastOrNull() }
    fun kabar(s: String, urung: (() -> Unit)? = null) { toast = Balasan(s, urung) }

    fun tujuan(s: String) {
        halaman.clear(); lembar = null
        when {
            s.startsWith("tx:") -> { tab = "catatan"; lembar = s }
            s == "tulis" -> { tab = "utama"; lembar = "tx:baru" }
            s in setOf("catatan", "tagihan", "laporan") -> tab = s
            s in setOf("ai", "status", "cadangan") -> { halaman.add("setelan"); halaman.add(s) }
            s == "kirim" -> halaman.addAll(listOf("setelan", "lanjutan", s))
            s == "cocok" -> lembar = "cocok"
            s.isNotEmpty() -> tab = "utama"
        }
    }
}

class Utama : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) terima(intent)
        setContent {
            val v by Hp.versi.collectAsState()
            val tema = v.let { Hp.tema }
            val gelap = WARNA[tema]?.gelap == true
            LaunchedEffect(gelap) { val s = if (gelap) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0); enableEdgeToEdge(s, s) }
            Tema(tema) {
                BackHandler(Nav.halaman.isNotEmpty() || Nav.tab != "utama") { if (Nav.halaman.isNotEmpty()) Nav.kembali() else Nav.tab = "utama" }
                if (v.let { Hp.langkah } != "selesai") Awal(this) else Rumah(this)
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); terima(intent) }

    override fun onResume() {
        super.onResume()
        Siaga.nyalakan(this); Jembatan.periksa(); Antrean.dorong(); Kirim.dorong()
        if (Hp.cekVersi && System.currentTimeMillis() - Hp.versiDicek > 86_400_000) Antrean.kerja.launch { Hp.versiDicek = System.currentTimeMillis(); Ai.versiTerbaru()?.let { Hp.versiBaru = it } }
    }

    private fun terima(i: Intent) {
        val uri: List<Uri> = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else @Suppress("DEPRECATION") i.getParcelableExtra(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> (if (Build.VERSION.SDK_INT >= 33) i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) else @Suppress("DEPRECATION") i.getParcelableArrayListExtra(Intent.EXTRA_STREAM)).orEmpty()
            else -> emptyList()
        }
        if (uri.isNotEmpty()) bacaGambar(uri) else i.getStringExtra("tujuan")?.let(Nav::tujuan)
    }

    /** Membagikan atau memilih gambar sudah berarti ingin mencatatnya, jadi tidak ditawari lagi. */
    fun bacaGambar(uri: List<Uri>, hapus: Boolean = false) {
        if (Hp.saya.isEmpty()) return Toast.makeText(this, "Selesaikan dulu langkah awalnya, ya.", Toast.LENGTH_LONG).show()
        Toast.makeText(this, "Kubaca dulu, hasilnya muncul di notifikasi.", Toast.LENGTH_SHORT).show()
        Antrean.kerja.launch {
            uri.take(10).forEach { u -> if (u.scheme == "content") { if (Antrean.gambar(u, Hp.kini()) == null) Nav.kabar("Gambarnya nggak bisa dibuka."); if (hapus) runCatching { contentResolver.delete(u, null, null) } } }
        }
    }

    /** Sidik jari atau PIN layar HP untuk hal yang sensitif. HP tanpa kunci layar langsung diizinkan. */
    fun pastikan(untuk: String, lanjut: () -> Unit) {
        if (!getSystemService(KeyguardManager::class.java).isDeviceSecure) return lanjut()
        BiometricPrompt.Builder(this).setTitle("Pastikan ini kamu").setSubtitle(untuk).setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL).build()
            .authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() { override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = lanjut() })
    }

    fun buka(i: Intent) { runCatching { startActivity(i) }.onFailure { Nav.kabar("HP ini nggak punya halaman itu.") } }
    fun bagikan(teks: String) = buka(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, teks), null))
}
