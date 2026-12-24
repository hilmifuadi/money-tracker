# Penyedia AI untuk membaca bukti bayar

Riset untuk [issue #22](https://github.com/hilmifuadi/money-tracker/issues/22). Tanggal riset: 24 Desember 2026. Semua halaman sumber dibaca pada tanggal itu. Harga dan aturan bisa berubah kapan saja.

## Ringkasan

1. **Harga bukan masalah.** Satu screenshot kira-kira Rp12 sampai Rp35 dengan model murah. Untuk 300 bukti sebulan: sekitar Rp3.600 sampai Rp10.400.
2. **Cara bayar yang jadi masalah.** Semua jalur API berbayar minta isi saldo minimal sekitar $5 (±Rp92.000) dan pada praktiknya kartu kredit/debit. Tidak ada yang menerima QRIS atau GoPay untuk API.
3. **Gratisan Gemini tidak cocok untuk bukti bayar.** Paling gampang didapat, tetapi isinya dipakai melatih produk, bisa dibaca peninjau manusia, dan Google sendiri melarang mengirim data pribadi ke layanan gratisnya.
4. **Rekomendasi rilis pertama: OpenRouter sebagai bawaan** lewat tombol "Sambungkan" (OAuth PKCE), dengan batas belanja per key. **Key Gemini berbayar** jadi pilihan kedua.
5. **Ada kandidat yang bisa lebih baik: "Sign in with ChatGPT".** Aplikasi open source boleh memakai jatah akun ChatGPT pengguna, tanpa API key dan tanpa kartu tambahan. Masih pratinjau dan dokumennya tidak menyebut Android untuk jalur ini. Uji dulu; kalau lolos, ini layak jadi bawaan.
6. **Akurasi untuk screenshot e-wallet/bank Indonesia belum ada buktinya** dari penyedia mana pun. Harus diuji sendiri, dan layar konfirmasi wajib ada.

## Cara membaca

| Tanda | Arti |
|---|---|
| **[F]** | Fakta, halaman sumbernya dibuka |
| **[I]** | Kesimpulan atau perkiraan kami |

## 1. Model dan biaya

### Harga per 1 juta token

| Model | Masuk | Keluar | Catatan |
|---|---|---|---|
| OpenAI `gpt-6-luna` | $0,10 | $0,50 | [F] [Harga](https://developers.openai.com/api/docs/pricing) |
| Anthropic `claude-haiku-5-5` | $0,10 | $0,50 | [F] Untuk prompt sampai 100 ribu token. [Harga](https://platform.claude.com/docs/en/about-claude/pricing) |
| Google `gemini-3.1-flash-lite` | $0,25 | $1,50 | [F] Dimatikan 7 Mei 2027. [Harga](https://aistudio.google.com/docs/pricing), [jadwal](https://aistudio.google.com/docs/deprecations) |
| Google `gemini-3.5-flash-lite` | $0,30 | $2,50 | [F] Belum ada tanggal mati. [Harga](https://aistudio.google.com/docs/pricing) |
| Groq `qwen/qwen3.8-27b` | $0,80 | $4,00 | [F] [Model](https://console.groq.com/docs/models) |

- `gemini-2.5-flash-lite` lebih murah ($0,10/$0,40), tetapi aksesnya hanya untuk yang sudah pernah memakai Gemini 2.5. Pengguna baru kita tidak bisa mengandalkannya. [F] ([jadwal](https://aistudio.google.com/docs/deprecations))
- OpenRouter meneruskan harga model apa adanya, lalu memungut 5,5% (minimal $0,80) saat isi saldo dengan kartu. [F] ([FAQ](https://openrouter.ai/docs/faq))
- Token "berpikir" ditagih sebagai token keluar. `gpt-6-luna` dan Haiku 5.5 bawaannya berpikir di tingkat sedang, jadi harus diturunkan. [F] ([OpenAI](https://developers.openai.com/api/docs/models/gpt-6-luna), [Anthropic](https://platform.claude.com/docs/en/build-with-claude/effort))

### Cara gambar dan PDF dihitung

| Penyedia | Gambar | PDF |
|---|---|---|
| OpenAI | Kotak 32 px dikali faktor model. [F] ([sumber](https://developers.openai.com/api/docs/guides/images-vision)) Faktor `gpt-6-luna` tidak tercantum; kami pakai 1,2 dari model sekeluarga. [I] | Teks dan gambar halaman sama-sama ditagih. [F] ([sumber](https://developers.openai.com/api/docs/guides/file-inputs)) |
| Anthropic | Kotak 28 px, maksimal 4.784 token. [F] ([sumber](https://platform.claude.com/docs/en/build-with-claude/vision)) | Per halaman: teks 1.500–3.000 token, ditambah gambar maksimal 1.568. [F] ([sumber](https://platform.claude.com/docs/en/build-with-claude/pdf-support)) |
| Gemini 3 ke atas | Tetap 1.120 token (bawaan). [F] ([sumber](https://aistudio.google.com/docs/media-resolution)) | 560 token per halaman, ditambah teks asli. [F] |
| Groq | Tetap 2.048 token. [F] ([sumber](https://console.groq.com/docs/vision)) | Dukungan PDF tidak kami temukan. |
| OpenRouter | Ikut model yang dipilih | Bisa untuk semua model. Kalau model tidak mendukung, lewat OCR $2 per 1.000 halaman. [F] ([sumber](https://openrouter.ai/docs/guides/overview/multimodal/pdfs)) |

### Perkiraan biaya [I]

Asumsi: screenshot 1080×2400, 1.000 token instruksi dan skema, 500 token jawaban, sekali panggil, tanpa ulang, berpikir dimatikan atau minimal. Kurs 1 USD = Rp18.433 ([open.er-api.com](https://open.er-api.com/v6/latest/USD), 24 Des 2026; pembanding [Frankfurter](https://api.frankfurter.dev/v1/latest?base=USD&symbols=IDR) 23 Des: Rp18.426).

Rumus: `(token gambar + 1.000) × harga masuk + 500 × harga keluar`. Contoh Haiku 5.5: `(3.354 + 1.000) × $0,10/1 jt + 500 × $0,50/1 jt = $0,000685`.

| Model | Token gambar | Per screenshot | 100/bulan | 300/bulan |
|---|---|---|---|---|
| `gpt-6-luna` | 3.060 | $0,00066 (±Rp12) | $0,07 (±Rp1.200) | $0,20 (±Rp3.600) |
| `claude-haiku-5-5` | 3.354 | $0,00069 (±Rp13) | $0,07 (±Rp1.300) | $0,21 (±Rp3.800) |
| `gemini-3.1-flash-lite` | 1.120 | $0,00128 (±Rp24) | $0,13 (±Rp2.400) | $0,38 (±Rp7.100) |
| `gemini-3.5-flash-lite` | 1.120 | $0,00189 (±Rp35) | $0,19 (±Rp3.500) | $0,57 (±Rp10.400) |
| Groq `qwen3.8-27b` | 2.048 | $0,00444 (±Rp82) | $0,44 (±Rp8.200) | $1,33 (±Rp24.500) |

Layar riwayat berisi banyak transaksi menghasilkan jawaban lebih panjang, jadi lebih mahal dari angka ini. Dua model teratas selisihnya terlalu kecil untuk jadi alasan memilih. Saldo $5 cukup untuk bertahun-tahun, tetapi umumnya kedaluwarsa dalam setahun.

## 2. Jatah gratis

| Penyedia | Batas | Tanpa kartu? | Layak untuk bukti bayar? |
|---|---|---|---|
| Gemini | Angka pastinya tidak dipublikasikan, hanya terlihat di AI Studio per proyek; tidak dijamin. [F] ([sumber](https://aistudio.google.com/docs/rate-limits)) Indonesia didukung. [F] ([sumber](https://aistudio.google.com/docs/available-regions)) | Kartu hanya disebut untuk paket berbayar. Sebagian proyek minta verifikasi HP. [F] ([sumber](https://aistudio.google.com/docs/verification)) | Tidak, lihat bagian 3 |
| OpenRouter | Model `:free`: 20/menit, 50/hari; 1.000/hari setelah membeli 10 kredit. [F] ([sumber](https://openrouter.ai/docs/api/reference/limits)) | Ya [I] | Tidak. Model gambar gratis dari NVIDIA melatih dan menyimpan prompt; jalur Gemma gratis menyimpan 55 hari dan tanpa keluaran terstruktur. [F] ([model](https://openrouter.ai/nvidia/nemotron-3.5-super-vl:free)) |
| Groq | 10/menit, 100/hari, 8.000 token/menit (±2 screenshot/menit). [F] ([sumber](https://console.groq.com/docs/rate-limits)) | Tampaknya ya [I] ([FAQ](https://console.groq.com/docs/billing-faqs)) | Mungkin. Ketersediaan di Indonesia belum terverifikasi |
| OpenAI API | `gpt-6-luna` tidak tersedia di tingkat Free. [F] ([sumber](https://developers.openai.com/api/docs/models/gpt-6-luna)) | – | – |
| Anthropic API | Tidak ada jatah gratis. [F] ([sumber](https://support.claude.com/en/articles/8977456)) | – | – |

## 3. Pemakaian data

| Penyedia | Dipakai melatih? | Disimpan berapa lama |
|---|---|---|
| Gemini gratis | **Ya**, dan peninjau manusia boleh membaca. Google meminta tidak mengirim info sensitif, rahasia, atau pribadi. [F] ([ketentuan](https://aistudio.google.com/docs/terms)) | Tidak disebut angkanya |
| Gemini berbayar | Tidak [F] | "Waktu terbatas" untuk deteksi penyalahgunaan; harinya tidak disebut [F] |
| OpenAI API | Tidak, kecuali pemilik akun setuju. Sebagian isi API bisa dipakai melatih pengklasifikasi keamanan. [F] ([data](https://developers.openai.com/api/docs/guides/your-data), [bantuan](https://help.openai.com/en/articles/5722486)) | Log penyalahgunaan sampai 30 hari [F] |
| Akun ChatGPT pribadi | **Bisa ya**, kecuali "Improve the model for everyone" dimatikan. [F] ([bantuan](https://help.openai.com/en/articles/5722486)) Apakah berlaku untuk pemakaian lewat aplikasi lain tidak dijelaskan; anggap berlaku. [I] | Tidak ditemukan khusus jalur ini |
| Anthropic API | Tidak secara bawaan [F] ([sumber](https://privacy.claude.com/en/articles/7996868)) | 30 hari; yang ditandai melanggar sampai 2 tahun [F] ([sumber](https://privacy.claude.com/en/articles/7996866)) |
| OpenRouter | OpenRouter tidak menyimpan prompt secara bawaan. Penyedia di belakangnya beda-beda; permintaan bisa dibatasi dengan `data_collection: "deny"` dan `zdr: true`. [F] ([data](https://openrouter.ai/docs/guides/privacy/data-collection), [pemilihan](https://openrouter.ai/docs/guides/routing/provider-selection)) | Ikut penyedia |
| Groq | Tidak; bawaannya tidak disimpan. [F] ([sumber](https://console.groq.com/docs/your-data)) | Sampai 30 hari bila ada gangguan atau penyalahgunaan [F] |

Kami tidak menemukan larangan khusus untuk screenshot keuangan milik sendiri. Yang relevan adalah larangan data pribadi di Gemini gratis. Bukti bayar memuat nama, nomor rekening, dan kadang nama orang lain, jadi termasuk data pribadi. [I]

## 4. Keluaran terstruktur dan akurasi

- Skema JSON didukung [OpenAI](https://developers.openai.com/api/docs/models/gpt-6-luna), [Gemini](https://aistudio.google.com/docs/structured-output), [Anthropic](https://platform.claude.com/docs/en/build-with-claude/structured-outputs), dan [Groq](https://console.groq.com/docs/structured-outputs). Di [OpenRouter](https://openrouter.ai/docs/guides/features/structured-outputs) tergantung model dan penyedianya. [F]
- Skema hanya menjamin bentuk, bukan kebenaran angka. Google menyatakan nilainya tetap harus divalidasi. [F]

**Tidak ada tolok ukur terbitan yang kami temukan untuk screenshot e-wallet atau bank Indonesia, untuk model mana pun di atas.** Bukti terdekat:

| Studi | Hasil | Kenapa belum cukup |
|---|---|---|
| [arXiv 2509.04469](https://arxiv.org/html/2509.04469v1), struk pindaian SROIE | Gemini 2.5 Flash-Lite 85,3%; Gemini 2.5 Pro 87,5%; GPT-5 mini 53,9%; GPT-5 nano 58,1% [F] | Model generasi lama, bukan struk Indonesia |
| [ReceiptBench, arXiv 2605.22413](https://arxiv.org/html/2605.22413v1) | Bagian non-Inggris: Gemini 3 Pro F1 0,683; GPT-5 0,644 [F] | Hanya 31 dari 10.656 struk berbahasa Indonesia |
| [CORD](https://github.com/clovaai/cord) | 1.000 struk Indonesia publik [F] | Ini data uji, bukan hasil. Berguna untuk pengujian kita |

ReceiptBench juga mencatat model, terutama Gemini, kadang mengubah angka supaya jumlahnya cocok. [F] Jadi aplikasi harus menyuruh model menyalin angka, bukan menghitung, lalu menampilkan hasilnya untuk dikonfirmasi. [I]

## 5. Cara orang biasa mendapat akses

| Jalur | Langkah kira-kira [I] | Isi saldo minimal | Pembayaran | Umur |
|---|---|---|---|---|
| Gemini gratis | 3: masuk Google, setuju ketentuan, salin key | – | – | 18+ [F] |
| Gemini berbayar | 6 | Biasanya $5 [F] ([sumber](https://aistudio.google.com/docs/billing)) | Indonesia: rupiah, kartu kredit/debit saja [F] ([sumber](https://docs.cloud.google.com/billing/docs/resources/currency)). Kartu prabayar dan debit yang wajib verifikasi dua langkah ditolak [F] ([sumber](https://docs.cloud.google.com/billing/docs/how-to/payment-methods)) | 18+ [F] |
| OpenAI API | 6 | $5 [F] ([sumber](https://help.openai.com/en/articles/8264644)) | Kartu; prabayar ditolak [F] ([sumber](https://help.openai.com/en/articles/7232916)). Isi ulang otomatis menyala sejak awal, harus dimatikan [F] | Di bawah umur perlu izin orang tua [F] |
| Anthropic API | 6 | $5 [F] ([sumber](https://support.claude.com/en/articles/8977456)) | Kartu kredit, USD [F] | Tidak kami catat |
| OpenRouter | 4: ketuk Sambungkan, daftar, isi saldo, setujui | $5, jadi $5,80 dengan biaya (±Rp107.000) [F] | Kartu, AliPay, atau kripto USDC [F] ([FAQ](https://openrouter.ai/docs/faq)) | 18+ [F] ([ketentuan](https://openrouter.ai/terms)) |
| Sign in with ChatGPT | 2: masuk ChatGPT, setujui | Tidak ada tambahan | Ikut akun ChatGPT; langganannya bisa dibayar GoPay [F] ([sumber](https://help.openai.com/en/articles/10421635)) | Ikut akun ChatGPT |

Kartu debit Indonesia umumnya memakai OTP, jadi aturan Google soal verifikasi dua langkah bisa menggugurkan banyak kartu. [I] Kartu bank mana yang lolos belum diuji.

### Alur "Sambungkan" tanpa menyalin key

**OpenRouter (PKCE).** Aplikasi membuka halaman persetujuan, pengguna menyetujui, aplikasi menerima key milik pengguna. Aplikasi bisa mengusulkan batas belanja, dan pengguna boleh mengubahnya. [F] ([sumber](https://openrouter.ai/docs/guides/overview/auth/oauth))

**Sign in with ChatGPT untuk aplikasi open source.**

- Meminta izin memakai jatah ChatGPT pengguna, tanpa rahasia klien dan tanpa API key. [F] ([ringkasan](https://developers.openai.com/siwc/token-sharing-open-source), [alur masuk](https://developers.openai.com/siwc/token-sharing-open-source/sign-in))
- OpenAI menyatakan alat open source yang didukung terbuka bagi semua pengguna ChatGPT; aplikasi komersial butuh paket Go ke atas. [F] ([bantuan](https://help.openai.com/en/articles/20001542)) Besar jatah untuk akun gratis tidak kami temukan.
- Gambar dan berkas didukung bila modelnya mendukung. Harus lewat Responses API dengan `store: false` dan `stream: true`. [F] ([batasan](https://developers.openai.com/siwc/token-sharing-open-source/preview-limitations)) Keluaran terstruktur tidak ada di daftar yang dilarang, jadi mungkin jalan. [I]
- Pengguna Go, Plus, dan Pro bisa memasang batas mingguan per aplikasi. [F]
- Risiko: contoh "host" di dokumen adalah laptop dan VM, bukan HP. Alurnya kembali lewat `127.0.0.1`, yang di Android harus diuji. [Halaman aplikasi seluler](https://developers.openai.com/siwc/native-mobile) memakai jalur lain dengan peninjauan. [F]

**Anthropic Linked billing.** Masih beta, butuh server pengembang, dan organisasi pengembang harus membayar Anthropic sendiri. [F] ([sumber](https://platform.claude.com/docs/en/manage-claude/oauth-apps/linked-billing)) Tidak cocok dengan rancangan tanpa server dan tanpa biaya. [I]

## 6. Ketentuan pemakaian

| Hal | Temuan |
|---|---|
| Untuk konsumen? | Ketentuan [Gemini](https://aistudio.google.com/docs/terms), [OpenAI](https://openai.com/policies/services-agreement/), dan [Anthropic](https://www.anthropic.com/legal/commercial-terms) ditujukan bagi bisnis/pengembang, bukan pemakaian konsumen. [F] Orang biasa yang membuat key sendiri berada di area abu-abu. [I] Di [OpenRouter](https://openrouter.ai/terms) kami tidak menemukan klausul serupa, tetapi ketentuan model di belakangnya tetap berlaku. [F] |
| Key sendiri di aplikasi HP | Tidak ada larangan tegas yang kami temukan untuk key milik pengguna sendiri. Peringatan [Google](https://aistudio.google.com/docs/api-key) dan [OpenAI](https://help.openai.com/en/articles/5112595) agar key tidak ditaruh di aplikasi seluler terutama menyasar key pengembang yang ikut terpasang. [I] |
| Berbagi dengan keluarga | OpenAI melarang berbagi key; Anthropic menyarankan tiap orang punya sendiri. [F] ([OpenAI](https://help.openai.com/en/articles/5112595), [Anthropic](https://support.claude.com/en/articles/9767949)) Di rancangan kita key tidak pernah keluar dari HP pemilik, hanya gambarnya yang masuk. Itu lebih aman, tetapi tidak ada ketentuan yang jelas-jelas mengizinkannya. [I] |
| Batas belanja | OpenRouter: per key, reset harian/mingguan/bulanan. [F] ([sumber](https://openrouter.ai/docs/api/reference/limits)) OpenAI: per key bila opsinya tersedia, juga per proyek. [F] ([sumber](https://help.openai.com/en/articles/9186755)) Gemini: per proyek, masih eksperimental. [F] ([sumber](https://aistudio.google.com/docs/billing)) Anthropic: per workspace. [F] ([sumber](https://platform.claude.com/docs/en/manage-claude/workspaces)) |

Aturan untuk aplikasi kita [I]: simpan key terenkripsi dengan Android Keystore, jangan masuk log, cadangan, atau ekspor, jangan pernah dikirim ke anggota, dan sediakan tombol putuskan.

## 7. Rekomendasi [I]

1. **Bawaan: OpenRouter lewat PKCE.** Alasannya: tanpa menyalin key, batas belanja per key bisa diusulkan aplikasi, dan satu akun membuka model dari beberapa penyedia. Pasang `data_collection: "deny"` dan `require_parameters: true`, dan pakai daftar model tetap. Kelemahannya: pengguna tetap butuh kartu dan ±Rp107.000 di awal, serta ada satu perantara tambahan yang melihat data.
2. **Pilihan kedua: key Gemini berbayar.** Kalau pengguna memasang key gratis, tampilkan peringatan jelas soal pelatihan dan peninjau manusia. Aplikasi mungkin tidak bisa mengenali sendiri key itu gratis atau berbayar.
3. **Uji lebih dulu: Sign in with ChatGPT.** Satu-satunya jalur yang kami temukan tanpa kartu tambahan dan tanpa key. Kalau lolos uji di Android dan jatahnya cukup, jadikan bawaan.
4. **Opsi generik kompatibel OpenAI: ya, tetapi di menu lanjutan.** OpenRouter, Gemini, Groq, dan OpenAI menerima format serupa, jadi satu klien bisa dipakai bersama. Jangan jadikan fitur utama, karena dukungan PDF dan skema berbeda-beda. Mengubah halaman PDF jadi gambar di HP menghindari perbedaan itu.
5. **Model bawaan ditentukan lewat uji, bukan harga.** Kandidat: `gpt-6-luna`, `claude-haiku-5-5`, `gemini-3.5-flash-lite`.

### Yang diuji pertama

1. Sign in with ChatGPT di HP Android: apakah alur `127.0.0.1` jalan, apakah akun gratis diterima, berapa jatahnya, apakah gambar dan skema JSON diterima.
2. Akurasi: 30–50 bukti yang disamarkan atau dibuat sendiri (GoPay, OVO, DANA, bank), ditambah sampel CORD, pada tiga model. Ukur nominal, tanggal, status, dan jumlah baris riwayat.
3. Kartu debit Indonesia di OpenRouter dan Google.
4. Alur kembali PKCE OpenRouter ke aplikasi Android.

## 8. Yang belum bisa dipastikan

- Akurasi semua model pada bukti bayar Indonesia.
- Angka jatah gratis Gemini, dan jatah akun ChatGPT gratis untuk aplikasi open source.
- Apakah aplikasi Android boleh memakai jalur open source Sign in with ChatGPT, dan aturan datanya untuk jalur itu.
- Faktor token gambar `gpt-6-luna`.
- Kartu Indonesia mana yang diterima tiap penyedia, serta pajak saat isi saldo.
- Ketersediaan resmi Groq di Indonesia.
- Status hukum pemakaian API oleh konsumen dan rumah tangga. Ini bacaan kami, bukan nasihat hukum.
- DeepSeek dan Mistral hanya dilihat sekilas. Tidak ada panggilan API atau pendaftaran akun yang dilakukan dalam riset ini.
