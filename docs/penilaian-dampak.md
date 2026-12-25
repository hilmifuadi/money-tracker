# Penilaian dampak pelindungan data (singkat)

24 Desember 2026, versi 0.1.0. Ditambah 25 Desember 2026 untuk Kirim catatan ke alamat milikku. Disusun pengembang, belum ditinjau konsultan hukum. Data keuangan pribadi termasuk data spesifik menurut UU PDP, karena itu dinilai walau app-nya kecil.

**Yang diproses:** transaksi, saldo, dan gambar bukti bayar di HP pengguna; pesan terkunci antar HP lewat penghubung. Pengelola tidak menerima isi catatan.

| Risiko | Dampak | Yang sudah dilakukan | Sisa risiko |
|---|---|---|---|
| Gambar bukti bayar dibaca penyedia AI gratis | Tinggi | Peringatan sebelum memasang kunci, dikirim hanya setelah disetujui per gambar, pilihan berbayar atau tanpa AI | Sedang, di tangan pengguna |
| Kalimat ke Soka dan 3 pertanyaan sebelumnya dibaca penyedia AI (sesudah 0.1.3) | Sedang | Mode Cepat tanpa AI, hanya pertanyaan dalam 30 menit terakhir, tanpa jawaban Soka dan saldo | Sedang, di tangan pengguna |
| HP dicuri dalam keadaan terbuka | Sedang | Hal sensitif meminta kunci layar, kunci AI tidak tampil utuh | Isi Buku masih bisa dibaca |
| Penghubung dibobol | Sedang | Isi terkunci dari HP ke HP, tidak ada pesan yang disimpan | Alamat internet dan waktu bisa terlihat |
| Undangan bocor | Tinggi | Satu orang, 24 jam, disetujui pemilik, kode cocok di dua HP | Rendah |
| Anggota yang dikeluarkan masih punya salinan | Sedang | Perintah hapus saat HP-nya online, dikatakan apa adanya | HP yang tidak pernah online |
| Gambar jebakan yang berisi perintah untuk AI | Sedang | Hasil AI diperiksa app, dari gambar hanya bisa mengusulkan transaksi | Rendah |
| Aplikasi tiruan | Tinggi | Satu sumber resmi, sidik jari tanda tangan di tiap rilis | Tiruan tidak bisa dicegah |
| Catatan dikirim ke alamat milik pemilik (sejak 0.1.2) | Tinggi | Mati sejak awal, hanya pemilik, wajib HTTPS, token terkunci Keystore, pengalihan tidak diikuti, tanpa gambar dan percakapan, anggota diberi tahu | Keamanan alamat tujuan di tangan pemiliknya; yang sudah terkirim tidak bisa ditarik |
| Kode pemulihan hilang | Tinggi bagi pengguna | Pengingat menyimpan kode, anggota bisa memberi salinan | Tanpa anggota, data hilang |

**Belum selesai:** tinjauan konsultan hukum dan kepastian soal pendaftaran PSE Komdigi. Dinilai ulang sebelum versi 1.0 atau bila ada data baru yang keluar dari HP.
