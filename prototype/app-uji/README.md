# App uji SobatKas (prototipe, sekali pakai)

Menjawab dua tiket: [server semalaman](https://github.com/hilmifuadi/money-tracker/issues/25) dan [sambungan akun AI](https://github.com/hilmifuadi/money-tracker/issues/26). Tidak pernah digabung ke `main`.

APK-nya tidak berisi rahasia siapa pun. Tiap HP membuat kode acaknya sendiri untuk halaman hasil, dan key AI diisi penguji di HP-nya.

## Panduan penguji

Butuh HP Android 12 ke atas dan akun Google.

**Tes AI, sekitar 10 menit**

1. Ketuk **Ambil key Gemini**, masuk dengan akun Google-mu, buat key, lalu salin.
2. Tempel di app dan ketuk **Tes Gemini sekali**. Yang dikirim hanya bukti bayar karangan, dan key-mu tidak disimpan.
3. Catat berapa menit sampai berhasil, bagian mana yang membingungkan, dan apakah diminta kartu.
4. Kalau punya akun ChatGPT, coba **Sambungkan ChatGPT**. OpenRouter opsional.
5. Paling akhir: **Ulangi sampai jatah habis**, layar biarkan menyala. Ini menghabiskan jatah Gemini-mu hari itu.

**Tes server, satu malam**

1. Alamat sudah terisi dan bisa diubah. Biarkan jarak ping 9 menit.
2. Ketuk **Izinkan jalan di latar**, lalu **Mulai siaga**.
3. Matikan Wi-Fi, cabut pengisi daya, matikan layar, dan biarkan minimal 8 jam. Jangan tutup notifikasinya.
4. Paginya ketuk **Lihat hasil di browser**.

**Selesai:** ketuk **Bagikan catatan** dan kirim langsung ke pemilik proyek, jangan ditaruh di issue. Isinya merek HP, baterai, jenis jaringan, hasil tes, dan tautan halaman hasilmu. Lalu hapus key uji di Google AI Studio dan hapus app-nya.

## Untuk pemilik proyek

- Usulan ambang lulus: minimal 95% dijawab dalam 10 detik, dan baterai turun paling banyak 5% lebih besar daripada malam biasa. Malam kedua diulang tanpa izin jalan di latar.
- Tes login ChatGPT atau OpenRouter dengan siaga menyala dan mati. Tanpa siaga, Android mungkin membekukan app saat browser dibuka.
- Penghubung dipasang dari `penghubung` dengan `npx wrangler deploy`. Siapa pun bisa memakainya selama uji; yang terburuk, jatah gratis hari itu habis. Setelah uji selesai, hapus dengan `npx wrangler delete`.
