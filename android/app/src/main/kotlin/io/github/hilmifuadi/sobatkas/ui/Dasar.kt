@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.ui.text.ExperimentalTextApi::class)

package io.github.hilmifuadi.sobatkas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.hilmifuadi.sobatkas.R
import io.github.hilmifuadi.sobatkas.inti.rupiah

class Warna(val nama: String, u: Long, muda: Long, ink: Long, abu: Long, kertas: Long, alas: Long, isi: Long, tipis: Long, merah: Long, hijau: Long, val gelap: Boolean,
    garis: Long = ink, isiGaris: Long = ink, lipat: Long = muda, dalam: Long = 0xFF0B0E14, struk: Long = 0xFFFFFFFF) {
    val u = Color(u); val muda = Color(muda); val ink = Color(ink); val abu = Color(abu); val kertas = Color(kertas); val alas = Color(alas)
    val isi = Color(isi); val tipis = Color(tipis); val merah = Color(merah); val hijau = Color(hijau)
    /** Tema terang bergaris tebal; tema gelap membedakan lapisan dengan terangnya, jadi garisnya tipis dan samar. */
    val garis = Color(garis); val tebal = if (gelap) 1.dp else 2.dp
    val isiGaris = Color(isiGaris); val lipat = Color(lipat); val dalam = Color(dalam); val struk = Color(struk)
    /** Tombol utama dan pilihan aktif. */
    val aksi = if (gelap) this.u else this.ink; val diAksi = if (gelap) this.dalam else this.kertas
    /** Pita kabar dan tab aktif. */
    val pita = if (gelap) this.lipat else this.ink; val diPita = if (gelap) this.ink else this.kertas
    val pil = if (gelap) this.tipis else this.kertas; val lubang = if (gelap) this.alas else this.kertas
    /** Tangan dan kaki Soka. */
    val kontur = if (gelap) this.abu else this.ink
}
private fun terang(nama: String, u: Long, muda: Long) = Warna(nama, u, muda, 0xFF0B0E14, 0xFF565B66, 0xFFFFFFFF, muda, u, 0xFFCFD3DA, 0xFFB3001E, 0xFF0A6B3D, false)
private fun gelap(nama: String, u: Long, ink: Long, abu: Long, kertas: Long, alas: Long, isi: Long, tipis: Long, merah: Long, hijau: Long, garis: Long, isiGaris: Long, lipat: Long, dalam: Long, struk: Long) = Warna(nama, u, lipat, ink, abu, kertas, alas, isi, tipis, merah, hijau, true, garis, isiGaris, lipat, dalam, struk)
val WARNA = linkedMapOf(
    "kuning" to terang("Kuning", 0xFFFFD23F, 0xFFFFF3C4), "pink" to terang("Pink stabilo", 0xFFFF86BB, 0xFFFFE3EF), "toska" to terang("Toska", 0xFF3FD9C4, 0xFFD6F8F2),
    "baja" to gelap("Baja", 0xFF6CA6E8, 0xFFDDE3EA, 0xFF9DA7B3, 0xFF282E37, 0xFF1F242B, 0xFF2E4562, 0xFF353C47, 0xFFF2928C, 0xFF82C890, garis = 0xFF414955, isiGaris = 0xFF48658A, lipat = 0xFF37414E, dalam = 0xFF161A20, struk = 0xFFE4E8ED),
    "hutan" to gelap("Hutan", 0xFF5FCB86, 0xFFE1E6E1, 0xFF9FAAA1, 0xFF272C29, 0xFF1E2220, 0xFF2B4838, 0xFF333935, 0xFFF2928C, 0xFF7FD09B, garis = 0xFF3F4742, isiGaris = 0xFF466B55, lipat = 0xFF37403A, dalam = 0xFF141816, struk = 0xFFE5EAE4),
    "kopi" to gelap("Kopi", 0xFFD97757, 0xFFEEEBE2, 0xFFABA79C, 0xFF30302E, 0xFF262624, 0xFF57382C, 0xFF3E3D39, 0xFFF5A09A, 0xFFA3C78F, garis = 0xFF4B4945, isiGaris = 0xFF80523F, lipat = 0xFF46423C, dalam = 0xFF1A1918, struk = 0xFFEEEAE0))
val HITAM = Color(0xFF0B0E14)
val LocalW = staticCompositionLocalOf { WARNA.getValue("kuning") }
val w: Warna @Composable @ReadOnlyComposable get() = LocalW.current

private val HURUF = FontFamily(listOf(400, 500, 600, 800).map { Font(R.font.archivo, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it), FontVariation.width(100f))) })

