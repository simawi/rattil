package com.noorquran.app.ui.mushaf

import android.app.Activity
import android.graphics.Paint
import android.graphics.Typeface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.noorquran.app.ui.readerFontFamily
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
// One Mushaf page.
//
// Rendering approach (v1.2.2, replacing the per-word Canvas engine that
// clipped words and overlapped ayah markers on device): every Madinah
// line is ONE shaped text run drawn by Compose Text, so the platform
// text engine (Minikin/HarfBuzz) shapes, orders RTL and measures the
// exact glyphs it draws. Ayah-end markers are the font's own U+06DD
// ornament with the ayah number inside it, as a coloured span in the
// same run, so a marker can never overlap a word. Justification is
// done with hair spaces (U+200A) distributed between words and then
// re-measured with the same measurer; a line is only drawn after its
// measured width fits the content width with margin, and any line
// still too wide shrinks its font until it fits. No per-word x
// positioning exists anymore, so nothing can be clipped or overlapped
// by placement arithmetic. Verified by shaped HarfBuzz renders of
// pages 1, 2, 3, 302 and 604 before release.
// ---------------------------------------------------------------------------

private data class LineToken(
    val text: String,
    val ref: String,
    val surah: Int,
    val ayah: Int,
    val isMarker: Boolean
)

