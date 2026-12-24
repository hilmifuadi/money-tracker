# Menjaga pop-up screenshot tetap siaga di latar

Riset untuk [issue #4](https://github.com/hilmifuadi/money-tracker/issues/4). Tanggal: 24 Desember 2026.

Tanda: **[F]** fakta dari sumber yang ditautkan. **[I]** kesimpulan dari fakta itu, belum diuji di HP. Belum ada satu pun yang diuji di HP asli dalam riset ini.

## Ringkasan

- **Bisa tanpa izin baca notifikasi.** Pakai foreground service (FGS) bertipe `specialUse` yang memegang `ContentObserver` ke MediaStore, lalu munculkan notifikasi heads-up dengan tombol "Catat".
- **Biayanya:** ada notifikasi tetap "Siaga mencatat screenshot", izin foto harus **penuh**, izin notifikasi harus aktif, dan di banyak merek pengguna perlu mengubah setelan baterai sendiri.
- **Cadangan:** job dengan content URI trigger, daftar "screenshot belum dicatat" saat app dibuka, dan tombol Bagikan yang selalu jalan.
- **Notification listener jangan ada di manifest APK publik, walau opsional.** Play Protect memblokir pemasangan app dari browser atau chat yang *mendeklarasikannya*, di wilayah yang perlindungannya aktif. Fitur itu sudah diluncurkan di Indonesia.
- **Batas yang tidak bisa diakali:** app bank yang melarang screenshot tidak menghasilkan gambar, jadi tidak ada pop-up.
- **Risiko terbesar:** pembunuhan app oleh Xiaomi, Oppo/Realme, Vivo, dan Transsion. Tidak ada jaminan dari dokumentasi; harus diuji.

## 1. Pilihan cara mendeteksi

| Cara | Jeda | Baterai | Yang terlihat pengguna | Keandalan |
|---|---|---|---|---|
| **FGS `specialUse` + ContentObserver** | Tanpa jeda buatan sistem; target di bawah 1-2 detik [I] | Proses menetap di memori, bekerja hanya saat ada perubahan foto; perkiraan kecil [I] | Notifikasi tetap + ada di daftar "Active apps" | Baik di Android standar, tergantung setelan di beberapa merek [I] |
| **Job + content URI trigger** | Minimal 0,5 detik setelah perubahan terakhir, bawaan 10 detik, ditambah antrean job | Paling hemat [I] | Tidak ada | Tidak dijamin tepat waktu; kena kuota, Doze, dan harus dipasang ulang |
| **API deteksi screenshot Android 14** | Langsung | Nihil | Toast sistem | **Tidak cocok**: hanya melihat screenshot app sendiri |
| **Notification listener (pembanding)** | Setara FGS [I] | Mirip FGS [I] | Tanpa notifikasi tetap; izin akses notifikasi | Proses diikat sistem, tetapi izinnya sensitif dan bisa memblokir pemasangan |
| ContentObserver biasa tanpa service | Android 11+: ditunda 10 detik di latar | - | Tidak ada | Gugur: proses bisa dimatikan kapan saja |

### Foreground service

- [F] Aplikasi dengan target Android 14+ wajib mendeklarasikan tipe FGS. ([Android 14](https://developer.android.com/about/versions/14/behavior-changes-14))
- [F] `specialUse` adalah tipe untuk kegunaan sah yang tidak tercakup tipe lain. Syaratnya izin `FOREGROUND_SERVICE_SPECIAL_USE` dan penjelasan di `<property>`; tidak ada syarat runtime. Penjelasan itu ditinjau di Play Console. ([tipe FGS](https://developer.android.com/develop/background-work/services/fgs/service-types)) [I] Kita tidak lewat Play Store, jadi tinjauan itu tidak berlaku, tetapi akan menjadi hambatan kalau nanti masuk Play Store.
- [F] `dataSync` dan `mediaProcessing` dibatasi total 6 jam per 24 jam di latar untuk target Android 15+. Batas waktu itu saat ini hanya untuk dua tipe tersebut (ditambah `shortService` yang lebih ketat). ([batas waktu](https://developer.android.com/develop/background-work/services/fgs/timeout)) Jadi `dataSync` tidak cocok dan `specialUse` tidak kena.
- [F] FGS umumnya tidak boleh dimulai dari latar, dengan pengecualian antara lain: transisi dari layar yang terlihat, pengguna mengetuk notifikasi atau widget, `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, dan pengguna mematikan optimasi baterai untuk app itu. ([mulai dari latar](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start))
- [F] Android 15 melarang `BOOT_COMPLETED` memulai `dataSync`, `camera`, `mediaPlayback`, `phoneCall`, `mediaProjection`, dan `microphone`; `specialUse` tidak ada di daftar larangan. ([Android 15](https://developer.android.com/about/versions/15/behavior-changes-15)) Kode AOSP memasukkan `specialUse` ke daftar yang diizinkan. ([AOSP 16](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/am/ActivityManagerConstants.java))
- [F] **Kenapa harus FGS:** sejak Android 11, notifikasi perubahan ke ContentObserver ditunda 10 detik bila status prosesnya di bawah `IMPORTANT_FOREGROUND`, kecuali pengirimnya meminta tanpa jeda. ([AOSP ContentService 16](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/content/ContentService.java), [11](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android11-release/services/core/java/com/android/server/content/ContentService.java)) [I] Status proses FGS berada di atas ambang itu, jadi langsung dikirim. Ini kunci target 1-2 detik.
- [F] Pengguna bisa menekan Stop di daftar "Active apps" (Android 13+). Seluruh app mati tanpa callback, tetapi job terjadwal tetap jalan. ([Task Manager](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping))
- [F] Di Android 14+ notifikasi FGS bisa digeser hilang. ([Android 14, semua app](https://developer.android.com/about/versions/14/behavior-changes-all)) [I] Service diperkirakan tetap hidup.
- [F] AOSP memantau FGS yang berjalan lebih dari 20 jam dalam 24 jam dan bisa menampilkan peringatan; bawaannya peringatan dilewati selama notifikasi FGS-nya tampil. ([AppFGSTracker](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/am/AppFGSTracker.java), [AppRestrictionController](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/am/AppRestrictionController.java))
- [F] Google menulis: jangan memulai FGS hanya supaya app tidak dianggap idle. ([Doze](https://developer.android.com/training/monitoring-device-state/doze-standby)) [I] Pemakaian kita punya fungsi nyata yang terlihat dan bisa dimatikan pengguna, tetapi notifikasinya harus jujur menjelaskan itu.
- [F] Bila pengguna membatasi baterai app (status "restricted"), app tidak bisa memulai FGS, FGS yang ada dicabut, dan job tidak jalan. ([Android 13](https://developer.android.com/about/versions/13/behavior-changes-all))
- [F] Force stop menahan app sampai pengguna membukanya atau berinteraksi, misalnya lewat menu Bagikan. ([Android 15, semua app](https://developer.android.com/about/versions/15/behavior-changes-all))

### Job dengan content URI trigger

- [F] Dokumentasi resminya memakai contoh memantau foto baru. Job harus dijadwalkan ulang setiap selesai; bila polanya benar, perubahan saat job berjalan tidak hilang. ([JobInfo.Builder](https://developer.android.com/reference/android/app/job/JobInfo.Builder#addTriggerContentUri(android.app.job.JobInfo.TriggerContentUri)))
- [F] Jeda bawaan 10 detik setelah perubahan terakhir (maksimum 2 menit); nilai terkecil yang diterima 500 ms dan maksimum 1 detik. ([AOSP JobStatus](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/apex/jobscheduler/service/java/com/android/server/job/controllers/JobStatus.java)) Itu hanya jeda sebelum job *siap*; waktu mulainya masih di tangan sistem.
- [F] Job trigger tidak bisa bertahan setelah reboot di semua rilis Android; termasuk Android 17 awal, `setPersisted(true)` melempar error. ([dokumentasi](https://developer.android.com/reference/android/app/job/JobInfo.Builder#setPersisted(boolean)), [AOSP 17](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android17-release/apex/jobscheduler/framework/java/android/app/job/JobInfo.java)) Pasang ulang dari `BOOT_COMPLETED`.
- [F] Android 16 memperketat kuota job, termasuk job yang jalan bersamaan dengan FGS. ([Android 16](https://developer.android.com/about/versions/16/behavior-changes-all))
- [I] WorkManager memakai JobScheduler di bawahnya; tidak lebih cepat untuk kasus ini.

### API deteksi screenshot Android 14

- [F] Callback didaftarkan per activity dan hanya terpanggil saat activity *itu* yang terlihat; gambarnya juga tidak diberikan. ([dokumentasi](https://developer.android.com/about/versions/14/features/screenshot-detection)) Jadi tidak bisa melihat screenshot app bank.

### Notification listener

- [F] Sistem mengikat listener dengan `BIND_AUTO_CREATE | BIND_FOREGROUND_SERVICE`. ([AOSP ManagedServices](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/notification/ManagedServices.java)) [I] Itu yang membuat versi pribadi tetap hidup tanpa notifikasi tetap.
- [F] Play Protect otomatis memblokir pemasangan dari browser, app chat, atau file manager bila app **mendeklarasikan** `RECEIVE_SMS`, `READ_SMS`, notification listener, atau accessibility; berlaku di pasar tertentu. ([panduan Google](https://developers.google.com/android/play-protect/warning-dev-guidance)) Fitur ini diberitakan sudah diluncurkan di Indonesia. ([Antara](https://jatim.antaranews.com/berita/884109/kemkomdigi-gandeng-perusahaan-teknologi-untuk-hadirkan-keamanan-siber), [Liputan6](https://www.liputan6.com/tekno/read/5926466))
- [F] Untuk APK hasil unduhan, akses notifikasi juga termasuk "setelan terbatas" yang harus dibuka manual. ([AOSP](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/android16-release/service/java/com/android/ecm/EnhancedConfirmationService.java), [bantuan Google](https://support.google.com/android/answer/12623953))
- [I] Kalau baca notifikasi suatu hari mau ditawarkan, buat sebagai APK terpisah, bukan sakelar di APK utama.

## 2. Izin foto

| Android | Izin | Catatan |
|---|---|---|
| 10-12L | `READ_EXTERNAL_STORAGE` (`maxSdkVersion=32`) | Semua atau tidak sama sekali |
| 13 | `READ_MEDIA_IMAGES` | Semua atau tidak sama sekali |
| 14+ | `READ_MEDIA_IMAGES` + `READ_MEDIA_VISUAL_USER_SELECTED` | Pengguna bisa memilih "foto tertentu" |

- [F] Tabel di atas dan perilaku akses sebagian: [dokumentasi Android](https://developer.android.com/about/versions/14/changes/partial-photo-video-access). Akses sebagian hanya mencakup foto yang dipilih dan akhirnya kedaluwarsa. Tanpa mendeklarasikan izin kedua, app masuk mode kompatibilitas dan izinnya dicabut setelah app ke latar.
- [I] **Akses sebagian mematikan fitur utama:** screenshot baru tidak termasuk foto yang dipilih, sehingga tidak bisa dibaca. App harus mendeteksinya, menampilkan "pop-up nonaktif", dan mengarahkan ke Bagikan.
- [I] Dari kode AOSP, pendaftaran observer tidak memeriksa izin baca foto, jadi sinyal "ada yang berubah" mungkin tetap datang tanpa bisa membaca gambarnya. Jangan diandalkan sebelum diuji.
- [F] Screenshot AOSP ditulis dulu dengan `IS_PENDING=1`, baru diubah ke 0 setelah selesai ([ImageExporter](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/packages/SystemUI/src/com/android/systemui/screenshot/ImageExporter.java)), dan file pending hanya terlihat pemiliknya ([MediaStore](https://developer.android.com/training/data-storage/shared/media)). [I] Observer bisa terpanggil beberapa kali untuk satu screenshot: tunggu sampai terbaca, lalu cegah pop-up ganda memakai ID MediaStore.
- [I] Kenali screenshot dari folder atau nama yang mengandung "screenshot". Nama folder tiap merek dan bahasa belum diverifikasi.
- [F] App yang tidak dipakai beberapa bulan masuk hibernasi dan izinnya dicabut. Mengetuk notifikasi dihitung sebagai pemakaian; job terjadwal tidak. ([hibernasi](https://developer.android.com/topic/performance/app-hibernation))

## 3. Bentuk pop-up

**Heads-up notification (dipilih)**

- [F] Muncul bila channel ber-importance tinggi dan HP tidak terkunci, tampil sebentar, lalu tetap ada di laci notifikasi. ([notifikasi](https://developer.android.com/develop/ui/compose/notifications))
- [F] Android 13+ perlu izin `POST_NOTIFICATIONS`. FGS tetap bisa jalan tanpa izin ini, tetapi pop-up tidak akan tampil. ([izin notifikasi](https://developer.android.com/develop/ui/views/notifications/notification-permission))
- [F] Pengguna bisa mengubah importance channel, dan app tidak bisa menaikkannya lagi. ([channel](https://developer.android.com/develop/ui/views/notifications/channels)) Menggeser heads-up ke atas menahan kemunculannya selama satu menit. ([panduan desain](https://developer.android.com/design/ui/mobile/guides/home-screen/notifications))
- [F] Tombol notifikasi tidak boleh membuka activity lewat service atau receiver (Android 12+). ([trampoline](https://developer.android.com/about/versions/12/behavior-changes-12)) [I] "Catat" boleh langsung menyimpan lewat receiver tanpa membuka layar; "Ubah" harus memakai PendingIntent activity.
- [I] Pakai dua channel: siaga (rendah) dan pop-up (tinggi, tanpa suara). Mode Jangan Ganggu bisa menahan pop-up.

**Overlay `SYSTEM_ALERT_WINDOW` (jangan untuk rilis pertama)**

- [F] Harus diaktifkan di layar setelan khusus, dan Google menyebut sangat sedikit app yang seharusnya memakainya. ([izin](https://developer.android.com/reference/android/Manifest.permission#SYSTEM_ALERT_WINDOW))
- [F] Termasuk "setelan terbatas" untuk APK unduhan di kode Android 15 dan 16. ([AOSP 15](https://android.googlesource.com/platform/packages/modules/Permission/+/refs/heads/android15-release/service/java/com/android/ecm/EnhancedConfirmationService.java))
- [F] App lain, misalnya app bank, bisa menyembunyikan overlay di Android 12+. ([HIDE_OVERLAY_WINDOWS](https://developer.android.com/security/fraud-prevention/activities))
- [F] Izin ini tidak lagi cukup untuk memulai FGS dari latar pada target Android 15+; overlay harus sedang terlihat. ([Android 15](https://developer.android.com/about/versions/15/behavior-changes-15))
- [I] Di app keuangan, overlay juga tampak seperti pola app penipu. Untungnya kecil dibanding heads-up.

## 4. Perilaku merek HP

Menu berubah antar versi. Sumber dontkillmyapp.com adalah laporan komunitas, sebagian lama.

| Merek | Yang mengganggu | Setelan yang perlu diminta | Sumber |
|---|---|---|---|
| Xiaomi, Redmi, Poco | Latar dibatasi secara bawaan, app dimatikan saat dibersihkan | Autostart latar; Baterai "Tanpa batasan"; kunci app di recents | [Xiaomi FAQ](https://www.mi.com/global/support/faq/details/KA-728115/), [autostart](https://www.mi.com/ph/support/faq/details/KA-497677/), [DKMA](https://dontkillmyapp.com/xiaomi) |
| Oppo | Service bisa mati saat layar mati (laporan lama, Oppo F1S) | Auto launch; izinkan aktivitas latar; kunci di recents | [DKMA](https://dontkillmyapp.com/oppo) |
| Realme | Pengelola baterai per app dan pembekuan app | Izinkan aktivitas depan, latar, dan auto launch; kunci di recents | [realme FAQ](https://www.realme.com/global/support/faq), [DKMA](https://dontkillmyapp.com/realme) |
| Vivo | Autostart mati, pembatasan konsumsi daya latar | Autostart; izinkan konsumsi daya latar tinggi; kunci di recents | [DKMA](https://dontkillmyapp.com/vivo) |
| Samsung | Tidak dipakai sekitar 3 hari dan boros: "sleeping", job dan FGS dibatasi; sekitar 16 hari: "deep sleeping" | Masukkan ke "Never sleeping apps" | [Samsung](https://developer.samsung.com/mobile/app-management.html) |
| Tecno, Infinix | Pengelola daya dilaporkan membekukan semua service | Matikan optimasi baterai; auto-start di Phone Master; kunci di recents | [Carlcare](https://www.carlcare.com/ke/tips-detail/How-to-Prevent-Android-from-Killing-Background-Apps/), [DKMA Tecno](https://dontkillmyapp.com/tecno) |

- [F] DKMA mengutip Samsung: sejak One UI 6, FGS app bertarget Android 14 dijamin bekerja bila mengikuti aturan. ([DKMA](https://dontkillmyapp.com/samsung)) Dokumentasi Samsung masih menyebut pembatasan mode sleeping, jadi tetap minta pengecualian.
- [F] Pengecualian optimasi baterai bisa diminta lewat dialog sistem; Android mencantumkan "task automation, termasuk pengelolaan foto baru" sebagai kegunaan yang bisa diterima. ([Doze](https://developer.android.com/training/monitoring-device-state/doze-standby)) [I] Minta ini di semua merek: selain mengurangi pembatasan, ia mengizinkan FGS dihidupkan lagi dari latar.
- [I] Pengecualian standar itu tidak otomatis mengubah autostart milik Xiaomi, Oppo, dan Vivo. App perlu panduan bergambar per merek.
- Halaman DKMA untuk Infinix tidak ada (404); baris Infinix bertumpu pada Carlcare dan kesamaan merek [I].

## 5. App bank yang melarang screenshot

- [F] `FLAG_SECURE` mencegah isi jendela muncul di screenshot. ([Android](https://developer.android.com/security/fraud-prevention/activities)) Sistem AOSP punya pesan "Taking screenshots isn't allowed by the app". ([string SystemUI](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/packages/SystemUI/res/values/strings.xml))
- [I] Penting: umumnya tidak ada gambar baru, jadi tidak ada pop-up. Pada beberapa HP hasilnya bisa gambar hitam; app harus diam atau menawarkan input manual.
- [I] Jalan keluar: tombol "Bagikan bukti" di app bank, foto dengan HP lain, atau input manual. Jangan mencoba melewati larangan itu.
- Bank dan e-wallet Indonesia mana yang memasangnya, dan di layar apa, **belum diketahui**.

## Rekomendasi

**Desain utama**

1. Pengguna menyalakan "Pop-up screenshot" dari dalam app. Minta izin notifikasi, izin foto penuh, lalu pengecualian baterai.
2. FGS `specialUse` jalan dengan notifikasi tetap prioritas rendah dan tombol "Matikan". Ia memegang ContentObserver ke `MediaStore.Images`.
3. Saat ada gambar baru: tunggu tidak pending, cek nama atau folder, cek belum pernah ditawarkan, lalu kirim heads-up "Catat" / "Ubah".
4. Hidupkan lagi dari `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, dan setiap app dibuka.
5. Layar "Status siaga" memeriksa izin, channel, baterai, dan kapan terakhir service hidup, plus panduan per merek dan tombol uji.

**Cadangan, berurutan**

1. Job content URI trigger dipasang bersamaan. Ia mengirim pop-up sendiri bila FGS mati, dan mencoba menghidupkan FGS bila ada pengecualian baterai. ID MediaStore mencegah dobel.
2. Saat app dibuka, tampilkan screenshot baru yang terlewat.
3. Bagikan ke app: tidak perlu izin foto maupun service.

Jangan deklarasikan: notification listener, accessibility, SMS, overlay.

## Wajib diuji di HP asli

Minimal satu Xiaomi/Redmi/Poco, satu Oppo/Realme, satu Vivo, satu Samsung, satu Infinix/Tecno; Android 14+ dan satu yang lebih lama.

1. Jeda screenshot ke pop-up, 20 kali; target 95% di bawah 2 detik.
2. Bertahan: layar mati semalam, 3 hari tanpa membuka app, dibersihkan dari recents, reboot, update app. Bandingkan setelan bawaan dan setelan disarankan.
3. Tekan Stop di "Active apps", lalu screenshot: apakah job cadangan muncul, dan berapa lama?
4. Izin foto sebagian: apakah observer masih menerima sinyal, dan apakah app menjelaskan masalahnya?
5. Heads-up tanpa suara tetap muncul, tidak bertabrakan dengan pratinjau screenshot, termasuk di layar penuh dan mode Jangan Ganggu.
6. Folder dan nama screenshot tiap merek, termasuk screenshot panjang dan hasil edit (jangan pop-up dua kali).
7. App bank dan e-wallet populer: screenshot diizinkan atau ditolak di layar bukti bayar?
8. Baterai 24 jam dengan fitur nyala dan mati.
9. Pasang APK dari browser dan WhatsApp di Indonesia: apakah Play Protect diam?

## Yang belum diketahui

- Angka nyata jeda, baterai, dan umur service. Sumber resmi tidak memberi angka untuk kasus ini.
- Apakah ROM merek mengubah jeda 10 detik observer atau perilaku FGS `specialUse`.
- Halaman resmi Oppo dan Vivo tentang setelan latar tidak berhasil dibaca (isinya dimuat lewat JavaScript).
- Daftar pasar resmi pemblokiran Play Protect; status Indonesia dari dua media, bukan daftar Google.
- Verifikasi developer: per 30 September 2026 pemeriksaan di Indonesia berlaku untuk pemasangan dari toko yang ikut serta, dan diperluas ke semua app secara global pada 2027. ([Google](https://developer.android.com/developer-verification/guides)) Ini urusan tiket aturan pasang APK, tetapi menentukan apakah APK GitHub mudah dipasang.

## Pertanyaan baru

1. Pop-up muncul untuk **semua** screenshot, atau hanya setelah OCR di HP menilai isinya mirip pembayaran? Yang kedua lebih tenang tetapi menambah jeda dan bisa melewatkan.
2. Apakah notifikasi tetap "Siaga" bisa diterima pengguna awam? Uji di prototipe.
3. HP merek apa yang tersedia untuk uji sebelum rilis?