@Composable fun Tema(nama: String, isi: @Composable () -> Unit) {
    val x = WARNA[nama] ?: WARNA.getValue("kuning")
    CompositionLocalProvider(LocalW provides x) { MaterialTheme(lightColorScheme(primary = x.aksi, onPrimary = x.diAksi, surface = x.kertas, onSurface = x.ink), content = isi) }
}

@Composable fun T(s: String, m: Modifier = Modifier, ukuran: TextUnit = 15.sp, tebal: Int = 400, warna: Color = w.ink, rata: TextAlign? = null, baris: Int = Int.MAX_VALUE) =
    Text(s, m, color = warna, fontSize = ukuran, fontWeight = FontWeight(tebal), fontFamily = HURUF, textAlign = rata, lineHeight = 1.35.em, maxLines = baris, overflow = TextOverflow.Ellipsis, letterSpacing = if (tebal == 800 && ukuran > 17.sp) (-0.02).em else 0.em)
@Composable fun Kecil(s: String, m: Modifier = Modifier, warna: Color = w.abu) = T(s, m, 13.sp, warna = warna)
@Composable fun Judul(s: String, m: Modifier = Modifier) = T(s, m.padding(top = 8.dp, bottom = 6.dp).semantics { heading() }, 16.sp, 800)
/** Angka besar yang mengecil sendiri supaya nominal miliaran tetap satu baris. */
@Composable fun Angka(n: Long, ukuran: Int = 44, warna: Color = w.ink, m: Modifier = Modifier) { val s = rupiah(n); val u = if (s.length <= 11) ukuran else (ukuran * 11 / s.length).coerceAtLeast(16)
    Text(s, m, color = warna, fontSize = u.sp, fontWeight = FontWeight(800), fontFamily = HURUF, letterSpacing = (-0.025).em, lineHeight = 1.1.em, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum")) }

@Composable fun Tombol(s: String, m: Modifier = Modifier, utama: Boolean = true, aktif: Boolean = true, klik: () -> Unit) {
    val r = RoundedCornerShape(8.dp)
    Box(m.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp).clip(r).background(if (!utama) Color.Transparent else if (aktif) w.aksi else w.tipis).border(w.tebal, if (!aktif) w.tipis else if (utama) w.aksi else w.garis, r).clickable(aktif, role = Role.Button, onClick = klik).padding(14.dp, 10.dp), Alignment.Center) { T(s, ukuran = 16.sp, tebal = 800, warna = if (!aktif) w.abu else if (utama) w.diAksi else w.ink, rata = TextAlign.Center) }
}
@Composable fun Pil(s: String, dipilih: Boolean = false, klik: () -> Unit) {
    val r = RoundedCornerShape(6.dp)
    Box(Modifier.heightIn(min = 44.dp).clip(r).background(if (dipilih) w.aksi else w.pil).border(w.tebal, if (dipilih) w.aksi else w.garis, r).clickable(role = Role.Button, onClick = klik).semantics { selected = dipilih }.padding(12.dp, 9.dp), Alignment.Center) { T(s, tebal = 600, warna = if (dipilih) w.diAksi else w.ink) }
}
@Composable fun Pilihan(m: Modifier = Modifier, isi: @Composable () -> Unit) = FlowRow(m.fillMaxWidth().padding(vertical = 6.dp), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { isi() }
@Composable fun Kartu(m: Modifier = Modifier, warna: Color = w.kertas, isi: @Composable ColumnScope.() -> Unit) = Column(m.fillMaxWidth().padding(bottom = 10.dp).background(warna, RoundedCornerShape(10.dp)).border(w.tebal, w.garis, RoundedCornerShape(10.dp)).padding(14.dp, 12.dp), content = isi)
@Composable fun Garis(warna: Color = w.tipis) = Box(Modifier.fillMaxWidth().height(1.dp).background(warna))

@Composable fun Baris(kiri: String, kanan: String = "", kecil: String = "", warnaKanan: Color = w.ink, seru: Boolean = false, klik: (() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().then(if (klik != null) Modifier.clickable(onClick = klik) else Modifier).heightIn(min = 48.dp).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { T(kiri, tebal = 500); if (kecil.isNotEmpty()) Kecil(kecil) }
        if (seru) Box(Modifier.size(22.dp).background(w.merah, CircleShape).clearAndSetSemantics { contentDescription = "Belum aktif" }, Alignment.Center) { T("!", ukuran = 14.sp, tebal = 800, warna = w.kertas) }
        if (kanan.isNotEmpty()) T(kanan, tebal = 600, warna = warnaKanan, rata = TextAlign.End, m = Modifier.widthIn(max = 190.dp))
    }
@Composable fun Saklar(s: String, kecil: String, nyala: Boolean, ubah: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { ubah(!nyala) }.padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) { T(s, tebal = 500); if (kecil.isNotEmpty()) Kecil(kecil) }
    Switch(nyala, null, colors = SwitchDefaults.colors(checkedThumbColor = w.diAksi, checkedTrackColor = w.aksi, uncheckedThumbColor = w.ink, uncheckedTrackColor = w.kertas, uncheckedBorderColor = w.ink))
}

@Composable fun Isian(label: String, nilai: String, ubah: (String) -> Unit, m: Modifier = Modifier, contoh: String = "", tipe: KeyboardType = KeyboardType.Text, huruf: KeyboardCapitalization = KeyboardCapitalization.Sentences, samar: Boolean = false, selesai: (() -> Unit)? = null) = Column(m.padding(vertical = 6.dp)) {
    if (label.isNotEmpty()) T(label, Modifier.padding(bottom = 4.dp), 14.sp, 600)
    BasicTextField(nilai, ubah, Modifier.fillMaxWidth().semantics { contentDescription = label.ifEmpty { contoh } }, textStyle = TextStyle(w.ink, 17.sp, fontFamily = HURUF, fontWeight = FontWeight(500)), cursorBrush = SolidColor(w.ink), singleLine = true, visualTransformation = if (samar) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(huruf, keyboardType = tipe, imeAction = if (selesai != null) ImeAction.Send else ImeAction.Done), keyboardActions = KeyboardActions(onSend = { selesai?.invoke() }),
        decorationBox = { f -> Bingkai { if (nilai.isEmpty()) T(contoh, ukuran = 17.sp, warna = w.abu); f() } })
}
@Composable private fun Bingkai(isi: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).background(w.lubang, RoundedCornerShape(8.dp)).border(w.tebal, w.garis, RoundedCornerShape(8.dp)).padding(14.dp, 12.dp), Alignment.CenterStart, content = isi)

/** Isian rupiah: titik ribuan muncul sendiri. */
@Composable fun IsianUang(label: String, nilai: Long?, ubah: (Long?) -> Unit, m: Modifier = Modifier) = Column(m.padding(vertical = 6.dp)) {
    if (label.isNotEmpty()) T(label, Modifier.padding(bottom = 4.dp), 14.sp, 600)
    val s = nilai?.let { rupiah(it) } ?: ""
    BasicTextField(TextFieldValue(s, TextRange(s.length)), { x -> ubah(x.text.filter(Char::isDigit).take(12).toLongOrNull()) }, Modifier.fillMaxWidth().semantics { contentDescription = label.ifEmpty { "Nominal" } }, textStyle = TextStyle(w.ink, 20.sp, fontFamily = HURUF, fontWeight = FontWeight(800)), cursorBrush = SolidColor(w.ink), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done), decorationBox = { f -> Bingkai { if (s.isEmpty()) T("Rp0", ukuran = 20.sp, tebal = 800, warna = w.abu); f() } })
}

