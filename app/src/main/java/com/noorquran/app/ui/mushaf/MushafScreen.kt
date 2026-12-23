package com.noorquran.app.ui.mushaf

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.noorquran.app.data.Ayah
import com.noorquran.app.data.MushafData
import com.noorquran.app.data.MushafLine
import com.noorquran.app.ui.AmiriQuranFamily
import com.noorquran.app.ui.AppViewModel
import com.noorquran.app.ui.Emerald
import com.noorquran.app.ui.EmeraldLight
import com.noorquran.app.ui.Gold
import com.noorquran.app.ui.GoldSoft
import com.noorquran.app.ui.Ink
import com.noorquran.app.ui.Ivory
import com.noorquran.app.ui.READER_FONT_SCHEHERAZADE
import com.noorquran.app.ui.Screen
import com.noorquran.app.ui.arabicDigits
import com.noorquran.app.ui.readerTypeface
import com.noorquran.app.ui.shareVerseImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// RATTIL Mushaf engine: true 604-page / 15-line Madinah layout.
// Layout data: QUL Digital Khatt (KFGQPC V2 1421H print), CC BY 4.0.
// Text: Tanzil Uthmani verbatim. Ornamentation is original geometric
// emerald/gold drawing (Canvas), not copied artwork.
//
// Pager direction: the whole app runs in LayoutDirection.Rtl, so
// HorizontalPager lays page N+1 to the LEFT of page N. Swiping RIGHT
// therefore turns to the next page, matching the Arabic book / Mushaf
// convention. "Next" buttons point left, "previous" point right.
// ---------------------------------------------------------------------------

private data class PageColors(
    val page: Color,
    val text: Color,
    val frame: Color,
    val frameSoft: Color,
    val accent: Color,
    val banner: List<Color>,
    val bannerText: Color,
    val selected: Color,
    val playing: Color,
    val chrome: Color,
    val chromeText: Color
)

private val PaperColors = PageColors(
    page = Color(0xFFFBF6E9),
    text = Ink,
    frame = Emerald,
    frameSoft = Gold,
    accent = Color(0xFF8A6D1F),
    banner = listOf(Emerald, EmeraldLight),
    bannerText = Ivory,
    selected = Gold.copy(alpha = 0.38f),
    playing = EmeraldLight.copy(alpha = 0.22f),
    chrome = Emerald.copy(alpha = 0.96f),
    chromeText = Ivory
)

private val NightColors = PageColors(
    page = Color(0xFF0E1F17),
    text = Ivory,
    frame = Gold,
    frameSoft = EmeraldLight,
    accent = GoldSoft,
    banner = listOf(Color(0xFF0A3A2B), Color(0xFF174433)),
    bannerText = GoldSoft,
    selected = Gold.copy(alpha = 0.34f),
    playing = GoldSoft.copy(alpha = 0.18f),
    chrome = Color(0xFF0A2A1F).copy(alpha = 0.97f),
    chromeText = Ivory
)

/** One placed word (or ayah-end marker) inside a measured line. */
private data class PlacedItem(
    val text: String,
    val x: Float,
    val width: Float,
    val ref: String,
    val surah: Int,
    val ayah: Int,
    val isMarker: Boolean,
    val drawOffset: Float = 0f
)

