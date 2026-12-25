<p align="center"><img src="assets/banner.png" alt="SobatKas: screenshot bukti bayarnya, ketuk sekali, Soka yang catat" width="100%"></p>

<p align="center">
  <a href="README.md">English</a> · <b>Bahasa Indonesia</b>
</p>

Pernah niat banget nyatet pengeluaran, terus minggu kedua udah bubar jalan? Sama. Ngetik "kopi 20 ribu" tiap hari itu peer banget.

Nah, padahal habis bayar biasanya kita screenshot, kan? SobatKas nungguin itu. Begitu ada screenshot, dia nanya "Catat yang ini?" Ketuk sekali, terus Soka (struk yang punya kaki, iya, beneran) yang nyatet.

Aplikasinya buat Android, gratis, kodenya terbuka, tanpa iklan, dan nggak perlu bikin akun.

> **Ini masih versi uji (0.1.4).** Udah lolos tes otomatis di emulator Android, tapi belum banyak dicoba di HP asli. Jadi bikin cadangan, ya, dan jangan dijadiin satu-satunya catatan kalian.

<p align="center"><img src="assets/layar.png" alt="Mode Amplop, mode Kalender, Catatan, dan tema gelap" width="100%"></p>

<p align="center"><a href="https://hilmifuadi.github.io/money-tracker/#video"><img src="assets/video.jpg" alt="Putar video perkenalan SobatKas" width="100%"></a></p>

