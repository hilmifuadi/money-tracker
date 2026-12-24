# OCR di dalam HP: pustaka mana yang dipakai

Riset untuk [issue #5](https://github.com/hilmifuadi/money-tracker/issues/5), 24 Desember 2026.

Penanda: **[F]** fakta dari sumber yang ditautkan. **[U]** diukur langsung dari daftar isi atau manifest paket rilis (AAR). **[I]** kesimpulan penulis, belum diuji. Belum ada satu pun pustaka yang dijalankan di HP untuk riset ini.

## Ringkasan

1. **Usulan: PP-OCR (model PaddleOCR) lewat ONNX Runtime sebagai calon utama, ML Kit bundled sebagai pembanding dan cadangan.** Keputusan final menunggu uji kecil di bagian 8, karena tidak ditemukan data akurasi untuk screenshot e-wallet Indonesia. [I]
2. **ML Kit tidak mengirim gambar atau hasil bacanya, tetapi mengirim telemetri ke Google**: info perangkat, nama paket app, pengenal per instalasi, performa, dan pemakaian. Tidak ditemukan cara resmi mematikannya. Jadi "isi screenshot tidak keluar dari HP" tetap benar, tetapi "tidak ada data apa pun yang keluar" menjadi salah.
3. **Jebakan yang sama ada di ONNX Runtime terbaru.** Sejak 1.29.0, paket Android resminya membawa telemetri Microsoft yang aktif secara bawaan. Pakai 1.28.0, atau build sendiri dengan `--no_telemetry`.
4. **ML Kit paling ringan dan paling mudah dipasang, tetapi tidak bebas (non-free)**, sehingga menutup jalan ke F-Droid. PP-OCR, ONNX Runtime, dan Tesseract berlisensi bebas.
5. **PDF tidak butuh pustaka tambahan.** Ambil teks asli lewat API Android bila tersedia. Kalau tidak, render halaman dengan `PdfRenderer` lalu OCR.
6. Semua kandidat memberi kotak posisi teks. Tidak ada yang langsung memberi pasangan "merchant dan nominal". Pemasangan baris harus kita tulis sendiri, dan logikanya sama untuk semua pustaka.

## 1. Perbandingan

| | ML Kit bundled | ML Kit lewat Play Services | Tesseract4Android | PP-OCR + ONNX Runtime |
|---|---|---|---|---|
| Versi | 16.0.1 (7 Agu 2024) [F1] | 19.0.2 (26 Okt 2026) [F1] | 4.9.0 (11 Jun 2025), isi Tesseract 5.5.1 [F2] | PP-OCRv5 dan v6 (PaddleOCR 3.8.0, 3 Des 2026) [F3]; ONNX Runtime 1.28.0 |
| Bahasa Indonesia | Ya [F4] | Ya [F4] | Ya, `ind.traineddata` [F5] | Ya, disebut eksplisit di model Latin v5 [F6]; v6 juga menerima kode bahasa Latin yang sama [F7] |
| Tambahan ukuran arm64 | sekitar 4 MB menurut Google [F8]; pustaka native 4,4 MB + model sekitar 1 MB [U] | sekitar 260 KB [F8] | native 3,2 MB + `ind` 1,1 MB + `eng` 4,1 MB (opsional) [U] | native 10,6 MB + model 6,2 sampai 31 MB, lihat bawah [U] |
| Min SDK | Panduan: 23 di isi, 21 di ringkasan halaman yang sama [F8]; manifest AAR: 21 [U] | Manifest 19.0.2: 24 [U] | 21 [F2] | 24 [U] |
| Kecepatan yang dilaporkan | "Real-time on most devices" untuk Latin, tanpa angka [F8] | sama | Tidak ditemukan angka resmi untuk HP | Tidak ditemukan angka resmi untuk HP; ada angka server dan laptop di bawah |
| Siap offline sejak dipasang | Ya [F9] | Tidak, model diunduh dulu; permintaan sebelum selesai tidak memberi hasil [F8] | Ya, bila data bahasa ikut di APK | Ya, bila model ikut di APK |
| Kode terbuka | Tidak | Tidak | Ya, Apache-2.0 | Ya, Apache-2.0 (model) dan MIT (runtime) |
| Telemetri | Ya | Ya, plus pengenal perangkat | Tidak ditemukan; manifest tanpa izin internet [U] | 1.28.0: dokumen menyebut hanya Windows. 1.29.0 ke atas: ya |

Catatan pemeliharaan:

- **ML Kit** masih dirawat, tetapi yang dibangun ulang pada Oktober 2026 hanya varian Play Services, tanpa perubahan API. Varian bundled Latin terakhir terbit Agustus 2024 [F1].
- **Tesseract** sangat aktif (5.5.6, 19 Desember 2026) [F10], sedangkan pembungkus Android-nya lebih lambat. Commit terakhirnya Februari 2026 dan rilis terakhirnya masih memakai 5.5.1 [F2].
- **PaddleOCR** aktif, tetapi demo Android resminya masih memakai Paddle-Lite 2.10 dari 2022 [F11]. Jadi jalur ONNX di Android bukan produk siap pakai dari PaddleOCR.
- Contoh nyata jalur ini: plugin Flutter [`ente/mobile_ocr`](https://github.com/ente/mobile_ocr) (MIT, commit terakhir Agustus 2026). Isinya PP-OCRv5 lewat ONNX Runtime 1.27.0 di Android, min SDK 24 [F12]. Bawaannya mengunduh model dari server Ente dan README-nya menyebut kamus Mandarin + Inggris, jadi untuk kita perlu diganti menjadi model yang ikut di APK.

### Ukuran PP-OCR

Ukuran berkas ONNX resmi di Hugging Face. Total sudah termasuk native ONNX Runtime 1.28.0 arm64 sebesar 10,6 MB terkompresi. [U]

| Paket model | Deteksi | Baca teks | Total kira-kira |
|---|---|---|---|
| [v6 tiny](https://huggingface.co/PaddlePaddle/PP-OCRv6_tiny_rec_onnx) | 1,8 MB | 4,5 MB | 17 MB |
| [v5 mobile + Latin](https://huggingface.co/PaddlePaddle/latin_PP-OCRv5_mobile_rec_onnx) | 4,8 MB | 8,0 MB | 23 MB |
| [v6 small](https://huggingface.co/PaddlePaddle/PP-OCRv6_small_rec_onnx) | 9,9 MB | 21,2 MB | 42 MB |

**Penting untuk APK GitHub:** Android Gradle Plugin menyarankan pustaka native disimpan **tanpa kompresi** di APK [F13]. Angka di tabel adalah ukuran terkompresi. Berkas APK yang diunduh bisa lebih besar, dan ukuran mentahnya seperti ini [U]:

| Native, tanpa kompresi | arm64-v8a | armeabi-v7a |
|---|---|---|
| ML Kit bundled | 11,1 MB | 6,8 MB |
| Tesseract4Android (standar) | 7,5 MB | 5,5 MB |
| ONNX Runtime 1.28.0 | 28,6 MB | 20,4 MB |
| ONNX Runtime 1.32.0 | 36,3 MB | 25,8 MB |

APK per ABI, atau `useLegacyPackaging true`, bisa mengecilkan unduhan [I]. Build ONNX Runtime khusus juga mungkin lebih kecil, belum diukur.

**LiteRT** (2.5.0, Apache-2.0, min SDK 24) jauh lebih ringan: native arm64 2,6 MB terkompresi [U]. Namun PaddleOCR tidak terlihat menyediakan model `.tflite` resmi, jadi model perlu dikonversi dan diuji sendiri [I]. Simpan sebagai opsi penghematan ukuran.

### Akurasi: apa yang ada dan tidak ada datanya

**Screenshot e-wallet atau bank Indonesia: tidak ditemukan data untuk pustaka mana pun.**

**ML Kit pada struk termal: tidak ditemukan angka dari Google maupun makalah.** Google hanya memberi syarat gambar: idealnya setiap karakter minimal 16x16 piksel, dan foto yang tidak fokus menurunkan hasil [F8].

Data yang mendekati:

| Sumber | Data | Tesseract | PaddleOCR | Batasnya |
|---|---|---|---|---|
| [KORIE, MDPI 2026](https://www.mdpi.com/2227-7390/14/1/187) | Struk termal Korea | CER 25,43% | CER 15,84% | Bahasa Korea. PaddleOCR dilatih ulang, Tesseract tidak |
| [Skripsi UGM 2026](https://etd.repository.ugm.ac.id/home/detail_pencarian_downloadfiles/1732970) | 361 struk SROIE | Kalah, angkanya tidak ada di abstrak | CER 21,28% | Struk hasil scan, bukan Indonesia, dijalankan di komputer |
| [ImageToTable, Agu 2026](https://imagetotable.ai/references/tesseract-vs-paddleocr-receipt-benchmark) | SROIE; CORD (100 struk Indonesia) | CER 33,5%; 25 dari 100 struk CORD kosong | CER 20,5%; 0 dari 100 kosong | Dibuat vendor OCR, versi Tesseract tidak terverifikasi, tidak ada CER untuk CORD |
| [SIBGRAPI 2025](https://sol.sbc.org.br/index.php/sibgrapi_estendido/article/download/38292/38066) | 848 kata dari foto jalan | Di bawah ML Kit | Tidak diuji | Bukan struk, hanya abstrak yang terbaca |

CER adalah persentase karakter yang salah, makin kecil makin baik.

Benchmark internal PaddleOCR (dibuat pembuatnya sendiri) untuk teks cetak Inggris: v6 small 93,3%, v6 tiny 88,4%, v5 mobile 86,0%. Untuk kategori "Screen": 79,7%, 71,2%, dan 57,6% [F14]. Halaman itu tidak menjelaskan isi kategori "Screen", jadi jangan dibaca sebagai angka untuk screenshot HP. Model Latin v5 dilaporkan 84,7% pada 3.111 gambar aksara Latin, tanpa rincian Indonesia [F6].

Kecepatan end-to-end PP-OCR dengan ONNX Runtime per gambar [F14]: Intel Xeon 0,22 detik (v6 tiny) dan 0,61 detik (v6 small, v5 mobile); Apple M4 0,35, 1,29, dan 1,10 detik. HP kelas menengah kemungkinan lebih lambat [I].

Kesimpulan [I]:

- Tesseract cocok sebagai pilihan paling bersih dan kecil, tetapi buktinya terlemah untuk struk. Dokumentasinya sendiri menyarankan minimal 300 DPI, teks gelap di latar terang, dan mengakui masalah pada tabel [F15]. Screenshot mode gelap perlu dibalik warnanya.
- Screenshot kemungkinan jauh lebih mudah daripada struk, karena teksnya tajam dan lurus. Struk termal harus dianggap "perlu dikonfirmasi pengguna", apa pun pustakanya.

## 2. Privasi

### Yang dikirim ML Kit

Menurut [ketentuan ML Kit](https://developers.google.com/ml-kit/terms):

- Gambar, teks, dan hasil diproses di perangkat dan **tidak** dikirim ke server Google.
- API-nya bisa menghubungi server Google untuk perbaikan, pembaruan model, dan info kompatibilitas.
- API-nya **mengirim metrik performa dan pemakaian** ke Google.
- Pengembang wajib memberi tahu pengguna tentang pemrosesan metrik ini sesuai hukum yang berlaku.

Rinciannya di [halaman pengungkapan data Google](https://developers.google.com/ml-kit/android-data-disclosure), berlaku untuk semua fitur:

- info perangkat (pabrikan, model, versi OS, akselerator ML)
- nama paket dan versi app
- pengenal per instalasi; varian Play Services ("thin") juga memakai pengenal perangkat
- performa, misalnya latensi
- konfigurasi API, misalnya format dan resolusi gambar
- **ukuran** input dan output, bukan isinya
- jenis kejadian (inisialisasi, deteksi) dan kode error

Google menyatakan data ini dienkripsi dengan HTTPS dan tidak diteruskan ke pihak ketiga.

### Bertentangan dengan janji app?

| Janji | Dengan ML Kit |
|---|---|
| "Screenshot, struk, dan transaksi tidak keluar dari HP" (dari fitur OCR) | Tetap benar menurut Google |
| "App ini tidak mengirim data apa pun" | **Salah** |
| "Tanpa pelacak" | Berisiko, karena ada pengenal per instalasi dan pencatatan pemakaian |

### Bisa dimatikan?

- **Tidak ditemukan opsi resmi.** Permintaan penjelasan tentang opsi mematikannya ([googlesamples/mlkit #1076](https://github.com/googlesamples/mlkit/issues/1076), [#1083](https://github.com/googlesamples/mlkit/issues/1083)) masih terbuka tanpa jawaban Google yang terlihat.
- Izin `INTERNET` dibawa pustaka [`transport-backend-cct` 2.3.3](https://dl.google.com/dl/android/maven2/com/google/android/datatransport/transport-backend-cct/2.3.3/transport-backend-cct-2.3.3.aar), dependensi ML Kit [U]. Android menyediakan cara resmi [membuang elemen manifest milik pustaka](https://developer.android.com/build/manage-manifests#node_markers) dengan `tools:node="remove"` [F].
- Pelapor #1076 menjalankan ML Kit bundled tanpa izin internet dan mencatat lalu lintas app 0. Ia sendiri menegaskan ini bukan bukti bahwa data tidak bisa keluar lewat Play Services. Ini laporan satu pengguna, bukan jaminan Google.
- **Cara itu juga bentrok dengan rencana kita.** AI opsional dengan API key pengguna butuh izin `INTERNET`, dan izin berlaku untuk seluruh app. Jadi izin tidak bisa dibuang hanya untuk ML Kit [I].

### Alternatif

**Tesseract4Android 4.9.0**: manifest tanpa izin internet [U], dan tidak ditemukan telemetri dalam dokumentasinya. Kode sumber tidak diaudit.

**ONNX Runtime**:

- [Privacy.md v1.28.0](https://github.com/microsoft/onnxruntime/blob/v1.28.0/docs/Privacy.md) menyebut telemetri hanya ada di build Windows. AAR 1.28.0 tidak meminta izin internet [U].
- [Privacy.md v1.29.0](https://github.com/microsoft/onnxruntime/blob/v1.29.0/docs/Privacy.md) dan [versi terbaru](https://github.com/microsoft/onnxruntime/blob/main/docs/Privacy.md) menyebut telemetri 1DS **aktif secara bawaan** di build resmi, termasuk Android. AAR 1.29.0 sampai 1.32.0 meminta `INTERNET` dan `ACCESS_NETWORK_STATE` [U].
- Berbeda dengan ML Kit, ini **bisa dimatikan secara resmi**: build dengan `--no_telemetry`, atau `ORT_DISABLE_TELEMETRY=1` sebelum runtime dimulai.
- Konsekuensi: kunci versinya dan buat CI gagal kalau manifest gabungan mendapat izin atau komponen baru [I]. Bertahan lama di 1.28.0 berarti tidak menerima perbaikan keamanan, jadi rencana jangka panjangnya build sendiri.

**Jaminan teknis tambahan [I]:** layanan Android dengan [`isolatedProcess`](https://developer.android.com/guide/topics/manifest/service-element#isolated) berjalan tanpa izin sama sekali. Menjalankan ONNX Runtime atau Tesseract di sana berarti bagian yang membaca gambar tidak punya akses internet, walaupun app punya izin itu untuk AI opsional. Perlu dicoba.

## 3. Lisensi

| Komponen | Lisensi | App open source di GitHub | F-Droid |
|---|---|---|---|
| ML Kit (kedua varian) | [Ketentuan ML Kit](https://developers.google.com/ml-kit/terms), melarang rekayasa balik | Bisa untuk kode app Apache/MIT [I]. Untuk GPL perlu pengecualian atau tinjauan hukum [I] | **Tidak** |
| Tesseract, Tesseract4Android, data bahasa | [Apache-2.0](https://github.com/adaptech-cz/Tesseract4Android) | Bisa | Bisa [I] |
| Kode dan model PP-OCR | [Apache-2.0](https://github.com/PaddlePaddle/PaddleOCR) | Bisa | Bisa [I] |
| ONNX Runtime | [MIT](https://github.com/microsoft/onnxruntime) | Bisa | Bisa bila tanpa telemetri [I] |

[Kebijakan F-Droid](https://f-droid.org/en/docs/Inclusion_Policy/) mewajibkan semua dependensi berlisensi bebas. Binary dari Google Maven pun tetap harus bebas. [Daftar pemindai F-Droid](https://fdroid.gitlab.io/fdroid-suss/suss.json) menandai `com.google.mlkit` sebagai `NonFree`. Varian build tanpa ML Kit tetap diperbolehkan kebijakan itu.

## 4. PDF

| Cara | Ketersediaan | Catatan |
|---|---|---|
| Render halaman, lalu OCR: [`PdfRenderer`](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer) | API 21+ | Tanpa pustaka. Jalan juga untuk PDF hasil scan |
| Teks asli: [`PdfRenderer.Page.getTextContents()`](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer.Page#getTextContents()) | API 35+ | Tanpa pustaka. Memberi teks dan [kotak per baris](https://developer.android.com/reference/android/graphics/pdf/content/PdfPageTextContent#getBounds()) |
| Teks asli di Android lebih lama: [`PdfRendererPreV`](https://developer.android.com/reference/android/graphics/pdf/PdfRendererPreV) | Android 11 sampai 14, bila S Extensions 13 terpasang | Tergantung pembaruan sistem di HP, jadi harus dicek saat berjalan |
| [`androidx.pdf` 1.0.0-beta01](https://developer.android.com/jetpack/androidx/releases/pdf) | Min SDK 28 [U] | Masih beta. Jangan ambil modul `pdf-ocr-play-services`, karena itu ML Kit lewat Play Services [U] |
| [PdfBox-Android 2.0.27.0](https://github.com/TomRoush/PdfBox-Android) | API 19+ untuk fungsi penuh | Apache-2.0, AAR 3,3 MB [U]. Rilis terakhir Januari 2023 |
| PDFium lewat [pdfrx 3.8.2](https://pub.dev/packages/pdfrx) | Flutter | MIT, aktif. Punya `loadText` dan `loadStructuredText` dengan kotak karakter ([kode](https://github.com/espresso3389/pdfrx/blob/master/packages/pdfrx_engine/lib/src/pdf_page.dart)) |

Usulan [I]: coba teks asli lewat API sistem. Bila API tidak ada atau hasilnya kosong, render lalu OCR. Teks asli lebih baik untuk nominal karena tidak bisa salah baca angka. Tidak perlu PdfBox di rilis pertama.

PDF berpassword: `PdfRenderer` lama melempar `SecurityException`, sedangkan API 35 menerima password lewat `LoadParams` ([dokumen](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer)). Rilis pertama cukup menampilkan pesan yang jelas.

## 5. Tata letak: memasangkan merchant dan nominal

- **ML Kit** memberi blok, baris, kata, dan simbol, masing-masing dengan kotak, titik sudut, dan rotasi ([struktur](https://developers.google.com/ml-kit/vision/text-recognition/v2), [`Text.Line`](https://developers.google.com/android/reference/com/google/mlkit/vision/text/Text.Line)). "Blok" bisa berarti satu **kolom**, jadi label kiri dan nominal kanan bisa masuk blok berbeda [I]. Seorang pengguna plugin Flutter juga melaporkan urutan baris tidak sama dengan gambar ([#553](https://github.com/flutter-ml/google_ml_kit_flutter/issues/553)).
- **PP-OCR** memberi empat titik sudut per potongan teks beserta skornya, tanpa susunan baris atau blok (contoh keluaran di [`mobile_ocr`](https://github.com/ente/mobile_ocr)).
- **Tesseract** punya hierarki blok, baris, dan kata, tetapi [dokumentasinya](https://github.com/tesseract-ocr/tessdoc/blob/main/ImproveQuality.md) mengakui masalah pada tabel.

Usulan [I]: jangan memakai urutan teks dari pustaka. Ubah semua hasil ke satu bentuk (`teks, kotak, skor`), luruskan sudutnya, lalu kelompokkan potongan yang tumpang tindih vertikalnya cukup besar menjadi satu baris dari kiri ke kanan. Logika ini tidak bergantung pada pustaka dan bisa diuji tanpa HP.

Yang perlu diwaspadai: nama barang yang terpotong dua baris, label di atas nilainya (umum di e-wallet), foto miring atau kusut, dan `Rp` yang terpisah dari angkanya. Pakai aturan nominal Indonesia (`1.250.000`, `1.250.000,00`) dan pemeriksaan jumlah untuk menangkap salah baca.

## 6. Kotlin dan Flutter

| | Kotlin | Flutter |
|---|---|---|
| ML Kit | Resmi | [`google_mlkit_text_recognition` 1.0.3](https://pub.dev/packages/google_mlkit_text_recognition) (13 Nov 2026), buatan komunitas, memakai varian bundled 16.0.1 |
| Tesseract | Tesseract4Android lewat JitPack | [`tesseract_ocr` 0.6.0](https://pub.dev/packages/tesseract_ocr), [`flutter_tesseract_ocr` 0.4.32](https://pub.dev/packages/flutter_tesseract_ocr) |
| PP-OCR | ONNX Runtime + kode pra dan pascaproses sendiri | [`mobile_ocr`](https://github.com/ente/mobile_ocr) (hanya lewat Git), atau [`flutter_onnxruntime` 1.10.0](https://pub.dev/packages/flutter_onnxruntime) yang [memakai ONNX Runtime 1.28.0](https://github.com/masicai/flutter_onnxruntime/blob/main/android/build.gradle) |
| PDF | API sistem | `pdfrx`, atau API sistem lewat platform channel |

**OCR tidak menentukan pilihan Kotlin atau Flutter.** Semua kandidat tersedia di keduanya. Pop-up setelah screenshot berjalan di latar belakang, jadi OCR kemungkinan tetap perlu dipanggil dari kode Android native walaupun app-nya Flutter [I].

## 7. Rekomendasi [I]

1. **Calon utama: PP-OCR + ONNX Runtime tanpa telemetri**, model ikut di APK. Alasannya: satu-satunya opsi yang sekaligus terbuka, bisa benar-benar tanpa telemetri, dan punya bukti lebih baik daripada Tesseract pada struk. Mulai dari v6 tiny, bandingkan dengan v5 Latin.
2. **Pembanding dan cadangan: ML Kit bundled.** Kalau PP-OCR gagal di uji bawah, pakai ML Kit dan tulis janji privasinya apa adanya: isi gambar dan transaksi tetap di HP, tetapi Google menerima data teknis pemakaian.
3. **Jangan pakai ML Kit lewat Play Services.** Butuh unduhan model, butuh Play Services, memakai pengenal perangkat, dan min SDK-nya 24.
4. **Tesseract tidak jadi pilihan pertama**, cukup masuk uji sebagai batas bawah bila waktunya ada.
5. Hasil OCR selalu ditampilkan untuk dikonfirmasi sebelum disimpan.

Harga yang dibayar: APK kira-kira 12 MB lebih besar daripada ML Kit untuk v6 tiny (hitungan terkompresi), dan kode deteksi serta baca teks harus kita rawat sendiri.

## 8. Rencana uji kecil

**Bahan**, semuanya buatan atau berlisensi terbuka, tanpa data asli di repo:

- 30 screenshot tiruan gaya e-wallet dan bank, separuhnya mode gelap, dengan nama dan nominal karangan
- 30 struk Indonesia dari [CORD](https://github.com/clovaai/cord) (CC BY 4.0). Nama toko dan info pembayaran sudah dibuang dari label CORD, jadi hanya cocok untuk uji nominal
- 20 foto struk termal sendiri: 10 bagus, 10 pudar, kusut, atau miring. Simpan di luar repo
- 5 PDF bukti bayar tiruan, termasuk satu hasil scan dan satu berpassword

**Yang diuji:** ML Kit bundled, PP-OCRv6 tiny, PP-OCRv5 Latin. Tambahkan v6 small bila keduanya kurang.

**HP:** satu kelas bawah (RAM 3 sampai 4 GB) dan satu kelas menengah.

| Ukuran | Ambang awal |
|---|---|
| Nominal total tepat, screenshot | minimal 98% |
| Merchant atau tujuan terbaca benar, screenshot | minimal 95% |
| Nominal total tepat, struk bagus | minimal 90% |
| Nominal salah tetapi tidak ditandai ragu | 0 pada screenshot |
| Waktu per screenshot, HP kelas bawah | maksimal 2 detik |
| Tambahan ukuran APK arm64 | maksimal 25 MB |
| Lalu lintas jaringan saat OCR | 0 byte untuk PP-OCR |

Ambang ini usulan awal, bukan standar dari sumber mana pun. Dengan 30 contoh, 98% berarti praktis tidak boleh ada yang salah.

**Aturan putusan:** pakai PP-OCR bila lolos ambang, atau bila selisih nominal tepatnya dari ML Kit tidak lebih dari 2 poin. Kalau tidak, pakai ML Kit bundled.

## 9. Yang belum diketahui

- Akurasi semua kandidat pada screenshot dan struk Indonesia yang sebenarnya.
- Kecepatan, memori, dan baterai di HP kelas bawah.
- Apakah ML Kit masih bisa mengirim metrik lewat Play Services saat app tidak punya izin internet. Pertanyaan #1076 belum dijawab Google.
- Apakah ONNX Runtime berjalan lancar di `isolatedProcess`, dan seberapa kecil build khususnya.
- Seberapa banyak HP di Indonesia dengan Android 11 sampai 14 yang sudah punya S Extensions 13.
- Apakah bukti bayar PDF dari bank dan e-wallet Indonesia biasanya berisi teks asli atau gambar.
- Angka lengkap makalah SIBGRAPI dan rincian Tesseract di skripsi UGM (hanya abstrak yang terbaca).

## Sumber tabel dan catatan

- F1: [Catatan rilis ML Kit](https://developers.google.com/ml-kit/release-notes)
- F2: [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android)
- F3: [Rilis PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR/releases)
- F4: [Bahasa ML Kit Text Recognition v2](https://developers.google.com/ml-kit/vision/text-recognition/v2/languages)
- F5: [Data bahasa Tesseract](https://github.com/tesseract-ocr/tessdata_fast)
- F6: [PP-OCRv5 multibahasa](https://github.com/PaddlePaddle/PaddleOCR/blob/v3.8.0/docs/version3.x/algorithm/PP-OCRv5/PP-OCRv5_multi_languages.en.md)
- F7: [Daftar bahasa di kode pipeline OCR](https://github.com/PaddlePaddle/PaddleOCR/blob/v3.8.0/paddleocr/_pipelines/ocr.py)
- F8: [ML Kit Text Recognition v2 Android](https://developers.google.com/ml-kit/vision/text-recognition/v2/android)
- F9: [Jalur pemasangan model ML Kit](https://developers.google.com/ml-kit/tips/installation-paths)
- F10: [Rilis Tesseract](https://github.com/tesseract-ocr/tesseract/releases)
- F11: [Demo Android PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR/blob/v3.8.0/deploy/android_demo/README.md)
- F12: [`mobile_ocr`](https://github.com/ente/mobile_ocr) dan [`build.gradle`-nya](https://github.com/ente/mobile_ocr/blob/main/android/build.gradle)
- F13: [Catatan rilis AGP 4.2](https://developer.android.com/build/releases/past-releases/agp-4-2-0-release-notes)
- F14: [PP-OCRv6](https://github.com/PaddlePaddle/PaddleOCR/blob/v3.8.0/docs/version3.x/algorithm/PP-OCRv6/PP-OCRv6.en.md)
- F15: [Meningkatkan kualitas Tesseract](https://github.com/tesseract-ocr/tessdoc/blob/main/ImproveQuality.md)

AAR yang diperiksa [U], hanya daftar isi dan manifestnya:

- Google Maven (`dl.google.com/dl/android/maven2`): `text-recognition` 16.0.1, `text-recognition-bundled-common` 17.0.0, `play-services-mlkit-text-recognition` 19.0.2, `transport-backend-cct` 2.3.3, `litert` 2.5.0, `pdf-core` dan `pdf-document-service` 1.0.0-beta01
- Maven Central: `onnxruntime-android` 1.23.0 dan 1.25.0 sampai 1.32.0, `pdfbox-android` 2.0.27.0
- JitPack: `tesseract4android` 4.9.0
