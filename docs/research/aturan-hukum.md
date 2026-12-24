# Aturan hukum untuk app dan penghubung

Riset untuk [issue #34](https://github.com/hilmifuadi/money-tracker/issues/34). Tanggal riset: 24 Desember 2026. Ini pembacaan aturan, **bukan nasihat hukum**.

## Ringkasan

1. **Pendaftaran PSE ke Komdigi: anggap perlu sampai Komdigi bilang tidak.** Perorangan termasuk, layanan gratis tidak dikecualikan, dan daftarnya harus sebelum app dipakai orang. Apakah app seperti ini masuk kategorinya masih abu-abu, jadi tanyakan dulu sebelum rilis.
2. **UU Pelindungan Data Pribadi (PDP): pengguna yang mencatat uangnya sendiri dikecualikan. Pengelola app tidak otomatis ikut dikecualikan.** Bagian yang paling mungkin terkena adalah penghubung, karena dilewati data orang lain.
3. **Data keuangan pribadi adalah data spesifik**, kelas yang aturannya paling ketat. Makin sedikit yang disentuh penghubung, makin ringan kewajibannya.
4. **PP 33/2026, aturan pelaksana UU PDP, berlaku 16 Januari 2027**, sebelum app ini rilis. Teks resminya belum berhasil kami baca.
5. **Izin OJK: tampaknya tidak perlu**, selama app hanya mencatat: tidak memindahkan uang, tidak tersambung ke rekening, dan tidak menawarkan produk keuangan.

## Cara membaca

| Tanda | Arti |
|---|---|
| **[F]** | Teks aturannya dibaca langsung |
| **[S]** | Menurut firma hukum atau media, belum dicocokkan dengan teks resmi |
| **[I]** | Kesimpulan kami |

## 1. Pendaftaran PSE

Sumber: [Permenkominfo 5/2020](https://jdih.komdigi.go.id/produk_hukum/unduh/id/759/t/peraturan+menteri+komunikasi+dan+informatika+nomor+5+tahun+2020). Diubah oleh Permenkominfo 10/2021 [S]. Kami tidak menemukan penggantinya, dan Komdigi masih memakainya sebagai dasar pada September 2026 ([berita](https://www.antaranews.com/berita/5745187/kemkomdigi-minta-25-pse-penuhi-kewajiban-pendaftaran)) [S].

- Penyelenggara mencakup orang, badan usaha, dan masyarakat (Pasal 1 angka 5 dan 6). Tidak ada pengecualian untuk layanan gratis atau kecil di pasal yang kami baca. [F]
- Wajib daftar **sebelum** sistem mulai dipakai pengguna (Pasal 2 ayat 3). [F]
- Kategori yang mungkin kena (Pasal 2 ayat 2 huruf b): layanan komunikasi (angka 4), dan pemrosesan data pribadi untuk melayani masyarakat terkait transaksi elektronik (angka 6). [F]
- Sanksi bila tidak mendaftar: pemutusan akses (Pasal 7 ayat 2). [F]
- Formulirnya antara lain meminta alamat server, data pribadi yang diproses, lokasi pemrosesan, dan pernyataan menjamin akses bagi pengawasan dan penegakan hukum (Pasal 3 ayat 4). [F]
- PSE wajib memberi akses sistem atau data untuk pengawasan dan penegakan hukum (Pasal 21). [F]
- Pendaftaran lewat OSS ([situs PSE](https://pse.komdigi.go.id/home)) dan butuh Nomor Induk Berusaha ([Hukumonline](https://www.hukumonline.com/klinik/a/biar-tak-diblokir-ini-cara-pendaftaran-pse-lingkup-privat-lt630dc0d652432/)). [S] Jalur untuk perorangan tanpa usaha belum terverifikasi.

**Kesimpulan [I]:**

- App tanpa penghubung paling lemah kaitannya: tidak ada sistem yang kami operasikan.
- Penghubung adalah sistem yang kami operasikan untuk umum, jadi risikonya nyata. Kalau aksesnya diputus, Buku bersama berhenti; pencatatan sendiri tetap jalan.
- Kewajiban memberi akses tidak bertabrakan dengan janji "kami tidak bisa membaca catatanmu", asal enkripsi ujung ke ujungnya terbukti. Yang bisa diserahkan hanya data teknis yang memang kami punya, jadi simpan sesedikit mungkin.

## 2. UU PDP

Sumber: UU 27/2022 ([Kemenkeu](https://jdih.kemenkeu.go.id/download/46c17b53-4a45-411c-9b76-c6799e5769fc/UU_Nomor_27_Tahun_2022%20Perlindungan%20Data%20Pribadi.pdf), [Wikisource](https://id.wikisource.org/wiki/Undang-Undang_Republik_Indonesia_Nomor_27_Tahun_2022)).

- Pengendali adalah pihak yang menentukan tujuan dan mengendalikan pemrosesan. Perorangan bisa menjadi pengendali (Pasal 1). [F]
- UU tidak berlaku untuk pemrosesan oleh perorangan dalam kegiatan pribadi atau rumah tangga (Pasal 2 ayat 2). [F] Kami tidak menemukan penjelasan batasnya.
- Data keuangan pribadi termasuk data spesifik (Pasal 4 ayat 2). Penjelasannya menyebut, tidak terbatas pada, simpanan bank dan data kartu kredit. [F]
- Yang wajib diberitahukan saat meminta persetujuan: dasar, tujuan, jenis data, masa simpan, rincian, jangka pemrosesan, dan hak pengguna (Pasal 21). [F]
- Penilaian dampak wajib bila berisiko tinggi, termasuk data spesifik dan teknologi baru (Pasal 34). [F]
- Kebocoran diberitahukan tertulis paling lambat 3 x 24 jam (Pasal 46). [F]
- Petugas pelindungan data wajib antara lain bila kegiatan intinya data spesifik skala besar (Pasal 53). [F]
- Pengiriman ke luar negeri punya syarat berjenjang (Pasal 56). [F]
- Denda administratif paling tinggi 2% dari pendapatan tahunan (Pasal 57). [F]

**Siapa bertanggung jawab atas apa [I]:**

| Bagian | Pembacaan kami |
|---|---|
| Catatan di HP sendiri | Kegiatan pribadi pengguna. Kami tidak memegang datanya |
| Buku berdua dengan pasangan | Tampaknya masih rumah tangga |
| Buku untuk usaha atau organisasi | Bisa keluar dari pengecualian. App ini ditujukan untuk individu |
| Gambar ke penyedia AI | Dikirim langsung dari HP dengan key pengguna, tidak lewat kami. Tetap harus dijelaskan karena app yang mengirimnya |
| Penghubung | Kami yang mengoperasikan. Alamat IP dan waktu sambungan bisa menjadi data pribadi, walau isinya terenkripsi |

## 3. PP 33/2026

Semua di bagian ini [S], dari [SIP Law Firm](https://siplawfirm.id/resources/pp-33-2026-pelindungan-data-pribadi), [KRES](https://www.kres.id/pp-33-2026-aturan-pelaksana-uu-pdp), dan [Verihubs](https://verihubs.com/blog/pp-33-tahun-2026).

- Berlaku 16 Januari 2027. Pengecualian kegiatan pribadi atau rumah tangga tetap ada (Pasal 3).
- Anak berarti di bawah 18 tahun dan belum menikah, dan butuh persetujuan orang tua yang terverifikasi (Pasal 38).
- Pemberitahuan privasi punya tujuh unsur wajib (Pasal 62), dan persetujuan yang mengecoh dilarang (Pasal 35).
- AI disebut sebagai contoh teknologi baru dalam penilaian dampak.
- Lembaga pengawasnya belum terbentuk menurut tulisan Oktober 2026. Keadaan hari ini belum terverifikasi.

## 4. OJK

Sumber: [POJK 3/2024](https://www.ojk.go.id/id/regulasi/Documents/Pages/POJK-2-2024-Penyelenggaraan-Inovasi-Teknologi-Sektor-Keuangan/POJK%203%20Tahun%202024%20Penyelenggaraan%20Inovasi%20Teknologi%20Sektor%20Keuangan.pdf).

- Lingkupnya: transaksi surat berharga, modal, investasi, risiko, penghimpunan atau penyaluran dana, pendukung pasar, aset digital, dan "aktivitas jasa keuangan digital lainnya" (Pasal 2). [F]
- Penyelenggaranya harus berbadan hukum dan wajib memenuhi perizinan (Pasal 3 dan 4). [F]
- Pencatat pengeluaran pribadi tidak disebut. Butir terakhir terbuka, tetapi app ini tidak menyelenggarakan jasa keuangan. [I]
- **Garis yang jangan dilewati tanpa cek ulang:** menarik data rekening otomatis, menampilkan penawaran pinjaman atau investasi, memindahkan uang, atau memberi saran investasi. [I]

## 5. Yang disarankan sebelum rilis [I]

1. Tanyakan ke Komdigi secara tertulis: apakah app gratis milik perorangan dengan penghubung terenkripsi wajib daftar, dan lewat jalur apa.
2. Penghubung tidak menyimpan isi dan tidak mencatat alamat IP. Bila perlu untuk membatasi penyalahgunaan, simpan sesingkat mungkin.
3. Tulis kebijakan privasi: siapa pengelolanya dan kontaknya, data apa yang diproses dan di mana, tujuan, dasar, masa simpan, penyedia AI pilihan pengguna, penghubung di Cloudflare (luar negeri), hak pengguna, cara menghapus, dan cara kebocoran diberitahukan.
4. Buat penilaian dampak satu atau dua halaman. Murah, dan menjawab pertanyaan sebelum ditanyakan.
5. Tulis bahwa app untuk usia 18 tahun ke atas. Gemini juga mensyaratkan 18+ (lihat riset penyedia AI).
6. Baca teks resmi PP 33/2026 dan minta satu kali tinjauan konsultan hukum.

## Yang belum diketahui

- Teks resmi PP 33/2026, terutama batas "kegiatan rumah tangga" dan keringanan bagi pengelola kecil.
- Apakah perorangan tanpa usaha bisa mendaftar PSE, dan KBLI apa yang dipakai.
- Pengecualian rumah tangga pernah diuji di Mahkamah Konstitusi ([risalah](https://mkri.id/public/content/persidangan/risalah/8866_Risalah-pdf_PERKARA%20NOMOR%20108%20dan%20110.PUU-XX.2022%20tgl.%2013%20Februari%202023%20-update.pdf)). Putusannya belum kami baca.
- Pajak dan hak cipta tidak diperiksa.
