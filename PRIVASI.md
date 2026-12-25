# Kebijakan privasi SobatKas

Berlaku mulai 25 Desember 2026, untuk versi uji 0.1.4. Di versi sebelumnya belum ada pilihan Mode Soka, dan pertanyaan sebelumnya tidak ikut dikirim ke AI. Belum ditinjau konsultan hukum.

## Tujuh janji

1. Catatanmu disimpan di HP-mu, bukan di server kami. Kami tidak bisa melihatnya.
2. Gambar baru dikirim ke AI setelah kamu mengetuk Catat atau membagikannya. Penerimanya penyedia AI pilihanmu, dan aturan mereka berlaku untuk gambar itu.
3. Kalau kamu mengundang anggota, mereka melihat isi Buku, dan HP mereka menyimpan salinannya yang terkunci.
4. Gambar dari anggota dibaca memakai key pemilik, dengan aturan AI yang sama.
5. Penghubung antar HP tidak bisa membaca isi pesan. Yang terlihat hanya alamat internet, waktu, dan ukuran pesan.
6. Tidak ada iklan dan tidak ada pelacak.
7. SobatKas tidak meminta izin membaca notifikasi atau SMS-mu.

SobatKas juga menghubungi GitHub paling sering sekali sehari untuk mengecek versi baru, tanpa data catatan. Bisa dimatikan di Advanced settings.

**SobatKas tidak pernah meminta PIN, OTP, atau kata sandi bankmu.**

## Data apa pergi ke mana

| Data | Tempatnya | Kapan keluar dari HP |
|---|---|---|
| Transaksi, saldo, anggaran, tagihan | Database terkunci di HP | Hanya kalau kamu mengundang anggota, membuat cadangan, mengekspor, atau menyalakan Kirim catatan ke alamat milikku |
| Gambar bukti bayar yang kamu setujui | Database terkunci di HP | Dikirim ke penyedia AI yang kamu pasang (Google Gemini atau OpenRouter) |
| Kalimat ke Soka | Database terkunci di HP | Dikirim ke AI hanya kalau Soka tidak bisa memahaminya sendiri, bersama nama kategori dan akunmu. Bisa diubah, lihat Mode Soka |
| Kunci AI dan Kode pemulihan | Disimpan terkunci dengan Android Keystore | Kunci AI hanya dikirim ke penyedianya |
| Pesan antar HP anggota | Terkunci dari HP ke HP | Lewat penghubung di Cloudflare, yang tidak bisa membukanya |

Screenshot yang tidak kamu setujui tidak pernah dikirim. SobatKas hanya melihat bahwa ada gambar baru yang namanya mengandung kata screenshot.

## Mode Soka

- **Otomatis** (bawaan): kalimat dikirim ke AI hanya kalau Soka tidak bisa memahaminya sendiri.
- **Cepat**: tidak ada kalimat yang dikirim ke AI.
- **AI**: semua kalimat yang kamu tulis ke Soka dikirim ke AI.

Setiap kalimat yang dikirim ditemani nama kategori dan akunmu, serta paling banyak 3 pertanyaanmu sebelumnya dalam 30 menit terakhir, supaya pertanyaan lanjutan dipahami. Pertanyaan yang tadinya dijawab cepat bisa ikut di situ. Jawaban Soka, saldo, dan catatanmu tidak ikut.

## Kirim catatan ke alamat milikku

Fitur ini mati sejak awal dan hanya bisa dinyalakan pemilik Buku, di Advanced settings. Kalau dinyalakan, isi catatan dikirim ke alamat yang diisi pemilik: tanggal, nominal, akun, kategori, nama toko, catatan, dan nama pencatat. Perubahan dan penghapusannya ikut dikabarkan. Gambar bukti, percakapan dengan Soka, dan kunci AI tidak pernah ikut.

SobatKas tidak mengelola dan tidak bisa melihat alamat itu. Keamanannya tanggung jawab pemilik alamat. Mematikan fitur ini menghentikan kiriman, tetapi tidak menghapus catatan yang sudah diterima alamat itu.

## Penyedia AI gratis

Penyedia AI gratis bisa memakai gambar dan kalimatmu untuk mengembangkan layanannya. Di Gemini gratis, kiriman bisa dibaca peninjau manusia, dan Google meminta orang tidak mengirim data pribadi atau rahasia. Kamu bisa memakai layanan berbayar, atau tidak memasang AI sama sekali dan mencatat sendiri. Baca [ketentuan Gemini API](https://ai.google.dev/gemini-api/terms) dan [kebijakan OpenRouter](https://openrouter.ai/privacy).

## Penghubung

Penghubung dipakai hanya kalau Buku punya anggota atau undangan. Ia berjalan di Cloudflare Workers. Yang disimpan per Buku: sidik (hash) karcis masuk, nomor pemilik, dan hitungan pesan harian. Isi pesan tidak disimpan, dan kami tidak menyalakan catatan alamat internet. Cloudflare sendiri tetap memproses alamat internetmu untuk menyambungkan. Kode penghubungnya ada di [`penghubung/`](penghubung/), dan kamu bisa memasang milikmu sendiri.

## Buku bersama

Semua anggota melihat semua catatan. Pemilik juga melihat percakapan anggota dengan Soka yang dibaca AI. Pemilik bisa mengeluarkan anggota. Salinan di HP anggota itu dihapus begitu HP-nya online. Kalau HP itu tidak pernah online lagi, salinannya tetap ada di sana.

Kalau pemilik menyalakan Kirim catatan ke alamat milikku, catatan yang kamu buat sebagai anggota ikut dikirim, bersama nama tampilanmu. Selama menyala, layar Anggota di HP-mu menampilkan "Pemilik Buku ini mengirim salinan catatan ke alamat lain." Pemberitahuan yang sama muncul sebelum kamu bergabung.

## Hakmu

- **Melihat dan membawa datamu:** Setelan, Cadangan dan ekspor.
- **Memperbaiki:** ketuk catatannya, lalu Ubah.
- **Menghapus:** hapus catatannya, kosongkan tempat sampah, atau hapus app. Data di HP ikut terhapus. File cadangan dan ekspor yang sudah kamu simpan harus dihapus sendiri.
- **Data di penyedia AI:** diatur oleh penyedia itu, lewat akunmu di sana.

Kami tidak menyimpan catatanmu, jadi kami tidak bisa mengambilkannya kalau HP dan Kode pemulihanmu hilang.

## Umur

SobatKas untuk orang berumur 18 tahun ke atas.

## Pertanyaan

Buka [issue di GitHub](https://github.com/hilmifuadi/money-tracker/issues), tanpa menyertakan data pribadi. Untuk celah keamanan, ikuti [SECURITY.md](SECURITY.md). Perubahan kebijakan ini terlihat di riwayat file ini.
