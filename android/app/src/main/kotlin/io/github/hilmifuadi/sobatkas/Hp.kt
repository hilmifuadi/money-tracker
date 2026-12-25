package io.github.hilmifuadi.sobatkas

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.hilmifuadi.sobatkas.inti.JSON
import io.github.hilmifuadi.sobatkas.inti.KunciHp
import io.github.hilmifuadi.sobatkas.inti.Undangan
import io.github.hilmifuadi.sobatkas.inti.acak
import io.github.hilmifuadi.sobatkas.inti.b64
import io.github.hilmifuadi.sobatkas.inti.dariB64
import io.github.hilmifuadi.sobatkas.inti.hex
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

const val PEMILIK = "pemilik"
const val PENGHUBUNG = "https://sobatkas.hilmifuadi.workers.dev"

@Serializable data class KunciAi(val penyedia: String, val key: String, val model: String, val gratis: Boolean = true)

/** Isi peti: yang dibutuhkan HP baru untuk menjadi pemilik Buku yang sama. */
@Serializable data class Peti(val ruang: String, val token: String, val umum: String, val rahasia: String, val masa: Int, val alamat: String)

/** Setelan dan rahasia yang hanya milik HP ini, tidak ikut Buku. */
object Hp {
    private lateinit var p: SharedPreferences
    /** Naik setiap ada setelan yang berubah, supaya layar ikut berubah. */
    val versi = MutableStateFlow(0)

    fun mulai(c: Context) { p = c.getSharedPreferences("hp", Context.MODE_PRIVATE) }

    private fun <T> isi(baca: (String) -> T, tulis: SharedPreferences.Editor.(String, T) -> Unit) = object : ReadWriteProperty<Any?, T> {
        override fun getValue(thisRef: Any?, property: KProperty<*>) = baca(property.name)
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { p.edit().apply { tulis(property.name, value) }.apply(); versi.update { it + 1 } }
    }
    private fun teks(d: String = "") = isi({ p.getString(it, d)!! }) { k, v -> putString(k, v) }
    private fun ya(d: Boolean = false) = isi({ p.getBoolean(it, d) }) { k, v -> putBoolean(k, v) }
    private fun angka(d: Long = 0) = isi({ p.getLong(it, d) }) { k, v -> putLong(k, v) }
    private fun kumpulan() = isi({ p.getStringSet(it, emptySet())!!.toSet() }) { k, v -> putStringSet(k, v) }
    /** Disimpan terkunci dengan kunci di Android Keystore, yang tidak bisa disalin keluar HP. */
    private fun rahasia() = isi({ k -> p.getString(k, null)?.let { runCatching { String(bukaKeystore(Base64.decode(it, Base64.NO_WRAP))) }.getOrNull() } ?: "" }) { k, v ->
        if (v.isEmpty()) remove(k) else putString(k, Base64.encodeToString(kunciKeystore(v.toByteArray()), Base64.NO_WRAP))
    }

    var tema by teks("kuning")
    var mode by teks("amplop")
    /** rame, seperlunya, atau mati */
    var soka by teks("rame")
    /** Cara Soka menjawab: otomatis, cepat (tanpa AI), atau ai. */
    var modeSoka by teks("otomatis")
    /** Kosong selama Buku belum ada; "pemilik" atau id anggota sesudahnya. */
    var saya by teks()
    var namaku by teks()
    /** Langkah pembuka yang sedang berjalan, supaya bisa dilanjutkan setelah app tertutup. */
    var langkah by teks("sambut")
    var tur by angka(-1)
    var akunHp by kumpulan()
    var popup by ya(true)
    var jedaSampai by angka()
    var kartuPopup by ya(true)
    var kodeDisimpan by ya()
    var kodeNanti by angka()
    var cekVersi by ya(true)
    var versiDicek by angka()
    var versiBaru by teks()
    var cadanganTiap by angka(-1)
    var cadanganAkhir by angka()
    var peringatan by teks()
    var tidurInfo by teks()
    var tidurKabar by angka()
    var boot by angka()
    var pasangan by angka()
    var detak by angka()
    var fotoTerakhir by angka()
    var terlewat by teks("[]")
    var selisihJam by angka()
    var rev by angka()
    var salinan by angka()
    var masa by angka(1)
    var alamat by teks(PENGHUBUNG)
    /** Alasan HP ini berhenti menjadi pemilik atau anggota; kosong bila normal. */
    var terkunci by teks()

