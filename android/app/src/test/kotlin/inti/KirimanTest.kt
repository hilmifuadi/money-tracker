package io.github.hilmifuadi.sobatkas.inti

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.time.OffsetDateTime

class KirimanTest {
    private val waktu = 1_798_170_060_000L
    private val b = Buku(mapOf("bca" to Akun("BCA", 0), "gopay" to Akun("GoPay", 0), "makan" to Kategori("Makan"), "rumah" to Kategori("Rumah")).mapValues { (id, i) -> Rekam(id, i, 1, "pemilik") })
    private fun kirim(t: Transaksi, hapus: Long? = null, siapa: (String) -> String? = { "Rani" }) = JSON.parseToJsonElement(badanKirim(b, listOf(Kejadian("t1", waktu + 5, Rekam("t1", t, waktu, "pemilik", hapus))), waktu + 9, siapa)).jsonObject
    private fun JsonObject.kejadian() = getValue("events").jsonArray.single().jsonObject
    private fun tx(t: Transaksi) = kirim(t).kejadian().getValue("tx").jsonObject
    private val keluar = Transaksi(Jenis.KELUAR, 25_000, waktu, "Warung Bu Tini", "gopay", bagian = listOf(Bagian("makan", 25_000)), siapa = "pemilik")

    @Test fun isiPengeluaran() {
        val x = kirim(keluar); val k = x.kejadian(); val t = k.getValue("tx").jsonObject
        assertEquals(setOf("schema", "sent_at", "events"), x.keys); assertEquals("sobatkas.tx.v1", x["schema"]!!.jsonPrimitive.content)
        assertEquals("upsert", k["op"]!!.jsonPrimitive.content); assertEquals(waktu + 5, OffsetDateTime.parse(k["updated_at"]!!.jsonPrimitive.content).toInstant().toEpochMilli())
        assertEquals(setOf("occurred_at", "type", "amount", "currency", "account", "to_account", "category", "merchant", "note", "recorded_by"), t.keys)
        assertEquals("25000", t["amount"].toString()); assertEquals(JsonNull, t["to_account"]); assertEquals("\"\"", t["note"].toString())
        assertEquals(listOf("expense", "IDR", "GoPay", "Makan", "Warung Bu Tini", "Rani"), listOf("type", "currency", "account", "category", "merchant", "recorded_by").map { t[it]!!.jsonPrimitive.content })
        val z = OffsetDateTime.parse(t["occurred_at"]!!.jsonPrimitive.content); assertEquals(waktu, z.toInstant().toEpochMilli()); assertEquals(ZONA.rules.getOffset(z.toInstant()), z.offset)
        assertEquals(JsonNull, kirim(keluar) { null }.kejadian().getValue("tx").jsonObject["recorded_by"])
    }

    @Test fun jenisLain() {
        val p = tx(Transaksi(Jenis.PINDAH, 100_000, waktu, "Top up", "bca", "gopay")); assertEquals(listOf("transfer", "BCA", "GoPay", ""), listOf("type", "account", "to_account", "category").map { p[it]!!.jsonPrimitive.content })
        val k = tx(keluar.copy(jenis = Jenis.KEMBALI)); assertEquals("income", k["type"]!!.jsonPrimitive.content); assertEquals("Uang kembali", k["note"]!!.jsonPrimitive.content)
        val d = tx(keluar.copy(bagian = listOf(Bagian("makan", 5_000), Bagian("rumah", 20_000)))); assertEquals("Rumah", d["category"]!!.jsonPrimitive.content); assertEquals("Rincian: Makan Rp5.000, Rumah Rp20.000", d["note"]!!.jsonPrimitive.content)
    }

    @Test fun hapusDanUji() {
        assertEquals(setOf("id", "op", "updated_at"), kirim(keluar, hapus = waktu).kejadian().keys); assertEquals("delete", kirim(keluar, hapus = waktu).kejadian()["op"]!!.jsonPrimitive.content)
        assertEquals("delete", kirim(keluar.copy(tanya = Tanya.AKUN)).kejadian()["op"]!!.jsonPrimitive.content)
        assertTrue(badanKirim(b, emptyList(), waktu) { null }.endsWith("\"events\":[]}"))
    }

    @Test fun jawaban() {
        assertEquals(listOf(Tindak.BERES, Tindak.TOKEN, Tindak.TOKEN, Tindak.BELAH, Tindak.BELAH, Tindak.NANTI, Tindak.NANTI, Tindak.NANTI), listOf(200, 401, 403, 400, 413, 429, 500, 302).map(::tindakKirim))
        val s = listOf("created", "updated", "linked", "deleted", "unlinked", "absent", "superseded").map { """{"id":"$it","status":"$it"}""" }
        val h = bacaJawaban("""{"ok":true,"results":[${s.joinToString()},{"id":"x","status":"invalid","error":"nominal"},{"id":"y","status":"entah"}]}""")!!
        assertEquals(8, h.size); assertEquals("nominal", h["x"]); assertTrue(h.filterKeys { it != "x" }.values.all { it.isEmpty() })
        assertEquals(emptyMap<String, String>(), bacaJawaban("""{"ok":true,"results":[]}""")); assertNull(bacaJawaban("<html>login</html>")); assertNull(bacaJawaban("""{"ok":false}"""))
    }

    @Test fun jeda() { assertEquals(60_000L, jedaKirim(0)); assertEquals(120_000L, jedaKirim(1)); assertEquals(6 * 3_600_000L, jedaKirim(9)); assertEquals(6 * 3_600_000L, jedaKirim(500)) }
}
