package io.github.hilmifuadi.sobatkas.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.*
import io.github.hilmifuadi.sobatkas.inti.*
import kotlinx.coroutines.launch
import java.time.LocalDate

const val SALINAN_ANGGOTA = "Pemilik Buku ini mengirim salinan catatan ke alamat lain."

@Composable private fun Penjelasan(fungsi: String, kapan: String, risiko: String, contoh: String) =
    listOf("Fungsinya" to fungsi, "Kapan diubah" to kapan, "Risikonya" to risiko, "Contoh" to contoh).forEach { (j, s) -> T(j, Modifier.padding(top = 8.dp), 13.sp, 800); T(s) }

@Composable fun SetelLanjutan(b: Buku, v: Int) {
    T("Semua di sini boleh dibiarkan. SobatKas jalan normal tanpa mengubah apa pun.", Modifier.padding(bottom = 12.dp))
    if (Hp.pemilik) {
        Kartu { Judul("Kirim catatan ke alamat milikku"); Penjelasan("Menyalin tiap catatan yang baru, diubah, atau dihapus ke server, otomasi, atau spreadsheet milikmu.", "Kalau kamu punya sistem sendiri yang ingin ikut menerima catatanmu.",
            "Isi catatan keluar dari HP ini, dan siapa pun yang memegang alamat itu bisa membacanya.", "Alamatnya seperti $ALAMAT_CONTOH."); Baris("Atur", if (Hp.kirimNyala) "Menyala" else "Mati") { Nav.ke("kirim") } }
        Kartu { Judul("Alamat penghubung"); Penjelasan("Perantara yang meneruskan pesan terkunci antara HP-mu dan HP anggota Buku.", "Hanya kalau kamu memasang penghubung sendiri di akun Cloudflare-mu.",
            "Alamat yang salah membuat Buku bersama berhenti tersambung, dan anggota lama perlu diundang ulang.", "Bawaannya $PENGHUBUNG."); Baris("Atur", if (Hp.alamat == PENGHUBUNG) "Bawaan" else "Milikmu") { Nav.ke("penghubung") } }
        Kartu { Judul("Penyedia dan model AI"); Penjelasan("Memilih AI yang membaca gambar dan kalimatmu.", "Kalau hasil bacaannya sering salah, atau jatah gratisnya sering habis.",
            "Model berbayar memakai saldomu di penyedia itu. Penyedia gratis bisa memakai kirimanmu untuk mengembangkan layanannya.", "Buka Kunci AI, ketuk Ganti model, lalu pilih dari daftar."); Baris("Buka Kunci AI", Hp.ai.firstOrNull()?.model ?: "Belum dipasang") { Nav.ke("ai") } }
    }
    Kartu { Judul("Cek versi baru"); Penjelasan("Bertanya ke GitHub apakah ada SobatKas yang lebih baru, paling sering sekali sehari.", "Matikan kalau kamu ingin mengecek sendiri di halaman rilis.",
        "Kalau dimatikan, perbaikan keamanan bisa terlewat. GitHub melihat alamat internetmu, tetapi tidak menerima catatan apa pun.", "Kalau ada versi baru, muncul kartu di layar utama. Tidak ada yang dipasang sendiri."); Saklar("Cek otomatis", "", v >= 0 && Hp.cekVersi) { Hp.cekVersi = it } }
}

@Composable fun SetelPenghubung(b: Buku) {
    var x by remember { mutableStateOf(Hp.alamat) }
    T("Biarkan bawaannya kecuali kamu memasang penghubung sendiri. Setelah diganti, anggota lama perlu diundang ulang.")
    Isian("Alamat penghubung", x, { x = it.trim() }, tipe = KeyboardType.Uri, huruf = KeyboardCapitalization.None)
    Tombol("Simpan") { if (x.startsWith("https://")) { Hp.alamat = x.trimEnd('/'); segarkanPeti(b); Jembatan.sambungUlang(); Nav.kabar("Alamat disimpan.") } else Nav.kabar("Alamatnya harus diawali https://") }
    Tombol("Pakai bawaan", utama = false) { x = PENGHUBUNG }
}

