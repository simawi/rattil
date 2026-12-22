@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.noorquran.app.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private data class HomeEntry(val title: String, val icon: ImageVector, val screen: Screen)

@Composable
fun HomeScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val khatmah by vm.khatmah.collectAsState()
    val packages by vm.audioPackages.collectAsState()
    val daily = remember { vm.dailyVerse() }
    val lastSurah = settings["last_surah"]?.toIntOrNull()
    val lastAyah = settings["last_ayah"]?.toIntOrNull() ?: 1
    val lastPage = settings["last_page"]?.toIntOrNull() ?: 1
    val listenRef = settings["listen_ref"]
    val listenPackageId = settings["listen_package"]?.toLongOrNull()
    val listenPackage = packages.firstOrNull { it.id == listenPackageId }

    val entries = listOf(
        HomeEntry("المصحف", Icons.Filled.MenuBook, Screen.Mushaf(lastPage)),
        HomeEntry("فهرس السور والأجزاء", Icons.Filled.MenuBook, Screen.Index),
        HomeEntry("البحث", Icons.Filled.Search, Screen.Search),
        HomeEntry("العلامات والمفضلة", Icons.Filled.Bookmark, Screen.Bookmarks),
        HomeEntry("الصوت والتلاوة", Icons.Filled.Headphones, Screen.Audio),
        HomeEntry("الحفظ والمراجعة", Icons.Filled.School, Screen.Memorization),
        HomeEntry("الختمة", Icons.Filled.Repeat, Screen.Khatmah),
        HomeEntry("الأذكار", Icons.Filled.WbSunny, Screen.Adhkar),
        HomeEntry("المسبحة", Icons.Filled.TouchApp, Screen.Tasbih),
        HomeEntry("التقويم الهجري", Icons.Filled.DateRange, Screen.Hijri),
        HomeEntry("الإعدادات", Icons.Filled.Settings, Screen.Settings)
    )

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Emerald, EmeraldLight)))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        "رَتِّل", color = GoldSoft, fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold, fontSize = 34.sp
                    )
                    Text(
                        "RATTIL", color = GoldSoft.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Text(hijriTodayText(), color = Ivory, fontSize = 15.sp)
                    Text(
                        "قراءة وتفسير وحفظ — دون إنترنت إطلاقًا",
                        color = Ivory.copy(alpha = 0.85f), fontSize = 13.sp
                    )
                }
            }
            GoldDivider()
        }
        if (daily != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                        .clickable { vm.navigate(Screen.AyahDetail(daily.surah, daily.ayah)) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            "آية اليوم", color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            daily.textUthmani, fontFamily = FontFamily.Serif,
                            fontSize = 24.sp, lineHeight = 44.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        val name = vm.surahs.firstOrNull { it.number == daily.surah }?.nameAr ?: ""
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
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (lastSurah != null) vm.navigate(Screen.SurahReader(lastSurah, lastAyah))
                        else vm.navigate(Screen.Mushaf(1))
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (lastSurah != null) "متابعة القراءة" else "ابدأ القراءة")
                }
                Button(
                    onClick = { vm.navigate(Screen.Audio) },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (listenPackage != null && listenRef != null) "متابعة الاستماع" else "الاستماع")
                }
            }
            if (lastSurah != null) {
                val name = vm.surahs.firstOrNull { it.number == lastSurah }?.nameAr ?: ""
                Text(
                    "آخر موضع: سورة $name، الآية ${arabicDigits(lastAyah)}، صفحة ${arabicDigits(lastPage)}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                )
            }
        }
        khatmah?.let { k ->
            if (k.active) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                            .clickable { vm.navigate(Screen.Khatmah) },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("تقدّم الختمة", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { k.completedPages / 604f },
                                modifier = Modifier.fillMaxWidth().height(10.dp),
                                color = Gold, trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات • " +
                                    "ورد اليوم ${arabicDigits(vm.khatmahDailyPages(k))} صفحات",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(470.dp)
            ) {
                items(entries) { entry ->
                    Card(
                        modifier = Modifier.clickable { vm.navigate(entry.screen) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                entry.icon, contentDescription = entry.title,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                entry.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IndexScreen(vm: AppViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var showGoto by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("فهرس القرآن", onBack = { vm.back() }, subtitle = "١١٤ سورة • ٣٠ جزءًا • ٦٠٤ صفحات")
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
            Button(onClick = { showGoto = true }) { Text("الذهاب إلى سورة:آية") }
        }
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("السور") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الأجزاء") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الصفحات") })
        }
        when (tab) {
            0 -> LazyColumn(Modifier.fillMaxSize()) {
                items(vm.surahs) { surah ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { vm.navigate(Screen.SurahReader(surah.number, 1)) },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AyahNumberBadge(surah.number)
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "سورة ${surah.nameAr}", fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold, fontSize = 19.sp
                                )
                                Text(
                                    "${surah.revelationAr ?: ""} • ${arabicDigits(surah.ayahCount)} آية • " +
                                        "صفحة ${arabicDigits(surah.startPage)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(surah.nameEn ?: "", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            1 -> LazyColumn(Modifier.fillMaxSize()) {
                items((1..30).toList()) { juz ->
                    val first = remember(juz) { vm.content.firstAyahOfJuz(juz) }
                    val surahName = first?.let { f ->
                        vm.surahs.firstOrNull { it.number == f.surah }?.nameAr
                    } ?: ""
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable {
                                if (first != null) vm.navigate(Screen.Mushaf(first.page))
                            },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AyahNumberBadge(juz)
                            Spacer(Modifier.size(12.dp))
                            Column {
                                Text("الجزء ${arabicDigits(juz)}", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                if (first != null) {
                                    Text(
                                        "يبدأ من سورة $surahName، الآية ${arabicDigits(first.ayah)} • صفحة ${arabicDigits(first.page)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items((1..604).toList()) { page ->
                    Card(
                        modifier = Modifier.clickable { vm.navigate(Screen.Mushaf(page)) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            arabicDigits(page), modifier = Modifier.padding(vertical = 12.dp)
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
    if (showGoto) {
        var surahText by remember { mutableStateOf("") }
        var ayahText by remember { mutableStateOf("") }
        var error by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGoto = false },
            title = { Text("الذهاب إلى موضع") },
            text = {
                Column {
                    OutlinedTextField(
                        value = surahText, onValueChange = { surahText = it.filter { c -> c.isDigit() } },
                        label = { Text("رقم السورة (١–١١٤)") }, singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ayahText, onValueChange = { ayahText = it.filter { c -> c.isDigit() } },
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
                    val surah = vm.surahs.firstOrNull { it.number == s }
                    when {
                        surah == null -> error = "رقم السورة يجب أن يكون بين ١ و١١٤"
                        a == null || a !in 1..surah.ayahCount ->
                            error = "رقم الآية يجب أن يكون بين ١ و${arabicDigits(surah.ayahCount)}"
                        else -> {
                            showGoto = false
                            vm.navigate(Screen.SurahReader(surah.number, a))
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

@Composable
fun SearchScreen(vm: AppViewModel) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<com.noorquran.app.data.Ayah>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("البحث في القرآن", onBack = { vm.back() },
            subtitle = "ابحث دون تشكيل، وستظهر الآيات بنصها العثماني")
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("اكتب كلمة أو عبارة") },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.size(8.dp))
            Button(onClick = {
                results = vm.content.search(query)
                searched = true
            }) {
                Icon(Icons.Filled.Search, contentDescription = "بحث")
                Spacer(Modifier.size(6.dp))
                Text("بحث")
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
                Column {
                    Text(
                        "سورة $name — الآية ${arabicDigits(ayah.ayah)} • صفحة ${arabicDigits(ayah.page)}",
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                        fontSize = 12.sp, color = Gold, fontWeight = FontWeight.Bold
                    )
                    AyahRow(ayah, vm.fontSizeSp.coerceAtMost(24f)) {
                        vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah))
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(vm: AppViewModel) {
    val bookmarks by vm.bookmarks.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val kind = if (tab == 0) "bookmark" else "favorite"
    val shown = bookmarks.filter { it.kind == kind }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("العلامات والمفضلة", onBack = { vm.back() })
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 },
                text = { Text("علامات مرجعية") },
                icon = { Icon(Icons.Filled.Bookmark, contentDescription = null) })
            Tab(selected = tab == 1, onClick = { tab = 1 },
                text = { Text("المفضلة") },
                icon = { Icon(Icons.Filled.Favorite, contentDescription = null) })
        }
        if (shown.isEmpty()) {
            EmptyState(
                if (tab == 0) "لا علامات بعد" else "لا آيات مفضلة بعد",
                "افتح أي آية ثم اضغط زر العلامة أو المفضلة لحفظها هنا."
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown) { b ->
                val ayah = remember(b.surah, b.ayah) { vm.content.ayah(b.surah, b.ayah) }
                val name = vm.surahs.firstOrNull { it.number == b.surah }?.nameAr ?: ""
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { vm.navigate(Screen.AyahDetail(b.surah, b.ayah)) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "سورة $name — الآية ${arabicDigits(b.ayah)}",
                                fontWeight = FontWeight.Bold, color = Gold, fontSize = 13.sp
                            )
                            if (ayah != null) {
                                Text(
                                    ayah.textUthmani, fontFamily = FontFamily.Serif,
                                    fontSize = 20.sp, lineHeight = 36.sp
                                )
                            }
                        }
                        IconButton(onClick = { vm.toggleBookmark(b.surah, b.ayah, b.kind) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
        }
    }
}