private data class BuiltLine(
    val annotated: AnnotatedString,
    val fontSizeSp: Float,
    /** char range -> (surah, ayah) for tap detection */
    val ranges: List<Pair<IntRange, Pair<Int, Int>>>
)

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
    val fontSetting = vm.readerFont
    val zoom = vm.mushafZoom
    val fontFamily = remember(fontSetting) { readerFontFamily(fontSetting) }
    val specialPage = page <= 2
    val allLines = data.pages[page - 1]
    val lines = if (specialPage) allLines.take(8) else allLines
    val firstAyah = data.pageFirstAyah[page]
    val surahNames = data.pageSurahs[page].orEmpty()
        .mapNotNull { data.surah(it)?.nameAr }
        .joinToString("  •  ") { "سورة $it" }
    val juz = firstAyah?.juz ?: 1
    val hizb = ((firstAyah?.hizbQuarter ?: 1) - 1) / 4 + 1
    val scrollState = rememberScrollState()

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.page)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(6.dp)
            .border(1.2.dp, colors.frameSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            // Slim header: surah name(s) + juz/hizb on one row.
            Row(
                Modifier.fillMaxWidth().height(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    surahNames, color = colors.accent, fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "الجزء ${arabicDigits(juz)} • الحزب ${arabicDigits(hizb)}",
                    color = colors.accent, fontFamily = fontFamily, fontSize = 13.sp,
                    maxLines = 1, softWrap = false
                )
            }
            Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(colors.frameSoft.copy(alpha = 0.6f))
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val density = LocalDensity.current
                val lineCount = lines.size.coerceAtLeast(1)
                val baseLineHeight = maxHeight / lineCount
                val lineHeight = baseLineHeight * maxOf(1f, zoom)
                val scrollable = zoom > 1.01f
                val textWidthPx = with(density) { (maxWidth - 22.dp).toPx() }
                val lineHeightPx = with(density) { baseLineHeight.toPx() }
                // Font size from content width: a median Madinah line is
                // ~17.1em in Amiri Quran; sizing at width/18.6 leaves
                // ~8% slack that justification distributes as natural
                // word spacing. Pages 1-2 use larger type. Height cap
                // keeps glyphs inside their line band on short screens.
                val divisor = when {
                    specialPage -> 12.4f
                    fontSetting == READER_FONT_SCHEHERAZADE -> 19.8f
                    else -> 18.6f
                }
                val baseFontPx = minOf(
                    textWidthPx / divisor,
                    lineHeightPx * if (specialPage) 0.42f else 0.50f
                ) * zoom
                val columnModifier = if (scrollable) {
                    Modifier.fillMaxSize().verticalScroll(scrollState)
                } else {
                    Modifier.fillMaxSize()
                }
                Column(columnModifier) {
                    lines.forEach { line ->
                        MushafLineRow(
                            data = data, line = line, colors = colors,
                            fontFamily = fontFamily, specialPage = specialPage,
                            textWidthPx = textWidthPx, baseFontPx = baseFontPx,
                            selectedRef = selectedRef, playingRef = playingRef,
                            onTapAyah = onTapAyah,
                            onLongPressAyah = onLongPressAyah,
                            onTapEmpty = onTapEmpty,
                            onDoubleTap = onDoubleTap,
                            modifier = Modifier.fillMaxWidth().height(lineHeight)
                        )
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(colors.frameSoft.copy(alpha = 0.6f))
            )
            Box(
                Modifier.fillMaxWidth().height(28.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onTapEmpty() })
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    arabicDigits(page), color = colors.accent,
                    fontFamily = fontFamily, fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun MushafLineRow(
    data: MushafData,
    line: MushafLine,
    colors: PageColors,
    fontFamily: FontFamily,
    specialPage: Boolean,
    textWidthPx: Float,
    baseFontPx: Float,
    selectedRef: String?,
    playingRef: String?,
    onTapAyah: (Int, Int) -> Unit,
    onLongPressAyah: (Int, Int) -> Unit,
    onTapEmpty: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        // Margin gutter for hizb-quarter markers (printed Mushaf style).
        Box(
            Modifier.width(34.dp).fillMaxHeight().clip(RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            val marker = (line as? MushafLine.AyahLine)?.segments
                ?.firstNotNullOfOrNull { data.quarterMarker[it.ref] }
            if (marker != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(7.dp).rotate(45f).background(colors.frameSoft)
                    )
                    Text(
                        when (marker.kind) {
                            "hizb" -> "حزب ${arabicDigits(marker.hizb)}"
                            "rub" -> "ربع"
                            "nisf" -> "نصف"
                            else -> "¾"
                        },
                        color = colors.accent, fontSize = 7.sp,
                        maxLines = 1, softWrap = false
                    )
                }
            }
        }
        Box(
            Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            when (line) {
                is MushafLine.SurahHeader -> {
                    val surah = data.surah(line.surah)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.72f)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(colors.banner))
                            .border(1.dp, colors.frameSoft, RoundedCornerShape(50))
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { onTapEmpty() })
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (surah != null) {
                            val titleSp = with(density) { (baseFontPx * 0.92f).toSp() }
                            Text(
                                "سورة ${surah.nameAr}   ${surah.revelationAr ?: ""} • آياتها " +
                                    arabicDigits(surah.ayahCount),
                                color = colors.bannerText, fontFamily = fontFamily,
                                fontWeight = FontWeight.Bold, fontSize = titleSp,
                                maxLines = 1, softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
                is MushafLine.Basmala -> {
                    val basmalaSp = with(density) { (baseFontPx * 1.02f).toSp() }
                    Text(
                        data.basmala, color = colors.accent, fontFamily = fontFamily,
                        fontSize = basmalaSp, maxLines = 1, softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
                            detectTapGestures(onTap = { onTapEmpty() })
                        }
                    )
                }
                is MushafLine.AyahLine -> {
                    val tokens = remember(line) {
                        val result = mutableListOf<LineToken>()
                        for (segment in line.segments) {
                            val words = data.segmentWords(segment)
                            if (words.isNotEmpty()) {
                                result += LineToken(
                                    words.joinToString(" "), segment.ref,
                                    segment.surah, segment.ayah, false
                                )
                            }
                            if (segment.ayahEndsHere) {
                                result += LineToken(
                                    "\u06DD" + arabicDigits(segment.ayah), segment.ref,
                                    segment.surah, segment.ayah, true
                                )
                            }
                        }
                        result
                    }
                    val built = remember(
                        tokens, textWidthPx, baseFontPx, selectedRef, playingRef, colors
                    ) {
                        buildLine(
                            measurer = measurer, density = density,
                            tokens = tokens, centered = line.centered,
                            specialPage = specialPage,
                            textWidthPx = textWidthPx, baseFontPx = baseFontPx,
                            fontFamily = fontFamily, colors = colors,
                            selectedRef = selectedRef, playingRef = playingRef
                        )
                    }
                    var textLayout by remember(built) {
                        mutableStateOf<TextLayoutResult?>(null)
                    }
                    fun refAt(offset: Offset): Pair<Int, Int>? {
                        val layout = textLayout ?: return null
                        val charOffset = layout.getOffsetForPosition(offset)
                        return built.ranges.firstOrNull { charOffset in it.first }?.second
                            ?: built.ranges.minByOrNull {
                                minOf(
                                    abs(charOffset - it.first.first),
                                    abs(charOffset - it.first.last)
                                )
                            }?.second
                    }
                    Text(
                        text = built.annotated,
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = built.fontSizeSp.sp,
                            lineHeight = (built.fontSizeSp * 1.85f).sp,
                            color = colors.text,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        onTextLayout = { textLayout = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(built) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val ref = refAt(offset)
                                        if (ref != null) {
                                            onTapAyah(ref.first, ref.second)
                                        } else {
                                            onTapEmpty()
                                        }
                                    },
                                    onLongPress = { offset ->
                                        refAt(offset)?.let {
                                            onLongPressAyah(it.first, it.second)
                                        }
                                    },
                                    onDoubleTap = { onDoubleTap() }
                                )
                            }
                    )
                }
                MushafLine.Empty -> {
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTapGestures(onTap = { onTapEmpty() })
                        }
                    )
                }
            }
        }
    }
}

