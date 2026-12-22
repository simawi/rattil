package com.noorquran.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.noorquran.app.data.Ayah
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(vm: AppViewModel, startPage: Int) {
    val pagerState = rememberPagerState(
        initialPage = (startPage - 1).coerceIn(0, 603), pageCount = { 604 }
    )
    val player by vm.player.collectAsState()
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { index ->
            val page = index + 1
            vm.content.firstAyahOfPage(page)?.let { first ->
                vm.saveLastRead(first.surah, first.ayah, page)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        val page = pagerState.currentPage + 1
        val first = remember(page) { vm.content.firstAyahOfPage(page) }
        val surahName = first?.let { f -> vm.surahs.firstOrNull { it.number == f.surah }?.nameAr } ?: ""
        ScreenHeader(
            "المصحف — صفحة ${arabicDigits(page)}", onBack = { vm.back() },
            subtitle = if (first != null)
                "سورة $surahName • الجزء ${arabicDigits(first.juz)} من ٣٠" else null
        )
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            val p = index + 1
            val ayahs = remember(p) { vm.content.ayahsOfPage(p) }
            LazyColumn(Modifier.fillMaxSize()) {
                var lastSurah = -1
                for (ayah in ayahs) {
                    if (ayah.surah != lastSurah) {
                        lastSurah = ayah.surah
                        val surah = vm.surahs.firstOrNull { it.number == ayah.surah }
                        if (surah != null && ayah.ayah == 1) {
                            item(key = "header-${surah.number}") {
                                SurahHeaderCard(surah, vm.basmala, vm.fontSizeSp)
                            }
                        } else if (surah != null) {
                            item(key = "cont-${surah.number}-$p") {
                                Text(
                                    "سورة ${surah.nameAr}",
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    textAlign = TextAlign.Center, fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Gold
                                )
                            }
                        }
                    }
                    item(key = "ayah-${ayah.id}") {
                        AyahRow(
                            ayah, vm.fontSizeSp,
                            highlighted = player.currentRef == ayah.ref
                        ) { vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah)) }
                    }
                }
                item {
                    Text(
                        "— ${arabicDigits(p)} —",
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            "اسحب للتنقل بين الصفحات • اضغط أي آية للتفسير والخيارات",
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            textAlign = TextAlign.Center, fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SurahReaderScreen(vm: AppViewModel, surahNumber: Int, startAyah: Int) {
    val surah = vm.surahs.firstOrNull { it.number == surahNumber } ?: return
    val ayahs = remember(surahNumber) { vm.content.ayahsOfSurah(surahNumber) }
    val listState = rememberLazyListState()
    val player by vm.player.collectAsState()
    LaunchedEffect(surahNumber, startAyah) {
        val index = ayahs.indexOfFirst { it.ayah == startAyah }
        if (index > 0) listState.scrollToItem(index + 1)
        vm.content.ayah(surahNumber, startAyah)?.let {
            vm.saveLastRead(it.surah, it.ayah, it.page)
        }
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "سورة ${surah.nameAr}", onBack = { vm.back() },
            subtitle = "${surah.revelationAr ?: ""} • ${arabicDigits(surah.ayahCount)} آية • صفحة ${arabicDigits(surah.startPage)}"
        )
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item { SurahHeaderCard(surah, vm.basmala, vm.fontSizeSp) }
            items(ayahs) { ayah ->
                AyahRow(
                    ayah, vm.fontSizeSp,
                    highlighted = player.currentRef == ayah.ref
                ) { vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah)) }
            }
        }
    }
}

@Composable
fun AyahDetailScreen(vm: AppViewModel, surahNumber: Int, ayahNumber: Int) {
    val context = LocalContext.current
    val ayah = remember(surahNumber, ayahNumber) { vm.content.ayah(surahNumber, ayahNumber) }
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
    val tafsir = remember(surahNumber, ayahNumber) { vm.content.tafsir(surahNumber, ayahNumber) }
    val isBookmark = bookmarks.any { it.surah == surahNumber && it.ayah == ayahNumber && it.kind == "bookmark" }
    val isFavorite = bookmarks.any { it.surah == surahNumber && it.ayah == ayahNumber && it.kind == "favorite" }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "سورة ${surah?.nameAr ?: ""} — الآية ${arabicDigits(ayahNumber)}",
                onBack = { vm.back() },
                subtitle = "صفحة ${arabicDigits(ayah.page)} • الجزء ${arabicDigits(ayah.juz)}" +
                    if (ayah.sajda) " • آية سجدة" else ""
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (ayahNumber == 1 && surahNumber != 1 && surahNumber != 9) {
                        Text(
                            vm.basmala, fontFamily = FontFamily.Serif,
                            fontSize = vm.fontSizeSp.sp, textAlign = TextAlign.Center,
                            lineHeight = (vm.fontSizeSp * 1.8f).sp
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        ayah.textUthmani, fontFamily = FontFamily.Serif,
                        fontSize = (vm.fontSizeSp + 4).sp,
                        lineHeight = ((vm.fontSizeSp + 4) * 1.9f).sp,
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
                        Icons.Filled.Bookmark, contentDescription = null,
                        tint = if (isBookmark) Gold else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(if (isBookmark) "محفوظة" else "علامة")
                }
                OutlinedButton(
                    onClick = { vm.toggleBookmark(surahNumber, ayahNumber, "favorite") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.Favorite, contentDescription = null,
                        tint = if (isFavorite) Gold else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(if (isFavorite) "مفضلة" else "تفضيل")
                }
                OutlinedButton(
                    onClick = { shareVerseImage(context, ayah, surah?.nameAr ?: "") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("مشاركة")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { vm.navigate(Screen.Mushaf(ayah.page)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("في المصحف")
                }
                Button(
                    onClick = { vm.navigate(Screen.Audio) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text(
                        if (packages.isEmpty()) "استيراد تلاوة" else "الاستماع"
                    )
                }
                Button(
                    onClick = {
                        vm.putSetting("memo_surah", "$surahNumber")
                        vm.putSetting("memo_from", "$ayahNumber")
                        vm.navigate(Screen.Memorization)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.School, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("حفظ")
                }
            }
            if (packages.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val pkg = packages.first()
                        vm.playPackage(pkg, surahNumber, ayahNumber, surahNumber, ayahNumber)
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("تشغيل هذه الآية (${packages.first().name})")
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "التفسير الميسّر", fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Gold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tafsir ?: "لا يوجد تفسير مضمّن لهذه الآية.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "المصدر: التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف، " +
                            "عبر QuranEnc.com (arabic_moyassar، الإصدار 1.0.1)، يُعرض دون تغيير.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(227, 199, 102)
        textSize = 54f
        typeface = Typeface.SERIF
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("رَتِّل", width / 2f, 190f, titlePaint)

    val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(251, 246, 233)
        textSize = 62f
        typeface = Typeface.SERIF
    }
    val layout = StaticLayout.Builder
        .obtain(ayah.textUthmani, 0, ayah.textUthmani.length, versePaint, width - 240)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(28f, 1.25f)
        .build()
    canvas.save()
    canvas.translate(120f, (height - layout.height) / 2f)
    layout.draw(canvas)
    canvas.restore()

    val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(227, 199, 102)
        textSize = 44f
        typeface = Typeface.SERIF
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
        "سورة $surahName — الآية ${ayah.ayah}", width / 2f, height - 150f, refPaint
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
