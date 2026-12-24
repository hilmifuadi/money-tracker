# Aturan memasang APK di luar Play Store (Indonesia)

Riset untuk [issue #3](https://github.com/hilmifuadi/money-tracker/issues/3). Semua sumber dibaca pada 24 Desember 2026.

Penanda: **[Fakta]** tertulis di sumber yang ditautkan. **[Inferensi]** kesimpulan kami dari fakta itu, belum diuji di HP.

## Ringkasan

1. **Hari ini APK dari GitHub masih bisa dipasang tanpa developer terverifikasi.** Penegakan di Indonesia sudah mulai 30 September 2026, tetapi baru untuk tujuh toko aplikasi, belum untuk sideload langsung.
2. **Kelonggaran itu segera habis.** Rollout global dimulai Januari 2027 dan meluas ke semua sumber instalasi selama beberapa bulan. Google meminta developer siap paling lambat **1 Maret 2027**. Tanggal pasti untuk sideload di Indonesia belum diumumkan.
3. **Solusinya: akun Android Developer Console "full distribution"**, biaya sekali US$25, dengan verifikasi identitas. Jalur hobi gratis dibatasi 50 perangkat yang harus diotorisasi satu per satu, jadi tidak cocok untuk rilis publik.
4. **Jangan deklarasikan izin baca notifikasi di APK utama.** Play Protect memblokir otomatis APK dari browser, aplikasi pesan, atau file manager yang mendeklarasikan `NOTIFICATION_LISTENER`, `ACCESSIBILITY`, `RECEIVE_SMS`, atau `READ_SMS`. Perlindungan ini diumumkan untuk Indonesia sejak Februari 2025.
5. **Overlay juga sebaiknya dihindari.** Mulai Android 15, "tampil di atas app lain" ikut dibatasi untuk APK sideload. Akses foto dan notifikasi biasa tidak termasuk daftar yang dibatasi.

## 1. Verifikasi developer Android

### Status dan jadwal

| Waktu | Yang berlaku | Sumber |
|---|---|---|
| 30 September 2026 | Aktif di Brasil, Indonesia, Singapura, dan Thailand untuk toko peserta: Google Play, HONOR App Market, OPPO App Market, Galaxy Store, Palm Store, V-Appstore, GetApps | [Panduan](https://developer.android.com/developer-verification/guides#locations), [blog 18 Juni 2026](https://android-developers.googleblog.com/2026/06/android-developer-verification.html) |
| Januari 2027 | Rollout global dimulai bersama tujuh distributor itu, lalu meluas bertahap ke semua negara dan **semua sumber instalasi** selama beberapa bulan | [Blog 19 November 2026](https://developer.android.com/blog/posts/android-developer-verification-2027) |
| Maret 2027 | Berlaku untuk toko lain. Target kesiapan developer: 1 Maret 2027 | [Panduan distributor](https://developer.android.com/developer-verification/guides/distributor-resources#timeline) |

- **[Fakta]** Pernyataan resmi terbaru yang ditemukan adalah blog tanggal **19 November 2026**. Isinya mengonfirmasi perlindungan sudah aktif sejak 30 September di toko peserta. ([Blog](https://developer.android.com/blog/posts/android-developer-verification-2027))
- **[Fakta]** FAQ (butir bertanggal 15 Juli 2026) menyatakan tenggat 30 September hanya berlaku untuk toko peserta. Untuk sideload langsung, syarat ini belum berlaku. ([FAQ](https://developer.android.com/developer-verification/guides/faq))
- **Dokumen Google tidak seragam.** Halaman [limited distribution](https://developer.android.com/developer-verification/guides/limited-distribution) menulis seolah semua app tak terdaftar sudah diblokir di empat negara. Kami mengikuti FAQ karena menjawab kasus sideload secara khusus dan sejalan dengan blog November.
- **[Inferensi]** Untuk rilis kita, anggap 1 Maret 2027 sebagai tenggat. Sideload bisa saja diwajibkan lebih awal atau lebih lambat dari itu.

### Perangkat yang kena

- **[Fakta]** Semua perangkat Android bersertifikat dengan Android 8 (API 26) ke atas, dikirim lewat Google Play services (FAQ, butir bertanggal 10 November 2026). Tahap awal di luar Play hanya HP dan tablet. ([FAQ](https://developer.android.com/developer-verification/guides/faq))
- **[Fakta]** Perangkat AOSP atau tak bersertifikat dikecualikan. ([Bantuan Android](https://support.google.com/android/answer/17065026?hl=en))

### Kalau developer tidak terverifikasi

- **[Fakta]** Saat penegakan mencakup suatu sumber instalasi, app dari developer tak terverifikasi tidak bisa dipasang dan pengguna mendapat pemberitahuan. ([Bantuan Android](https://support.google.com/android/answer/17065026?hl=en))
- **[Fakta]** Jalan yang tersisa hanya ADB atau *advanced flow*. **Update** app tak terdaftar yang sudah terpasang juga gagal tanpa salah satunya. ([FAQ](https://developer.android.com/developer-verification/guides/faq#advanced-flow))

### Advanced flow untuk pengguna

**[Fakta]** Diumumkan [19 Maret 2026](https://developer.android.com/blog/posts/android-developer-verification-balancing-openness-and-choice-with-safety) dan kini sudah ada [halaman bantuannya](https://support.google.com/android/answer/17588095?hl=en). Langkahnya:

1. Aktifkan opsi developer.
2. Setelan > Sistem > Opsi developer > "Allow apps from unverified developers".
3. Konfirmasi tidak sedang diarahkan orang lain, mulai ulang HP, lalu autentikasi.
4. Tunggu 24 jam, lalu konfirmasi dengan biometrik atau PIN.
5. Pilih aktif 7 hari atau seterusnya. Peringatan tetap muncul tiap instalasi, lalu ketuk "Install anyway".

Setelah aktif, opsi developer boleh dimatikan lagi. ([FAQ](https://developer.android.com/developer-verification/guides/faq#advanced-flow))

**[Inferensi]** Terlalu berat untuk orang awam. Jangan jadikan ini jalur pemasangan utama.

### Pilihan akun

| | Full distribution | Limited distribution (hobi) |
|---|---|---|
| Biaya | US$25, sekali | Gratis |
| Batas | Tanpa batas app dan instalasi | 50 perangkat pada satu waktu |
| Identitas | KTP/paspor/SIM/izin tinggal **dan** bukti alamat | Tanpa ID pemerintah, tetapi perlu profil pembayaran Google berisi nama dan alamat legal |
| Cara pasang | Seperti biasa | Tiap HP diotorisasi: pengguna membuka tautan/QR, membuat kode, lalu developer memasukkannya di konsol. Tautan kedaluwarsa dalam 7 hari |
| Nama paket | Bisa baru atau sudah ada, dengan bukti kunci | Hanya nama yang belum pernah terlihat di Android |

**[Fakta]** Sumber: [memulai konsol](https://support.google.com/android-developer-console/answer/16604405?hl=en), [full distribution](https://developer.android.com/developer-verification/guides/full-distribution), [akun limited](https://support.google.com/android-developer-console/answer/17131204?hl=en), [dokumen khusus Indonesia](https://support.google.com/android-developer-console/answer/16501669?hl=en&co=GENIE.CountryCode%3DID).

Rincian penting **[Fakta]**:

- Untuk full distribution, email dan nomor telepon diverifikasi dengan OTP. ([Sumber](https://developer.android.com/developer-verification/guides/full-distribution))
- Nama dan alamat di profil pembayaran harus **sama persis** dengan dokumen. Bukti alamat harus terbit dalam 90 hari terakhir. ([Dokumen Indonesia](https://support.google.com/android-developer-console/answer/16501669?hl=en&co=GENIE.CountryCode%3DID))
- Bayar dengan kartu kredit/debit seperti Visa atau Mastercard. Kartu prabayar ditolak. Biaya tidak kembali bila data identitas tidak valid. ([Sumber](https://support.google.com/android-developer-console/answer/16604405?hl=en))
- Akun limited bisa naik ke full, tidak sebaliknya. ([FAQ](https://developer.android.com/developer-verification/guides/faq))
- Setelah identitas lolos, daftarkan nama paket dan sidik jari SHA-256 kunci rilis. Nama paket yang sudah ada perlu dibuktikan dengan APK bertanda tangan. ([Sumber](https://developer.android.com/developer-verification/guides/android-developer-console))
- Kunci yang hilang membuat paket tidak bisa didaftarkan. ([FAQ](https://developer.android.com/developer-verification/guides/faq))
- Kode open source tidak dikecualikan. Pilihannya sama: daftar, atau pengguna memakai advanced flow. ([Panduan open source](https://developer.android.com/developer-verification/guides/open-source-app-registration))

## 2. Play Protect

### Blokir karena izin sensitif

- **[Fakta]** Google mengumumkan Enhanced Fraud Protection untuk Indonesia bersama Komdigi pada 18 Februari 2025, dimulai bulan itu. ([Blog Google Indonesia](https://blog.google/intl/id-id/products/platforms/bersinergi-untuk-membangun-ketahanan-siber-secara-komprehensif-dan-ruang-digital-indonesia-yang-lebih-aman/)) Kini bukan lagi pilot kecil: 185 pasar menurut [laporan 19 Februari 2026](https://blog.google/security/keeping-google-play-android-app-ecosystem-safe-2025/).
- **[Fakta]** Pemicunya gabungan dua hal: dipasang dari browser, aplikasi pesan, atau file manager, **dan** APK **mendeklarasikan** salah satu dari `RECEIVE_SMS`, `READ_SMS`, `NOTIFICATION_LISTENER`, atau `ACCESSIBILITY`. Instalasi diblokir otomatis. ([Panduan Play Protect](https://developers.google.com/android/play-protect/warning-dev-guidance))
- **[Inferensi]** Membuat fitur baca notifikasi "opsional" di dalam app tidak menolong, karena yang diperiksa adalah deklarasinya, bukan apakah pengguna mengaktifkannya.
- **[Inferensi]** Akses foto, kamera, notifikasi, foreground service, dan overlay tidak ada di daftar pemicu itu, jadi APK utama tanpa empat izin tadi tidak kena blokir jenis ini.
- **[Fakta]** Ada jalur banding. Contoh pemakaian baca notifikasi yang dianggap wajar antara lain app yang mengumpulkan notifikasi supaya pengguna fokus. ([Panduan](https://developers.google.com/android/play-protect/warning-dev-guidance)) Tidak ada contoh app keuangan, dan hasil banding tidak dijamin.

### Peringatan lain yang mungkin muncul

**[Fakta]** Semua dari [panduan Play Protect](https://developers.google.com/android/play-protect/warning-dev-guidance):

- **"App scan recommended"**: untuk app yang belum pernah dilihat Play Protect. Pengguna diminta mengirim info app ke Google untuk dipindai. **[Inferensi]** Kemungkinan muncul di rilis awal, jadi jelaskan di halaman unduh.
- **App untuk Android lama**: muncul bila `targetSdkVersion` lebih dari dua versi di bawah Android HP itu.
- **App berbahaya**: bila terdeteksi sebagai malware atau software yang tidak diinginkan.

Panduan itu tidak menyebut kategori "keuangan" sebagai pemicu. Pemicunya izin, sumber instalasi, dan hasil pindai.

### Tambahan: Samsung Auto Blocker

**[Fakta]** Auto Blocker memblokir app dari luar toko resmi dan **aktif bawaan** pada HP Galaxy yang dirilis dengan One UI 6.1.1. HP yang diperbarui ke versi itu mempertahankan setelan lama. Matikan sementara di Setelan > Keamanan dan privasi > Auto Blocker. ([Samsung](https://www.samsung.com/sg/support/mobile-devices/protect-your-galaxy-device-with-the-new-auto-blocker-feature)) Verifikasi developer Google tidak disebut sebagai pengecualian.

## 3. Restricted Settings

| Android | Baca notifikasi | Aksesibilitas | Tampil di atas app lain |
|---|---|---|---|
| 12 ke bawah | Tidak dibatasi | Tidak dibatasi | Tidak dibatasi |
| 13 dan 14 | Dibatasi | Dibatasi | Tidak dibatasi di AOSP |
| 15, 16, 17 | Dibatasi | Dibatasi | **Dibatasi** |

- **[Fakta]** Sejak Android 15, pembatasan ini wajib dan aktif bawaan di HP: aksesibilitas, baca notifikasi, admin perangkat, overlay, akses penggunaan, app telepon/SMS bawaan, dan izin SMS. Aturannya tetap ada di [CDD 15](https://source.android.com/docs/compatibility/15/android-15-cdd), [CDD 16](https://source.android.com/docs/compatibility/16/android-16-cdd), dan [CDD 17](https://source.android.com/docs/compatibility/17/android-17-cdd) (bagian 9.8/H-0-1 dan H-0-2).
- **Android 13 dan 14** dibaca dari kode AOSP: penandaan ada di [InstallPackageHelper](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android13-release/services/core/java/com/android/server/pm/InstallPackageHelper.java), dan sakelar overlay di [DrawOverlayDetails](https://android.googlesource.com/platform/packages/apps/Settings/+/refs/heads/android14-release/src/com/android/settings/applications/appinfo/DrawOverlayDetails.java) masih sakelar biasa. Pabrikan bisa berbeda.
- Baris Android 12 ke bawah adalah **[Inferensi]**: halaman bantuan Google menyebut langkahnya hanya untuk [Android 13 ke atas](https://support.google.com/android/answer/12623953?hl=id).
- **[Inferensi]** Izin foto, kamera, dan mengirim notifikasi tidak ada dalam daftar terbatas itu.

### Tergantung sumber instalasi

**[Fakta]** Ya. App dibatasi bila ditandai [`PACKAGE_SOURCE_DOWNLOADED_FILE` atau `PACKAGE_SOURCE_LOCAL_FILE`](https://developer.android.com/reference/android/content/pm/PackageInstaller#PACKAGE_SOURCE_DOWNLOADED_FILE). APK yang dibuka dari browser atau file manager lewat pemasang sistem mendapat [salah satu tanda itu](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/packages/PackageInstaller/src/com/android/packageinstaller/InstallStaging.java). Di Android 15, [kode AOSP](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/android15-release/service/java/com/android/ecm/EnhancedConfirmationService.java) juga dapat membatasi app dari toko yang bukan bawaan HP dan tidak ada di daftar tepercaya.

**[Inferensi]** Verifikasi developer tidak menghapus Restricted Settings. Keduanya mekanisme terpisah, dan status verifikasi tidak ikut diperiksa di kode tersebut.

### Langkah membuka

**[Fakta]** ([Bantuan Android](https://support.google.com/android/answer/12623953?hl=id))

1. Buka Setelan > Aplikasi > pilih app-nya (atau "Lihat semua aplikasi" dulu).
2. Ketuk Lainnya (titik tiga) > "Izinkan setelan terbatas".
3. Ikuti petunjuk di layar, lalu kembali ke halaman izinnya.

Di AOSP, menu itu baru muncul **setelah** pengguna mencoba menyalakan izin yang dibatasi dan ditolak. Nama menu bisa berbeda antar merek.

## Rekomendasi

1. **Pakai akun full distribution, dan mulai sekarang.** Selesaikan verifikasi, lalu daftarkan nama paket dan kunci rilis sebelum APK pertama dibagikan. Targetkan jauh sebelum 1 Maret 2027.
2. **APK utama tanpa baca notifikasi, aksesibilitas, dan izin SMS**, termasuk dari pustaka pihak ketiga. Periksa manifest gabungan sebelum tiap rilis.
3. **Pop-up setelah screenshot memakai notifikasi biasa**, bukan overlay. Ini menghindari Restricted Settings di Android 15 ke atas.
4. **Baca notifikasi ditunda dari rilis pertama.** Kalau nanti dibuat, pakai APK pendamping terpisah supaya risikonya tidak merusak APK utama. APK pendamping tetap akan terblokir bila diunduh lewat browser, kecuali banding Play Protect diterima.
5. **`targetSdkVersion` selalu versi terbaru yang stabil.**
6. **Halaman unduh berisi panduan bergambar**: izinkan sumber tak dikenal, pindai Play Protect, dan Auto Blocker di Samsung. Jangan pernah menyuruh pengguna mematikan Play Protect.

## Yang harus dilakukan pemilik sendiri

- Membuat akun [Android Developer Console](https://android.google.com/developerconsole) jenis personal, full distribution, dan menyetujui ketentuannya.
- Mencocokkan nama dan alamat profil pembayaran Google dengan dokumen, lalu mengunggah ID dan bukti alamat maksimal 90 hari.
- Membayar US$25 dengan kartu kredit/debit non-prabayar.
- Memutuskan nama paket final.
- Menyimpan kunci rilis dan sandinya di minimal dua tempat aman, di luar repo publik.

## Belum diketahui

- Tanggal pasti sideload langsung wajib terverifikasi di Indonesia.
- Apakah nama legal pemilik akan terlihat oleh pengguna pada akun full distribution. Halaman yang dibaca tidak menjelaskannya.
- Lama peninjauan identitas. Google hanya menyebut pengisian sekitar 10 menit.
- Apakah KTP saja cukup sebagai ID sekaligus bukti alamat, mengingat syarat terbit 90 hari.
- Apakah app dari developer terverifikasi mendapat kelonggaran di Play Protect. Panduan pengembang tidak menyebut pengecualian.
- Perilaku nyata di HP Xiaomi, OPPO, vivo, Transsion, dan Samsung di Indonesia. Riset ini hanya membaca dokumen dan kode, tidak menguji perangkat.