private data class MeasuredLine(
    val line: MushafLine,
    val items: List<PlacedItem>,
    val scaleX: Float,
    val fontPx: Float
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MushafScreen(vm: AppViewModel, startPage: Int, startSurah: Int = 0, startAyah: Int = 0) {
    val data = vm.mushafData
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val player by vm.player.collectAsState()
    val bookmarks by vm.bookmarks.collectAsState()
    val khatmah by vm.khatmah.collectAsState()
    val scope = rememberCoroutineScope()

    if (data == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Gold)
        }
        return
    }

    val systemDark = isSystemInDarkTheme()
    val appDark = when (vm.themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }
    val night = when (vm.readerTheme) {
        "night" -> true
        "paper" -> false
        else -> appDark
    }
    val colors = if (night) NightColors else PaperColors

    val pagerState = rememberPagerState(
        initialPage = (startPage - 1).coerceIn(0, 603), pageCount = { 604 }
    )
    var chromeVisible by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(true) }
    var showJump by remember { mutableStateOf(false) }
    var selectedRef by remember {
        mutableStateOf(
            if (startSurah in 1..114 && startAyah >= 1) "$startSurah:$startAyah" else null
        )
    }
    var sheetRef by remember { mutableStateOf<String?>(null) }
    var previousSettledPage by remember { mutableIntStateOf(startPage.coerceIn(1, 604)) }

    // Pinch zoom (visual transform; settings zoom reflows the text).
    // Two-finger only, so single-finger page swipes are never distorted
    // or squeezed by a competing transform gesture.
    var pinchScale by remember { mutableFloatStateOf(1f) }
    var pinchOffset by remember { mutableStateOf(Offset.Zero) }

    // Keep screen on + brightness while reading.
    val activity = context as? Activity
    var brightness by remember {
        mutableFloatStateOf(
            settings["reader_brightness"]?.toFloatOrNull()?.coerceIn(0.05f, 1f) ?: 0.7f
        )
    }
    DisposableEffect(vm.keepAwake) {
        val window = activity?.window
        if (vm.keepAwake) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let {
                val attrs = it.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                it.attributes = attrs
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(2600)
        showHint = false
    }

    // Page settle: last-read (exact tapped ayah wins) + wird credit.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (index, scrolling) ->
                if (!scrolling) {
                    val page = index + 1
                    val selected = selectedRef
                    val selectedOnPage = selected != null &&
                        data.pageOfAyah(
                            selected.substringBefore(':').toIntOrNull() ?: 0,
                            selected.substringAfter(':').toIntOrNull() ?: 0
                        ) == page
                    if (!selectedOnPage) {
                        data.pageFirstAyah[page]?.let { first ->
                            vm.saveLastRead(first.surah, first.ayah, page)
                        }
                    }
                    vm.onMushafPageSettled(page, previousSettledPage)
                    previousSettledPage = page
                }
            }
    }

    // Audio follow: animate to the page of the ayah being recited.
    LaunchedEffect(player.surah, player.ayah, player.isPlaying, vm.followAudio) {
        if (!vm.followAudio || !player.isPlaying || player.surah !in 1..114) {
            return@LaunchedEffect
        }
        val targetPage = if (player.ayah >= 1) {
            data.pageOfAyah(player.surah, player.ayah)
        } else {
            data.pageOfSurah(player.surah)
        }
        if (targetPage - 1 != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage - 1)
        }
    }

    val currentPage = pagerState.currentPage + 1
    val playingRef = when {
        !player.hasItem -> null
        player.ayah >= 1 -> "${player.surah}:${player.ayah}"
        else -> "${player.surah}:1" // whole-surah file: highlight surah start
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.page)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pinchScale
                    scaleY = pinchScale
                    translationX = pinchOffset.x
                    translationY = pinchOffset.y
                }
                .pointerInput(Unit) {
                    // Two-finger pinch only: single-finger events are left
                    // untouched for the pager, so page turns never squeeze.
                    awaitPointerEventScope {
                        var previousDistance = 0f
                        var previousCentroid = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                val centroid = pressed
                                    .fold(Offset.Zero) { acc, c -> acc + c.position } /
                                    pressed.size.toFloat()
                                val distance = (pressed[0].position -
                                    pressed[1].position).getDistance()
                                if (previousDistance > 0f && distance > 0f) {
                                    pinchScale = (pinchScale *
                                        (distance / previousDistance))
                                        .coerceIn(1f, 3.5f)
                                    pinchOffset = if (pinchScale <= 1.01f) {
                                        Offset.Zero
                                    } else {
                                        pinchOffset + (centroid - previousCentroid)
                                    }
                                }
                                previousDistance = distance
                                previousCentroid = centroid
                                pressed.forEach { it.consume() }
                            } else {
                                previousDistance = 0f
                            }
                        }
                    }
                },
            userScrollEnabled = pinchScale <= 1.02f,
            beyondViewportPageCount = 1
        ) { index ->
            MushafPage(
                vm = vm,
                data = data,
                page = index + 1,
                colors = colors,
                selectedRef = selectedRef,
                playingRef = playingRef,
                onTapAyah = { surah, ayah ->
                    selectedRef = "$surah:$ayah"
                    vm.saveLastRead(surah, ayah, index + 1)
                    sheetRef = "$surah:$ayah"
                },
                onLongPressAyah = { surah, ayah ->
                    selectedRef = "$surah:$ayah"
                    vm.saveLastRead(surah, ayah, index + 1)
                    sheetRef = "$surah:$ayah"
                },
                onTapEmpty = { chromeVisible = !chromeVisible },
                onDoubleTap = {
                    pinchScale = 1f
                    pinchOffset = Offset.Zero
                }
            )
        }

        if (showHint && !chromeVisible) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.chrome)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    "اسحب يمينًا للصفحة التالية • اضغط آية لخياراتها • اضغط الفراغ للأدوات",
                    color = colors.chromeText, fontSize = 12.sp, textAlign = TextAlign.Center
                )
            }
        }

        if (chromeVisible) {
            // ---- Top chrome ----
            val firstAyah = data.pageFirstAyah[currentPage]
            val surahNames = data.pageSurahs[currentPage].orEmpty()
                .mapNotNull { data.surah(it)?.nameAr }
                .joinToString(" • ") { "سورة $it" }
            val juz = firstAyah?.juz ?: 1
            val hizb = ((firstAyah?.hizbQuarter ?: 1) - 1) / 4 + 1
            val pageBookmarked = firstAyah != null && bookmarks.any {
                it.surah == firstAyah.surah && it.ayah == firstAyah.ayah &&
                    it.kind == "bookmark"
            }
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(colors.chrome)
                    .statusBarsPadding()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.back() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع", tint = colors.chromeText
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            surahNames, color = colors.chromeText,
                            fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                            fontSize = 18.sp, maxLines = 1
                        )
                        Text(
                            "الجزء ${arabicDigits(juz)} • الحزب ${arabicDigits(hizb)} • " +
                                "صفحة ${arabicDigits(currentPage)} من ٦٠٤",
                            color = GoldSoft, fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = { showJump = true }) {
                        Icon(
                            Icons.Filled.List, contentDescription = "الانتقال إلى موضع",
                            tint = colors.chromeText
                        )
                    }
                    IconButton(onClick = {
                        firstAyah?.let {
                            vm.toggleBookmark(it.surah, it.ayah, "bookmark")
                            vm.showToast(
                                if (pageBookmarked) "أُزيلت علامة الصفحة"
                                else "حُفظت علامة على هذه الصفحة"
                            )
                        }
                    }) {
                        Icon(
                            if (pageBookmarked) Icons.Filled.Bookmark
                            else Icons.Filled.BookmarkBorder,
                            contentDescription = "علامة على الصفحة",
                            tint = if (pageBookmarked) GoldSoft else colors.chromeText
                        )
                    }
                    IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(
                            Icons.Filled.Settings, contentDescription = "الإعدادات",
                            tint = colors.chromeText
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("حجم الخط", color = colors.chromeText, fontSize = 12.sp)
                    IconButton(onClick = {
                        vm.putSetting(
                            "mushaf_zoom",
                            "${(vm.mushafZoom - 0.05f).coerceIn(0.8f, 1.3f)}"
                        )
                    }) {
                        Icon(
                            Icons.Filled.Remove, contentDescription = "تصغير الخط",
                            tint = colors.chromeText
                        )
                    }
                    Text(
                        "${arabicDigits((vm.mushafZoom * 100).roundToInt())}٪",
                        color = GoldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        vm.putSetting(
                            "mushaf_zoom",
                            "${(vm.mushafZoom + 0.05f).coerceIn(0.8f, 1.3f)}"
                        )
                    }) {
                        Icon(
                            Icons.Filled.Add, contentDescription = "تكبير الخط",
                            tint = colors.chromeText
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        vm.putSetting("follow_audio", if (vm.followAudio) "0" else "1")
                    }) {
                        Text(
                            if (vm.followAudio) "متابعة التلاوة: تعمل"
                            else "متابعة التلاوة: متوقفة",
                            color = GoldSoft, fontSize = 12.sp
                        )
                    }
                }
            }

            // ---- Brightness rail (side overlay) ----
            Column(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.chrome)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Filled.WbSunny, contentDescription = "السطوع",
                    tint = GoldSoft, modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(6.dp))
                BrightnessRail(
                    value = brightness,
                    onValueChange = { value ->
                        brightness = value
                        vm.putSetting("reader_brightness", "$value")
                        activity?.window?.let { window ->
                            val attrs = window.attributes
                            attrs.screenBrightness = value
                            window.attributes = attrs
                        }
                    }
                )
            }

            // ---- Bottom chrome ----
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(colors.chrome)
                    .navigationBarsPadding()
            ) {
                val k = khatmah
                if (k != null && k.active && k.completedPages < 604) {
                    val info = vm.wirdInfo(k)
                    if (currentPage in info.startPage..info.endPage) {
                        Text(
                            "ورد اليوم: صفحة ${arabicDigits(currentPage)} من " +
                                "${arabicDigits(info.startPage)}–${arabicDigits(info.endPage)}" +
                                " • أنجزت ${arabicDigits(info.progressInWird)} من " +
                                "${arabicDigits(info.wirdPages)} صفحات",
                            color = GoldSoft, fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (player.hasItem) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Headphones, contentDescription = null,
                            tint = GoldSoft, modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        val surahName = data.surah(player.surah)?.nameAr ?: ""
                        Text(
                            when {
                                player.source == "imported" && player.ayah == 0 ->
                                    "سورة $surahName — ملف سورة كاملة"
                                player.ayah == 0 -> "سورة $surahName — البسملة"
                                else -> "سورة $surahName — الآية ${arabicDigits(player.ayah)}"
                            },
                            color = colors.chromeText, fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.previousTrack() }) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = "السابق", tint = colors.chromeText
                            )
                        }
                        IconButton(onClick = { vm.togglePlayPause() }) {
                            Icon(
                                if (player.isPlaying) Icons.Filled.Pause
                                else Icons.Filled.PlayArrow,
                                contentDescription = if (player.isPlaying) {
                                    "إيقاف مؤقت"
                                } else "تشغيل",
                                tint = GoldSoft
                            )
                        }
                        IconButton(onClick = { vm.nextTrack() }) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = "التالي", tint = colors.chromeText
                            )
                        }
                        TextButton(onClick = { vm.navigate(Screen.Player) }) {
                            Text("المشغّل", color = GoldSoft, fontSize = 12.sp)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // RTL: previous page is to the right, next to the left.
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage - 1).coerceAtLeast(0)
                                )
                            }
                        },
                        enabled = currentPage > 1
                    ) { Text("الصفحة السابقة", color = colors.chromeText) }
                    Text(
                        arabicDigits(currentPage), color = GoldSoft,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage + 1).coerceAtMost(603)
                                )
                            }
                        },
                        enabled = currentPage < 604
                    ) { Text("الصفحة التالية") }
                }
            }
        }
    }

    if (showJump) {
        JumpDialog(
            vm = vm, data = data,
            onDismiss = { showJump = false },
            onJump = { page, surah, ayah ->
                showJump = false
                if (surah in 1..114 && ayah >= 1) {
                    selectedRef = "$surah:$ayah"
                    vm.saveLastRead(surah, ayah, page)
                }
                scope.launch { pagerState.animateScrollToPage((page - 1).coerceIn(0, 603)) }
            }
        )
    }

    sheetRef?.let { ref ->
        val surah = ref.substringBefore(':').toIntOrNull() ?: 0
        val ayahNumber = ref.substringAfter(':').toIntOrNull() ?: 0
        val ayah = data.ayah(surah, ayahNumber)
        if (ayah != null) {
            AyahActionsSheet(
                vm = vm, data = data, ayah = ayah,
                onDismiss = { sheetRef = null }
            )
        } else {
            sheetRef = null
        }
    }
}

