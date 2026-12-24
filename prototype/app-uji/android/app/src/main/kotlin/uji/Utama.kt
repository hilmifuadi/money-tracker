// PROTOTIPE, SEKALI PAKAI. Satu layar untuk tes server semalaman (tiket 25) dan tes sambungan AI (tiket 26).
package uji

import android.Manifest
import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.InputType
import android.view.WindowManager
import android.widget.*
import java.util.UUID
import kotlin.concurrent.thread

class Utama : Activity() {
    private lateinit var layar: LinearLayout
    private lateinit var log: TextView
    private val ai by lazy {
        Ai(applicationContext, { s -> Log.catat(applicationContext, s); runOnUiThread { segarkan() } }, { u -> runOnUiThread { buka(u) } })
    }
    private var sibuk = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val p = (20 * resources.displayMetrics.density).toInt()
        layar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(p, p, p, p) }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; setBackgroundColor(Color.WHITE); addView(layar) })
        val pref = Siaga.pref(this)

        judul("1. Server semalaman")
        val alamat = isian("Alamat penghubung dan kodenya, https://…", pref.getString("alamat", null) ?: alamatBaru().also { pref.edit().putString("alamat", it).apply() })
        val menit = isian("Jarak ping dalam menit (1, 4, 9, atau 15)", pref.getInt("menit", 9).toString(), InputType.TYPE_CLASS_NUMBER)
        tombol("Izinkan jalan di latar") { mintaBaterai() }
        tombol("Mulai siaga") {
            val a = alamat.text.toString().trim().trimEnd('/')
            val m = menit.text.toString().toIntOrNull()
            if (!Regex("https://[a-z0-9.-]+/[0-9a-f]{32}").matches(a) || m !in listOf(1, 4, 9, 15)) return@tombol pesan("Alamat atau jarak ping belum benar")
            pref.edit().putString("alamat", a).putInt("menit", m!!).apply()
            stopService(Intent(this, Siaga::class.java))
            startForegroundService(Intent(this, Siaga::class.java))
        }
        tombol("Hentikan siaga") { stopService(Intent(this, Siaga::class.java)) }
        tombol("Lihat hasil di browser") {
            val a = alamat.text.toString().trim()
            if (a.startsWith("https://")) buka(Uri.parse(a)) else pesan("Isi alamat dulu")
        }

        judul("2. Menyambungkan AI")
        val key = isian("API key Gemini (tidak disimpan)", "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val mGemini = isian("Model Gemini", "gemini-3.5-flash-lite")
        tombol("Ambil key Gemini") { buka(Uri.parse("https://aistudio.google.com/apikey")) }
        tombol("Tes Gemini sekali") {
            val k = key.text.toString().trim(); val m = mGemini.text.toString().trim()
            peringatan { kerja { ai.geminiSekali(k, m) } }
        }
        tombol("Ulangi sampai jatah habis") {
            val k = key.text.toString().trim(); val m = mGemini.text.toString().trim()
            peringatan { kerja { ai.geminiSampaiHabis(k, m) } }
        }
        tombol("Berhenti mengulang") { ai.berhenti = true }
        tombol("Sambungkan ChatGPT") { kerja { ai.chatGpt() } }
        val mRouter = isian("Model OpenRouter", "nvidia/nemotron-3.5-super-vl:free")
        tombol("Sambungkan OpenRouter") { val m = mRouter.text.toString().trim(); kerja { ai.openRouter(m) } }

        judul("Catatan")
        tombol("Bagikan catatan") {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\nHasil tes server: ${pref.getString("alamat", "")}\n\n${Log.baca(this).takeLast(90_000)}"), null))
        }
        tombol("Segarkan") { segarkan() }
        tombol("Hapus catatan") { Log.hapus(this); segarkan() }
        log = TextView(this).apply { textSize = 13f; setTextColor(Color.DKGRAY); setTextIsSelectable(true) }
        layar.addView(log)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    /** Kode acak buatan HP ini sendiri, jadi tidak ada rahasia yang ikut di dalam APK. */
    private fun alamatBaru() = "https://sobatkas-uji.hilmifuadi.workers.dev/${UUID.randomUUID().toString().replace("-", "")}"

    override fun onResume() { super.onResume(); segarkan() }

    private fun segarkan() { log.text = Log.baca(this).trim().lines().takeLast(150).reversed().joinToString("\n\n") }
    private fun pesan(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun buka(u: Uri) = try { startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (e: Exception) { pesan("Tidak ada browser") }

    @SuppressLint("BatteryLife") // memang itu yang diuji
    private fun mintaBaterai() = startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))

    private fun kerja(k: () -> Unit) {
        if (sibuk) return pesan("Masih ada tes yang berjalan")
        sibuk = true
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        thread {
            try { k() } catch (e: Exception) { Log.catat(applicationContext, "Gagal: ${e.message ?: e}") }
            runOnUiThread { sibuk = false; window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); segarkan() }
        }
    }

    /** Layar yang nanti wajib dibaca di app sungguhan; di sini diuji letak dan bunyinya. */
    private fun peringatan(lanjut: () -> Unit) {
        AlertDialog.Builder(this).setTitle("Sebelum memakai Gemini gratis")
            .setMessage("Yang kamu kirim ke Gemini gratis, gambar maupun kalimat, bisa dipakai Google untuk melatih AI dan bisa dibaca petugasnya. Google meminta data pribadi tidak dikirim lewat layanan gratis. Tes ini hanya mengirim bukti bayar karangan.")
            .setPositiveButton("Aku paham, lanjut") { _, _ -> lanjut() }.setNegativeButton("Batal", null).show()
    }

    private fun judul(s: String) = layar.addView(TextView(this).apply { text = s; textSize = 22f; setTextColor(Color.rgb(20, 33, 61)); setPadding(0, 48, 0, 12) })
    private fun isian(petunjuk: String, nilai: String, jenis: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI): EditText {
        layar.addView(TextView(this).apply { text = petunjuk; textSize = 14f; setTextColor(Color.DKGRAY) })
        return EditText(this).apply { inputType = jenis; setText(nilai); contentDescription = petunjuk }.also { layar.addView(it) }
    }
    private fun tombol(s: String, k: () -> Unit) = layar.addView(Button(this).apply { text = s; isAllCaps = false; textSize = 16f; setOnClickListener { k() } })
}