/**
 * Builds one line as a single shaped run, shrinks it until its measured
 * width fits [textWidthPx] with margin, then justifies it with hair
 * spaces (re-measured, reduced until it still fits). Short/centered
 * lines keep natural spacing and are centered by the Text alignment.
 */
private fun buildLine(
    measurer: TextMeasurer,
    density: Density,
    tokens: List<LineToken>,
    centered: Boolean,
    specialPage: Boolean,
    textWidthPx: Float,
    baseFontPx: Float,
    fontFamily: FontFamily,
    colors: PageColors,
    selectedRef: String?,
    playingRef: String?
): BuiltLine {
    val targetWidth = textWidthPx * 0.985f
    fun style(fontPx: Float) = TextStyle(
        fontFamily = fontFamily,
        fontSize = with(density) { fontPx.toSp() },
        color = colors.text,
        textAlign = TextAlign.Center
    )
    fun build(hairCount: Int): Pair<AnnotatedString, List<Pair<IntRange, Pair<Int, Int>>>> {
        val ranges = mutableListOf<Pair<IntRange, Pair<Int, Int>>>()
        val annotated = buildAnnotatedString {
            tokens.forEachIndexed { index, token ->
                if (index > 0) {
                    append(" ")
                    repeat(hairCount) { append("\u200A") }
                }
                val start = length
                val highlight = when (token.ref) {
                    selectedRef -> colors.selected
                    playingRef -> colors.playing
                    else -> null
                }
                withStyle(
                    SpanStyle(
                        color = if (token.isMarker) colors.frame else colors.text,
                        background = highlight ?: Color.Transparent
                    )
                ) {
                    append(token.text)
                }
                ranges += (start until length) to (token.surah to token.ayah)
            }
        }
        return annotated to ranges
    }
    fun measure(annotated: AnnotatedString, fontPx: Float): Int =
        measurer.measure(
            text = annotated,
            style = style(fontPx),
            constraints = Constraints(maxWidth = Int.MAX_VALUE),
            softWrap = false,
            maxLines = 1
        ).size.width

    var fontPx = baseFontPx
    var built = build(0)
    var width = measure(built.first, fontPx)
    if (width > targetWidth && width > 0) {
        fontPx *= targetWidth / width
        width = measure(built.first, fontPx)
        // One more conservative pass in case rounding still overflows.
        if (width > targetWidth && width > 0) {
            fontPx *= (targetWidth / width) * 0.99f
            width = measure(built.first, fontPx)
        }
    }
    val gaps = tokens.size - 1
    if ((!centered || specialPage) && gaps > 0 && width < targetWidth) {
        val extraPerGap = (targetWidth - width) / gaps
        if (extraPerGap <= fontPx * 0.38f) {
            val hairWidth = (
                measure(AnnotatedString("ا\u200Aا"), fontPx) -
                    measure(AnnotatedString("اا"), fontPx)
                ).coerceAtLeast(1)
            var hairCount = (extraPerGap / hairWidth).roundToInt().coerceIn(0, 14)
            while (hairCount > 0) {
                val candidate = build(hairCount)
                if (measure(candidate.first, fontPx) <= targetWidth) {
                    built = candidate
                    break
                }
                hairCount--
            }
        }
    }
    return BuiltLine(
        annotated = built.first,
        fontSizeSp = with(density) { fontPx.toSp().value },
        ranges = built.second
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
                modifier = Modifier.size(18.dp)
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