@Composable
private fun BrightnessRail(value: Float, onValueChange: (Float) -> Unit) {
    val heightDp = 180.dp
    Box(
        Modifier
            .width(28.dp)
            .height(heightDp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                    onValueChange(0.05f + fraction * 0.95f)
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    val fraction = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                    onValueChange(0.05f + fraction * 0.95f)
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            Modifier
                .width(6.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.25f))
        )
        Box(
            Modifier
                .width(6.dp)
                .fillMaxHeight(((value - 0.05f) / 0.95f).coerceIn(0f, 1f))
                .clip(RoundedCornerShape(3.dp))
                .background(GoldSoft)
        )
        Box(
            Modifier
                .offset {
                    IntOffset(
                        0,
                        -((heightDp.toPx() * ((value - 0.05f) / 0.95f)
                            .coerceIn(0f, 1f)).roundToInt()) + 9
                    )
                }
                .size(18.dp)
                .clip(CircleShape)
                .background(Gold)
        )
    }
}

// ---------------------------------------------------------------------------
// One Mushaf page, drawn on Canvas.
// ---------------------------------------------------------------------------

@Composable
private fun MushafPage(
    vm: AppViewModel,
    data: MushafData,
    page: Int,
    colors: PageColors,
    selectedRef: String?,
    playingRef: String?,
    onTapAyah: (Int, Int) -> Unit,
    onLongPressAyah: (Int, Int) -> Unit,
    onTapEmpty: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fontSetting = vm.readerFont
    val zoom = vm.mushafZoom
    val typeface = remember(fontSetting) { readerTypeface(context, fontSetting) }
    val paint = remember(fontSetting) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface }
    }
    val scrollState = rememberScrollState()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val framePad = with(density) { 6.dp.toPx() }
        val innerPad = with(density) { 12.dp.toPx() }
        // Pages 1-2 (Al-Fatiha / start of Al-Baqara) have only 8 content
        // lines in the Madinah layout; they get a dedicated medallion page:
        // no side margin, taller lines, larger type, ornamental inner frame.
        val specialPage = page <= 2
        val marginPx = if (specialPage) 0f else with(density) { 16.dp.toPx() }
        val headerH = with(density) { 34.dp.toPx() }
        val footerH = with(density) { 36.dp.toPx() }
        val contentLeft = framePad + innerPad
        val contentRight = widthPx - framePad - innerPad - marginPx
        val contentWidth = (contentRight - contentLeft).coerceAtLeast(50f)
        val linesTopBase = framePad + innerPad + headerH
        val linesAreaH = (heightPx - linesTopBase - footerH - framePad - innerPad)
            .coerceAtLeast(150f)
        val contentLineCount = if (specialPage) 8 else 15
        val baseLineHeight = if (specialPage) {
            linesAreaH * 0.96f / contentLineCount
        } else {
            linesAreaH / 15f
        }
        val lineHeight = baseLineHeight * maxOf(1f, zoom)
        val totalLinesH = lineHeight * contentLineCount
        val scrollable = totalLinesH > linesAreaH + 1f
        val canvasHeightPx = if (scrollable) {
            linesTopBase + totalLinesH + footerH + framePad + innerPad
        } else heightPx
        val linesTop = linesTopBase + if (!scrollable) {
            (linesAreaH - totalLinesH) / 2f
        } else 0f

        // Auto-fit font from measured line widths in the bundled fonts:
        // a justified Madinah line is ~17.1em median in Amiri Quran
        // (~18.3em Scheherazade); wider lines are condensed/shrunk per
        // line in measurePage, shorter lines stretched to full width, so
        // every justified line touches both edges like the printed page.
        val scheherazade = fontSetting == READER_FONT_SCHEHERAZADE
        val widthDivisor = when {
            specialPage && page == 1 -> if (scheherazade) 16.4f else 15.6f
            specialPage -> if (scheherazade) 18.0f else 17.2f
            scheherazade -> 18.8f
            else -> 17.6f
        }
        val fontPx = minOf(
            baseLineHeight * if (specialPage) 0.52f else 0.66f,
            contentWidth / widthDivisor
        ) * zoom

        val measured = remember(page, contentWidth, fontPx, fontSetting) {
            measurePage(data, page, paint, contentWidth, fontPx, specialPage)
        }

        val pageModifier = Modifier
            .fillMaxWidth()
            .height(with(density) { canvasHeightPx.toDp() })
            .pointerInput(page, measured, linesTop, lineHeight, contentLeft) {
                detectTapGestures(
                    onTap = { offset ->
                        val hit = hitTest(
                            measured, offset, linesTop, lineHeight, contentLeft, contentWidth
                        )
                        if (hit != null) onTapAyah(hit.first, hit.second) else onTapEmpty()
                    },
                    onLongPress = { offset ->
                        val hit = hitTest(
                            measured, offset, linesTop, lineHeight, contentLeft, contentWidth
                        )
                        if (hit != null) onLongPressAyah(hit.first, hit.second)
                    },
                    onDoubleTap = { onDoubleTap() }
                )
            }

        val canvas: @Composable () -> Unit = {
            Canvas(pageModifier) {
                drawMushafPage(
                    data = data, page = page, colors = colors, paint = paint,
                    typeface = typeface, measured = measured,
                    widthPx = widthPx, heightPx = canvasHeightPx,
                    framePad = framePad, innerPad = innerPad, marginPx = marginPx,
                    headerH = headerH, footerH = footerH,
                    linesTop = linesTop, lineHeight = lineHeight,
                    contentLeft = contentLeft, contentWidth = contentWidth,
                    fontPx = fontPx, selectedRef = selectedRef, playingRef = playingRef,
                    specialPage = specialPage
                )
            }
        }
        if (scrollable) {
            Box(Modifier.fillMaxSize().verticalScroll(scrollState)) { canvas() }
        } else {
            canvas()
        }
    }
}

