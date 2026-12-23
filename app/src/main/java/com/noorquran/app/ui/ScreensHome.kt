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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightsStay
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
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
import com.noorquran.app.reminders.Reminders
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "رَتِّل", color = GoldSoft, fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp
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
                Triple("الهجري", Icons.Filled.DateRange, Screen.Hijri),
                Triple("الصلاة", Icons.Filled.Mosque, Screen.Prayer),
                Triple("التلاوة", Icons.Filled.Headphones, Screen.Audio),
                Triple("دعم التطبيق", Icons.Filled.Favorite, Screen.Support)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(348.dp)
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
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "الورد الحالي", fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold, fontSize = 24.sp,
                    color = Emerald, modifier = Modifier.weight(1f)
                )
                Text(
                    "ابدأ ختمتك", color = Gold, fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "اختر مدة الختمة وسيظهر ورد كل يوم هنا: من أين تبدأ، وإلى " +
                    "أين تصل، مع متابعة تقدّمك صفحةً صفحة.",
                fontSize = 14.sp, lineHeight = 23.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 15, 30, 60).forEach { days ->
                    FilterChip(
                        selected = selectedDays == days,
                        onClick = { selectedDays = days },
                        label = {
                            Text(
                                "${arabicDigits(days)} يوم",
                                fontWeight = FontWeight.Bold, maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = Emerald,
                            selectedLabelColor = Ivory
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true, selected = selectedDays == days,
                            borderColor = Gold.copy(alpha = 0.6f),
                            selectedBorderColor = Gold, borderWidth = 1.2.dp
                        )
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { vm.startKhatmah(selectedDays) },
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Emerald, contentColor = Ivory
                    )
                ) {
                    Text(
                        "ابدأ ختمة ${arabicDigits(selectedDays)} يومًا",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { vm.navigate(Screen.Khatmah) },
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("مدة مخصصة", maxLines = 1, fontWeight = FontWeight.Bold)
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
        if (words.size > 9) words.take(9).joinToString(" ") + " …" else text
    } ?: ""

    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "من قوله تعالى", color = EmeraldLight,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "الجزء ${arabicDigits(juz)}", color = Gold,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    vm.basmala, fontFamily = AmiriQuranFamily,
                    fontSize = 23.sp, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    snippet, fontFamily = AmiriQuranFamily,
                    fontSize = 25.sp, lineHeight = 48.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Gold.copy(alpha = 0.35f))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "سورة $startSurahName — آية ${arabicDigits(startAyah?.ayah ?: 1)}",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = Emerald, modifier = Modifier.weight(1f)
                    )
                    Text(
                        "صفحة ${arabicDigits(info.startPage)}",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Gold
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "إلى سورة $endSurahName — آية ${arabicDigits(endAyah?.ayah ?: 1)}",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = Emerald, modifier = Modifier.weight(1f)
                    )
                    Text(
                        "صفحة ${arabicDigits(info.endPage)}",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Gold
                    )
                }
                if (info.progressInWird > 0) {
                    LinearProgressIndicator(
                        progress = {
                            (info.progressInWird.toFloat() / info.wirdPages)
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth().height(9.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = Gold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        "قرأت ${arabicDigits(info.progressInWird)} من " +
                            "${arabicDigits(info.wirdPages)} صفحات من ورد اليوم",
                        color = EmeraldLight, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (startAyah != null) {
                        vm.navigate(
                            Screen.Mushaf(info.startPage, startAyah.surah, startAyah.ayah)
                        )
                    }
                },
                modifier = Modifier.weight(1.25f).height(58.dp),
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Emerald, contentColor = Ivory
                )
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اقرأ الورد", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Button(
                onClick = { vm.markWirdDone() },
                modifier = Modifier.weight(1f).height(58.dp),
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = GoldSoft, contentColor = Ink
                )
            ) {
                Text(
                    if (info.doneToday) "أتممت وردًا إضافيًا" else "أتممت القراءة",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        // Khatmah progress summary (own identity, reference-inspired layout)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "الختمة الحالية", fontWeight = FontWeight.Bold, fontSize = 18.sp,
                modifier = Modifier.weight(1f)
            )
            when {
                info.lagDays > 0 -> Text(
                    "⚠ أنت متأخر عن ختمتك بـ ${arabicDigits(info.lagDays)} يوم",
                    color = Color(0xFFB3261E), fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                info.aheadDays > 0 -> Text(
                    "متقدّم ${arabicDigits(info.aheadDays)} يوم على الخطة ✓",
                    color = EmeraldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
                info.doneToday -> Text(
                    "أتممت ورد اليوم ✓", color = EmeraldLight,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
                else -> Text(
                    "على الخطة", color = EmeraldLight,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (k.completedPages / 604f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(12.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = Emerald,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                "الأوراد السابقة: ${arabicDigits(info.previousWirds)}",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "الأوراد القادمة: ${arabicDigits(info.upcomingWirds)}",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات " +
                "(${arabicDigits(k.completedPages * 100 / 604)}٪) • " +
                "ختمة ${arabicDigits(k.days)} يومًا • اليوم ${arabicDigits(info.elapsedDays)}" +
                if (streak > 1) " • سلسلة ${arabicDigits(streak)} أيام" else "",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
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
            "الفهرس", onBack = null,
            subtitle = "١١٤ سورة • ٣٠ جزءًا • ٦٠ حزبًا • ٦٠٤ صفحات"
        )
        TabRow(
            selectedTabIndex = tab,
            containerColor = Emerald,
            contentColor = Ivory
        ) {
            listOf("السور", "الأجزاء", "الأحزاب", "الصفحات").forEachIndexed { i, title ->
                Tab(
                    selected = tab == i, onClick = { tab = i },
                    text = {
                        Text(
                            title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            color = if (tab == i) GoldSoft else Ivory.copy(alpha = 0.75f)
                        )
                    }
                )
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                when (tab) {
                    0 -> "اختر سورة لفتحها في المصحف"
                    1 -> "اختر جزءًا لفتحه في المصحف"
                    2 -> "اختر حزبًا لفتحه في المصحف"
                    else -> "اختر صفحة من المصحف المدني"
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { showGoto = true }, modifier = Modifier.height(46.dp),
                shape = RoundedCornerShape(12.dp)
            ) { Text("سورة:آية", fontWeight = FontWeight.Bold) }
        }
        HorizontalDivider(color = Gold.copy(alpha = 0.4f))
        if (data == null) return@Column
        when (tab) {
            0 -> LazyColumn(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                items(data.surahs, key = { it.number }) { surah ->
                    val page = data.pageOfSurah(surah.number)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                vm.navigate(Screen.Mushaf(page, surah.number, 1))
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${arabicDigits(surah.number)}.",
                            fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            color = Emerald, modifier = Modifier.width(44.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "سورة ${surah.nameAr}", fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 21.sp,
                                color = Emerald, maxLines = 1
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
                            "صفحة ${arabicDigits(page)}", fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        IconButton(onClick = {
                            vm.navigate(Screen.SurahReader(surah.number, 1))
                        }) {
                            Icon(
                                Icons.Filled.MenuBook, tint = Gold,
                                contentDescription = "قراءة سورة ${surah.nameAr} آية آية"
                            )
                        }
                    }
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            1 -> LazyColumn(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                items((1..30).toList(), key = { it }) { juz ->
                    val start = data.juzStart[juz]
                    val page = start?.let { data.pageOfAyah(it.surah, it.ayah) } ?: 1
                    val surahName = start?.let { data.surah(it.surah)?.nameAr } ?: ""
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                if (start != null) {
                                    vm.navigate(Screen.Mushaf(page, start.surah, start.ayah))
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${arabicDigits(juz)}.",
                            fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            color = Emerald, modifier = Modifier.width(44.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "الجزء ${arabicDigits(juz)}",
                                fontWeight = FontWeight.Bold, fontSize = 18.sp,
                                color = Emerald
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
                            "صفحة ${arabicDigits(page)}", fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            2 -> LazyColumn(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                items((1..60).toList(), key = { it }) { hizb ->
                    val start = data.hizbStart[hizb]
                    val page = start?.let { data.pageOfAyah(it.surah, it.ayah) } ?: 1
                    val surahName = start?.let { data.surah(it.surah)?.nameAr } ?: ""
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                if (start != null) {
                                    vm.navigate(Screen.Mushaf(page, start.surah, start.ayah))
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${arabicDigits(hizb)}.",
                            fontWeight = FontWeight.Bold, fontSize = 17.sp,
                            color = Emerald, modifier = Modifier.width(44.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                "الحزب ${arabicDigits(hizb)}",
                                fontWeight = FontWeight.Bold, fontSize = 18.sp,
                                color = Emerald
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
                            "صفحة ${arabicDigits(page)}", fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )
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
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Text(
                            arabicDigits(page),
                            modifier = Modifier.padding(vertical = 13.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                            color = Emerald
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

@Composable
private fun MoreSectionHeader(title: String) {
    Text(
        title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp)
    )
}

@Composable
private fun MoreRow(
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    badge: String? = null,
    iconTint: Color = EmeraldLight,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            if (subtitle != null) {
                Text(
                    subtitle, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (badge != null) {
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(Emerald)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(badge, color = Ivory, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
    HorizontalDivider(
        Modifier.padding(horizontal = 20.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
    )
}

@Composable
fun MoreScreen(vm: AppViewModel) {
    val data = vm.mushafData
    val settings by vm.settings.collectAsState()
    val khatmah by vm.khatmah.collectAsState()
    val context = LocalContext.current
    var showAbout by remember { mutableStateOf(false) }
    val lastSurah = settings["last_surah"]?.toIntOrNull()
    val lastAyah = settings["last_ayah"]?.toIntOrNull() ?: 1
    val lastPage = settings["last_page"]?.toIntOrNull() ?: 1

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context, "لن تصل المنبهات دون إذن الإشعارات", Toast.LENGTH_LONG
            ).show()
        }
    }
    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @Composable
    fun ReminderToggleRow(
        title: String, kind: String, icon: ImageVector,
        defaultHour: Int, defaultMinute: Int = 0, subtitle: String? = null
    ) {
        val enabled = settings["reminder_${kind}_enabled"] == "1"
        val hour = settings["reminder_${kind}_hour"]?.toIntOrNull() ?: defaultHour
        val minute = settings["reminder_${kind}_minute"]?.toIntOrNull() ?: defaultMinute
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = EmeraldLight,
                modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    subtitle ?: "الساعة ${arabicDigits(hour)}:" +
                        arabicDigits(minute).padStart(2, '٠'),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                android.app.TimePickerDialog(
                    context,
                    { _, h, m ->
                        vm.putSetting("reminder_${kind}_hour", "$h")
                        vm.putSetting("reminder_${kind}_minute", "$m")
                        Reminders.saveAndSchedule(context, kind, h, m, enabled)
                    },
                    hour, minute, true
                ).show()
            }) {
                Text(
                    "${arabicDigits(hour)}:${arabicDigits(minute).padStart(2, '٠')}",
                    fontWeight = FontWeight.Bold, color = Emerald
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    if (on) ensureNotificationPermission()
                    vm.putSetting("reminder_${kind}_enabled", if (on) "1" else "0")
                    vm.putSetting("reminder_${kind}_hour", "$hour")
                    vm.putSetting("reminder_${kind}_minute", "$minute")
                    Reminders.saveAndSchedule(context, kind, hour, minute, on)
                }
            )
        }
        HorizontalDivider(
            Modifier.padding(horizontal = 20.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("المزيد", onBack = null, subtitle = "رَتِّل — RATTIL") }

        item { MoreSectionHeader("دعم التطبيق") }
        item {
            MoreRow(
                "قم بدعم التطبيق", Icons.Filled.Favorite,
                subtitle = "انشره ولك أجر كل حرف يُتلى به",
                iconTint = Color(0xFFE5484D)
            ) { vm.navigate(Screen.Support) }
        }

        item { MoreSectionHeader("الختمة الحالية") }
        val k = khatmah
        if (k == null || k.completedPages >= 604) {
            item {
                MoreRow(
                    if (k == null) "ابدأ ختمة جديدة" else "أتممت الختمة — ختمة جديدة",
                    Icons.Filled.Repeat,
                    subtitle = "خطة ورد يومي بمدة تختارها"
                ) { vm.navigate(Screen.Khatmah) }
            }
        } else {
            val info = vm.wirdInfo(k)
            item {
                MoreRow(
                    "الأوراد السابقة", Icons.Filled.CheckCircle,
                    badge = arabicDigits(info.previousWirds)
                ) { vm.navigate(Screen.Khatmah) }
            }
            item {
                MoreRow(
                    "الأوراد القادمة", Icons.Filled.DateRange,
                    badge = arabicDigits(info.upcomingWirds)
                ) { vm.navigate(Screen.Khatmah) }
            }
        }
        item {
            val name = lastSurah?.let { n ->
                vm.surahs.firstOrNull { it.number == n }?.nameAr
            }
            MoreRow(
                "الفاصل", Icons.Filled.Bookmark,
                subtitle = if (name != null) {
                    "سورة $name، الآية ${arabicDigits(lastAyah)}، " +
                        "صفحة ${arabicDigits(lastPage)}"
                } else "لا موضع محفوظ بعد — ابدأ القراءة"
            ) {
                if (lastSurah != null && data != null) {
                    vm.navigate(
                        Screen.Mushaf(
                            data.pageOfAyah(lastSurah, lastAyah), lastSurah, lastAyah
                        )
                    )
                } else {
                    vm.navigate(Screen.Mushaf(1))
                }
            }
        }

        item { MoreSectionHeader("سنن قرآنية") }
        item {
            MoreRow("سورة الكهف", Icons.Filled.MenuBook, subtitle = "نورٌ ما بين الجمعتين") {
                vm.navigate(Screen.Mushaf(data?.pageOfSurah(18) ?: 293, 18, 1))
            }
        }
        item {
            MoreRow("سورة الملك", Icons.Filled.MenuBook, subtitle = "تشفع لصاحبها") {
                vm.navigate(Screen.Mushaf(data?.pageOfSurah(67) ?: 562, 67, 1))
            }
        }
        item {
            MoreRow("سورة البقرة", Icons.Filled.MenuBook, subtitle = "أخذها بركة") {
                vm.navigate(Screen.Mushaf(data?.pageOfSurah(2) ?: 2, 2, 1))
            }
        }

        item { MoreSectionHeader("التلاوة") }
        item {
            MoreRow(
                "التلاوة والاستماع", Icons.Filled.Headphones,
                subtitle = "قرّاء للبث والتنزيل والاستماع دون إنترنت"
            ) { vm.selectTab(Screen.Audio) }
        }

        item { MoreSectionHeader("مواقيت الصلاة") }
        item {
            MoreRow(
                "مواقيت الصلاة", Icons.Filled.Mosque,
                subtitle = "حساب محلي لمدينتك دون إنترنت"
            ) { vm.navigate(Screen.Prayer) }
        }
        item {
            MoreRow(
                "اتجاه القبلة", Icons.Filled.Explore,
                subtitle = "بوصلة القبلة من موقعك"
            ) { vm.navigate(Screen.Prayer) }
        }

        item { MoreSectionHeader("منبهات الأذكار") }
        item {
            ReminderToggleRow(
                "منبه أذكار الصباح", Reminders.KIND_SABAH, Icons.Filled.WbSunny, 7
            )
        }
        item {
            ReminderToggleRow(
                "منبه أذكار المساء", Reminders.KIND_MASA, Icons.Filled.NightsStay, 17, 30
            )
        }
        item {
            ReminderToggleRow(
                "منبه ورد القراءة", Reminders.KIND_WIRD, Icons.Filled.MenuBook, 6
            )
        }

        item { MoreSectionHeader("منبهات السنن") }
        item {
            ReminderToggleRow(
                "منبه سورة الملك", Reminders.KIND_MULK, Icons.Filled.Notifications, 21,
                subtitle = "كل ليلة قبل النوم"
            )
        }
        item {
            ReminderToggleRow(
                "منبه سورة الكهف", Reminders.KIND_KAHF, Icons.Filled.Notifications, 7,
                subtitle = "كل يوم جمعة"
            )
        }
        item {
            ReminderToggleRow(
                "منبه سورة البقرة", Reminders.KIND_BAQARA, Icons.Filled.Notifications, 8
            )
        }

        item { MoreSectionHeader("أدوات") }
        item {
            MoreRow("البحث في القرآن", Icons.Filled.Search, subtitle = "بحث عربي دون تشكيل") {
                vm.navigate(Screen.Search)
            }
        }
        item {
            MoreRow("العلامات والمفضلة", Icons.Filled.Bookmark, subtitle = "آياتك المحفوظة") {
                vm.navigate(Screen.Bookmarks)
            }
        }
        item {
            MoreRow(
                "الحفظ والمراجعة", Icons.Filled.School,
                subtitle = "تكرار واختبار ومراجعة مجدولة"
            ) { vm.navigate(Screen.Memorization) }
        }
        item {
            MoreRow("المسبحة الإلكترونية", Icons.Filled.TouchApp, subtitle = "عدّاد بهدف واهتزاز") {
                vm.navigate(Screen.Tasbih)
            }
        }
        item {
            MoreRow("التقويم الهجري", Icons.Filled.DateRange, subtitle = "أم القرى الحسابي") {
                vm.navigate(Screen.Hijri)
            }
        }
        item {
            MoreRow(
                "إدارة التنزيلات", Icons.Filled.Download,
                subtitle = "حجم التلاوات المنزّلة وحذفها"
            ) { vm.navigate(Screen.Downloads) }
        }
        item {
            MoreRow("مكتبتي", Icons.Filled.FolderOpen, subtitle = "حزم صوتية من هاتفك") {
                vm.navigate(Screen.Library)
            }
        }

        item { MoreSectionHeader("الإعدادات") }
        item {
            MoreRow(
                "الإعدادات", Icons.Filled.Settings,
                subtitle = "المظهر والخط والتذكيرات والنسخ الاحتياطي"
            ) { vm.navigate(Screen.Settings) }
        }
        item {
            MoreRow(
                "المصادر والتراخيص", Icons.Filled.Info,
                subtitle = "إسناد النص والتفسير والتلاوة والخطوط"
            ) { vm.navigate(Screen.Licenses) }
        }
        item {
            MoreRow("عن رَتِّل", Icons.Filled.Share, subtitle = "الإصدار ١٫٢٫٠") {
                showAbout = true
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("رَتِّل — RATTIL", fontFamily = AmiriQuranFamily) },
            text = {
                Text(
                    "الإصدار ١٫٢٫٠\n\n" +
                        "مصحف مدني كامل (٦٠٤ صفحات) بالرسم العثماني، وتفسير ميسّر، " +
                        "وورد يومي وختمة، وحفظ وأذكار، ومواقيت صلاة وقبلة — " +
                        "كلها تعمل دون إنترنت. الإنترنت يُستخدم فقط عند طلبك " +
                        "بثّ التلاوة أو تنزيلها من MP3Quran.net.\n\n" +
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