// ---------- Kirim catatan ke alamat milikku
@Composable fun SetelKirim(a: Utama, b: Buku, v: Int) {
    if (!Hp.pemilik) return T("Hanya pemilik Buku yang bisa mengatur ini.")
    var alamat by remember { mutableStateOf(Hp.kirimAlamat) }; var token by remember { mutableStateOf("") }; var ganti by remember { mutableStateOf(Hp.kirimToken.isEmpty()) }; var tampil by remember { mutableStateOf(false) }
    var kabar by remember { mutableStateOf("") }; var sibuk by remember { mutableStateOf(false) }; var tanya by remember { mutableStateOf("") }; var dari by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    val antre = remember(b, v) { Gudang.jumlahKirim }; val gagal = remember(b, v) { Gudang.gagalKirim() }

    T("Setiap catatan yang baru, diubah, atau dihapus dikirim ke alamat HTTPS milikmu. Yang ikut: tanggal, nominal, akun, kategori, nama toko, catatan, dan nama pencatat. Gambar bukti, percakapan dengan Soka, dan kunci AI tidak pernah ikut.")
    Kecil("SobatKas tidak mengelola dan tidak bisa melihat alamat itu. Keamanannya tanggung jawab pemilik alamat.", Modifier.padding(top = 6.dp, bottom = 10.dp))

    Kartu {
        Saklar("Kirim catatan", if (Kirim.siap) "" else "Isi alamat dan tokennya dulu di bawah", Hp.kirimNyala) { ya ->
            if (!ya) { if (antre + gagal.size > 0) tanya = "mati" else Kirim.matikan(true) } else if (Kirim.siap) tanya = "lama" else kabar = "Isi alamat dan tokennya dulu, lalu simpan."
        }
        if (tanya == "lama") {
            fun nyala(sejak: Long?) { tanya = ""; a.pastikan("Menyalakan Kirim catatan") { Antrean.kerja.launch { Kirim.nyalakan(sejak) } } }
            val awal = dari.atStartOfDay(ZONA).toInstant().toEpochMilli()
            Garis(); Judul("Kirim juga catatan lama?"); T("Di Buku ini sudah ada ${b.tx.size} catatan.")
            Tombol("Tidak, mulai dari sekarang") { nyala(null) }
            Pilihan { T("Sejak", Modifier.padding(top = 10.dp)); PilihTanggal(dari) { dari = it } }; Tombol("Kirim sejak tanggal itu (${b.tx.count { it.isi.waktu >= awal }})", utama = false) { nyala(awal) }
            Tombol("Kirim semua (${b.tx.size})", utama = false) { nyala(Long.MIN_VALUE) }; Tombol("Batal", utama = false) { tanya = "" }
        }
        if (tanya == "mati") {
            Garis(); Judul("Buang antrean yang belum terkirim?"); T("Ada ${antre + gagal.size} kiriman yang belum diterima. Catatan di Buku tidak ikut terhapus.")
            Tombol("Simpan antreannya") { tanya = ""; Kirim.matikan(false) }; Tombol("Buang antreannya", utama = false) { tanya = ""; Kirim.matikan(true) }; Tombol("Batal", utama = false) { tanya = "" }
        }
        if (b.anggota.isNotEmpty()) Kecil("Selama menyala, anggota Buku diberi tahu bahwa catatannya disalin ke alamat lain.")
    }

    Kartu {
        Isian("Alamat", alamat, { alamat = it.trim().take(500) }, contoh = ALAMAT_CONTOH, tipe = KeyboardType.Uri, huruf = KeyboardCapitalization.None)
        if (alamat.isNotEmpty() && !Kirim.alamatSah(alamat)) Kecil("Alamatnya harus lengkap dan diawali https://", warna = w.merah)
        if (ganti) { Isian("Token", token, { token = it.trim().take(1000) }, tipe = KeyboardType.Password, huruf = KeyboardCapitalization.None, samar = !tampil); if (token.isNotEmpty() && !tokenSah(token)) Kecil("Token hanya boleh berisi huruf, angka, dan tanda baca tanpa spasi.", warna = w.merah) }
        else { T("Token", Modifier.padding(top = 6.dp), 14.sp, 600); T(if (tampil) Hp.kirimToken else "••••••••••••") }
        Pilihan { Pil(if (tampil) "Sembunyikan" else "Tampilkan") { if (tampil || ganti) tampil = !tampil else a.pastikan("Menampilkan token") { tampil = true } }; if (!ganti) Pil("Ganti token") { ganti = true; tampil = false } }
        Tombol("Simpan", aktif = !sibuk && Kirim.alamatSah(alamat) && if (ganti) tokenSah(token) else alamat != Hp.kirimAlamat) { a.pastikan("Menyimpan alamat tujuan") { val t = if (ganti) token else Hp.kirimToken; sibuk = true
            Antrean.kerja.launch { Kirim.atur(alamat, t); token = ""; ganti = false; tampil = false; sibuk = false; kabar = "Tersimpan. Ketuk Uji sambungan untuk memastikan." } } }
        Tombol(if (sibuk) "Sebentar…" else "Uji sambungan", utama = false, aktif = Kirim.siap && !sibuk) { sibuk = true; kabar = ""; Antrean.kerja.launch { kabar = Kirim.uji(); sibuk = false } }
        if (kabar.isNotEmpty()) T(kabar, Modifier.padding(top = 10.dp), tebal = 600)
    }

    Kartu {
        Judul("Status"); Baris("Terakhir diterima", if (Hp.kirimSukses > 0) "${Hp.kirimSukses.tanggal().sebut()}, ${jam(Hp.kirimSukses)}" else "Belum pernah"); Garis(); Baris("Menunggu dikirim", "$antre")
        if (Hp.kirimGalat.isNotEmpty()) { Garis(); T("Galat terakhir", Modifier.padding(top = 8.dp), 14.sp, 600); T(Hp.kirimGalat, warna = w.merah); Kecil(if (Hp.kirimTahan) "Kiriman berhenti sampai tokennya diperbaiki." else if (Hp.kirimNyala && Hp.kirimBerikut > System.currentTimeMillis()) "Dicoba lagi sekitar pukul ${jam(Hp.kirimBerikut)}." else "") }
        if (gagal.isNotEmpty()) { Garis(); T("${gagal.size} catatan ditolak", Modifier.padding(top = 8.dp), 14.sp, 600); gagal.take(5).forEach { (n, s) -> Baris(n, kecil = s) }; Tombol("Kirim ulang yang ditolak", utama = false) { Gudang.ulangiKirim(); Hp.kirimGalat = ""; Kirim.dorong() } }
    }

    Judul("Untuk yang membuat penerimanya"); T("SobatKas mengirim POST ke alamatmu dengan header Authorization: Bearer <token>, paling banyak $MAKS_KIRIM kejadian sekali kirim. Uji sambungan mengirim daftar kejadian yang kosong. Jawabannya ditunggu 15 detik.")
    Judul("Contoh permintaan"); Kode(CONTOH_MINTA); Judul("Contoh jawaban"); Kode(CONTOH_JAWAB)
    Tombol("Salin contoh", utama = false) { a.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Contoh Kirim catatan", "$CONTOH_MINTA\n\n$CONTOH_JAWAB")); Nav.kabar("Contoh disalin.") }
    Judul("Arti tiap isian"); Kartu { ARTI_ISIAN.forEach { (n, s) -> Baris(n, kecil = s) } }
    Judul("Arti status di jawaban"); Kartu { ARTI_STATUS.forEach { (n, s) -> Baris(n, kecil = s) } }
    Judul("Arti kode HTTP"); Kartu { ARTI_KODE.forEach { (n, s) -> Baris(n, kecil = s) } }
}

@Composable private fun Kode(s: String) = SelectionContainer { Text(s, Modifier.fillMaxWidth().background(w.kertas, RoundedCornerShape(8.dp)).padding(12.dp), color = w.ink, fontSize = 12.sp, lineHeight = 1.45.em, fontFamily = FontFamily.Monospace) }

private const val ALAMAT_CONTOH = "https://contoh.example/kas"
private val CONTOH_MINTA = """
POST $ALAMAT_CONTOH
Authorization: Bearer <token>
Content-Type: application/json

{
  "schema": "sobatkas.tx.v1",
  "sent_at": "2026-12-25T10:15:00+07:00",
  "events": [
    {
      "id": "6f1c2a9e-1b7d-4c1e-9a53-0d9f3c2b7a10",
      "op": "upsert",
      "updated_at": "2026-12-25T09:42:10.512+07:00",
      "tx": {
        "occurred_at": "2026-12-25T09:41:00+07:00",
        "type": "expense",
        "amount": 25000,
        "currency": "IDR",
        "account": "GoPay",
        "to_account": null,
        "category": "Makan",
        "merchant": "Warung Bu Tini",
        "note": "",
        "recorded_by": "Rani"
      }
    },
    {
      "id": "0b4d7e21-5c3a-4f8e-b1d2-9e6a7c4f3b21",
      "op": "delete",
      "updated_at": "2026-12-25T10:01:00+07:00"
    }
  ]
}
""".trim()
private val CONTOH_JAWAB = """
{
  "ok": true,
  "results": [
    {"id": "6f1c2a9e-1b7d-4c1e-9a53-0d9f3c2b7a10", "status": "created"},
    {"id": "0b4d7e21-5c3a-4f8e-b1d2-9e6a7c4f3b21", "status": "deleted"}
  ]
}
""".trim()
private val ARTI_ISIAN = listOf("schema" to "Versi format ini. Selalu sobatkas.tx.v1.", "sent_at" to "Kapan kiriman ini dibuat.", "events" to "Daftar kejadian. Kosong berarti Uji sambungan.",
    "id" to "Nomor catatan yang tidak pernah berubah. Ubah dan hapus memakai id yang sama.", "op" to "upsert untuk catatan baru atau diubah, dengan isi lengkap terbaru. delete untuk catatan yang dihapus, tanpa tx.", "updated_at" to "Kapan catatan itu terakhir berubah. Kalau dua kiriman punya id yang sama, yang lebih baru yang berlaku.",
    "occurred_at" to "Waktu transaksinya, dengan zona waktu HP ini.", "type" to "expense untuk uang keluar, income untuk uang masuk, transfer untuk pindah akun. Uang kembali dan penyesuaian saldo dikirim sebagai income, dengan keterangan di note.", "amount" to "Rupiah, bilangan bulat lebih dari nol.", "currency" to "Selalu IDR.",
    "account" to "Nama akun seperti yang tampil di SobatKas. Untuk transfer, ini akun asal.", "to_account" to "Akun tujuan transfer. Selain transfer isinya null.", "category" to "Nama kategori, atau kosong. Struk dengan beberapa kategori memakai yang nominalnya terbesar, dan rinciannya ada di note.", "merchant" to "Nama toko atau catatannya.", "note" to "Keterangan tambahan, atau kosong.", "recorded_by" to "Nama orang yang mencatat. null kalau Buku dipakai sendiri.")
private val ARTI_STATUS = listOf("created" to "Catatan baru dibuat.", "updated" to "Catatan yang sudah ada diperbarui.", "linked" to "Disambungkan dengan catatan yang sudah ada di sana.", "deleted" to "Catatannya dihapus.", "unlinked" to "Sambungannya dilepas, catatan di sana tetap ada.", "absent" to "Yang diminta dihapus memang tidak ada.", "superseded" to "Di sana sudah ada versi yang lebih baru.", "invalid" to "Ditolak, dengan alasan di error. SobatKas menampilkannya di Status dan tidak mengirim ulang sendiri.")
private val ARTI_KODE = listOf("200" to "Diterima. Status tiap catatan ada di results.", "401 atau 403" to "Token salah. SobatKas berhenti mengirim dan memberi tahu kamu.", "400 atau 413" to "Isinya ditolak. Kiriman dibelah dua dan dicoba lagi, sampai ketemu catatan yang bermasalah.", "429, 5xx, atau tidak menjawab" to "Disimpan dan dicoba lagi, dari 1 menit sampai paling lama 6 jam sekali.")