private fun hitTest(
    measured: List<MeasuredLine>,
    offset: Offset,
    linesTop: Float,
    lineHeight: Float,
    contentLeft: Float,
    contentWidth: Float
): Pair<Int, Int>? {
    val lineIndex = ((offset.y - linesTop) / lineHeight).toInt()
    if (lineIndex !in measured.indices) return null
    val line = measured[lineIndex]
    if (line.items.isEmpty()) return null
    val x = offset.x - contentLeft
    if (x < -contentWidth * 0.05f || x > contentWidth * 1.05f) return null
    var best: PlacedItem? = null
    var bestDistance = Float.MAX_VALUE
    for (item in line.items) {
        val center = item.x + item.width / 2f
        val distance = abs(x - center)
        if (distance < bestDistance) {
            bestDistance = distance
            best = item
        }
    }
    val item = best ?: return null
    // Only accept taps reasonably close to a word (not far margins).
    if (x < item.x - lineHeight || x > item.x + item.width + lineHeight) return null
    return item.surah to item.ayah
}

/**
 * Measures every line of a page and justifies it to the full content
 * width like the printed Madinah Mushaf: glyphs are stretched mildly
 * (textScaleX) and the remaining slack distributed as word spacing, so
 * both edges of every justified line align. Lines wider than the page
 * are condensed, and only the widest few also shrink their font, so no
 * word is ever wrapped, split or overlapped. Word widths use the glyph
 * bounds as well as the advance, because Amiri Quran letterforms and
 * diacritics overhang the advance and otherwise collide with the next
 * word / ayah marker. Standalone pause-mark tokens are rendered joined
 * to the preceding word (text itself is unchanged). Centered lines
 * (short surah endings) stay centered; on pages 1-2 lines are justified
 * unless they are very short, as in the printed medallion pages.
 */
