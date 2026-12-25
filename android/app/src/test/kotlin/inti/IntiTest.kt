package io.github.hilmifuadi.sobatkas.inti

import io.github.hilmifuadi.sobatkas.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class IntiTest {
    private fun ms(s: String) = LocalDate.parse(s).atTime(12, 0).atZone(ZONA).toInstant().toEpochMilli()
    private val kini = ms("2026-12-24")
    private fun buku(vararg x: Pair<String, Isi>, rencana: Rencana = Rencana()): Buku {
        val m = LinkedHashMap<String, Isi>()
        KATEGORI_AWAL.forEachIndexed { i, n -> m[idKategori(n)] = Kategori(n, i) }
        m["bca"] = Akun("BCA", 1_000_000, 0, "1234"); m["gopay"] = Akun("GoPay", 100_000, 1); m["tunai"] = Akun("Tunai", 200_000, 2)
        m["info"] = Info("Uji", "Rani", ms("2026-01-01")); m["rencana"] = rencana; m.putAll(x)
        return Buku(m.mapValues { (id, i) -> Rekam(id, i, 1, "pemilik") })
    }
    private fun keluar(n: Long, kat: String = "Makan", tgl: String = "2026-12-24", nama: String = "Kopi", akun: String = "tunai") =
        Transaksi(Jenis.KELUAR, n, ms(tgl), nama, akun, bagian = listOf(Bagian(idKategori(kat), n)))

    @Test fun saldo() {
        val b = buku("1" to keluar(50_000), "2" to Transaksi(Jenis.PINDAH, 100_000, kini, "Top up", "bca", "gopay"), "3" to keluar(10_000).copy(tanya = Tanya.AKUN), "4" to keluar(99_000).copy(lama = true),
            "5" to Transaksi(Jenis.KEMBALI, 20_000, kini, "Refund", "tunai", bagian = listOf(Bagian(idKategori("Makan"), 20_000))), rencana = Rencana(tabungan = 300_000))
        assertEquals(170_000L, b.saldo["tunai"]); assertEquals(900_000L, b.saldo["bca"]); assertEquals(200_000L, b.saldo["gopay"])
        assertEquals(970_000L, b.uangBebas); assertEquals(1, b.tanya.size)
        assertEquals(129_000L, b.belanja(b.periode(LocalDate.parse("2026-12-24")))[idKategori("Makan")])
    }

    @Test fun periodeMengikutiTanggalPilihan() {
        val b = buku(rencana = Rencana(mulai = 25))
        assertEquals(Periode(LocalDate.parse("2026-11-25"), LocalDate.parse("2026-12-24")), b.periode(LocalDate.parse("2026-12-24")))
        assertEquals(LocalDate.parse("2026-02-28"), buku(rencana = Rencana(mulai = 31)).periode(LocalDate.parse("2026-03-05")).awal)
        val g = buku(rencana = Rencana(mulai = 25, mulaiLama = 1, berlaku = LocalDate.parse("2027-01-01").toEpochDay()))
        assertEquals(LocalDate.parse("2026-12-31"), g.periode(LocalDate.parse("2026-12-26")).akhir)
        assertEquals(Periode(LocalDate.parse("2027-01-01"), LocalDate.parse("2027-01-24")), g.periode(LocalDate.parse("2027-01-10")))
    }

    @Test fun amanDipakai() {
        val b = buku("1" to keluar(97_000), "2" to keluar(3_000_000, "Rumah", "2026-12-02"), "t" to Tagihan("Air", 96_000, idKategori("Rumah"), "bca", jatuh = LocalDate.parse("2026-12-26").toEpochDay()), rencana = Rencana(total = 4_800_000))
        val a = b.aman(LocalDate.parse("2026-12-24"))!!
        assertEquals(8, a.hari); assertEquals(1_800_000L, a.sisaPagi); assertEquals((1_800_000L - 96_000) / 8 / 500 * 500 - 97_000, a.aman)
        assertNull(buku().aman(LocalDate.parse("2026-12-24")))
        assertEquals(0L, buku("1" to keluar(5_000_000), rencana = Rencana(total = 1_000)).aman(LocalDate.parse("2026-12-24"))!!.aman)
    }

    @Test fun sisaDibagi() {
        val r = Rencana(total = 1_000_000, jatah = mapOf(idKategori("Makan") to 500_000L, idKategori("Belanja") to 200_000L))
        val b = buku("1" to keluar(100_000, tgl = "2026-11-10"), "2" to keluar(300_000, "Belanja", "2026-11-11"), rencana = r)
        assertEquals(300_000L, b.sisaBagi(LocalDate.parse("2026-12-24"))!!.second)
        assertNull(buku("1" to keluar(1), rencana = r.copy(selesai = setOf(LocalDate.parse("2026-11-01").toEpochDay()))).sisaBagi(LocalDate.parse("2026-12-24")))
    }

    @Test fun nominal() {
        mapOf("kopi 20 ribu" to 20_000L, "1,5 jt" to 1_500_000L, "Rp1.250.000" to 1_250_000L, "20rb" to 20_000L, "5k" to 5_000L, "Rp 7.500" to 7_500L, "500" to 500L).forEach { (s, n) -> assertEquals(s, n, bacaNominal(s)) }
        assertNull(bacaNominal("kopi")); assertEquals("Rp1.250.000", rupiah(1_250_000)); assertEquals("-Rp500", rupiah(-500))
    }

    @Test fun kalimat() {
        val b = buku("toko:warung bu tini" to Toko(idKategori("Belanja")))
        val x = bacaKalimat(b, "kopi 20 ribu tunai, parkir 5 ribu dan bensin 1,5 jt bca", kini, "p")!!
        assertEquals(listOf(20_000L, 5_000L, 1_500_000L), x.map { it.nominal }); assertEquals(listOf("tunai", "tunai", "bca"), x.map { it.akun })
        assertEquals(listOf("Kopi", "Parkir", "Bensin"), x.map { it.nama }); assertEquals(idKategori("Transportasi"), x[1].bagian[0].kategori)
        assertEquals(idKategori("Belanja"), bacaKalimat(b, "Warung Bu Tini 9rb", kini, "p")!![0].bagian[0].kategori)
        val p = bacaKalimat(b, "topup 100rb dari BCA ke GoPay", kini, "p")!![0]
        assertEquals(Jenis.PINDAH, p.jenis); assertEquals("bca", p.akun); assertEquals("gopay", p.ke)
        assertEquals(Jenis.MASUK, bacaKalimat(b, "gaji 7,5 jt bca", kini, "p")!![0].jenis)
        for (s in listOf("berapa makan bulan ini", "kopi", "ubah kopi jadi 20rb", "kopi 20rb kemarin", "2 kopi 20rb", "mau beli sepatu 500 ribu", "belanja 7 hari terakhir", "sisa makan sampai tgl 25")) assertNull(s, bacaKalimat(b, s, kini, "p"))
    }

    private fun baca(b: Buku, vararg x: BacaanTx) = periksa(b, Bacaan(x.toList()), kini, "p")
    private val dasar = BacaanTx("keluar", total = 23_500, nama = "Kopi Contoh", akun = "GoPay", kategori = "Makan")

    @Test fun bacaanJelas() {
        val h = baca(buku(), dasar.copy(biaya_admin = 1_000))
        assertEquals(2, h.catat.size); assertNull(h.catat[0].tanya); assertEquals("gopay", h.catat[0].akun); assertEquals(KAT_ADMIN, h.catat[1].bagian[0].kategori)
        assertEquals("bca", baca(buku(), dasar.copy(akun = "", empat_angka = "xxxx1234")).catat[0].akun)
    }

    @Test fun bacaanBertanya() {
        val b = buku()
        assertEquals(Tanya.AKUN, baca(b, dasar.copy(akun = "Dana")).catat[0].tanya)
        assertEquals(Tanya.NOMINAL, baca(b, dasar.copy(total = 0)).catat[0].tanya)
        assertEquals(Tanya.JENIS, baca(b, dasar.copy(jenis = "entah")).catat[0].tanya)
        assertEquals(Tanya.BESAR, baca(b, dasar.copy(total = 2_000_000)).catat[0].tanya)
        val k = buku("1" to keluar(200_000)); assertNull(baca(k, dasar.copy(total = 550_000)).catat[0].tanya); assertEquals(Tanya.BESAR, baca(k, dasar.copy(total = 650_000)).catat[0].tanya)
        assertEquals(1, baca(b, dasar.copy(status = "gagal")).ditolak.size)
        assertEquals(kini, baca(b, dasar.copy(waktu = "2031-01-01T00:00")).catat[0].waktu)
    }

    @Test fun bacaanKembar() {
        val b = buku("1" to keluar(23_500, akun = "gopay").copy(ref = "ABC123"))
        assertEquals(listOf("1"), baca(b, dasar.copy(ref = "ABC123")).sudahAda); assertEquals(0, baca(b, dasar.copy(ref = "ABC123")).catat.size)
        assertEquals(Tanya.KEMBAR, baca(b, dasar).catat[0].tanya); assertNull(baca(b, dasar.copy(ref = "LAIN99")).catat[0].tanya)
    }

    @Test fun strukDipecah() {
        val b = buku(); val brg = listOf(Barang("Beras", 70_000, "Makan"), Barang("Sabun", 30_001, "Belanja"))
        fun p(total: Long, pajak: Long = 0, diskon: Long = 0) = pecah(b, dasar.copy(barang = brg, pajak_ongkir = pajak, diskon = diskon), "Swalayan", total)
        for (h in listOf(p(100_001), p(111_001, 11_000), p(90_000, diskon = 10_001), p(80_000))) { assertEquals(2, h.size) }
        assertEquals(111_001L, p(111_001, 11_000).sumOf { it.nominal })
        val kurang = p(120_000); assertEquals(19_999L, kurang.first { it.kategori == BELUM }.nominal); assertEquals(120_000L, kurang.sumOf { it.nominal })
        assertEquals(80_000L, p(80_000).sumOf { it.nominal })
    }

    @Test fun tagihan() {
        val t = Tagihan("Internet rumah", 275_000, KAT_LAIN, "bca", jatuh = LocalDate.parse("2026-01-31").toEpochDay())
        assertEquals("2026-02-28", LocalDate.ofEpochDay(t.berikut().jatuh).toString()); assertEquals("2026-03-31", LocalDate.ofEpochDay(t.berikut().berikut().jatuh).toString())
        val b = buku("t" to t.copy(jatuh = LocalDate.parse("2026-12-26").toEpochDay()))
        assertEquals("t", b.cocokTagihan(keluar(280_000, nama = "Internet"))?.id); assertNull(b.cocokTagihan(keluar(500_000, nama = "Internet")))
        val c = buku("a" to keluar(55_000, tgl = "2026-10-05", nama = "Musik"), "b" to keluar(55_000, tgl = "2026-11-05", nama = "Musik"), "c" to keluar(55_000, tgl = "2026-12-05", nama = "Musik"))
        assertEquals("Musik", c.calonTagihan()?.isi?.nama)
    }

    @Test fun csv() {
        val b = buku("1" to keluar(5_000).copy(nama = "=HYPERLINK(\"x\");a"))
        val teks = tulisCsv(b, LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-31")) { "Rani" }
        val r = bacaCsv(teks); assertEquals(2, r.size); assertEquals("'=HYPERLINK(\"x\");a", r[1][3])
        val isi = bacaCsv("Date,Amount,Note,Category\n2025-01-02,\"-1,500.00\",Kopi,Food\n2025-01-02,\"-1,500.00\",Kopi,Food\n2027-01-01,5,x,y\nrusak,,,\n")
        val k = tebakKolom(isi[0])
        val h = impor(buku(), isi.drop(1), k, mapOf("Food" to idKategori("Makan")), "tunai", LocalDate.parse("2026-12-01"), "p", 5, "b")
        assertEquals(2, h.rekam.size); assertEquals(1, h.lewatBaru); assertEquals(1, h.lewatRusak); assertEquals(1500L, (h.rekam[0].isi as Transaksi).nominal)
        val lagi = impor(Buku(buku().rekam + h.rekam.associateBy { it.id }), isi.drop(1), k, emptyMap(), "tunai", LocalDate.parse("2026-12-01"), "p", 6, "c")
        assertEquals(2, lagi.sudahAda); assertEquals(1_500_000L, nominalCsv("1.500.000,00"))
    }

    @Test fun gabungBentrok() {
        val a = Rekam("1", keluar(1), 10, "a"); val ubah = a.copy(isi = keluar(2), ubah = 20); val hapus = a.copy(ubah = 30, hapus = 30)
        assertEquals(ubah, gabung(a, ubah, 10)); assertEquals("hapus kalah dari ubah", ubah, gabung(ubah, hapus, 10)); assertEquals(ubah, gabung(hapus, ubah, 10))
        assertEquals(hapus, gabung(ubah, hapus, 20)); assertEquals(ubah, gabung(ubah, a.copy(ubah = 15), 10))
    }

    @Test fun sandi() {
        val kode = kodeBaru(); val f = kunciDenganKode(kode, "halo".toByteArray())
        assertEquals("halo", String(bukaDenganKode(kode.lowercase().replace("-", " "), f)!!)); assertNull(bukaDenganKode(kodeBaru(), f))
        val a = KunciHp.baru(); val p = KunciHp.baru(); val g = acak(32)
        val sa = Saluran.buat(a, p.umum, g, false); val sp = Saluran.buat(p, a.umum, g, true)
        val m = sa.tutup("rahasia"); assertEquals("rahasia", sp.buka(m)); assertTrue(runCatching { sp.buka(m) }.isFailure)
    }

    @Test fun yangMenungguDibaca() {
        fun a(status: String, jenis: String = GAMBAR, asal: String = "") = Antre("x", jenis, "", 0, asal, status, 0, 0, "")
        fun pemilik(vararg l: Antre) = kalimatAntre(l.toList(), "", Sambungan.MATI)
        assertNull(pemilik()); assertNull("milik HP lain tidak ikut", pemilik(a("antre", asal = "org:x"), a("selesai"), a("batal")))
        assertEquals("1 gambar sedang kubaca. Belum dihitung ke saldo.", pemilik(a("antre")))
        assertEquals("2 gambar menunggu kunci AI. Belum dihitung ke saldo.", pemilik(a("antre"), a("kunci")))
        assertEquals("2 gambar atau kalimat menunggu internet. Belum dihitung ke saldo.", pemilik(a("offline"), a("offline", KALIMAT)))
        fun anggota(s: Sambungan, status: String = "antre") = kalimatAntre(listOf(a(status)), "Rani", s)
        assertEquals("1 gambar menunggu HP Rani tersambung. Belum dihitung ke saldo.", anggota(Sambungan.PEMILIK_MATI))
        assertEquals("1 gambar menunggu sambungan ke HP Rani. Belum dihitung ke saldo.", anggota(Sambungan.MENYAMBUNG))
        assertEquals("1 gambar sedang dibaca lewat HP Rani. Belum dihitung ke saldo.", anggota(Sambungan.TERSAMBUNG))
        assertEquals("1 gambar menunggu AI di HP Rani. Belum dihitung ke saldo.", anggota(Sambungan.TERSAMBUNG, "menunggu"))
    }

    @Test fun jedaMenyambung() {
        assertEquals(listOf(4_000L, 8_000L, 16_000L, 240_000L, 240_000L), listOf(0, 1, 2, 6, 99).map { jedaUlang(it, false) })
        assertEquals(listOf(4_000L, 8_000L, 15_000L, 15_000L), listOf(0, 1, 2, 99).map { jedaUlang(it, true) })
    }

    @Test fun tanya() {
        val b = buku("1" to keluar(50_000), "2" to keluar(30_000, tgl = "2026-12-21"), "3" to keluar(20_000, tgl = "2026-11-20"), "4" to keluar(70_000, "Belanja"), rencana = Rencana(jatah = mapOf(idKategori("Makan") to 100_000L)))
        val hari = LocalDate.parse("2026-12-24"); fun j(s: String) = bacaPertanyaan(b, s, hari)?.let { jawab(b, it, hari) }
        assertEquals("21 Des sampai 24 Des, belanja Makan Rp80.000.", j("berapa makan minggu ini?"))
        assertEquals("Hari ini, belanja Rp120.000.", j("total belanja hari ini"))
        assertEquals("Jatah Makan sisa Rp20.000 dari Rp100.000.", j("sisa jatah makan berapa"))
        assertEquals("Saldo BCA Rp1.000.000.", j("saldo bca berapa?"))
        assertNull(j("kopi 20 ribu")); assertNull(j("apa kabar?"))
    }

    @Test fun jatahPerHari() {
        val makan = idKategori("Makan"); val hari = LocalDate.parse("2026-12-16")
        fun b(kini: Long = 0, mulai: Int = 1) = buku("1" to keluar(400_000, tgl = "2026-12-02"), "2" to keluar(kini, tgl = "2026-12-16"), "3" to keluar(90_000, "Belanja", "2026-12-16"), "t" to Tagihan("Katering", 100_000, makan, "bca", jatuh = LocalDate.parse("2026-12-28").toEpochDay()),
            "l" to Tagihan("Listrik", 300_000, idKategori("Rumah"), "bca", jatuh = LocalDate.parse("2026-12-20").toEpochDay()), rencana = Rencana(jatah = mapOf(makan to 1_100_000L), mulai = mulai))
        fun j(s: String, x: Buku = b(), h: LocalDate = hari) = bacaPertanyaan(x, s, h)?.let { jawab(x, it, h) }
        // Kalimat yang dulu dijawab dengan belanja makan hari ini.
        assertEquals("Jatah Makan bisa dipakai Rp60.000 per hari sampai 25 Des, 10 hari termasuk hari ini. Sudah kusisihkan Rp100.000 untuk tagihan.", j("berapa uang makan per hari yg bisa digunakan sampai tgl 25"))
        assertEquals("Jatah Makan bisa dipakai Rp60.000 per hari sampai 25 Des, 10 hari termasuk hari ini. Hari ini sudah terpakai Rp20.000, sisa Rp40.000. Sudah kusisihkan Rp100.000 untuk tagihan.", j("berapa uang makan per hari yg bisa digunakan sampai tgl 25", b(20_000)))
        assertEquals("sama dengan layar utama", b(20_000).aman(hari)!!.aman, b(20_000).aman(hari, null, LocalDate.parse("2026-12-31"))!!.aman)
        // Pada tanggal 25 itu sendiri tinggal hari ini; sehari sesudahnya berarti tanggal 25 bulan depan, dipotong di akhir periode.
        assertEquals(LocalDate.parse("2026-12-25"), bacaPertanyaan(b(), "uang makan per hari sampai tanggal 25?", LocalDate.parse("2026-12-25"))!!.sampai)
        assertTrue(j("uang makan per hari sampai tanggal 25?", h = LocalDate.parse("2026-12-26"))!!.contains("Periode anggaranmu selesai 31 Des, jadi kuhitung sampai situ."))
        assertEquals("Hiburan belum punya jatah, jadi belum bisa kubagi per hari. Isi dulu jatahnya di Anggaran.", j("hiburan per hari berapa"))
        assertEquals("per_hari", bacaPertanyaan(b(), "sisa makan hari ini berapa", hari)!!.ukuran)
        assertEquals("Tanggal 1 Des sudah lewat. Mau dihitung sampai tanggal berapa?", jawab(b(), Pertanyaan("per_hari", makan, sampai = LocalDate.parse("2026-12-01")), hari))
    }

    @Test fun jawabanCepatTidakMenebak() {
        val hari = LocalDate.parse("2026-12-24")
        val b = buku("1" to keluar(50_000), "2" to keluar(30_000, tgl = "2026-12-10", nama = "Superindo", akun = "bca"), "3" to keluar(20_000, tgl = "2026-12-01"), "4" to Transaksi(Jenis.MASUK, 7_000_000, ms("2026-12-05"), "Gaji", "bca"),
            "a" to Tagihan("Listrik", 300_000, idKategori("Rumah"), "bca", jatuh = LocalDate.parse("2026-12-26").toEpochDay()), "i" to Tagihan("Internet", 200_000, idKategori("Pulsa & internet"), "bca", jatuh = LocalDate.parse("2026-12-28").toEpochDay()))
        fun j(s: String) = bacaPertanyaan(b, s, hari)?.let { jawab(b, it, hari) }
        for (s in listOf("kenapa makan bulan ini boros?", "rata-rata makan per hari berapa", "berapa makan setelah gajian", "berapa makan dan transport", "berapa makan dibanding bulan lalu", "saldo tanggal 10 berapa", "berapa pemasukan makan", "berapa makan per hari minggu lalu", "berapa makan tanggal 40", "kalau transport?")) assertNull(s, j(s))
        assertEquals("10 Des, belanja Makan Rp30.000.", j("berapa makan tanggal 10?"))
        assertEquals("1 Des sampai 10 Des, belanja Rp50.000.", j("total pengeluaran tgl 1 sampai 10"))
        assertEquals("Periode ini, belanja superindo Rp30.000.", j("brp superindo bln ini"))
        assertEquals("Periode ini, belanja pakai BCA Rp30.000.", j("berapa belanja bca"))
        assertEquals("Periode ini, belanja 3 kali.", j("berapa kali aku jajan?"))
        assertEquals("Periode ini, uang masuk gaji Rp7.000.000.", j("berapa gajiku bulan ini"))
        assertEquals("Periode ini, belanja Transportasi Rp0.", j("ongkos bulan ini berapa"))
        assertEquals("Total saldomu ${rupiah(b.totalSaldo)}.", j("sisa uangku berapa"))
        assertEquals("Tagihan sampai 31 Des ada 2, total Rp500.000. Paling dekat Listrik, Rp300.000, 26 Des.", j("total tagihan bulan ini?"))
        assertEquals("Tagihan sampai 31 Des cuma Listrik, Rp300.000, 26 Des.", j("tagihan listrik berapa"))
        assertTrue(jawab(b, Pertanyaan(""), hari).startsWith("Yang itu aku belum bisa hitung."))
        assertTrue(jawab(b, Pertanyaan("saldo", sampai = LocalDate.parse("2026-11-10")), hari).startsWith("Yang lampau belum bisa kuhitung."))
    }

    @Test fun ingatanHanyaPertanyaanSendiri() {
        fun x(id: Long, teks: String, menit: Long, soka: Boolean = false, siapa: String = "p") = Bincang(id, siapa, teks, soka, menit * 60_000)
        val l = listOf(x(1, "berapa hiburan?", 1), x(2, "berapa makan minggu ini", 40), x(3, "Makan Rp80.000.", 40, true), x(4, "kopi 20 ribu", 41), x(5, "saldo bca?", 42, siapa = "lain"), x(6, "kalau transport?", 45), x(7, "berapa saldo", 46))
        assertEquals(listOf("berapa makan minggu ini"), ingatan(l, "p", "kalau transport?"))
        assertEquals(emptyList<String>(), ingatan(l, "p", "tidak ada"))
    }
}
