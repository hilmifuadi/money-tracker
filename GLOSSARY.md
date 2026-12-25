# Money Tracker

Pencatat keuangan pribadi untuk individu di Indonesia, yang catatannya bisa dipakai bersama orang yang diundang.

## Orang dan catatan

**Buku**:
Catatan keuangan yang dipakai satu orang atau bersama, berisi semua **Akun** dan **Transaksi**.
_Hindari_: Dompet, dompet bersama, keluarga, workspace

**Pemilik**:
Orang yang HP-nya menyimpan **Buku** dan API key, dan yang mengundang **Anggota**.
_Hindari_: Admin, host, server

**Anggota**:
Orang yang ikut memakai **Buku** milik **Pemilik** lewat undangan. Boleh mengubah semua **Transaksi**, tetapi tidak pengaturan **Buku**.
_Hindari_: Tamu, user kedua

**Undangan**:
Izin sekali pakai untuk satu orang bergabung ke **Buku**, yang baru berlaku setelah **Pemilik** menyetujui orangnya.
_Hindari_: Link grup, kode Buku

**Pencatat**:
**Pemilik** atau **Anggota** yang memasukkan sebuah **Transaksi**. Bukan penanda uang siapa: semua uang di **Buku** dianggap uang bersama.
_Hindari_: Pembayar, pemilik uang

**File cadangan**:
Salinan **Buku** yang terkunci dengan **Kode pemulihan** dan disimpan sendiri oleh **Pemilik** di luar HP-nya.
_Hindari_: Ekspor (hasil ekspor tidak terkunci dan tidak bisa dipulihkan)

**Salinan titipan**:
Salinan **Buku** yang selalu diperbarui di HP **Anggota**, untuk memulihkan **Buku** saat HP **Pemilik** hilang.

**Kode pemulihan**:
Kode buatan app yang membuka **File cadangan** dan mengizinkan **Ambil alih**.
_Hindari_: Kata sandi, PIN

**Ambil alih**:
Saat **Anggota** menjadi **Pemilik** baru sebuah **Buku** dengan **Kode pemulihan** dan API key miliknya sendiri. **Pemilik** lama berhenti menjadi **Pemilik**.

**Penghubung**:
Perantara di internet yang meneruskan pesan terkunci antara HP **Pemilik** dan HP **Anggota**, tanpa menyimpan atau bisa membacanya.
_Hindari_: Server (yang menjadi server adalah HP **Pemilik**)

**Antrean kirim**:
Catatan atau perubahan yang sudah dibuat di HP **Anggota** tetapi belum sampai ke **Buku** di HP **Pemilik**.

**Kirim catatan**:
Penyalinan **Transaksi** dari HP **Pemilik** ke alamat miliknya sendiri di internet. Searah: alamat itu tidak bisa mengubah **Buku**.
_Hindari_: Sinkron (itu antar HP), ekspor, webhook

**Soka**:
Maskot SobatKas berwujud struk belanja, wajah AI-nya: menyampaikan hasil bacaan, bertanya saat ragu, menjawab pertanyaan tentang **Buku**, dan mengusulkan perubahan yang harus disetujui pengguna.
_Hindari_: Bot, asisten, Sobi (maskot SobatMikro)

**Ketiduran**:
Keadaan saat HP menutup SobatKas tanpa diminta, sehingga pop-up screenshot tidak muncul. HP yang dimatikan bukan ketiduran.
_Hindari_: Mati, offline

**Percakapan**:
Kalimat yang diketik pengguna kepada **Soka** beserta jawabannya. Percakapan **Anggota** bisa dilihat **Pemilik**. Bukan **Transaksi**: menghapus percakapan tidak menghapus catatan yang dihasilkannya.
_Hindari_: Chat, riwayat

## Uang

**Akun**:
Tempat uang berada dan yang punya **Saldo**, misalnya BCA, GoPay Rani, atau Tunai. Dua GoPay milik dua orang adalah dua **Akun**.
_Hindari_: Dompet, rekening, sumber dana

**Saldo**:
Jumlah uang di sebuah **Akun** menurut catatan: saldo awal ditambah dan dikurangi semua pergerakan sesudahnya.