private fun measurePage(
    data: MushafData,
    page: Int,
    paint: Paint,
    contentWidth: Float,
    fontPx: Float,
    specialPage: Boolean
): List<MeasuredLine> {
    paint.textSize = fontPx
    paint.textScaleX = 1f
    // Safe inset: justified lines must never touch the frame edges,
    // because Amiri/Scheherazade glyphs and diacritics overhang their
    // advance at line starts/ends and were clipped by the frame.
    val safeInset = fontPx * 0.38f
    val targetWidth = (contentWidth - safeInset * 2f).coerceAtLeast(50f)
    val minGap = fontPx * 0.22f
    val markerWidth = fontPx * 1.58f
    val bounds = android.graphics.Rect()
    return data.pages[page - 1].map { line ->
        if (line !is MushafLine.AyahLine) {
            return@map MeasuredLine(line, emptyList(), 1f, fontPx)
        }
        // Build items in reading order (first word is rightmost).
        data class Raw(
            val text: String, val width: Float, val drawOffset: Float,
            val ref: String, val surah: Int, val ayah: Int, val isMarker: Boolean
        )
        val raw = mutableListOf<Raw>()
        for (segment in line.segments) {
            val words = mutableListOf<String>()
            for (token in data.segmentWords(segment)) {
                val markOnly = token.isNotEmpty() &&
                    token.all { it.code in 0x06D6..0x06ED }
                if (markOnly && words.isNotEmpty()) {
                    words[words.lastIndex] = words.last() + " " + token
                } else {
                    words += token
                }
            }
            for (word in words) {
                val advance = paint.measureText(word)
                paint.getTextBounds(word, 0, word.length, bounds)
                val leftOverhang = maxOf(0, -bounds.left).toFloat()
                val width = maxOf(advance, bounds.right.toFloat()) +
                    leftOverhang + fontPx * 0.10f
                raw += Raw(
                    word, width, leftOverhang, segment.ref,
                    segment.surah, segment.ayah, false
                )
            }
            if (segment.ayahEndsHere) {
                raw += Raw(
                    arabicDigits(segment.ayah), markerWidth, 0f, segment.ref,
                    segment.surah, segment.ayah, true
                )
            }
        }
        if (raw.isEmpty()) return@map MeasuredLine(line, emptyList(), 1f, fontPx)
        val sumWidths = raw.sumOf { it.width.toDouble() }.toFloat()
        val natural = sumWidths + minGap * (raw.size - 1)
        var justify = (!line.centered || specialPage) &&
            natural >= targetWidth * (if (specialPage) 0.80f else 0.62f) &&
            raw.size > 1
        var scaleX = 1f
        var fontFactor = 1f
        var gap = minGap
        if (natural > targetWidth) {
            // Condense this line; shrink its font only if condensing to
            // the floor still does not fit, so it can never overflow.
            scaleX = maxOf(0.80f, targetWidth / natural)
            if (natural * scaleX > targetWidth) {
                fontFactor = targetWidth / (natural * scaleX)
            }
            gap = minGap * scaleX * fontFactor
        } else if (justify) {
            val extra = targetWidth - natural
            scaleX = minOf(1.22f, 1f + extra / sumWidths * 0.55f)
            val remaining = targetWidth -
                (sumWidths * scaleX + minGap * (raw.size - 1))
            gap = minGap + remaining / (raw.size - 1)
            // Cap word spacing: a short line is centered with sane gaps
            // instead of being stretched edge-to-edge with huge spaces
            // (the Fatiha-page defect).
            val maxGap = minGap + fontPx * 0.42f
            if (gap > maxGap) {
                gap = maxGap
                justify = false
            }
        }
        val totalWidth = sumWidths * scaleX * fontFactor + gap * (raw.size - 1)
        // RTL placement: justified lines start at the right edge and end
        // exactly at the left edge; centered lines are centered.
        var cursor = if (justify) safeInset + targetWidth else safeInset + (targetWidth + totalWidth) / 2f
        val items = raw.map { item ->
            val width = item.width * scaleX * fontFactor
            cursor -= width
            val placed = PlacedItem(
                item.text, cursor, width, item.ref, item.surah, item.ayah,
                item.isMarker, item.drawOffset * scaleX * fontFactor
            )
            cursor -= gap
            placed
        }
        MeasuredLine(line, items, scaleX, fontPx * fontFactor)
    }
}

