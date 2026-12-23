package com.noorquran.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.noorquran.app.data.Ayah
import java.io.File
import java.io.FileOutputStream

/**
 * Surah reader (ayah-by-ayah list). The Mushaf page view lives in
 * ui/mushaf/MushafScreen.kt; this list remains for study/memorization.
 */
@Composable
fun SurahReaderScreen(vm: AppViewModel, surahNumber: Int, startAyah: Int) {
    val data = vm.mushafData
    val surah = vm.surahs.firstOrNull { it.number == surahNumber } ?: return
    val ayahs = remember(surahNumber, data) {
        data?.ayahsOfSurah(surahNumber) ?: emptyList()
    }
    val listState = rememberLazyListState()
    val player by vm.player.collectAsState()
    LaunchedEffect(surahNumber, startAyah) {
        val index = ayahs.indexOfFirst { it.ayah == startAyah }
        if (index > 0) listState.scrollToItem(index + 1)
        data?.ayah(surahNumber, startAyah)?.let {
            vm.saveLastRead(it.surah, it.ayah, data.pageOfAyah(it.surah, it.ayah))
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "سورة ${surah.nameAr}", onBack = { vm.back() },
            subtitle = "${surah.revelationAr ?: ""} • " +
                "${arabicDigits(surah.ayahCount)} آية • " +
                "صفحة ${arabicDigits(data?.pageOfSurah(surahNumber) ?: surah.startPage)}"
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val reciter = vm.lastReciter()
                    vm.playReciter(reciter, surahNumber, vm.qualityFor(reciter)) {
                        vm.showToast(it)
                    }
                },
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("تشغيل السورة")
            }
            OutlinedButton(
                onClick = {
                    val page = data?.pageOfSurah(surahNumber) ?: surah.startPage
                    vm.navigate(Screen.Mushaf(page, surahNumber, 1))
                },
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("في المصحف")
            }
        }
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item { SurahHeaderCard(surah, vm.basmala, vm.fontSizeSp) }
            items(ayahs) { ayah ->
                AyahRow(
                    ayah, vm.fontSizeSp,
                    highlighted = player.currentRef == ayah.ref
                ) { vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah)) }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun AyahDetailScreen(vm: AppViewModel, surahNumber: Int, ayahNumber: Int) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val data = vm.mushafData
    val ayah = data?.ayah(surahNumber, ayahNumber)
    val packages by vm.audioPackages.collectAsState()
    val bookmarks by vm.bookmarks.collectAsState()
    if (ayah == null) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("الآية", onBack = { vm.back() })
            EmptyState("غير موجودة", "لم يتم العثور على هذه الآية.")
        }
        return
    }
    val surah = vm.surahs.firstOrNull { it.number == surahNumber }
    val page = data.pageOfAyah(surahNumber, ayahNumber)
    val tafsir by produceState<String?>(initialValue = null, surahNumber, ayahNumber) {
        value = vm.tafsir(surahNumber, ayahNumber)
    }
    val isBookmark = bookmarks.any {
        it.surah == surahNumber && it.ayah == ayahNumber && it.kind == "bookmark"
    }
    val isFavorite = bookmarks.any {
        it.surah == surahNumber && it.ayah == ayahNumber && it.kind == "favorite"
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "سورة ${surah?.nameAr ?: ""} — الآية ${arabicDigits(ayahNumber)}",
                onBack = { vm.back() },
                subtitle = "صفحة ${arabicDigits(page)} • الجزء ${arabicDigits(ayah.juz)}" +
                    if (ayah.sajda) " • آية سجدة" else ""
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (ayahNumber == 1 && surahNumber != 1 && surahNumber != 9) {
                        Text(
                            vm.basmala, fontFamily = AmiriQuranFamily,
                            fontSize = vm.fontSizeSp.sp, textAlign = TextAlign.Center,
                            lineHeight = (vm.fontSizeSp * 1.9f).sp
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        ayah.textUthmani, fontFamily = AmiriQuranFamily,
                        fontSize = (vm.fontSizeSp + 4).sp,
                        lineHeight = ((vm.fontSizeSp + 4) * 2f).sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    AyahNumberBadge(ayahNumber)
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { vm.toggleBookmark(surahNumber, ayahNumber, "bookmark") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.Bookmark,
                        modifier = Modifier.size(18.dp), contentDescription = null,
                        tint = if (isBookmark) Gold
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(if (isBookmark) "محفوظة" else "علامة")
                }
                OutlinedButton(
                    onClick = { vm.toggleBookmark(surahNumber, ayahNumber, "favorite") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.Favorite,
                        modifier = Modifier.size(18.dp), contentDescription = null,
                        tint = if (isFavorite) Gold
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(if (isFavorite) "مفضلة" else "تفضيل")
                }
                OutlinedButton(
                    onClick = { shareVerseImage(context, ayah, surah?.nameAr ?: "") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("مشاركة")
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(ayah.textUthmani))
                        vm.showToast("نُسخ نص الآية")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("نسخ")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { vm.navigate(Screen.Mushaf(page, surahNumber, ayahNumber)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.MenuBook,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("في المصحف")
                }
                Button(
                    onClick = {
                        vm.playFromAyah(surahNumber, ayahNumber) { vm.showToast(it) }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PlayArrow,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("تشغيل من الآية")
                }
                Button(
                    onClick = {
                        vm.putSetting("memo_surah", "$surahNumber")
                        vm.putSetting("memo_from", "$ayahNumber")
                        vm.navigate(Screen.Memorization)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.School,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("حفظ")
                }
            }
            if (packages.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val pkg = packages.first()
                        vm.playPackage(pkg, surahNumber, ayahNumber, surahNumber, Int.MAX_VALUE)
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Filled.Headphones,
                        modifier = Modifier.size(18.dp), contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("تشغيل من مكتبتي (${packages.first().name})")
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "التفسير الميسّر", fontFamily = AmiriQuranFamily,
                        fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Gold
                    )
                    Spacer(Modifier.height(8.dp))
                    if (tafsir == null) {
                        CircularProgressIndicator(
                            color = Gold, modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            tafsir ?: "لا يوجد تفسير مضمّن لهذه الآية.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "المصدر: التفسير الميسّر — مجمع الملك فهد لطباعة المصحف " +
                            "الشريف، عبر QuranEnc.com (arabic_moyassar، الإصدار " +
                            "${vm.metaMap["tafsir_version"] ?: "1.0.1"})، يُعرض دون تغيير.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Renders the verbatim ayah text onto a designed image and shares it. */
fun shareVerseImage(context: Context, ayah: Ayah, surahName: String) {
    val width = 1080
    val height = 1080
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.rgb(10, 58, 43))
    val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(201, 162, 39)
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    canvas.drawRect(48f, 48f, width - 48f, height - 48f, gold)
    canvas.drawRect(72f, 72f, width - 72f, height - 72f, gold)
    // Corner diamonds (original ornament)
    val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(227, 199, 102)
        style = Paint.Style.FILL
    }
    for ((cx, cy) in listOf(48f to 48f, width - 48f to 48f, 48f to height - 48f,
        width - 48f to height - 48f)) {
        val path = android.graphics.Path().apply {
            moveTo(cx, cy - 26f)
            lineTo(cx + 26f, cy)
            lineTo(cx, cy + 26f)
            lineTo(cx - 26f, cy)
            close()
        }
        canvas.drawPath(path, diamondPaint)
    }

    val typeface = readerTypeface(context, READER_FONT_AMIRI)
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(227, 199, 102)
        textSize = 60f
        this.typeface = typeface
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("رَتِّل", width / 2f, 200f, titlePaint)

    val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(251, 246, 233)
        textSize = 64f
        this.typeface = typeface
    }
    val layout = StaticLayout.Builder
        .obtain(ayah.textUthmani, 0, ayah.textUthmani.length, versePaint, width - 240)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(34f, 1.3f)
        .build()
    canvas.save()
    canvas.translate(120f, (height - layout.height) / 2f)
    layout.draw(canvas)
    canvas.restore()

    val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(227, 199, 102)
        textSize = 46f
        this.typeface = typeface
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
        "سورة $surahName — الآية ${arabicDigits(ayah.ayah)}",
        width / 2f, height - 150f, refPaint
    )

    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, "verse-${ayah.surah}-${ayah.ayah}.png")
    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة الآية"))
}
