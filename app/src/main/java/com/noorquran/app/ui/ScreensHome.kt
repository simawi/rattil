@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.noorquran.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorquran.app.data.Ayah
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.chrono.HijrahDate

val HIJRI_MONTHS = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
)

fun hijriTodayText(): String {
    val h = HijrahDate.from(LocalDate.now())
    return "${arabicDigits(h.get(java.time.temporal.ChronoField.DAY_OF_MONTH))} " +
        "${HIJRI_MONTHS[h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1]} " +
        "${arabicDigits(h.get(java.time.temporal.ChronoField.YEAR))} هـ"
}

// ---------------------------------------------------------------------------
// Home / daily wird
// ---------------------------------------------------------------------------

@Composable
fun HomeScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val khatmah by vm.khatmah.collectAsState()
    val player by vm.player.collectAsState()
    val data = vm.mushafData
    val daily = remember { vm.dailyVerse() }
    val lastSurah = settings["last_surah"]?.toIntOrNull()
    val lastAyah = settings["last_ayah"]?.toIntOrNull() ?: 1
    val lastPage = settings["last_page"]?.toIntOrNull() ?: 1
    val streak = settings["wird_streak"]?.toIntOrNull() ?: 0

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Emerald, EmeraldLight)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "رَتِّل", color = GoldSoft, fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 38.sp
                            )
                            Text(
                                "RATTIL", color = GoldSoft.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold, fontSize = 12.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(hijriTodayText(), color = Ivory, fontSize = 15.sp)
                            Text(
                                "المصحف المدني • ٦٠٤ صفحات",
                                color = Ivory.copy(alpha = 0.85f), fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            GoldDivider()
        }

        // ---- Daily wird / khatmah ----
        item {
            val k = khatmah
            when {
                k == null -> StartKhatmahCard(vm)
                k.completedPages >= 604 -> Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald)
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "تقبّل الله — أتممت الختمة",
                            color = GoldSoft, fontFamily = AmiriQuranFamily,
                            fontWeight = FontWeight.Bold, fontSize = 24.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ابدأ ختمة جديدة وواصل وردك اليومي.",
                            color = Ivory, fontSize = 14.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { vm.navigate(Screen.Khatmah) }) {
                            Text("ختمة جديدة")
                        }
                    }
                }
                else -> WirdCard(vm, k, streak)
            }
        }

        // ---- Continue reading / listening ----
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (lastSurah != null && data != null) {
                            vm.navigate(
                                Screen.Mushaf(
                                    data.pageOfAyah(lastSurah, lastAyah), lastSurah, lastAyah
                                )
                            )
                        } else {
                            vm.navigate(Screen.Mushaf(1))
                        }
                    },
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (lastSurah != null) "متابعة القراءة" else "ابدأ القراءة")
                }
                OutlinedButton(
                    onClick = {
                        if (player.hasItem) vm.navigate(Screen.Player)
                        else vm.selectTab(Screen.Audio)
                    },
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (player.hasItem) "متابعة الاستماع" else "الاستماع")
                }
            }
            if (lastSurah != null) {
                val name = vm.surahs.firstOrNull { it.number == lastSurah }?.nameAr ?: ""
                Text(
                    "آخر موضع: سورة $name، الآية ${arabicDigits(lastAyah)}، " +
                        "صفحة ${arabicDigits(lastPage)}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                )
            }
        }

        // ---- Daily verse ----
        if (daily != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                        .clickable {
                            val page = data?.pageOfAyah(daily.surah, daily.ayah) ?: daily.page
                            vm.navigate(Screen.Mushaf(page, daily.surah, daily.ayah))
                        },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            "آية اليوم", color = Gold, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            daily.textUthmani, fontFamily = AmiriQuranFamily,
                            fontSize = 25.sp, lineHeight = 48.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        val name = vm.surahs.firstOrNull { it.number == daily.surah }
                            ?.nameAr ?: ""
                        Text(
                            "سورة $name — الآية ${arabicDigits(daily.ayah)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp, modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // ---- Shortcuts ----
        item {
            Text(
                "أقسام سريعة", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
            val shortcuts = listOf(
                Triple("البحث", Icons.Filled.Search, Screen.Search),
                Triple("العلامات", Icons.Filled.Bookmark, Screen.Bookmarks),
                Triple("الحفظ", Icons.Filled.School, Screen.Memorization),
                Triple("الختمة", Icons.Filled.Repeat, Screen.Khatmah),
                Triple("المسبحة", Icons.Filled.TouchApp, Screen.Tasbih),
                Triple("الهجري", Icons.Filled.DateRange, Screen.Hijri)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(236.dp)
            ) {
                items(shortcuts) { (title, icon, screen) ->
                    Card(
                        modifier = Modifier.clickable { vm.navigate(screen) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                icon, contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StartKhatmahCard(vm: AppViewModel) {
    var selectedDays by remember { mutableIntStateOf(30) }
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald)
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(
                "وردك اليومي", color = GoldSoft, fontFamily = AmiriQuranFamily,
                fontWeight = FontWeight.Bold, fontSize = 24.sp
            )
            Text(
                "اختر مدة الختمة وسيظهر ورد كل يوم هنا مع متابعة تقدّمك صفحةً صفحة.",
                color = Ivory, fontSize = 13.sp, lineHeight = 20.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 15, 30, 60, 90).forEach { days ->
                    FilterChip(
                        selected = selectedDays == days,
                        onClick = { selectedDays = days },
                        label = {
                            Text(
                                "${arabicDigits(days)} يوم",
                                fontWeight = FontWeight.Bold, maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Ivory.copy(alpha = 0.14f),
                            labelColor = Ivory,
                            selectedContainerColor = Gold,
                            selectedLabelColor = Ink
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true, selected = selectedDays == days,
                            borderColor = GoldSoft.copy(alpha = 0.7f),
                            selectedBorderColor = GoldSoft, borderWidth = 1.2.dp
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { vm.startKhatmah(selectedDays) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Gold, contentColor = Ink
                    )
                ) {
                    Text(
                        "ابدأ ختمة ${arabicDigits(selectedDays)} يومًا",
                        fontWeight = FontWeight.Bold, maxLines = 1
                    )
                }
                TextButton(onClick = { vm.navigate(Screen.Khatmah) }) {
                    Text("مدة مخصصة", color = GoldSoft, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WirdCard(
    vm: AppViewModel,
    k: com.noorquran.app.data.KhatmahEntity,
    streak: Int
) {
    val data = vm.mushafData ?: return
    val info = vm.wirdInfo(k)
    val startAyah = data.pageFirstAyah[info.startPage]
    val endAyah = data.pageLastAyah[info.endPage]
    val startSurahName = startAyah?.let { data.surah(it.surah)?.nameAr } ?: ""
    val endSurahName = endAyah?.let { data.surah(it.surah)?.nameAr } ?: ""
    val juz = startAyah?.juz ?: 1
    val snippet = startAyah?.textUthmani?.let { text ->
        val words = text.split(' ')
        if (words.size > 10) words.take(10).joinToString(" ") + " …" else text
    } ?: ""

    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "ورد اليوم", color = GoldSoft, fontFamily = AmiriQuranFamily,
                        fontWeight = FontWeight.Bold, fontSize = 27.sp
                    )
                    Text(
                        "الجزء ${arabicDigits(juz)} • ختمة ${arabicDigits(k.days)} يومًا" +
                            " • اليوم ${arabicDigits(info.elapsedDays)}",
                        color = Ivory.copy(alpha = 0.9f), fontSize = 13.sp
                    )
                }
                // Progress ring
                Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 9.dp.toPx()
                        drawArc(
                            color = Ivory.copy(alpha = 0.22f),
                            startAngle = -90f, sweepAngle = 360f, useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = GoldSoft,
                            startAngle = -90f,
                            sweepAngle = 360f * (k.completedPages / 604f),
                            useCenter = false,
                            topLeft = Offset(stroke / 2, stroke / 2),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        "${arabicDigits(k.completedPages * 100 / 604)}٪",
                        color = GoldSoft, fontWeight = FontWeight.Bold, fontSize = 16.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                vm.basmala, color = Ivory, fontFamily = AmiriQuranFamily,
                fontSize = 24.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "من قوله تعالى:", color = GoldSoft, fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                snippet, color = Ivory, fontFamily = AmiriQuranFamily,
                fontSize = 23.sp, lineHeight = 44.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "يبدأ: سورة $startSurahName، الآية ${arabicDigits(startAyah?.ayah ?: 1)}" +
                    " — صفحة ${arabicDigits(info.startPage)}\n" +
                    "ينتهي: سورة $endSurahName، الآية ${arabicDigits(endAyah?.ayah ?: 1)}" +
                    " — صفحة ${arabicDigits(info.endPage)}" +
                    " (${arabicDigits(info.wirdPages)} صفحات)",
                color = Ivory, fontSize = 14.sp, lineHeight = 24.sp
            )
            if (info.progressInWird > 0) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = {
                        (info.progressInWird.toFloat() / info.wirdPages).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth().height(9.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = GoldSoft, trackColor = Ivory.copy(alpha = 0.25f)
                )
                Text(
                    "قرأت ${arabicDigits(info.progressInWird)} من " +
                        "${arabicDigits(info.wirdPages)} صفحات من ورد اليوم",
                    color = GoldSoft, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                buildString {
                    append(
                        "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات • "
                    )
                    append(
                        "أوراد سابقة: ${arabicDigits(info.previousWirds)} • " +
                            "قادمة: ${arabicDigits(info.upcomingWirds)}"
                    )
                    when {
                        info.lagDays > 0 ->
                            append(" • متأخر ${arabicDigits(info.lagDays)} يوم عن الخطة")
                        info.aheadDays > 0 ->
                            append(" • متقدّم ${arabicDigits(info.aheadDays)} يوم على الخطة")
                        info.doneToday -> append(" • أتممت ورد اليوم ✓")
                        else -> append(" • على الخطة")
                    }
                    if (streak > 1) append(" • سلسلة ${arabicDigits(streak)} أيام")
                },
                color = Ivory.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 21.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        if (startAyah != null) {
                            vm.navigate(
                                Screen.Mushaf(
                                    info.startPage, startAyah.surah, startAyah.ayah
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("اقرأ الورد")
                }
                OutlinedButton(
                    onClick = { vm.markWirdDone() },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(
                        Icons.Filled.CheckCircle, contentDescription = null,
                        tint = GoldSoft
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (info.doneToday) "أتممت وردًا إضافيًا" else "أتممت القراءة",
                        color = Ivory
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Index: surahs / juz / hizb / pages
// ---------------------------------------------------------------------------

@Composable
fun IndexScreen(vm: AppViewModel) {
    val data = vm.mushafData
    var tab by remember { mutableIntStateOf(0) }
    var showGoto by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "فهرس القرآن", onBack = null,
            subtitle = "١١٤ سورة • ٣٠ جزءًا • ٦٠ حزبًا • ٦٠٤ صفحات"
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(onClick = { showGoto = true }, modifier = Modifier.height(50.dp)) { Text("الذهاب إلى سورة:آية", fontWeight = FontWeight.Bold) }
        }
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("السور") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الأجزاء") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الأحزاب") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("الصفحات") })
        }
        if (data == null) return@Column
        when (tab) {
            0 -> LazyColumn(Modifier.fillMaxSize()) {
                items(data.surahs, key = { it.number }) { surah ->
                    val page = data.pageOfSurah(surah.number)
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clickable {
                                vm.navigate(Screen.Mushaf(page, surah.number, 1))
                            },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AyahNumberBadge(surah.number)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "سورة ${surah.nameAr}", fontFamily = AmiriQuranFamily,
                                    fontWeight = FontWeight.Bold, fontSize = 21.sp,
                                    maxLines = 1
                                )
                                Text(
                                    "${surah.revelationAr ?: ""} • " +
                                        "${arabicDigits(surah.ayahCount)} آية • " +
                                        "الجزء ${arabicDigits(surah.startJuz)}",
                                    fontSize = 12.sp, maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "ص ${arabicDigits(page)}", fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, color = Gold,
                                maxLines = 1
                            )
                            IconButton(onClick = {
                                vm.navigate(Screen.SurahReader(surah.number, 1))
                            }) {
                                Icon(
                                    Icons.Filled.MenuBook,
                                    contentDescription = "قراءة سورة ${surah.nameAr} آية آية"
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            1 -> LazyColumn(Modifier.fillMaxSize()) {
                items((1..30).toList(), key = { it }) { juz ->
                    val start = data.juzStart[juz]
                    val page = start?.let { data.pageOfAyah(it.surah, it.ayah) } ?: 1
                    val surahName = start?.let { data.surah(it.surah)?.nameAr } ?: ""
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clickable {
                                if (start != null) {
                                    vm.navigate(Screen.Mushaf(page, start.surah, start.ayah))
                                }
                            },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AyahNumberBadge(juz)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "الجزء ${arabicDigits(juz)}",
                                    fontWeight = FontWeight.Bold, fontSize = 17.sp
                                )
                                if (start != null) {
                                    Text(
                                        "يبدأ من سورة $surahName، الآية " +
                                            arabicDigits(start.ayah),
                                        fontSize = 12.sp, maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                "ص ${arabicDigits(page)}", fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, color = Gold,
                                maxLines = 1
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            2 -> LazyColumn(Modifier.fillMaxSize()) {
                items((1..60).toList(), key = { it }) { hizb ->
                    val start = data.hizbStart[hizb]
                    val page = start?.let { data.pageOfAyah(it.surah, it.ayah) } ?: 1
                    val surahName = start?.let { data.surah(it.surah)?.nameAr } ?: ""
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                            .clickable {
                                if (start != null) {
                                    vm.navigate(Screen.Mushaf(page, start.surah, start.ayah))
                                }
                            },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AyahNumberBadge(hizb)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "الحزب ${arabicDigits(hizb)}",
                                    fontWeight = FontWeight.Bold, fontSize = 17.sp
                                )
                                if (start != null) {
                                    Text(
                                        "يبدأ من سورة $surahName، الآية " +
                                            "${arabicDigits(start.ayah)} • " +
                                            "الجزء ${arabicDigits(start.juz)}",
                                        fontSize = 12.sp, maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                "ص ${arabicDigits(page)}", fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, color = Gold,
                                maxLines = 1
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items((1..604).toList(), key = { it }) { page ->
                    Card(
                        modifier = Modifier.clickable { vm.navigate(Screen.Mushaf(page)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            arabicDigits(page),
                            modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
    if (showGoto && data != null) {
        var surahText by remember { mutableStateOf("") }
        var ayahText by remember { mutableStateOf("") }
        var error by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGoto = false },
            title = { Text("الذهاب إلى موضع") },
            text = {
                Column {
                    OutlinedTextField(
                        value = surahText,
                        onValueChange = { surahText = it.filter { c -> c.isDigit() } },
                        label = { Text("رقم السورة (١–١١٤)") }, singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ayahText,
                        onValueChange = { ayahText = it.filter { c -> c.isDigit() } },
                        label = { Text("رقم الآية") }, singleLine = true
                    )
                    if (error.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = surahText.toIntOrNull()
                    val a = ayahText.toIntOrNull()
                    val surah = data.surahs.firstOrNull { it.number == s }
                    when {
                        surah == null -> error = "رقم السورة يجب أن يكون بين ١ و١١٤"
                        a == null || a !in 1..surah.ayahCount ->
                            error = "رقم الآية يجب أن يكون بين ١ و" +
                                arabicDigits(surah.ayahCount)
                        else -> {
                            showGoto = false
                            vm.navigate(
                                Screen.Mushaf(data.pageOfAyah(surah.number, a), surah.number, a)
                            )
                        }
                    }
                }) { Text("ذهاب") }
            },
            dismissButton = {
                TextButton(onClick = { showGoto = false }) { Text("إلغاء") }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

@Composable
fun SearchScreen(vm: AppViewModel) {
    val data = vm.mushafData
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Ayah>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            "البحث في القرآن", onBack = { vm.back() },
            subtitle = "ابحث دون تشكيل، وستظهر الآيات بنصها العثماني"
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("اكتب كلمة أو عبارة") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    searching = true
                    scope.launch {
                        results = vm.search(query)
                        searched = true
                        searching = false
                    }
                },
                enabled = !searching
            ) {
                Icon(Icons.Filled.Search, contentDescription = "بحث")
                Spacer(Modifier.width(6.dp))
                Text(if (searching) "جارٍ البحث" else "بحث")
            }
        }
        if (searched) {
            Text(
                "النتائج: ${arabicDigits(results.size)}" +
                    if (results.size >= 100) " (أول ١٠٠ نتيجة)" else "",
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (searched && results.isEmpty()) {
            EmptyState("لا نتائج", "جرّب كلمة أخرى أو عبارة أقصر.")
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(results) { ayah ->
                val name = vm.surahs.firstOrNull { it.number == ayah.surah }?.nameAr ?: ""
                val page = data?.pageOfAyah(ayah.surah, ayah.ayah) ?: ayah.page
                Column {
                    Text(
                        "سورة $name — الآية ${arabicDigits(ayah.ayah)} • " +
                            "صفحة ${arabicDigits(page)}",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        fontSize = 12.sp, color = Gold, fontWeight = FontWeight.Bold
                    )
                    AyahRow(ayah, vm.fontSizeSp.coerceAtMost(24f)) {
                        vm.navigate(Screen.Mushaf(page, ayah.surah, ayah.ayah))
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// Bookmarks / favorites
// ---------------------------------------------------------------------------

@Composable
fun BookmarksScreen(vm: AppViewModel) {
    val data = vm.mushafData
    val bookmarks by vm.bookmarks.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val kind = if (tab == 0) "bookmark" else "favorite"
    val shown = bookmarks.filter { it.kind == kind }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("العلامات والمفضلة", onBack = { vm.back() })
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0, onClick = { tab = 0 },
                text = { Text("علامات مرجعية") },
                icon = { Icon(Icons.Filled.Bookmark, contentDescription = null) }
            )
            Tab(
                selected = tab == 1, onClick = { tab = 1 },
                text = { Text("المفضلة") },
                icon = { Icon(Icons.Filled.Favorite, contentDescription = null) }
            )
        }
        if (shown.isEmpty()) {
            EmptyState(
                if (tab == 0) "لا علامات بعد" else "لا آيات مفضلة بعد",
                "افتح المصحف واضغط أي آية ثم زر العلامة أو المفضلة لحفظها هنا."
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown) { b ->
                val ayah = data?.ayah(b.surah, b.ayah)
                val name = vm.surahs.firstOrNull { it.number == b.surah }?.nameAr ?: ""
                val page = data?.pageOfAyah(b.surah, b.ayah) ?: 1
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clickable { vm.navigate(Screen.Mushaf(page, b.surah, b.ayah)) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "سورة $name — الآية ${arabicDigits(b.ayah)} • " +
                                    "صفحة ${arabicDigits(page)}",
                                fontWeight = FontWeight.Bold, color = Gold, fontSize = 13.sp
                            )
                            if (ayah != null) {
                                Text(
                                    ayah.textUthmani, fontFamily = AmiriQuranFamily,
                                    fontSize = 21.sp, lineHeight = 40.sp
                                )
                            }
                        }
                        IconButton(onClick = { vm.toggleBookmark(b.surah, b.ayah, b.kind) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------
// More
// ---------------------------------------------------------------------------

private data class MoreEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val action: () -> Unit
)

@Composable
fun MoreScreen(vm: AppViewModel) {
    val data = vm.mushafData
    val settings by vm.settings.collectAsState()
    val khatmah by vm.khatmah.collectAsState()
    var showAbout by remember { mutableStateOf(false) }
    val lastSurah = settings["last_surah"]?.toIntOrNull()
    val lastAyah = settings["last_ayah"]?.toIntOrNull() ?: 1
    val lastPage = settings["last_page"]?.toIntOrNull() ?: 1

    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("المزيد", onBack = null, subtitle = "رَتِّل — RATTIL") }

        // Khatmah summary + الفاصل
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp)
                    .clickable { vm.navigate(Screen.Khatmah) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "الختمة الحالية", color = GoldSoft,
                        fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                        fontSize = 21.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    val k = khatmah
                    if (k == null) {
                        Text(
                            "لا ختمة جارية — اضغط لبدء خطة قراءة يومية.",
                            color = Ivory, fontSize = 14.sp
                        )
                    } else if (k.completedPages >= 604) {
                        Text("أتممت الختمة — تقبّل الله.", color = Ivory, fontSize = 14.sp)
                    } else {
                        val info = vm.wirdInfo(k)
                        Text(
                            "أوراد سابقة: ${arabicDigits(info.previousWirds)} • " +
                                "ورد اليوم: صفحات ${arabicDigits(info.startPage)}–" +
                                "${arabicDigits(info.endPage)} • " +
                                "أوراد قادمة: ${arabicDigits(info.upcomingWirds)}\n" +
                                "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات" +
                                when {
                                    info.lagDays > 0 ->
                                        " • متأخر ${arabicDigits(info.lagDays)} يوم"
                                    info.aheadDays > 0 ->
                                        " • متقدّم ${arabicDigits(info.aheadDays)} يوم"
                                    info.doneToday -> " • أتممت ورد اليوم ✓"
                                    else -> ""
                                },
                            color = Ivory, fontSize = 14.sp, lineHeight = 24.sp
                        )
                    }
                    if (lastSurah != null) {
                        val name = vm.surahs.firstOrNull { it.number == lastSurah }
                            ?.nameAr ?: ""
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "الفاصل: سورة $name، الآية ${arabicDigits(lastAyah)}، " +
                                "صفحة ${arabicDigits(lastPage)}",
                            color = GoldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // سنن قرآنية
        item {
            Text(
                "سنن قرآنية", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val sunan = listOf(
                    Triple(2, "سورة البقرة", "أخذها بركة"),
                    Triple(18, "سورة الكهف", "نورٌ ما بين الجمعتين"),
                    Triple(67, "سورة الملك", "تشفع لصاحبها")
                )
                sunan.forEachIndexed { index, (surah, title, subtitle) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(cardGradient(index + 1))
                            .clickable {
                                val page = data?.pageOfSurah(surah) ?: 1
                                vm.navigate(Screen.Mushaf(page, surah, 1))
                            }
                            .padding(vertical = 16.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Filled.MenuBook, contentDescription = title,
                                tint = GoldSoft
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                title, color = Ivory, fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                subtitle, color = Ivory.copy(alpha = 0.85f),
                                fontSize = 11.sp, textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        val entries = listOf(
            MoreEntry("البحث في القرآن", "بحث عربي دون تشكيل", Icons.Filled.Search) {
                vm.navigate(Screen.Search)
            },
            MoreEntry("العلامات والمفضلة", "آياتك المحفوظة", Icons.Filled.Bookmark) {
                vm.navigate(Screen.Bookmarks)
            },
            MoreEntry("الحفظ والمراجعة", "تكرار واختبار ومراجعة مجدولة", Icons.Filled.School) {
                vm.navigate(Screen.Memorization)
            },
            MoreEntry("المسبحة الإلكترونية", "عدّاد أذكار بهدف واهتزاز", Icons.Filled.TouchApp) {
                vm.navigate(Screen.Tasbih)
            },
            MoreEntry("التقويم الهجري", "أم القرى الحسابي", Icons.Filled.DateRange) {
                vm.navigate(Screen.Hijri)
            },
            MoreEntry(
                "إدارة التنزيلات", "حجم التلاوات المنزّلة وحذفها", Icons.Filled.Download
            ) { vm.navigate(Screen.Downloads) },
            MoreEntry(
                "مكتبتي", "حزم صوتية استوردتها من هاتفك", Icons.Filled.FolderOpen
            ) { vm.navigate(Screen.Library) },
            MoreEntry(
                "الإعدادات", "المظهر والخط والتذكيرات والنسخ الاحتياطي",
                Icons.Filled.Settings
            ) { vm.navigate(Screen.Settings) },
            MoreEntry(
                "المصادر والتراخيص", "إسناد النص والتفسير والتلاوة والخطوط",
                Icons.Filled.Info
            ) { vm.navigate(Screen.Licenses) },
            MoreEntry("عن رَتِّل", "الإصدار ١٫١٫٠", Icons.Filled.Headphones) {
                showAbout = true
            }
        )
        items(entries) { entry ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
                    .clickable { entry.action() },
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            entry.icon, contentDescription = entry.title,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            entry.subtitle, fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("رَتِّل — RATTIL", fontFamily = AmiriQuranFamily) },
            text = {
                Text(
                    "الإصدار ١٫١٫٠\n\n" +
                        "مصحف مدني كامل (٦٠٤ صفحات) بالرسم العثماني، وتفسير ميسّر، " +
                        "وورد يومي وختمة، وحفظ وأذكار — كلها تعمل دون إنترنت. " +
                        "الإنترنت يُستخدم فقط عند طلبك بثّ التلاوة أو تنزيلها من " +
                        "MP3Quran.net.\n\n" +
                        "لا حسابات، لا إعلانات، لا تتبّع. بياناتك تبقى على هاتفك، " +
                        "والنسخ الاحتياطي ملف تختاره بنفسك من الإعدادات.\n\n" +
                        "مصادر المحتوى وتراخيصه كاملة في «المصادر والتراخيص»."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("حسنًا") }
            }
        )
    }
}