// ---------------------------------------------------------------------------
// Canvas drawing
// ---------------------------------------------------------------------------

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMushafPage(
    data: MushafData,
    page: Int,
    colors: PageColors,
    paint: Paint,
    typeface: Typeface,
    measured: List<MeasuredLine>,
    widthPx: Float,
    heightPx: Float,
    framePad: Float,
    innerPad: Float,
    marginPx: Float,
    headerH: Float,
    footerH: Float,
    linesTop: Float,
    lineHeight: Float,
    contentLeft: Float,
    contentWidth: Float,
    fontPx: Float,
    selectedRef: String?,
    playingRef: String?,
    specialPage: Boolean = false
) {
    val densityScale = fontPx / 16f // rough dp scale for ornament strokes
    // Page background
    drawRect(colors.page, Offset.Zero, Size(widthPx, heightPx))

    // ---- Ornamental frame (original geometric design) ----
    val outer = framePad
    val inner = framePad + innerPad * 0.55f
    drawRect(
        colors.frameSoft, Offset(outer, outer),
        Size(widthPx - outer * 2, heightPx - outer * 2),
        style = Stroke(width = 2.2f * densityScale)
    )
    drawRect(
        colors.frame, Offset(inner, inner),
        Size(widthPx - inner * 2, heightPx - inner * 2),
        style = Stroke(width = 1.1f * densityScale)
    )
    // Corner diamonds + dots
    val corners = listOf(
        Offset(outer, outer), Offset(widthPx - outer, outer),
        Offset(outer, heightPx - outer), Offset(widthPx - outer, heightPx - outer)
    )
    for (corner in corners) {
        drawDiamond(corner, 9f * densityScale, colors.frame)
        drawDiamond(corner, 4.5f * densityScale, colors.frameSoft)
    }
    // Mid-edge diamonds
    drawDiamond(Offset(widthPx / 2f, outer), 7f * densityScale, colors.frameSoft)
    drawDiamond(Offset(widthPx / 2f, heightPx - outer), 7f * densityScale, colors.frameSoft)
    drawDiamond(Offset(outer, heightPx / 2f), 7f * densityScale, colors.frameSoft)
    drawDiamond(Offset(widthPx - outer, heightPx / 2f), 7f * densityScale, colors.frameSoft)

    val native = drawContext.canvas.nativeCanvas
    val firstAyah = data.pageFirstAyah[page]

    // ---- Header: surah name(s) right, juz/hizb left ----
    paint.typeface = typeface
    paint.textScaleX = 1f
    paint.isFakeBoldText = true
    paint.textSize = fontPx * 0.92f
    paint.color = colors.accent.toArgb()
    val headerBaseline = framePad + innerPad + headerH * 0.62f
    val surahNames = data.pageSurahs[page].orEmpty()
        .mapNotNull { data.surah(it)?.nameAr }
        .joinToString("  •  ") { "سورة $it" }
    paint.textAlign = Paint.Align.RIGHT
    val headerMaxWidth = (widthPx - (framePad + innerPad) * 2) * 0.58f
    val surahNamesWidth = paint.measureText(surahNames)
    if (surahNamesWidth > headerMaxWidth && surahNamesWidth > 0f) {
        paint.textSize *= headerMaxWidth / surahNamesWidth
    }
    native.drawText(surahNames, widthPx - framePad - innerPad, headerBaseline, paint)
    paint.textSize = fontPx * 0.92f
    val juz = firstAyah?.juz ?: 1
    val hizb = ((firstAyah?.hizbQuarter ?: 1) - 1) / 4 + 1
    paint.textAlign = Paint.Align.LEFT
    paint.textSize = fontPx * 0.8f
    native.drawText(
        "الجزء ${arabicDigits(juz)} • الحزب ${arabicDigits(hizb)}",
        framePad + innerPad, headerBaseline, paint
    )
    paint.isFakeBoldText = false
    // Header divider with centre diamond
    val dividerY = framePad + innerPad + headerH * 0.92f
    drawLine(
        colors.frameSoft,
        Offset(framePad + innerPad, dividerY),
        Offset(widthPx - framePad - innerPad, dividerY),
        strokeWidth = 1.2f * densityScale
    )
    drawDiamond(Offset(widthPx / 2f, dividerY), 5f * densityScale, colors.frame)

    // ---- Medallion frame on pages 1-2 ----
    if (specialPage) {
        val blockTop = linesTop - lineHeight * 0.08f
        val blockHeight = lineHeight * 8f + lineHeight * 0.16f
        val blockLeft = contentLeft - innerPad * 0.7f
        val blockWidth = contentWidth + innerPad * 1.4f
        drawRoundRect(
            colors.frameSoft,
            topLeft = Offset(blockLeft, blockTop),
            size = Size(blockWidth, blockHeight),
            cornerRadius = CornerRadius(lineHeight * 0.28f),
            style = Stroke(width = 2.2f * densityScale)
        )
        drawRoundRect(
            colors.frame,
            topLeft = Offset(blockLeft + innerPad * 0.45f, blockTop + innerPad * 0.45f),
            size = Size(blockWidth - innerPad * 0.9f, blockHeight - innerPad * 0.9f),
            cornerRadius = CornerRadius(lineHeight * 0.24f),
            style = Stroke(width = 1.1f * densityScale)
        )
        for (corner in listOf(
            Offset(blockLeft, blockTop), Offset(blockLeft + blockWidth, blockTop),
            Offset(blockLeft, blockTop + blockHeight),
            Offset(blockLeft + blockWidth, blockTop + blockHeight)
        )) {
            drawDiamond(corner, 8f * densityScale, colors.frame)
            drawDiamond(corner, 4f * densityScale, colors.frameSoft)
        }
    }

    // ---- Lines ----
    measured.forEachIndexed { index, measuredLine ->
        val top = linesTop + index * lineHeight
        val centerY = top + lineHeight / 2f
        when (val line = measuredLine.line) {
            is MushafLine.SurahHeader -> {
                val surah = data.surah(line.surah)
                val bannerLeft = contentLeft
                val bannerWidth = contentWidth + marginPx
                val bannerTop = top + lineHeight * 0.1f
                val bannerHeight = lineHeight * 0.8f
                drawRoundRect(
                    brush = Brush.horizontalGradient(colors.banner),
                    topLeft = Offset(bannerLeft, bannerTop),
                    size = Size(bannerWidth, bannerHeight),
                    cornerRadius = CornerRadius(bannerHeight * 0.32f)
                )
                drawRoundRect(
                    colors.frameSoft,
                    topLeft = Offset(bannerLeft, bannerTop),
                    size = Size(bannerWidth, bannerHeight),
                    cornerRadius = CornerRadius(bannerHeight * 0.32f),
                    style = Stroke(width = 1.6f * densityScale)
                )
                // Corner diamonds on the banner
                drawDiamond(
                    Offset(bannerLeft + bannerHeight * 0.42f, centerY),
                    bannerHeight * 0.2f, colors.frameSoft
                )
                drawDiamond(
                    Offset(bannerLeft + bannerWidth - bannerHeight * 0.42f, centerY),
                    bannerHeight * 0.2f, colors.frameSoft
                )
                if (surah != null) {
                    paint.typeface = typeface
                    paint.isFakeBoldText = true
                    paint.textAlign = Paint.Align.CENTER
                    paint.color = colors.bannerText.toArgb()
                    paint.textSize = fontPx * 1.06f
                    val title = "سورة ${surah.nameAr}"
                    val info = "${surah.revelationAr ?: ""} • آياتها " +
                        arabicDigits(surah.ayahCount)
                    val titleWidth = paint.measureText(title)
                    paint.textSize = fontPx * 0.72f
                    val infoWidth = paint.measureText(info)
                    val gap = fontPx * 0.9f
                    val total = titleWidth + gap + infoWidth
                    val startX = bannerLeft + (bannerWidth + total) / 2f
                    paint.textSize = fontPx * 1.06f
                    paint.textAlign = Paint.Align.RIGHT
                    native.drawText(title, startX, centerY + fontPx * 0.36f, paint)
                    paint.textSize = fontPx * 0.72f
                    paint.color = GoldSoft.toArgb()
                    native.drawText(
                        info, startX - titleWidth - gap, centerY + fontPx * 0.26f, paint
                    )
                    paint.isFakeBoldText = false
                }
            }
            is MushafLine.Basmala -> {
                paint.typeface = typeface
                paint.textScaleX = 1f
                paint.textAlign = Paint.Align.CENTER
                paint.color = colors.accent.toArgb()
                paint.textSize = fontPx * 1.12f
                val basmalaWidth = paint.measureText(data.basmala)
                if (basmalaWidth > contentWidth && basmalaWidth > 0f) {
                    paint.textSize *= contentWidth / basmalaWidth
                }
                native.drawText(
                    data.basmala, contentLeft + contentWidth / 2f,
                    centerY + fontPx * 0.38f, paint
                )
            }
            is MushafLine.AyahLine -> {
                // Highlights (playing under selected)
                for ((ref, color) in listOf(
                    playingRef to colors.playing, selectedRef to colors.selected
                )) {
                    if (ref == null) continue
                    val refItems = measuredLine.items.filter { it.ref == ref }
                    if (refItems.isEmpty()) continue
                    val minX = contentLeft + refItems.minOf { it.x }
                    val maxX = contentLeft + refItems.maxOf { it.x + it.width }
                    drawRoundRect(
                        color,
                        topLeft = Offset(minX - 4f, top + lineHeight * 0.06f),
                        size = Size(maxX - minX + 8f, lineHeight * 0.88f),
                        cornerRadius = CornerRadius(lineHeight * 0.18f)
                    )
                }
                paint.typeface = typeface
                paint.textAlign = Paint.Align.LEFT
                val baseline = centerY + measuredLine.fontPx * 0.36f
                for (item in measuredLine.items) {
                    val x = contentLeft + item.x
                    if (item.isMarker) {
                        drawAyahMarker(
                            center = Offset(x + item.width / 2f, centerY),
                            radius = measuredLine.fontPx * 0.54f,
                            number = item.text,
                            colors = colors,
                            paint = paint,
                            typeface = typeface,
                            densityScale = densityScale
                        )
                    } else {
                        paint.textSize = measuredLine.fontPx
                        paint.textScaleX = measuredLine.scaleX
                        paint.color = colors.text.toArgb()
                        // Words are drawn left-aligned at their placed x
                        // (plus glyph-overhang offset); the word itself is
                        // shaped RTL by the text engine.
                        native.drawText(item.text, x + item.drawOffset, baseline, paint)
                    }
                }
                paint.textScaleX = 1f
                // Hizb-quarter margin markers
                val markerRefs = line.segments.map { it.ref }.distinct()
                for (ref in markerRefs) {
                    val marker = data.quarterMarker[ref] ?: continue
                    val marginCenterX = widthPx - framePad - innerPad - marginPx / 2f
                    drawDiamond(
                        Offset(marginCenterX, centerY - fontPx * 0.55f),
                        fontPx * 0.34f, colors.frameSoft
                    )
                    drawDiamond(
                        Offset(marginCenterX, centerY - fontPx * 0.55f),
                        fontPx * 0.17f, colors.frame
                    )
                    paint.typeface = Typeface.DEFAULT_BOLD
                    paint.textAlign = Paint.Align.CENTER
                    paint.color = colors.accent.toArgb()
                    paint.textSize = fontPx * 0.52f
                    val label = when (marker.kind) {
                        "hizb" -> "حزب ${arabicDigits(marker.hizb)}"
                        "rub" -> "ربع"
                        "nisf" -> "نصف"
                        else -> "¾ حزب"
                    }
                    native.drawText(label, marginCenterX, centerY + fontPx * 0.62f, paint)
                }
            }
            MushafLine.Empty -> Unit
        }
    }

    // ---- Footer: page number in an ornament ----
    val footerCenterY = heightPx - framePad - innerPad - footerH / 2f
    val footerDividerY = heightPx - framePad - innerPad - footerH * 0.98f
    drawLine(
        colors.frameSoft,
        Offset(framePad + innerPad, footerDividerY),
        Offset(widthPx - framePad - innerPad, footerDividerY),
        strokeWidth = 1.2f * densityScale
    )
    drawDiamond(Offset(widthPx / 2f, footerDividerY), 5f * densityScale, colors.frame)
    val ornamentR = footerH * 0.36f
    drawDiamond(
        Offset(widthPx / 2f, footerCenterY + footerH * 0.06f),
        ornamentR, colors.frame
    )
    drawDiamond(
        Offset(widthPx / 2f, footerCenterY + footerH * 0.06f),
        ornamentR * 0.78f, colors.page
    )
    paint.typeface = typeface
    paint.isFakeBoldText = true
    paint.textAlign = Paint.Align.CENTER
    paint.color = colors.accent.toArgb()
    paint.textSize = fontPx * 0.85f
    native.drawText(
        arabicDigits(page), widthPx / 2f,
        footerCenterY + footerH * 0.06f + fontPx * 0.3f, paint
    )
    paint.isFakeBoldText = false
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDiamond(
    center: Offset, radius: Float, color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAyahMarker(
    center: Offset,
    radius: Float,
    number: String,
    colors: PageColors,
    paint: Paint,
    typeface: Typeface,
    densityScale: Float
) {
    // Rosette: outer diamond points + double circle + number.
    drawDiamond(center, radius * 1.22f, colors.frameSoft.copy(alpha = 0.55f))
    drawCircle(colors.page, radius, center)
    drawCircle(
        colors.frameSoft, radius, center,
        style = Stroke(width = 1.5f * densityScale)
    )
    drawCircle(
        colors.frame, radius * 0.8f, center,
        style = Stroke(width = 0.9f * densityScale)
    )
    paint.typeface = typeface
    paint.textScaleX = 1f
    paint.textAlign = Paint.Align.CENTER
    paint.color = colors.accent.toArgb()
    paint.textSize = radius * (if (number.length >= 3) 0.98f else 1.18f)
    drawContext.canvas.nativeCanvas.drawText(
        number, center.x, center.y + radius * 0.36f, paint
    )
}

// ---------------------------------------------------------------------------
// Jump dialog: surah / juz / hizb / page
// ---------------------------------------------------------------------------

@Composable
private fun JumpDialog(
    vm: AppViewModel,
    data: MushafData,
    onDismiss: () -> Unit,
    onJump: (page: Int, surah: Int, ayah: Int) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf("") }
    var pageError by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(
                "الانتقال إلى موضع", fontWeight = FontWeight.Bold, fontSize = 19.sp,
                fontFamily = AmiriQuranFamily
            )
            Spacer(Modifier.height(10.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("سورة") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("جزء") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("حزب") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("صفحة") })
            }
            Spacer(Modifier.height(10.dp))
            when (tab) {
                0 -> {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        label = { Text("ابحث باسم السورة أو رقمها") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val filtered = data.surahs.filter { surah ->
                        query.isBlank() || surah.nameAr.contains(query.trim()) ||
                            surah.number.toString() == query.trim()
                    }
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(filtered) { surah ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onJump(data.pageOfSurah(surah.number), surah.number, 1)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    arabicDigits(surah.number), color = Gold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(44.dp),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "سورة ${surah.nameAr}", fontFamily = AmiriQuranFamily,
                                    fontSize = 19.sp, modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "صفحة ${arabicDigits(data.pageOfSurah(surah.number))}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                1 -> LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.heightIn(max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..30).toList()) { juz ->
                        val start = data.juzStart[juz]
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    if (start != null) {
                                        onJump(
                                            data.pageOfAyah(start.surah, start.ayah),
                                            start.surah, start.ayah
                                        )
                                    }
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(arabicDigits(juz), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                2 -> LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    modifier = Modifier.heightIn(max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((1..60).toList()) { hizb ->
                        val start = data.hizbStart[hizb]
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    if (start != null) {
                                        onJump(
                                            data.pageOfAyah(start.surah, start.ayah),
                                            start.surah, start.ayah
                                        )
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(arabicDigits(hizb), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = pageText,
                        onValueChange = {
                            pageText = it.filter { c -> c.isDigit() }
                            pageError = ""
                        },
                        label = { Text("رقم الصفحة (١–٦٠٤)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    if (pageError.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(pageError, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val page = pageText.toIntOrNull()
                            if (page == null || page !in 1..604) {
                                pageError = "أدخل رقم صفحة بين ١ و٦٠٤"
                            } else {
                                onJump(page, 0, 0)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ذهاب إلى الصفحة") }
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("إغلاق")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Ayah actions bottom sheet
// ---------------------------------------------------------------------------


@Composable
private fun AyahActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon, contentDescription = label,
                tint = tint ?: if (filled) {
                    MaterialTheme.colorScheme.onPrimary
                } else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false, textAlign = TextAlign.Center
            )
        }
    }
    if (filled) {
        Button(
            onClick = onClick, modifier = modifier.height(62.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick, modifier = modifier.height(62.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AyahActionsSheet(
    vm: AppViewModel,
    data: MushafData,
    ayah: Ayah,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val bookmarks by vm.bookmarks.collectAsState()
    val packages by vm.audioPackages.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val surah = data.surah(ayah.surah)
    val tafsir by produceState<String?>(initialValue = null, ayah.surah, ayah.ayah) {
        value = vm.tafsir(ayah.surah, ayah.ayah)
    }
    val isBookmark = bookmarks.any {
        it.surah == ayah.surah && it.ayah == ayah.ayah && it.kind == "bookmark"
    }
    val isFavorite = bookmarks.any {
        it.surah == ayah.surah && it.ayah == ayah.ayah && it.kind == "favorite"
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                "سورة ${surah?.nameAr ?: ""} — الآية ${arabicDigits(ayah.ayah)}",
                fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                fontSize = 21.sp, color = Gold
            )
            Text(
                "صفحة ${arabicDigits(data.pageOfAyah(ayah.surah, ayah.ayah))} • " +
                    "الجزء ${arabicDigits(ayah.juz)}" +
                    if (ayah.sajda) " • آية سجدة ۩" else "",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Text(
                ayah.textUthmani, fontFamily = AmiriQuranFamily,
                fontSize = 27.sp, lineHeight = 52.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            // Icon-over-label action buttons: labels never wrap vertically.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AyahActionButton(
                    label = if (isBookmark) "محفوظة" else "علامة",
                    icon = if (isBookmark) Icons.Filled.Bookmark
                    else Icons.Filled.BookmarkBorder,
                    tint = if (isBookmark) Gold else null,
                    modifier = Modifier.weight(1f)
                ) { vm.toggleBookmark(ayah.surah, ayah.ayah, "bookmark") }
                AyahActionButton(
                    label = if (isFavorite) "مفضلة" else "تفضيل",
                    icon = if (isFavorite) Icons.Filled.Favorite
                    else Icons.Filled.FavoriteBorder,
                    tint = if (isFavorite) Gold else null,
                    modifier = Modifier.weight(1f)
                ) { vm.toggleBookmark(ayah.surah, ayah.ayah, "favorite") }
                AyahActionButton(
                    label = "حفظ", icon = Icons.Filled.School,
                    modifier = Modifier.weight(1f)
                ) {
                    vm.putSetting("memo_surah", "${ayah.surah}")
                    vm.putSetting("memo_from", "${ayah.ayah}")
                    onDismiss()
                    vm.navigate(Screen.Memorization)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AyahActionButton(
                    label = "تشغيل الآية", icon = Icons.Filled.PlayArrow,
                    filled = true, modifier = Modifier.weight(1f)
                ) {
                    vm.playFromAyah(ayah.surah, ayah.ayah) { vm.showToast(it) }
                    onDismiss()
                }
                AyahActionButton(
                    label = "مشاركة صورة", icon = Icons.Filled.Share,
                    modifier = Modifier.weight(1f)
                ) { shareVerseImage(context, ayah, surah?.nameAr ?: "") }
                AyahActionButton(
                    label = "نسخ النص", icon = Icons.Filled.ContentCopy,
                    modifier = Modifier.weight(1f)
                ) {
                    clipboard.setText(AnnotatedString(ayah.textUthmani))
                    vm.showToast("نُسخ نص الآية")
                }
            }
            if (packages.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val pkg = packages.first()
                        vm.playPackage(pkg, ayah.surah, ayah.ayah, ayah.surah, Int.MAX_VALUE)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("تشغيل من مكتبتي (${packages.first().name})")
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "التفسير الميسّر", fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Gold
            )
            Spacer(Modifier.height(6.dp))
            if (tafsir == null) {
                CircularProgressIndicator(color = Gold, modifier = Modifier.size(22.dp))
            } else {
                Text(
                    tafsir ?: "لا يوجد تفسير مضمّن لهذه الآية.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "المصدر: التفسير الميسّر — مجمع الملك فهد لطباعة المصحف الشريف، " +
                    "عبر QuranEnc.com، يُعرض دون تغيير.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = {
                    onDismiss()
                    vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("فتح صفحة الآية كاملة")
            }
        }
    }
}
