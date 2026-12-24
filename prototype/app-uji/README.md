# App uji SobatKas (prototipe, sekali pakai)

Menjawab dua tiket: [server semalaman](https://github.com/hilmifuadi/money-tracker/issues/25) dan [sambungan akun AI](https://github.com/hilmifuadi/money-tracker/issues/26). Tidak pernah digabung ke `main`.

Jangan menaruh key, kode, atau alamat penghubung di issue maupun commit.

## A. Memasang penghubung (sekali, di laptop)

Buat akun gratis di <https://dash.cloudflare.com/sign-up>, tanpa kartu. Lalu dari folder `prototype/app-uji/penghubung`:

1. `npx wrangler login` lalu setujui di browser.
2. `npx wrangler deploy` lalu catat alamatnya, misalnya `https://sobatkas-uji.nama.workers.dev`.
3. Buat kode acak: `[guid]::NewGuid().ToString('N')`
4. `npx wrangler secret put KODE` lalu tempel kode tadi.

Alamat untuk app: `https://sobatkas-uji.nama.workers.dev/KODE`. Simpan sebagai secret `ALAMAT_UJI` di GitHub supaya terisi sendiri di app. APK dari GitHub Actions terkunci dengan alamat itu, karena hasil build repo publik bisa diunduh orang lain. Siapa pun yang punya alamat lengkap ini bisa melihat hasil uji.

## B. Tes server semalaman

1. Alamat sudah terisi dan bisa diubah. Biarkan jarak ping 9 menit, ketuk **Izinkan jalan di latar**, lalu **Mulai siaga**.
2. Matikan Wi-Fi, cabut pengisi daya, matikan layar, dan biarkan semalaman (minimal 8 jam). Jangan tutup notifikasinya.
3. Paginya buka **Lihat hasil di browser**. Penghubung bertanya tiap 30 menit; yang dicari adalah berapa persen dijawab dalam 10 detik.
4. Malam kedua, ulangi tanpa mengizinkan jalan di latar, untuk melihat bedanya.

Usulan ambang lulus: minimal 95% dijawab dalam 10 detik, dan baterai turun paling banyak 5% lebih besar daripada malam biasa.

## C. Tes sambungan AI

Semua tes memakai bukti bayar karangan. Key dan token tidak disimpan.

1. **Gemini:** ambil key, tempel, **Tes Gemini sekali**. Hitung berapa langkah dan menit sampai berhasil, dan apakah diminta kartu.
2. **Ulangi sampai jatah habis:** biarkan layar menyala. Ini menghabiskan jatah Gemini hari itu.
3. **ChatGPT:** login dengan akun gratis. Yang dicari: apakah browser bisa kembali ke app, apakah akun gratis diterima, dan apakah gambarnya terbaca.
4. **OpenRouter:** sama. Batas belanja key uji diusulkan US$1 dan berlaku 1 hari.
5. Ulangi ChatGPT atau OpenRouter dengan siaga menyala dan mati. Tanpa siaga, Android mungkin membekukan app saat browser dibuka.

Selesai: **Bagikan catatan**, lalu hapus key uji di tiap penyedia, dan `npx wrangler delete`.
