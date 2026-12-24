# Format bukti transaksi bank dan e-wallet Indonesia

Riset untuk [issue #6](https://github.com/hilmifuadi/money-tracker/issues/6). Tanggal riset: 24 Desember 2026. Sumber publik saja, tanpa contoh asli dan tanpa data transaksi orang.

## Ringkasan

1. **Prioritas pertama:** ShopeePay, GoPay, DANA, BCA (BCA mobile dan myBCA), BRImo, Livin' by Mandiri. Gelombang kedua: SeaBank, wondr by BNI, OVO, Bank Jago. LinkAja ditunda.
2. **BRImo memblokir screenshot.** Ini pernyataan akun resmi BRI. Padahal BRImo punya pengguna mobile banking terbanyak. Pop-up setelah screenshot tidak akan jalan di sana, jadi jalur **Bagikan** harus setara, bukan cadangan.
3. **Bukti yang dibagikan tidak selalu gambar.** GoPay menyebut bukti bayarnya berupa PDF atau dikirim ke email. App perlu menerima gambar dan PDF.
4. **Data inti yang bisa diharapkan:** nominal, tanggal dan jam, status, serta satu nomor transaksi. Nama nomornya berbeda di tiap app (RRN, Reff ID, No. Referensi, ID Transaksi).
5. **RRN berguna, tetapi tidak cukup sendirian** untuk mendeteksi transaksi kembar. Tidak semua app menampilkannya, dan format resminya di spesifikasi QRIS tidak berhasil dipastikan.
6. **Tata letak layar belum diketahui.** Aturan per app baru bisa ditulis setelah ada contoh asli yang disamarkan.

## Cara membaca

| Tanda | Arti |
|---|---|
| **[F]** | Fakta; halaman sumbernya dibuka dan dibaca |
| **[C]** | Hanya terbaca lewat cuplikan mesin pencari; halamannya menolak akses, gagal dimuat, atau tidak dibuka. Perlu dicek ulang |
| **[L]** | Sumber lemah: blog atau forum, tanpa metode uji |
| **[I]** | Kesimpulan kami, bukan pernyataan sumber |

## 1. App yang paling banyak dipakai

### Bank

Angka dilaporkan bank masing-masing. Definisinya berbeda (terdaftar, aktif, nasabah), jadi urutannya hanya kasar.

| App | Pengguna | Per | Sumber |
|---|---|---|---|
| BRImo | 45,9 juta | Des 2025 | [C] [Bisnis, 17 Mar 2026](https://finansial.bisnis.com/read/20260317/90/1960967/rapor-pengguna-mobile-banking-sepanjang-2025-bri-bbri-tempati-posisi-puncak) |
| Livin' by Mandiri | 42,6 juta terdaftar | Sep 2026 | [F] [Kontan, 26 Okt 2026](https://keuangan.kontan.co.id/news/livin-by-mandiri-catat-418-miliar-transaksi-hingga-september-2026) |
| BCA (mobile banking) | 34,3 juta | Des 2025 | [C] Bisnis, artikel yang sama |
| SeaBank | lebih dari 30 juta nasabah | Mar 2026 | [C] [Infobank](https://infobanknews.com/seabank-kantongi-30-juta-nasabah-dalam-5-tahun-transaksi-tembus-13-juta-per-hari) |
| Bank Jago | 18,2 juta nasabah | akhir 2025 | [C] [Bisnis, 11 Mei 2026](https://finansial.bisnis.com/read/20260511/90/1973027/peta-persaingan-bank-digital-2025-siapa-puncaki-pengguna-terbanyak) |
| wondr by BNI | 12,1 juta | akhir 2025 | [C] Bisnis, 17 Mar 2026 |

- Survei [Populix](https://www.fortuneidn.com/finance/survei-populix-bca-mobile-hingga-jago-paling-dipilih-masyarakat-00-ccw2k-rtfcqp) menempatkan BCA mobile teratas: 60%, BRI 26%, Livin' 25%, BNI 23%. Namun artikelnya dari **Juli 2022**, dengan 578 pengguna mobile banking. [F]
- Survei independen 2026 yang membandingkan semua app bank besar **tidak ditemukan**.
- Pembagian pengguna antara BCA mobile dan myBCA tidak ditemukan. Keduanya perlu contoh terpisah. [I]

### E-wallet

| App | Jakpat, 14-21 Nov 2025 (n=1.945) | Ipsos, rilis 23 Feb 2026, dipakai 3 bulan terakhir |
|---|---|---|
| DANA | 72% | 67% |
| GoPay | 60% | 67% |
| ShopeePay | 46% | 91% |
| OVO | 27% | 44% |
| LinkAja | 5% | tidak dirinci |

Sumber: [Jakpat lewat GoodStats](https://data.goodstats.id/statistic/5-e-wallet-favorit-publik-ri-dana-di-puncak-LI1QF) [F] dan [siaran pers Ipsos](https://www.ipsos.com/en-id/mapping-digital-wallet-landscape-2026-which-platform-leads-users-preferred-choice-according-ipsos) [F].

Urutannya bertentangan. Siaran pers Ipsos tidak mencantumkan jumlah responden, metode, atau pemberi dana. Yang konsisten hanya kelompoknya: ShopeePay, GoPay, dan DANA di atas, lalu OVO, dan LinkAja jauh di bawah. [I]

## 2. Isi bukti per app

Bukti label terbaik yang ditemukan adalah panduan payment gateway Xendit untuk merchant: [bukti QRIS](https://help.xendit.co/hc/en-us/articles/10622653205657-Acceptable-QR-Code-payment-proof) dan [bukti e-wallet](https://help.xendit.co/hc/en-us/articles/4408125284505-Acceptable-E-wallet-payment-proof). Halamannya menolak akses langsung, jadi semua label dari sana berstatus **[C]**. Panduan itu menyebut data yang diminta, **bukan** tata letak atau daftar lengkap isi layar.

| App | Data pada bukti QRIS (Xendit, [C]) | Bagikan bukti | Riwayat dan ekspor |
|---|---|---|---|
| **ShopeePay** | Waktu Selesai, nominal, RRN | Tidak ditemukan | Riwayat ada di aplikasi [F: [ShopeePay](https://shopeepay.co.id/blog/tutorial-rincian-transaksi-qris-menggunakan-spaylater-2026)]; ekspor tidak ditemukan |
| **GoPay** | Tanggal dan jam, nominal, Reff ID / QRIS RRN | Ya, tombol "Bagiin"; PDF tersimpan di HP atau dikirim ke email [F: [GoPay](https://gopay.co.id/bantuan/transfer/bagaimana-cara-membagikan-bukti-bayar)] | Detail: status, waktu, tanggal, ID transaksi, Order ID [F: [GoPay](https://gopay.co.id/bantuan/tentang-gopay/bagaimana-cara-melihat-riwayat-transaksi-gopay)]; ekspor seluruh riwayat tidak ditemukan |
| **DANA** | Tanggal dan jam, total bayar, ID Transaksi (bukan RRN) | Ada menurut blog DANA; bentuk file tidak diketahui [C: [DANA](https://www.dana.id/blog/cara-cek-riwayat-transaksi-dana/)] | Unduh laporan PDF per periode; memuat jenis, tanggal, waktu, status, penerima/merchant [C: [DANA](https://www.dana.id/blog/riwayat-transaksi-dana/)] |
| **OVO** | Waktu dan tanggal di "Detail Transaksi", Total Transaksi, No. Referensi | Tidak ditemukan | Menu Riwayat Transaksi [C: [Grab](https://help.grab.com/driver/id-id/360002083627-Bagaimana-cara-melihat-riwayat-transaksi-Dompet-OVO)]; ekspor tidak ditemukan |
| **LinkAja** | Tanggal dan jam, Nominal, RRN | Tidak ditemukan | Tidak ditemukan |
| **BCA mobile** | Tanggal, nominal, RRN | Ya, tombol simpan dan bagikan; bisa dibuka lagi dari Inbox [F: [BCA](https://www.bca.co.id/id/informasi/edukatips/2024/08/22/08/35/cara-save-dan-share-bukti-transaksi-di-bca-mobile)] | Mutasi bisa disimpan atau dibagikan [C: [Halo BCA, Feb 2026](https://x.com/HaloBCA/status/2018995907551961500)] |
| **myBCA** | Sama dengan BCA mobile di panduan Xendit | Tidak ditemukan | e-Statement bulanan [F: [BCA](https://www.bca.co.id/id/individu/layanan/e-banking/mybca/e-statement)]; PDF, bulan berjalan belum tersedia [C: [Halo BCA, Des 2025](https://x.com/HaloBCA/status/2001655225091002676)] |
| **BRImo** | Tanggal, Nominal, Nomor Referensi / Nomor Ref | Ya, menu Bagikan pada halaman bukti [C: [BRI, 10 Des 2026](https://x.com/BANKBRI_ID/status/2130972789037318425)]; bentuk file tidak diketahui | Mutasi > e-Statement, **PDF atau CSV** [F: [BRI di Threads](https://www.threads.com/@bankbri_id/post/DgpaRqMm8Xi/kami-memahami-kendala-yang-sobat-bri-alami-kami-informasikan-bahwa-pada/)] |
| **Livin'** | Tanggal dan jam, Nominal Transaksi, No Referensi QRIS | Ada "Bagikan Resi" dan "Download" [C: [Bisnis, 2024](https://finansial.bisnis.com/read/20240802/90/1787646/cara-cetak-dan-cek-rekening-koran-bank-mandiri-secara-online-bisa-gunakan-livin)] | e-Statement [F: [Mandiri](https://www.bankmandiri.co.id/livin/edukasi/spt)]; Excel atau CSV tidak ditemukan |
| **wondr by BNI** | Tanggal Transaksi, Nominal Bayar, Reff ID/RRN (tertulis untuk BNI, belum tentu wondr) | Tidak ditemukan dari sumber resmi | Bukti sampai 1 tahun ke belakang, filter maksimal 3 bulan [C: [BNI, Apr 2026](https://x.com/BNI/status/2039546611924349306)] |
| **SeaBank** | Tidak tercantum di hasil yang terbaca | Tidak dipastikan | Bukti bisa dibuka lagi dari Riwayat Transaksi [C: [SeaBank](https://www.seabank.co.id/pusat-bantuan/artikel/10158-bagaimana-cara-mendapat-bukti-transaksi-setelah-selesai-melakukan-transaksi)]; e-Statement per periode, format tidak disebut [F: [SeaBank](https://www.seabank.co.id/produk-layanan/pengaturan/riwayat-transaksi-e-statement)] |
| **Bank Jago** | Tanggal dan jam, nominal, nomor referensi | Ya, bagikan atau unduh dari detail transaksi [C: [Jago](https://www.jago.com/en/support/faq/use-jago/pockets/download-e-statements-and-transaction-history)] | e-Statement PDF per bulan; riwayat bisa diunduh, formatnya tidak disebut [C: Jago, sumber yang sama] |

Catatan yang memengaruhi aturan pengurai:

- **Satu bukti bisa punya beberapa nominal.** Di Livin', penukaran poin menghasilkan Total Pembayaran (yang didebit), Redeem Livin'poin, dan Total Transaksi (yang diterima merchant) [F: [Mandiri](https://www.bankmandiri.co.id/en/livin/edukasi/cara-transaksi-menggunakan-qr-bayar)]. Pengeluaran yang dicatat sebaiknya jumlah yang didebit. [I]
- **OVO bisa menampilkan dua waktu.** Xendit menyarankan memakai waktu di Detail Transaksi. [C]
- **Sebagian detail tersembunyi** sampai layarnya diketuk [F: [GoPay Merchant](https://gopay.co.id/bantuan-merchant/pembayaran-qris/pembayaran-qris-pelanggan-berhasil-namun-tidak-diterima)]. Screenshot bisa saja tanpa nomor transaksi, dan app tetap harus bisa mencatatnya. [I]
- **Sumber dana, biaya admin, dan isi tiap baris daftar riwayat** tidak terdokumentasi secara konsisten untuk app mana pun. Ini harus dilihat dari contoh asli.

## 3. Penanda untuk mendeteksi transaksi kembar

**Yang diketahui**

- GoPay Merchant meminta nominal, status, tanggal dan jam, serta nomor transaksi/nomor referensi/RRN, ditambah nama acquirer bila ada. [F: [GoPay Merchant](https://gopay.co.id/bantuan-merchant/pembayaran-qris/pembayaran-qris-pelanggan-berhasil-namun-tidak-diterima)]
- Bank Indonesia menyarankan merchant memeriksa nomor referensi dan tanggal pada bukti yang mencurigakan, dan mengingatkan bahwa bukti berupa gambar bisa dipalsukan. [F: [BI](https://www.bi.go.id/id/publikasi/ruang-media/cerita-bi/Pages/cara-memastikan-pembayaran-qris-benar-benar-masuk.aspx)]
- RRN pada ISO 8583 (field 37) panjangnya 12 karakter alfanumerik. [C: [NIBSS](https://testdocs.nibss-plc.com.ng/pos/pos-interface-specifications-iso-8583-1987-version/data-element-definition-de26-de38), spesifikasi Nigeria, bukan QRIS]
- RRN dari BCA perlu ditambah tiga nol di depan agar cocok di dasbor Xendit. [C] Artinya nomor yang sama bisa tampil dengan jumlah nol berbeda. [I]
- OVO dan beberapa bank tidak menampilkan RRN dengan jelas. [F: [majoo](https://majoo.id/panduan-pengguna/detail/283), panduan aplikasi kasir]

**Yang tidak bisa dipastikan:** spesifikasi QRIS dari ASPI/BI tentang isi wajib struk konsumen, panjang RRN, dan cakupan keunikannya tidak ditemukan di sumber terbuka.

**Usulan aturan [I]**

1. **Kembar pasti:** app sama, jenis nomor sama, nomor sama (nol di depan diabaikan), dan nominal sama.
2. **Kemungkinan kembar:** RRN dan nominal sama dari app berbeda, atau nominal dan merchant sama dengan waktu berdekatan tetapi nomornya tidak ada. Tanyakan ke pengguna.
3. **Bukan kembar:** jenis nomornya sama, tetapi nilainya berbeda.
4. Simpan nomor beserta **jenisnya** (`RRN`, `ID Transaksi`, `Order ID`, `No. Referensi`). Jangan membandingkan antarjenis, dan jangan memakai RRN sebagai kunci unik di database.
5. Top-up e-wallet dari bank bisa punya dua bukti dengan nomor berbeda. Cocokkan lewat nominal, arah, dan waktu, bukan nomor.

Jendela waktu "berdekatan" perlu ditentukan dari contoh asli.

## 4. App yang memblokir screenshot

Di Android, layar dengan `FLAG_SECURE` tidak bisa di-screenshot [F: [Android](https://developer.android.com/security/fraud-prevention/activities)]. Pencatat keuangan ini tidak boleh dan tidak perlu mengakalinya. Pakai jalur Bagikan.

| App | Status | Bukti |
|---|---|---|
| BRImo | **Memblokir** | [F] [BRI di Threads](https://www.threads.com/@bankbri_id/post/DgpaRqMm8Xi/kami-memahami-kendala-yang-sobat-bri-alami-kami-informasikan-bahwa-pada/), 2026; [C] [BRI di X, 30 Nov 2025](https://x.com/BANKBRI_ID/status/1995075493222056340) sampai [10 Des 2026](https://x.com/BANKBRI_ID/status/2130972789037318425) |
| BSI Mobile | Memblokir, menurut pengguna | [F] isi forum dibaca: [Samsung Community, Sep-Okt 2024](https://community.samsung.com/id/conversations/galaxy-a/this-apps-can-t-take-screenshot/r1_29199747) |
| BCA mobile | **Bertentangan** | Boleh menurut [Kompas, Agu 2024](https://money.kompas.com/read/2024/08/02/115203826/cara-screenshot-bukti-transfer-m-bca-dari-hp-antiribet) [F]; diblokir menurut [blog, Jul 2025](https://www.arahsukses.com/2/ARTICLES/10/android-tidak-bisa-ambil-screenshot-di-aplikasi-banking) [L] |
| Livin', Bank Jago | Belum pasti | Hanya blog yang sama yang menyebut diblokir [L] |
| GoPay, DANA, OVO | Belum pasti | Blog yang sama menyebut "kadang bisa, tergantung layar" [L] |
| ShopeePay, SeaBank, myBCA, wondr | Tidak ada bukti | - |

Tidak adanya bukti bukan berarti screenshot diizinkan. Pemblokiran bisa berbeda per layar dan berubah saat app diperbarui.

## 5. Format angka, tanggal, dan jam

Data lokal Indonesia di Unicode CLDR: [angka](https://raw.githubusercontent.com/unicode-org/cldr-json/main/cldr-json/cldr-numbers-full/main/id/numbers.json), [tanggal](https://raw.githubusercontent.com/unicode-org/cldr-json/main/cldr-json/cldr-dates-full/main/id/ca-gregorian.json), [zona waktu](https://raw.githubusercontent.com/unicode-org/cldr-json/main/cldr-json/cldr-dates-full/main/id/timeZoneNames.json).

**Dari CLDR [F]**

- Titik memisahkan ribuan, koma memisahkan desimal.
- Bentuk singkat: `10 rb`, `10 jt`; bentuk panjang: `ribu`, `juta`.
- Bulan singkat: Jan, Feb, Mar, Apr, **Mei**, Jun, Jul, **Agu**, Sep, **Okt**, Nov, **Des**.
- Tanggal: `24 Desember 2026`, `24 Des 2026`, `24/12/26`; hari: `Kamis, 24 Desember 2026`.
- Jam memakai titik: `14.05` atau `14.05.09`.
- Zona: WIB, WITA, WIT.

**Variasi tambahan yang sebaiknya diterima [I]** (belum tentu muncul di app tertentu)

- Nominal: `Rp10.000`, `Rp 10.000`, `Rp10.000,00`, `Rp. 10.000`, `IDR 10,000.00`, `-Rp10.000`, `10rb`, `1,5 jt`.
- Tanggal: `24-12-2026`, `2026-12-24`, `24 Dec 2026`, `Agt`, "Hari ini", "Kemarin".
- Jam: `14:05`, `14:05:09 WIB`.

**Aturan aman [I]**

- `10.000` berarti sepuluh ribu. `10.000,00` dan `10,000.00` juga sepuluh ribu; dua angka di belakang pemisah terakhir adalah desimal.
- Simpan rupiah sebagai bilangan bulat. Jika sen bukan nol, minta konfirmasi.
- `10 rb` bisa berupa angka yang dibulatkan atau teks promo. Jangan pakai sebagai nominal akhir tanpa konfirmasi.
- Baca `04/05/2026` sebagai 4 Mei, bukan 5 April, kecuali aturan app-nya membuktikan sebaliknya.
- Simpan zona yang tertulis. Jika tidak ada, pakai zona HP dan tandai sebagai dugaan.
- "Hari ini" dihitung dari waktu screenshot diambil, bukan waktu diproses.
- Nomor rekening, nomor HP, RRN, saldo, dan cashback bukan nominal transaksi, walaupun berupa angka.

## 6. Usulan prioritas rilis pertama [I]

Dasarnya jumlah pengguna, jalur masuk yang tersedia, dan nomor transaksi.

| Urutan | App | Jalur utama | Alasan atau risiko |
|---|---|---|---|
| 0 | Pengurai QRIS umum | Semua | Cadangan untuk app yang belum punya aturan; hasilnya selalu minta konfirmasi |
| 1 | GoPay | Screenshot dan Bagikan PDF | Dokumentasi publik paling lengkap |
| 1 | DANA | Screenshot | Pengguna besar; pakai ID Transaksi, bukan RRN |
| 1 | ShopeePay | Screenshot | Pengguna besar; fungsi Bagikan belum diketahui |
| 1 | BCA mobile dan myBCA | Bagikan, lalu screenshot jika lolos uji | Dua app, dua kumpulan contoh |
| 1 | BRImo | **Bagikan saja** | Screenshot diblokir |
| 1 | Livin' by Mandiri | Bagikan, lalu screenshot jika lolos uji | Bisa ada beberapa nominal |
| 2 | SeaBank, wondr by BNI, OVO, Bank Jago | Sesuai hasil uji | Masuk setelah gelombang pertama stabil |
| Nanti | LinkAja, BSI, dan lainnya | Pengurai umum | LinkAja 5% di Jakpat; BSI dilaporkan memblokir screenshot |

Sebuah app baru disebut "didukung" setelah aturannya lolos pada contoh asli. Tanpa contoh, cukup sebut "dibaca umum".

## 7. Contoh yang perlu dikumpulkan

**Jangan unggah contoh asli ke repo, issue, atau commit.** Simpan di luar folder repo. Yang boleh masuk repo hanya teks buatan yang meniru susunannya, dengan nama, nomor, merchant, dan nominal palsu.

### Uji awal per app

- [ ] Coba screenshot layar sukses, detail riwayat, dan daftar riwayat. Catat boleh atau tidak untuk masing-masing.
- [ ] Tekan Bagikan. Catat bentuknya: gambar, PDF, teks, atau tautan.
- [ ] Catat versi app, versi Android, bahasa app, dan mode terang/gelap.

### Layar per app

Idealnya 3 contoh per kotak dengan nominal berbeda (ada ribuan dan jutaan). "Bagikan" berarti file hasil tombol bagikan.

| App | QRIS sukses | Transfer sukses | Top-up / isi saldo | Detail riwayat | Daftar riwayat | Bagikan |
|---|---|---|---|---|---|---|
| GoPay | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| DANA | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| ShopeePay | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| BCA mobile | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| myBCA | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| BRImo | lewat Bagikan | lewat Bagikan | lewat Bagikan | lewat Bagikan | tidak bisa | [ ] |
| Livin' | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| SeaBank (gel. 2) | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| wondr (gel. 2) | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| OVO (gel. 2) | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |
| Bank Jago (gel. 2) | [ ] | [ ] | [ ] | [ ] | [ ] | [ ] |

### Kasus khusus

- [ ] Satu transaksi yang sama dari layar sukses, detail riwayat, dan Bagikan: apakah nomornya sama?
- [ ] Satu top-up dari sisi bank dan sisi e-wallet: apakah ada nomor yang sama?
- [ ] Transaksi dengan biaya admin, promo, cashback, atau poin.
- [ ] Status tertunda, gagal, dan dana dikembalikan.
- [ ] Uang masuk, agar tidak tercatat sebagai pengeluaran.
- [ ] Contoh dari HP zona WITA atau WIT, jika ada.
- [ ] App berbahasa Inggris, jika tersedia.
- [ ] Struk kertas: minimarket, restoran (pajak dan layanan), SPBU, struk QRIS dari mesin EDC, serta struk yang pudar atau terlipat.

## 8. Yang belum bisa dipastikan

- Tata letak, urutan, dan label lengkap setiap layar.
- Status screenshot semua app selain BRImo pada versi terbaru.
- Bentuk file Bagikan selain GoPay.
- Apakah nomor di layar sukses, riwayat, dan file Bagikan selalu sama.
- Panjang dan keunikan RRN menurut spesifikasi QRIS.
- Isi struk kertas; riset ini tidak menemukan sumber yang mendata formatnya.
- Apakah label dari panduan Xendit masih sama di versi app terbaru.
