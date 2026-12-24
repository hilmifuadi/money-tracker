# Menjadikan HP pemilik sebagai server

Riset untuk [issue #21](https://github.com/hilmifuadi/money-tracker/issues/21). Tanggal: 24 Desember 2026.

Tanda: **[F]** fakta dari sumber yang ditautkan. **[I]** kesimpulan atau perkiraan, belum diuji. Tidak ada satu pun yang diuji di HP asli dalam riset ini.

## Ringkasan

- **Bisa, tetapi tetap perlu satu penghubung kecil di internet.** Dua HP di data seluler tidak bisa diandalkan untuk saling menyambung langsung. HP pemilik tetap menjadi server: catatan dan API key hanya ada di sana. Penghubung cuma meneruskan paket terenkripsi dan tidak menyimpannya.
- **Desain utama:** kedua HP membuka WebSocket keluar ke penghubung (Cloudflare Worker + Durable Object), isinya terenkripsi dari HP ke HP. Biaya awal bisa Rp0; bila tumbuh, mulai US$5 per bulan ditanggung pengelola app.
- **Cadangan:** penghubung yang sama dijalankan di VPS kecil (mulai US$4 per bulan). Ini penting karena Komdigi pernah mengancam memblokir Cloudflare.
- **Undangan:** QR atau tautan panjang berisi kunci publik pemilik dan token sekali pakai, lalu pemilik menekan "Setujui". Kode pendek yang bisa didikte butuh kriptografi tambahan (PAKE) yang pustakanya belum matang di Kotlin.
- **Risiko terbesar bukan jaringan, melainkan HP pemilik yang "nyala tapi app-nya dimatikan sistem".** Janji "selama HP nyala, bisa dipakai" harus diubah menjadi "selama HP nyala, ada internet, dan layanan siaga berjalan".

## 1. Bisakah dua HP menyambung langsung?

### NAT operator

- [F] Studi IMC 2016 menemukan CGNAT di lebih dari 90% jaringan seluler yang diuji. ([arXiv 1605.05606](https://arxiv.org/abs/1605.05606v1)) Pada jaringan seluler ber-CGNAT, tipe paling longgar yang teramati adalah symmetric di 40% jaringan dan full cone di 20%. ([teks lengkap](https://ar5iv.arxiv.org/html/1605.05606)) Ini data global dan sudah lama.
- [F] Symmetric NAT memberi port luar berbeda untuk tiap tujuan, sehingga menjadi penghalang utama sambungan langsung. ([arXiv 2510.27500](https://arxiv.org/html/2510.27500v1))
- **Indonesia:** tidak ditemukan pengukuran tipe NAT Telkomsel, Indosat, XL, atau Smartfren. Jangan mengklaim mereka symmetric maupun tidak sebelum diuji.

### IPv6 per operator

APNIC Labs, rata-rata 30 hari, data sampai 23 Desember 2026. ([halaman Indonesia](https://stats.labs.apnic.net/ipv6/ID))

| Jaringan | Mampu IPv6 | Sampel |
|---|---|---|
| Telkomsel (AS23693) | **57,89%** | 9,87 juta |
| XL Axiata (AS24203) | **43,49%** | 2,30 juta |
| Indosat (AS4761) | **2,71%** | 4,44 juta |
| Smartfren (AS133798) | 1,20% | 418, terlalu kecil |
| Tri/Indosat (AS45727) | 0,00% | 2, tidak bermakna |

- [F] Internet Society memberi angka nasional 26%. ([Pulse](https://pulse.internetsociety.org/en/reports/id/)) Angka lain di media untuk Telkomsel jauh lebih rendah dan lebih lama; metodenya berbeda.
- [I] Satu nomor AS bisa memuat lebih dari pelanggan seluler, jadi angka ini hanya petunjuk.
- [I] Kalau kemampuan IPv6 kedua HP saling bebas, peluang keduanya punya IPv6 sesama Telkomsel sekitar 34%, dan Telkomsel ke Indosat sekitar 2%. Punya IPv6 pun belum tentu bisa menerima sambungan masuk; firewall IPv6 operator **tidak diketahui**.

### Seberapa sering berhasil?

| Sumber | Angka | Kenapa tidak bisa dipakai mentah-mentah |
|---|---|---|
| [libp2p DCUtR di jaringan IPFS](https://arxiv.org/html/2510.27500v1) | 70% ± 7,1% | Hanya tahap hole punching setelah tahap awal berhasil; pesertanya sukarelawan teknis, bukan khusus seluler |
| [iroh](https://docs.iroh.computer/concepts/nat-traversal) | "Sekitar 9 dari 10 kondisi jaringan" | Klaim pembuatnya; halaman yang sama menyebut bisa gagal di sebagian jaringan seluler |
| [TU Delft, 5G Belanda](https://arxiv.org/abs/2311.04658) | 3 dari 4 operator | Hanya empat operator; yang gagal karena symmetric NAT |
| Indonesia | **Tidak ditemukan** | - |

[I] **Kesimpulan:** rancang seolah 100% lalu lintas lewat penghubung. Sambungan langsung hanyalah penghematan, bukan syarat. Data app ini kecil, jadi penghematannya juga kecil.

## 2. Perbandingan pilihan

"Pengelola" berarti pengelola app ini. Ukuran adalah pustaka native **arm64** yang dilihat dari paket Maven, bukan hasil APK akhir.

| Pilihan | Yang harus ada di internet | Biaya dan batas gratis | Yang dilihat penghubung | Lisensi dan ukuran | Kotlin / Flutter | Cocok? |
|---|---|---|---|---|---|---|
| **Penghubung polos + enkripsi ujung ke ujung (Cloudflare)** | Satu Worker + Durable Object | Gratis: 100 ribu permintaan/hari. Berbayar: mulai US$5/bulan. Pengelola yang bayar | IP, waktu, ukuran, ID ruang. Bukan isi | Kode sendiri; tanpa pustaka native besar | Baik / baik, WebSocket biasa | **Ya, utama** |
| **iroh** | Relay + penemuan alamat | Relay publik gratis, dibatasi, tanpa jaminan. Pro US$19/bulan, atau relay sendiri | IP dan metadata; isi terenkripsi | MIT/Apache-2.0; 13,2 MB (5,8 MB terkompresi) + JNA | Resmi tetapi muda / buatan komunitas | Menarik nanti |
| **WebRTC data channel** | Signalling + STUN + TURN | Cloudflare TURN: 1.000 GB/bulan gratis (berbagi dengan SFU), lalu US$0,05/GB. Signalling terpisah | TURN: IP, waktu, ukuran; isi terenkripsi | Paket MIT; 12,3 MB | Baik / `flutter_webrtc` aktif | Bisa, terlalu banyak bagian |
| **libp2p** | Relay + titik temu sendiri | VPS sendiri | Metadata; isi terenkripsi | MIT/Apache-2.0; ukuran belum diukur | jvm-libp2p **belum mendukung hole punching** / port Dart komunitas | Tidak |
| **Tailscale / headscale** | Server koordinasi + DERP | Paket Personal gratis, 6 pengguna, nonkomersial; headscale perlu VPS | DERP hanya melihat paket terenkripsi | BSD-3 | App VPN terpisah, bukan pustaka siap pakai | Tidak untuk awam |
| **Tor onion service** | Jaringan Tor publik | Rp0 | Relay tidak melihat isi | libtor 7,5 MB (3,1 MB terkompresi) + data geoip opsional | Tersedia / paket komunitas | Tidak untuk utama |
| **Nearby / Wi-Fi lokal** | Tidak ada | Rp0 | Tidak ada | Nearby bergantung pada Google Play services | Baik / plugin komunitas | Hanya saat berdekatan |
| **MQTT gratisan** | Broker pihak ketiga | EMQX: 1 juta menit sesi + 1 GB/bulan gratis | Topik, IP, waktu, ukuran; isi bila tidak dienkripsi sendiri | HiveMQ client Apache-2.0 | Baik / tersedia | Tidak |

### Latensi

[I] Tidak ada satu pun angka latensi dari Indonesia yang ditemukan. Perkiraan urutannya: Wi-Fi lokal tercepat, lalu sambungan langsung, penghubung regional, dan Tor paling lambat karena memakai [enam relay](https://community.torproject.org/onion-services/overview/). Untuk mencatat uang, selisih puluhan sampai ratusan milidetik tidak terasa. Membangunkan HP dan panggilan AI kemungkinan jauh lebih dominan.

### Catatan per pilihan

**Cloudflare**

- [F] Durable Object gratis: 100.000 permintaan dan 13.000 GB-detik per hari; lewat batas, operasi bisa gagal sampai reset pukul 00:00 UTC. Dua puluh pesan WebSocket masuk dihitung satu permintaan; pesan keluar dan ping protokol tidak dihitung. Objek menganggur yang memenuhi syarat hibernasi tidak ditagih durasi. ([harga](https://developers.cloudflare.com/durable-objects/platform/pricing/))
- [F] Paket Workers berbayar minimal US$5/bulan tanpa biaya egress. ([harga Workers](https://developers.cloudflare.com/workers/platform/pricing/)) Pesan masuk maksimal 32 MiB. ([batas](https://developers.cloudflare.com/durable-objects/platform/limits/)) Lokasi Asia Pasifik bisa diminta. ([lokasi](https://developers.cloudflare.com/durable-objects/reference/data-location/))
- [F] Saat hibernasi, WebSocket tetap tersambung dan ping dijawab tanpa membangunkan objek. ([WebSocket](https://developers.cloudflare.com/durable-objects/best-practices/websockets/))
- [I] Dengan asumsi 60 sambungan ulang dan 100 pesan masuk per dompet per hari, pemakaian sekitar 65 permintaan. Jatah gratis cukup untuk kira-kira **1.500 dompet bersama yang aktif**. Angka ini sangat bergantung pada seberapa sering jaringan seluler putus.
- [F] Cloudflare tidak menyarankan alamat `workers.dev` untuk produksi. ([dokumentasi](https://developers.cloudflare.com/workers/configuration/routing/workers-dev/)) [I] Siapkan domain sendiri; harganya tidak diperiksa.
- [F] **Ancaman:** November 2025 Komdigi menyebut Cloudflare belum terdaftar sebagai PSE dan membuka kemungkinan pemutusan akses. ([Kontan](https://nasional.kontan.co.id/news/cloudflare-terancam-diblokir-pemerintah-ultimatum-14-hari-ini-gara-garanya)) Kedua pihak lalu berdialog, tanpa menghapus kewajiban daftar. ([Katadata](https://katadata.co.id/amp/digital/teknologi/69266037beacf/terancam-diblokir-cloudflare-audiensi-online-dengan-komdigi/)) Status 2026 tidak ditemukan.

**iroh**

- [F] Versi 1.0 terbit 15 Juni 2026 dengan janji kestabilan protokol dan API. ([pengumuman](https://iroh.computer/blog/v1)) Binding 2.0.0 terbit 21 Desember 2026 dan sudah membawa perubahan yang merusak kompatibilitas kode. ([rilis](https://github.com/n0-computer/iroh-ffi/releases/tag/v2.0.0))
- [F] Paket Android resmi tersedia, minimal Android 7 (API 24). ([Maven](https://repo1.maven.org/maven2/computer/iroh/iroh-android/2.0.0/)) Halaman dokumentasi Kotlin masih menulis harus membangun sendiri, jadi tampaknya tertinggal. ([dokumentasi](https://docs.iroh.computer/languages/kotlin))
- [F] Proyek pihak ketiga mengklaim pemanggilan async binding resmi (`Endpoint.bind`) tidak pernah selesai di Android, tanpa menyebut versinya. ([iroh-kmp](https://github.com/Azula-App/iroh-kmp)) Uji Android resmi 2.0.0 yang kubaca hanya memeriksa pemuatan pustaka dan pembuatan kunci secara offline. ([uji](https://github.com/n0-computer/iroh-ffi/blob/v2.0.0/kotlin/android-smoke/src/androidTest/kotlin/computer/iroh/smoke/IrohSmokeTest.kt)) Klaim itu **belum terbukti maupun terbantah**.
- [F] Relay publik ditujukan untuk pengembangan dan pengujian, dengan batas laju dan tanpa jaminan. ([relay](https://docs.iroh.computer/concepts/relays)) Paket Pro US$19/bulan. ([harga](https://www.iroh.computer/pricing)) Relay bisa dijalankan sendiri dan membatasi akses. ([iroh-relay](https://github.com/n0-computer/iroh/tree/v1.7.0/iroh-relay))
- [F] Klien iroh 1.7 mengirim ping ke relay tiap **15 detik**, ditetapkan di kode. ([kode](https://github.com/n0-computer/iroh/blob/v1.7.0/iroh/src/socket/transports/relay/actor.rs)) [I] Untuk HP yang siaga 24 jam di data seluler, ini berpotensi jauh lebih boros daripada ping beberapa menit sekali. Ini alasan utama iroh tidak dipilih sebagai jalur siaga.
- [F] Paket Flutter `iroh_flutter` 1.7.0 bukan dari pembuat iroh dan membangun inti Rust saat build. ([pub.dev](https://pub.dev/packages/iroh_flutter))

**WebRTC**

- [F] TURN diperlukan saat sambungan langsung gagal. ([webrtc.org](https://webrtc.org/getting-started/turn-server)) Tarif Cloudflare: [harga Realtime](https://developers.cloudflare.com/realtime/pricing/).
- [I] Signalling tetap butuh titik temu yang selalu tersambung ke HP pemilik. Titik temu itu sudah cukup untuk membawa seluruh data kecil app ini, jadi WebRTC menambah kerja tanpa menghapus server. Binari Android berasal dari paket komunitas [webrtc-sdk](https://github.com/webrtc-sdk/android).

**Lainnya**

- [F] Tabel fitur [jvm-libp2p](https://github.com/libp2p/jvm-libp2p) kosong pada baris hole punching. Proyeknya aktif, rilis 21 Desember 2026.
- [F] Tailscale Personal: [harga](https://tailscale.com/pricing); DERP tidak bisa membaca isi: [DERP](https://tailscale.com/kb/1232/derp-servers); pengguna perlu login dan menyetujui VPN: [Android](https://tailscale.com/kb/1079/install-android). Android hanya mengizinkan satu VPN aktif. ([VpnService](https://developer.android.com/reference/android/net/VpnService)) [headscale](https://github.com/juanfont/headscale) aktif dan berlisensi BSD-3.
- [F] Onion service menembus NAT dan terenkripsi ujung ke ujung. ([Tor](https://community.torproject.org/onion-services/overview/)) [tor-android](https://github.com/guardianproject/tor-android) aktif dan sedang pindah ke GitLab Tor Project. [I] Memelihara sirkuit Tor terus-menerus kemungkinan memberatkan baterai, dan akses Tor dari operator Indonesia belum diketahui.
- [F] Nearby Connections memakai Bluetooth dan Wi-Fi tanpa internet dan terenkripsi. ([Google](https://developers.google.com/nearby/connections/overview)) App bertarget Android 17 butuh izin jaringan lokal. ([izin](https://developer.android.com/privacy-and-security/local-network-permission))
- [F] Halaman harga HiveMQ saat ini tidak mencantumkan paket cloud gratis; panduan lama yang menyebut 100 koneksi gratis sudah usang. ([HiveMQ](https://www.hivemq.com/pricing/fully-managed/)) EMQX: [harga](https://www.emqx.com/en/pricing). [I] Satu juta menit sesi hanya cukup untuk sekitar 23 HP yang tersambung terus selama 30 hari.

## 3. Undangan, pencabutan, dan penyimpanan kunci

### Bentuk undangan

| Bentuk | Keamanan | Kemudahan | Kerja |
|---|---|---|---|
| **QR** berisi kunci publik pemilik, alamat penghubung, ID ruang, token acak sekali pakai | Terkuat: penghubung tidak pernah melihat token | Mudah bila berdekatan | Kecil |
| **Tautan atau kode panjang** dengan isi sama, dikirim lewat chat | Kuat terhadap penghubung, tetapi siapa pun yang membaca chat bisa mencoba lebih dulu | Mudah dari jauh | Kecil |
| **Kode pendek** (misalnya 8 karakter) + PAKE | Aman bila percobaan dibatasi | Bisa didikte lewat telepon | Besar |
| Kode pendek **tanpa** PAKE | **Jangan** [I]: penghubung nakal bisa menebak kodenya offline | - | - |

- [F] SPAKE2 terbit sebagai RFC 9382 (Informational) dan mewajibkan konfirmasi kunci. ([RFC](https://www.rfc-editor.org/rfc/rfc9382.html)) CPace belum menjadi RFC, tetapi sudah di tahap akhir RFC Editor. ([draft 21](https://datatracker.ietf.org/doc/draft-irtf-cfrg-cpace/))
- [F] Dengan PAKE, penebak hanya mendapat satu tebakan per percobaan: pada kode bawaan Magic Wormhole, peluangnya 1 banding 65.536. ([Magic Wormhole](https://magic-wormhole.readthedocs.io/en/latest/attacks.html))
- [I] Pencarian singkat di GitHub hanya menemukan pustaka SPAKE2 Java/Kotlin yang kecil, sebagian GPL atau LGPL; tidak ada yang tampak teraudit. Pencariannya tidak menyeluruh. Untuk rilis pertama, hindari PAKE.

**Alur yang disarankan [I]:**

1. Pemilik membuat undangan yang berlaku 10 menit dan hanya sekali.
2. HP anggota membuat pasangan kuncinya sendiri, lalu tersambung memakai kunci publik pemilik dari undangan.
3. Kedua layar menampilkan angka cek yang sama. Pemilik melihat nama HP dan menekan "Setujui".
4. HP pemilik menyimpan kunci publik anggota. Token hangus.

Pakai protokol baku (misalnya TLS 1.3 dua arah di dalam terowongan, atau Noise), jangan merakit enkripsi sendiri. Pustakanya belum dipilih.

### Mengeluarkan anggota

[I] Hapus kunci publiknya dari HP pemilik, putus sambungannya, dan batalkan izinnya di penghubung. Efeknya langsung karena setiap permintaan diperiksa di HP pemilik. Yang tidak bisa ditarik: data yang sudah tersimpan atau difoto di HP anggota.

### Penyimpanan kunci

- [F] Kunci di Android Keystore tidak masuk ke proses app dan bisa terikat ke perangkat keras; bila HP dibobol, kunci mungkin bisa *dipakai* tetapi tidak bisa disalin. ([Keystore](https://developer.android.com/privacy-and-security/keystore)) Kesepakatan kunci ECDH baru tersedia sejak Android 12 (API 31). ([KeyProperties](https://developer.android.com/reference/android/security/keystore/KeyProperties#PURPOSE_AGREE_KEY))
- [I] API key AI adalah teks yang harus dikirim ke penyedia AI, jadi ia **tidak bisa** sepenuhnya tersembunyi dari app pemilik. Simpan terenkripsi oleh kunci Keystore, buka hanya saat memanggil AI, dan keluarkan dari cadangan serta log.
- [I] Anggota hanya boleh meminta operasi seperti "baca bukti ini". Jangan sediakan penerus AI bebas. Tambahkan batas harian per anggota supaya saldo API pemilik tidak habis.
- [I] **Dampak ke cadangan:** kunci Keystore tidak ikut pindah HP. Ganti HP berarti semua anggota diundang ulang, kecuali identitas pemilik sengaja disimpan di cadangan terenkripsi.

## 4. Menjaga HP pemilik tetap terjangkau

### Doze dan foreground service

- [F] Doze menangguhkan jaringan dan wake lock untuk app biasa; Google menyarankan FCM daripada sambungan sendiri. ([Doze](https://developer.android.com/training/monitoring-device-state/doze-standby))
- [F] Di kode Android 16, proses setingkat foreground service tetap diizinkan memakai jaringan saat idle ([NetworkPolicyManager](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/core/java/android/net/NetworkPolicyManager.java)) dan wake lock-nya tidak dimatikan ([PowerManagerService](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/power/PowerManagerService.java)).
- [F] App ntfy memakai cara yang sama: foreground service supaya pesan masuk seketika walau HP dalam Doze. ([ntfy](https://docs.ntfy.sh/subscribe/phone/))
- [I] Jadi layanan `specialUse` yang sudah direncanakan bisa sekaligus memegang WebSocket: **tidak perlu notifikasi tetap kedua**. Notifikasinya harus jujur menyebut dua fungsi itu.
- [I] CPU tetap bisa tidur, sehingga timer ping biasa bisa terlambat. Pakai alarm idle; satu app dibatasi sekali per sekitar 9 menit saat Doze menurut dokumentasi di atas. Apakah operator mempertahankan TCP diam selama itu **belum diketahui**.
- [F] Google juga menulis agar foreground service tidak dipakai hanya supaya app tidak dianggap idle (dokumen Doze di atas). Di sini fungsinya nyata, tetapi ini bisa menjadi hambatan bila kelak masuk Play Store [I].

### FCM sebagai bel pembangun

| Hal | Temuan |
|---|---|
| Kegunaan | [F] Pesan prioritas tinggi bisa membangunkan HP dari Doze ([prioritas](https://firebase.google.com/docs/cloud-messaging/android-message-priority)) dan mengizinkan foreground service dimulai dari latar ([pengecualian](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)) |
| Batas | [F] Bila sering tidak menghasilkan notifikasi yang terlihat, prioritasnya bisa diturunkan. HP perlu Google Play services |
| Pengirim | [F] Harus lingkungan tepercaya yang menyimpan kredensial service account ([server FCM](https://firebase.google.com/docs/cloud-messaging/server-environment)) |
| Siapa pemegang kredensial | [I] Pengelola app, sebagai rahasia di penghubung. **Jangan pernah di APK**: kode dan APK-nya publik |
| Biaya | [F] FCM tercantum di [harga Firebase](https://firebase.google.com/pricing) tanpa tarif per pesan yang kutemukan |
| Privasi | [I] Google mengetahui token dan waktu bangun. Isi pesan cukup "ada permintaan", tanpa nominal |
| Perubahan | [F] Dokumentasi Android mengarahkan pindah ke FCM v2, tetapi SDK v2-nya masih pratinjau ([v2](https://firebase.google.com/docs/cloud-messaging/send/v2-api)) |

[I] FCM paling berguna sebagai bel cadangan saat sambungan putus. Ia menambah ketergantungan Google dan rahasia yang harus dijaga, jadi putuskan setelah melihat hasil uji di HP.

### Baterai dan kuota

- [F] Pembuat ntfy memperkirakan sambungan siaga memakai 0-1% baterai dalam 17 jam. ([FAQ](https://docs.ntfy.sh/faq/)) Itu pengalaman satu orang, bukan uji di HP Indonesia.
- [I] Ping 9 menit sekali dengan sekitar 400 byte pulang-pergi hanya sekitar 0,06 MB per hari. Ping 15 detik dengan ukuran sama sekitar 2,3 MB per hari dan membangunkan radio 5.760 kali.
- [I] Kuota utama adalah gambar. Screenshot 500 KB dari anggota memakai kuota pemilik dua kali: diterima lalu dikirim ke AI, sekitar 1 MB. Kecilkan gambar di HP anggota lebih dulu.

### Pembunuhan oleh merek HP

Lihat [riset pop-up](https://github.com/hilmifuadi/money-tracker/blob/research/popup-screenshot-latar/docs/research/popup-screenshot-latar.md) untuk Xiaomi, Oppo/Realme, Vivo, Samsung, dan Transsion. [I] Dampaknya lebih berat di sini: dulu yang hilang hanya pop-up; sekarang seluruh app anggota ikut berhenti. Tidak ada jaminan resmi, dan force stop menahan app sampai dibuka lagi.

## 5. Saat HP pemilik tidak terjangkau

Hanya daftar pilihan, belum keputusan. Semuanya perlu status jelas seperti "HP pemilik terakhir tersambung 10 menit lalu".

| Pilihan | Yang dirasakan anggota | Biaya teknis | Risiko |
|---|---|---|---|
| **A. Terkunci** | Tidak bisa melihat atau mencatat | Terkecil | Gangguan sinyal sesaat pun terasa sebagai app rusak |
| **B. Salinan baca saja** | Bisa melihat data terakhir | Sedang: database lokal terenkripsi, sinkron, tanda waktu | Catatan ada di dua HP; data bisa basi; pencabutan tidak pasti menghapusnya |
| **C. Antrean tulis** | Bisa mencatat, dikirim nanti | Sedang: ID unik per catatan supaya tidak dobel, coba ulang, status tertunda | Antrean hilang bila app anggota dihapus; bukti gambar menunggu AI |
| **B + C** | Hampir normal | Terbesar: juga aturan bila catatan yang sama diubah dua orang | Konflik; "data hanya di HP pemilik" tidak lagi sepenuhnya benar |

- [I] ID unik per permintaan diperlukan **di semua pilihan**, karena sambungan bisa putus setelah pemilik menyimpan tetapi sebelum anggota menerima jawaban.
- [I] Antrean disimpan di HP anggota, bukan di penghubung. Menyimpannya di penghubung melanggar janji tanpa server penyimpan data.

## Rekomendasi

### Desain utama [I]

1. HP pemilik memegang database, API key, dan semua aturan izin.
2. HP pemilik menjaga satu WebSocket ke penghubung lewat layanan siaga yang sudah direncanakan. Hanya aktif bila dompet punya anggota.
3. HP anggota membuka WebSocket hanya saat app dibuka atau mengirim catatan.
4. Penghubung mencocokkan ID ruang dan meneruskan paket terenkripsi. Tanpa database isi, tanpa log isi, dengan batas ukuran dan laju supaya tidak disalahgunakan orang luar.
5. Undangan QR atau tautan, disetujui pemilik. Setiap anggota punya kunci sendiri.
6. Alamat penghubung ikut di dalam undangan dan bisa diganti, supaya tidak terkunci ke Cloudflare.

Halaman privasi harus jujur: penghubung tidak bisa membaca catatan, tetapi teknisnya melihat alamat IP, waktu, dan ukuran data.

### Cadangan [I]

1. **Penghubung yang sama di VPS.** Protokolnya cuma WebSocket, jadi app tidak berubah besar. DigitalOcean mulai US$4/bulan. ([harga](https://www.digitalocean.com/pricing/droplets)) Pemeliharaan server menjadi beban pengelola.
2. **iroh dengan relay sendiri** bila uji menunjukkan sambungan langsung sering berhasil dan baterainya wajar.
3. **FCM sebagai bel** bila WebSocket siaga sering mati.

### Perkiraan biaya

| Keadaan | Per bulan | Penanggung |
|---|---|---|
| Awal, di bawah jatah gratis | US$0, belum termasuk domain | Pengelola |
| Lewat jatah gratis Cloudflare | Mulai US$5 | Pengelola |
| Pindah ke VPS | Mulai US$4, ditambah waktu merawat | Pengelola |
| iroh Pro, bila dipilih | Mulai US$19 | Pengelola |
| Panggilan AI dan kuota data tambahan | Tergantung pemakaian | Pemilik dompet |

## Wajib dicoba dulu di HP asli

1. **Bertahan semalam:** WebSocket di dalam layanan `specialUse`, layar mati, data seluler, tidak diisi daya. Xiaomi, Oppo/Realme, Vivo, Samsung, Transsion. Catat putus, waktu pulih, dan keberhasilan permintaan tiap 30 menit. **Ini penentu jadi atau tidaknya fitur.**
2. **Jarak ping:** 1, 4, 9, dan 15 menit di Telkomsel, Indosat, XL, dan Smartfren; cari jeda terpanjang yang tidak diputus.
3. **Alur lengkap:** anggota mengirim screenshot, HP pemilik memanggil AI, jawaban kembali. Ukur waktu, juga saat HP pemilik sedang Doze.
4. **Baterai dan kuota 24 jam** dengan fitur nyala dan mati.
5. **Akses penghubung:** domain sendiri di Cloudflare dari keempat operator.
6. **Pindah jaringan:** Wi-Fi ke seluler, mode pesawat, sinyal lemah; pastikan catatan tidak dobel.
7. **Opsional:** tipe NAT dan IPv6 tiap operator, dan apakah `Endpoint.bind` iroh 2.0.0 selesai di Android. Hanya perlu bila sambungan langsung mau dikejar.

## Yang belum diketahui

- Tipe NAT, umur sambungan TCP diam, dan firewall IPv6 operator Indonesia.
- Tingkat keberhasilan sambungan langsung di Indonesia.
- Status Cloudflare di Komdigi pada 2026, dan apakah penghubung milik perorangan wajib daftar PSE.
- Baterai nyata, latensi nyata, dan umur layanan di tiap merek HP.
- Syarat layanan lengkap relay publik iroh; halaman yang dicoba tidak ditemukan.
- Pustaka enkripsi yang dipilih untuk Kotlin atau Flutter.
- Ukuran APK akhir untuk tiap pilihan.

## Pertanyaan baru

1. Apakah penghubung yang tidak menyimpan dan tidak bisa membaca isi diterima, dan siapa yang menanggung US$4-5 per bulan bila app tumbuh?
2. Saat HP pemilik tidak terjangkau: A, B, C, atau B + C?
3. Apakah undangan harus bisa didikte, atau QR dan tautan sudah cukup?
4. Apakah identitas dompet ikut cadangan supaya ganti HP tidak perlu mengundang ulang?
5. Bolehkah memakai FCM, yang berarti ada proyek Google dan data token perangkat?
6. Berapa batas pemakaian AI per anggota, dan apakah anggota diberi tahu bahwa screenshot-nya melewati HP pemilik dan penyedia AI?