@Composable fun Lembar(tutup: () -> Unit, ekspresi: String, judul: String, isi: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(tutup, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), containerColor = w.kertas, contentColor = w.ink, tonalElevation = 0.dp, scrimColor = HITAM.copy(alpha = .6f)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(18.dp, 0.dp, 18.dp, 22.dp)) {
            Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Soka(ekspresi, 56.dp); T(judul, Modifier.weight(1f).semantics { heading() }, 21.sp, 800) }
            isi()
        }
    }

@Composable fun Halaman(judul: String, kembali: () -> Unit, isi: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize().background(w.alas).systemBarsPadding().imePadding()) {
    Row(Modifier.fillMaxWidth().padding(4.dp, 4.dp, 16.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) { Ikon("kembali", "Kembali", kembali); T(judul, Modifier.semantics { heading() }, 20.sp, 800) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 32.dp), content = isi)
}

// ---------- Gambar
private val jalurSimpan = HashMap<String, Path>()
/** Menggambar jalur SVG dengan skala sendiri, supaya tebal garisnya tetap walau bentuknya melar. */
fun DrawScope.jalur(d: String, sx: Float, sy: Float = sx, isi: Color? = null, garis: Color? = null, tebal: Float = 2.5f, ujung: StrokeCap = StrokeCap.Round) {
    val p = Path().apply { addPath(jalurSimpan.getOrPut(d) { PathParser().parsePathString(d).toPath() }); transform(Matrix().apply { scale(sx, sy) }) }
    if (isi != null) drawPath(p, isi)
    if (garis != null) drawPath(p, garis, style = Stroke(tebal, cap = ujung, join = StrokeJoin.Round))
}
private val IKON = mapOf(
    "kembali" to "M15 5l-7 7 7 7", "setel" to "M4 7h9M19 7h1M4 17h1M11 17h9M13 7a3 3 0 1 0 6 0a3 3 0 1 0-6 0M5 17a3 3 0 1 0 6 0a3 3 0 1 0-6 0", "kamera" to "M3 7h4l2-3h6l2 3h4v13H3zM8 13a4 4 0 1 0 8 0a4 4 0 1 0-8 0",
    "kirim" to "M12 20V4M5 11l7-7 7 7", "amplop" to "M3 6h18v13H3zM3 7l9 7 9-7", "kalender" to "M4 6h16v14H4zM4 11h16M9 3v5M15 3v5", "tutup" to "M6 6l12 12M18 6L6 18", "galeri" to "M3 5h18v14H3zM3 16l5-5 4 4 3-3 6 5M15 9h.1", "kiri" to "M15 5l-7 7 7 7", "kanan" to "M9 5l7 7-7 7")
