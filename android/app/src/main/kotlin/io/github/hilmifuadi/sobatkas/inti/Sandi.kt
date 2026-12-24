package io.github.hilmifuadi.sobatkas.inti

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private val ACAK = SecureRandom()
fun acak(n: Int) = ByteArray(n).also(ACAK::nextBytes)
fun ByteArray.b64(): String = Base64.getUrlEncoder().withoutPadding().encodeToString(this)
fun String.dariB64(): ByteArray = Base64.getUrlDecoder().decode(this)
fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)
fun sha256(s: String) = sha256(s.toByteArray())

// ---------- AES-GCM
fun kunciKan(kunci: ByteArray, isi: ByteArray, iv: ByteArray = acak(12)): ByteArray =
    iv + Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, SecretKeySpec(kunci, "AES"), GCMParameterSpec(128, iv)); doFinal(isi) }

fun buka(kunci: ByteArray, isi: ByteArray): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, SecretKeySpec(kunci, "AES"), GCMParameterSpec(128, isi, 0, 12)); doFinal(isi, 12, isi.size - 12) }

fun hkdf(bahan: ByteArray, garam: ByteArray, info: String): ByteArray {
    fun mac(k: ByteArray, d: ByteArray) = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(k, "HmacSHA256")); doFinal(d) }
    return mac(mac(garam, bahan), info.toByteArray() + 1)
}

// ---------- Kunci HP (ECDH P-256)
class KunciHp(val umum: ByteArray, val rahasia: ByteArray) {
    fun setuju(lain: ByteArray): ByteArray = KeyFactory.getInstance("EC").let { f ->
        val r: PrivateKey = f.generatePrivate(PKCS8EncodedKeySpec(rahasia))
        KeyAgreement.getInstance("ECDH").run { init(r); doPhase(f.generatePublic(X509EncodedKeySpec(lain)), true); generateSecret() }
    }
    companion object {
        fun baru() = KeyPairGenerator.getInstance("EC").run { initialize(ECGenParameterSpec("secp256r1")); generateKeyPair() }.let { KunciHp(it.public.encoded, it.private.encoded) }
    }
}

// ---------- Kode pemulihan: 20 huruf, 100 bit, tanpa huruf yang mirip angka
private const val HURUF = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
fun kodeBaru() = acak(20).map { HURUF[it.toInt() and 31] }.joinToString("").chunked(5).joinToString("-")
fun rapikanKode(s: String) = s.uppercase().replace('O', '0').replace('I', '1').replace('L', '1').filter { it in HURUF }

private fun dariKode(kode: String, garam: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(rapikanKode(kode).toCharArray(), garam, 210_000, 256)).encoded

private val KEPALA = "SOBATKAS1".toByteArray()

/** Mengunci data apa pun dengan Kode pemulihan. Dipakai File cadangan dan peti kunci pemilik. */
fun kunciDenganKode(kode: String, isi: ByteArray): ByteArray {
    val garam = acak(16)
    val padat = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(isi) } }.toByteArray()
    return KEPALA + garam + kunciKan(dariKode(kode, garam), padat)
}

/** Null bila kode salah atau file rusak. */
fun bukaDenganKode(kode: String, isi: ByteArray): ByteArray? = runCatching {
    require(isi.copyOf(KEPALA.size).contentEquals(KEPALA))
    val g = KEPALA.size
    GZIPInputStream(ByteArrayInputStream(buka(dariKode(kode, isi.copyOfRange(g, g + 16)), isi.copyOfRange(g + 16, isi.size)))).use { it.readBytes() }
}.getOrNull()

/** Saluran terkunci antara dua HP. IV-nya hitungan pesan, jadi pesan yang diulang atau diacak urutannya ditolak. */
class Saluran(private val kirim: ByteArray, private val terima: ByteArray) {
    private var nKirim = 0L
    private var nTerima = 0L
    private fun iv(n: Long) = ByteBuffer.allocate(12).putInt(0).putLong(n).array()
    @Synchronized fun tutup(s: String): String = kunciKan(kirim, s.toByteArray(), iv(nKirim++)).let { it.copyOfRange(12, it.size) }.b64()
    @Synchronized fun buka(s: String): String = String(buka(terima, iv(nTerima) + s.dariB64())).also { nTerima++ }

    companion object {
        fun buat(aku: KunciHp, lain: ByteArray, garam: ByteArray, pemilik: Boolean): Saluran {
            val r = aku.setuju(lain)
            val a = hkdf(r, garam, "anggota>pemilik"); val p = hkdf(r, garam, "pemilik>anggota")
            return if (pemilik) Saluran(p, a) else Saluran(a, p)
        }
    }
}