**Transaksi**:
Satu pergerakan uang yang sudah berhasil: **Pengeluaran**, **Pemasukan**, **Transfer**, atau **Uang kembali**. Pembayaran yang gagal atau tertunda bukan **Transaksi**.

**Pengeluaran**:
Uang yang keluar dari **Buku**. Mengurangi **Akun** yang benar-benar terpotong, walau dibayar lewat app lain.

**Pemasukan**:
Uang baru yang masuk ke **Buku** dari luar, termasuk uang yang ditambahkan **Anggota**.

**Transfer**:
Perpindahan uang antar **Akun** di **Buku** yang sama, termasuk top-up e-wallet dan tarik tunai. Bukan **Pengeluaran**; biaya adminnya adalah **Pengeluaran** tersendiri.
_Hindari_: Kirim uang ke orang lain (itu **Pengeluaran**)

**Uang kembali**:
Uang yang kembali dari **Pengeluaran** sebelumnya, seperti pengembalian dana atau ganti patungan. Mengurangi **Pengeluaran** kategori itu di bulan uangnya kembali, dan bukan **Pemasukan**.
_Hindari_: Refund, utang, piutang

**Catatan lama**:
Catatan dari app lain sebelum tanggal mulai **Buku**. Muncul di laporan, tetapi tidak mengubah **Saldo**.
_Hindari_: Data impor, transaksi lama

**Tempat sampah**:
**Transaksi** yang dihapus, tersimpan 30 hari dan bisa dikembalikan oleh siapa pun di **Buku**. Tidak dihitung di **Saldo** maupun laporan.
_Hindari_: Arsip

## Rincian

**Kategori**:
Kelompok tujuan sebuah **Pengeluaran**, misalnya Makan atau Transportasi. Satu tingkat, tanpa anak kategori.

**Bagian**:
Potongan sebuah **Pengeluaran** dengan **Kategori** sendiri, misalnya beras dan mainan dari satu struk. Jumlah semua **Bagian** selalu sama dengan nominal **Pengeluaran**-nya.
_Hindari_: Split, item

**Pencocokan saldo**:
Saat **Saldo** disamakan dengan angka asli di bank, e-wallet, atau dompet fisik.

**Belum dirinci**:
**Pengeluaran** yang tujuannya belum diketahui, muncul saat **Pencocokan saldo** menemukan uang yang kurang, atau saat jumlah barang di struk kurang dari total yang dibayar. Menyusut ketika rinciannya dimasukkan.

**Penyesuaian**:
Koreksi saat **Pencocokan saldo** menemukan uang yang lebih banyak dari catatan. Bukan **Pemasukan**.

## Rencana

**Periode**:
Rentang satu bulan yang dimulai pada tanggal pilihan pengguna, dan dipakai seragam untuk **Anggaran** dan laporan di satu **Buku**.
_Hindari_: Bulan (bila yang dimaksud bukan bulan kalender)

**Anggaran**:
Batas **Pengeluaran** dalam satu **Periode**, untuk seluruh **Buku** atau untuk satu **Kategori**.
_Hindari_: Budget, limit

**Sisa anggaran**:
Bagian **Anggaran** yang tidak terpakai di akhir **Periode**, setelah dikurangi kelebihan pakai kategori lain. Jatah yang bisa dibagi lagi, bukan uang baru dan bukan **Pemasukan**.

**Tabungan**:
Uang di **Buku** yang ditandai untuk tidak dipakai, tanpa berpindah **Akun**.
_Hindari_: Rekening tabungan (itu **Akun**), celengan

**Uang bebas**:
Jumlah semua **Saldo** dikurangi **Tabungan**.

**Aman dipakai hari ini**:
Bagian **Anggaran** yang masih boleh dipakai hari ini: sisa anggaran dikurangi **Tagihan** yang belum dibayar, dibagi rata ke hari yang tersisa di **Periode**, lalu dikurangi belanja hari ini. Bukan **Uang bebas**.

**Tagihan**:
Pembayaran berulang yang punya tanggal jatuh tempo, termasuk langganan. Baru menjadi **Pengeluaran** setelah dibayar.
_Hindari_: Langganan (sebagai istilah terpisah), cicilan