    /** Kirim catatan ke alamat milikku. Tidak ikut cadangan, jadi HP baru selalu mulai dalam keadaan mati. */
    var kirimNyala by ya()
    /** Dulu menyala di HP lama; ditawarkan lagi setelah pulih atau ambil alih. */
    var kirimTawar by ya()
    /** Token ditolak: tidak mengirim apa pun sampai diperbaiki. */
    var kirimTahan by ya()
    var kirimCoba by angka()
    var kirimBerikut by angka()
    var kirimSukses by angka()
    var kirimGalat by teks()
    var kirimAlamat by rahasia()
    var kirimToken by rahasia()

    var dbKunci by rahasia()
    var kodePemulihan by rahasia()
    private var aiTeks by rahasia()
    private var kunciHpTeks by rahasia()
    var ruang by rahasia()
    var token by rahasia()
    var pemilikUmum by rahasia()
    private var undanganTeks by rahasia()
    private var gabungTeks by rahasia()

    var ai: List<KunciAi>
        get() = aiTeks.ifEmpty { null }?.let { JSON.decodeFromString<List<KunciAi>>(it) }.orEmpty()
        set(v) { aiTeks = JSON.encodeToString(v) }
    var undangan: List<Undangan>
        get() = undanganTeks.ifEmpty { null }?.let { JSON.decodeFromString<List<Undangan>>(it) }.orEmpty().filter { it.habis > System.currentTimeMillis() }
        set(v) { undanganTeks = JSON.encodeToString(v) }
    /** Undangan yang sedang dipakai HP ini untuk bergabung. */
    var gabung: Undangan?
        get() = gabungTeks.ifEmpty { null }?.let { JSON.decodeFromString<Undangan>(it) }
        set(v) { gabungTeks = v?.let { JSON.encodeToString(it) } ?: "" }
    var kunciHp: KunciHp
        get() = kunciHpTeks.split("|").takeIf { it.size == 2 }?.let { KunciHp(it[0].dariB64(), it[1].dariB64()) } ?: KunciHp.baru().also { kunciHp = it }
        set(v) { kunciHpTeks = v.umum.b64() + "|" + v.rahasia.b64() }

    val pemilik get() = saya == PEMILIK
    /** Anggota memakai AI lewat HP pemilik, jadi hanya pemilik tanpa kunci yang tidak punya AI. */
    val adaAi get() = !pemilik || ai.isNotEmpty()
    val anggota get() = saya.isNotEmpty() && saya != PEMILIK
    fun kunciDb(): String = dbKunci.ifEmpty { acak(32).hex().also { dbKunci = it } }
    fun kini() = System.currentTimeMillis() + selisihJam
    fun peti() = Peti(ruang, token, kunciHp.umum.b64(), kunciHp.rahasia.b64(), masa.toInt(), alamat)
    fun pakaiPeti(x: Peti) { ruang = x.ruang; token = x.token; kunciHp = KunciHp(x.umum.dariB64(), x.rahasia.dariB64()); masa = x.masa.toLong(); alamat = x.alamat }

    /** Mengembalikan HP ke keadaan awal, kecuali tema. */
    fun kosongkan() { val t = tema; p.edit().clear().commit(); tema = t }

    private fun kunci(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey("sobatkas", null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder("sobatkas", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
            generateKey()
        }
    }
    private fun kunciKeystore(b: ByteArray) = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, kunci()); iv + doFinal(b) }
    private fun bukaKeystore(b: ByteArray): ByteArray = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, kunci(), GCMParameterSpec(128, b, 0, 12)); doFinal(b, 12, b.size - 12) }
}