Males baca? [Tonton videonya](https://hilmifuadi.github.io/money-tracker/#video), nggak sampai dua menit.

## Bisa apa aja?

- **Pop-up habis screenshot.** Nominal, nama toko, sama akunnya dibaca AI yang kalian pilih sendiri.
- **Catat pakai kalimat.** Ketik `kopi 20 ribu, parkir 5 ribu`, dua-duanya langsung masuk. Yang ini jalan tanpa AI dan tanpa internet.
- **Dua cara lihat uang.** Mode Amplop buat lihat sisa jatah tiap kategori. Mode Kalender buat lihat belanja per hari dan berapa yang masih aman dipakai hari ini.
- **Tagihan dan anggaran.** Diingetin 3 hari sebelumnya, terus di harinya juga.
- **Buku bersama.** Bisa ngajak pasangan. Pesannya terkunci dari HP ke HP, penghubungnya nggak bisa baca.
- **Cadangan terkunci, ekspor CSV, dan impor CSV** dari aplikasi lama kalian.

## Cara pasang

1. Dari HP, buka [halaman rilis](https://github.com/hilmifuadi/money-tracker/releases), terus unduh `SobatKas-0.1.4.apk`.
2. Buka filenya. Nanti Android nanya, browser-nya boleh pasang aplikasi atau nggak. Izinin.
3. Buka SobatKas, terus ikutin Soka.

Butuh Android 12 ke atas. Kalau bingung, ada [panduan yang lebih pelan](docs/pasang.md).

## Privasi dan biaya

Catatan kalian ada di HP kalian, di database yang terkunci. Nggak ada server SobatKas yang nyimpen. Yang bisa keluar dari HP cuma ini:

- Gambar yang kalian setujui, dikirim ke penyedia AI pilihan kalian. **Penyedia AI gratis bisa memakai gambar dan kalimat kalian untuk mengembangkan layanannya.** Kalau nggak nyaman, pakai yang berbayar, atau nggak usah pasang AI.
- Kalau ngajak orang, pesan terkuncinya lewat penghubung di Cloudflare. Yang kelihatan cuma alamat internet, waktu, sama ukuran pesannya.
- Cek versi baru ke GitHub, paling sering sekali sehari. Bisa dimatiin.
- Kalau kalian nyalain Kirim catatan ke alamat milikku (bawaannya mati), isi catatan dikirim ke alamat yang kalian isi sendiri: tanggal, nominal, akun, kategori, nama toko, catatan, sama nama yang nyatat. Gambar bukti dan obrolan sama Soka nggak ikut. SobatKas nggak ngelola dan nggak bisa lihat alamat itu, jadi keamanannya urusan yang punya alamat. Anggota Buku bakal dikasih tahu.

Aplikasinya gratis. Gemini dan sebagian model OpenRouter juga punya jatah gratis harian, tapi jatahnya bisa mereka ubah kapan aja. Lengkapnya ada di [kebijakan privasi](PRIVASI.md).

## Kekurangannya (jujur aja)

- HP Xiaomi, Oppo, Vivo, Realme, sama Infinix suka nutup aplikasi di latar. SobatKas bakal ngaku kalau sempat ketiduran dan nunjukin apa yang kelewat, tapi nggak selalu bisa dicegah.
- AI bisa salah baca. Hasilnya dicek lagi sama aplikasi, dan Soka nanya kalau ragu. Tetap lihat beberapa catatan pertama, ya.
- Gambar bukti nggak ikut ke file cadangan dan nggak disebar ke semua anggota.
- Ada jaringan yang memblokir `workers.dev`, alamat yang dipakai penghubung. Kalau kena, Buku bersama nunggu sampai kalian ganti jaringan.
- HP hilang, Kode pemulihan juga hilang, dan nggak punya anggota? Datanya nggak bisa balik.
- Kebijakan privasinya belum ditinjau konsultan hukum, dan soal pendaftaran Komdigi belum diputusin.

## FAQ

<details><summary><b>Cara dapet kunci Gemini gratis gimana?</b></summary>

Di aplikasinya, buka Setelan, Kunci AI, Aku paham, terus Ambil key. Nanti Google AI Studio kebuka di browser. Masuk pakai akun Google, setujuin ketentuannya, ketuk **Create API key**, terus salin. Balik ke SobatKas, tempel, ketuk **Pasang dan uji**. Aplikasinya bakal nyoba baca struk contoh dulu. Kuncinya jangan dikasih ke siapa-siapa, ya.
</details>

<details><summary><b>Dia baca notifikasi bank atau SMS gue nggak?</b></summary>

Nggak. Izinnya aja nggak diminta. Dia cuma lihat ada gambar baru yang namanya mengandung "screenshot".
</details>

<details><summary><b>Kok minta akses semua foto?</b></summary>

Soalnya kalau cuma dikasih foto tertentu, Android nyembunyiin screenshot yang baru. Boleh ditolak, kok. Gambarnya tinggal dibagikan ke SobatKas dari galeri.
</details>

<details><summary><b>Muncul peringatan Play Protect, aman?</b></summary>

Peringatan itu muncul karena aplikasinya nggak dari Play Store. Pastiin aja kalian ngunduhnya dari halaman rilis di sini, bukan dari kiriman orang. Yang mau ngecek tanda tangannya, sidik jarinya ada di [SECURITY.md](SECURITY.md).
</details>

<details><summary><b>Bisa pasang penghubung sendiri?</b></summary>

Bisa. Masuk ke folder `penghubung/`, jalanin `npx wrangler deploy` pakai akun Cloudflare kalian. Terus ganti alamatnya di Advanced settings, Alamat penghubung.
</details>

<details><summary><b>Catatannya bisa dikirim ke server gue sendiri?</b></summary>

Bisa. Buka Advanced settings, Kirim catatan ke alamat milikku, terus isi alamat `https://` sama tokennya. Contoh kiriman, contoh jawaban, dan arti tiap isiannya ada di layar itu, tinggal disalin.
</details>

## Buat yang mau ngoprek

Semuanya dirakit dan dites di GitHub Actions, lihat [periksa.yml](.github/workflows/periksa.yml). Kalau mau di laptop sendiri, siapin JDK 21, Android SDK, dan Gradle 9.6:

```
cd android
gradle :app:testDebugUnitTest :app:assembleDebug
```

Arti istilah-istilahnya ada di [GLOSSARY.md](GLOSSARY.md).

## Lisensi

[MIT](LICENSE). Font Archivo pakai [SIL Open Font License](docs/lisensi/Archivo-OFL.txt).