@Composable fun Gambar(nama: String, ukuran: Dp = 24.dp, warna: Color = w.ink) = Canvas(Modifier.size(ukuran)) { jalur(IKON.getValue(nama), size.width / 24, garis = warna, tebal = size.width / 24 * 2.3f) }
@Composable fun Ikon(nama: String, keterangan: String, klik: () -> Unit) = Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = klik).semantics { contentDescription = keterangan }, Alignment.Center) { Gambar(nama) }

private const val BADAN = "M30 14q0-8 8-8h52v102l-10-8-10 8-10-8-10 8-10-8-10 8z"
private val TANGAN = mapOf("biasa" to "M30 64q-14 6-12 20M90 64q14 6 12 20", "senang" to "M30 58q-16-4-14-24M90 58q16-4 14-24", "mikir" to "M30 64q-14 6-12 20M90 70q4 16-14 12", "kaget" to "M30 58L15 42M90 58l15-16", "tidur" to "M30 68q-10 8-8 20M90 68q10 8 8 20")
private fun lingkar(x: Int, y: Int, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"
private fun mata(x: Int, y: Int, t: Int) = "M$x ${y + 4.5f}a4.5 4.5 0 0 1 9 0v${t - 9}a4.5 4.5 0 0 1-9 0z"

fun DrawScope.mataSoka(e: String, s: Float) {
    val g = 4 * s
    when (e) {
        "senang" -> jalur("M40 50q7-12 14 0M66 50q7-12 14 0", s, garis = HITAM, tebal = g)
        "tidur" -> jalur("M40 46q7 8 14 0M66 46q7 8 14 0", s, garis = HITAM, tebal = g)
        "kaget" -> { for (x in listOf(47, 73)) jalur(lingkar(x, 45, 10f), s, isi = Color.White, garis = HITAM, tebal = 3.5f * s); jalur(lingkar(48, 46, 3.5f) + lingkar(72, 46, 3.5f), s, isi = HITAM) }
        "mikir" -> { jalur(mata(41, 38, 15) + mata(66, 38, 15), s, isi = HITAM); jalur("M39 32l12-3M65 27l13 4", s, garis = HITAM, tebal = g) }
        else -> jalur(mata(43, 36, 18) + mata(68, 36, 18), s, isi = HITAM)
    }
}
fun DrawScope.pipiSoka(s: Float, u: Color, x1: Int = 38, x2: Int = 82) = jalur(lingkar(x1, 60, 4.5f) + lingkar(x2, 60, 4.5f), s, isi = u)

@Composable fun Soka(e: String = "biasa", lebar: Dp = 58.dp, garis: Color = w.kontur) { val u = w.u; val struk = w.struk
    Canvas(Modifier.size(lebar, lebar * 1.083f)) { val s = size.width / 120; val g = 4 * s
        jalur("M48 104v18h-9M72 104v18h9", s, garis = garis, tebal = g); jalur(TANGAN[e] ?: TANGAN.getValue("biasa"), s, garis = garis, tebal = g)
        jalur(BADAN, s, isi = struk, garis = HITAM, tebal = g); jalur("M30 14q0-8 8-8h52v15H30z", s, isi = u, garis = HITAM, tebal = g)
        mataSoka(e, s); pipiSoka(s, u); jalur("M42 74h20M42 85h14M72 74h6M68 85h10", s, garis = Color(0xFF8B919B), tebal = g)
        if (e == "tidur") jalur("M97 22h9l-9 10h9M110 8h7l-7 8h7", s, garis = garis, tebal = 3 * s)
    }
}
val TEPI: BorderStroke @Composable get() = BorderStroke(w.tebal, w.garis)
