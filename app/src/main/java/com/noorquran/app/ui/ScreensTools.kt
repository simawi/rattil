@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.noorquran.app.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorquran.app.audio.RECITER_SLOTS
import com.noorquran.app.reminders.Reminders
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

// ---------------- Memorization ----------------

@Composable
fun MemorizationScreen(vm: AppViewModel) {
    val memo by vm.memorization.collectAsState()
    val settings by vm.settings.collectAsState()
    var surahNumber by remember {
        mutableIntStateOf(settings["memo_surah"]?.toIntOrNull() ?: 112)
    }
    var fromAyah by remember { mutableIntStateOf(settings["memo_from"]?.toIntOrNull() ?: 1) }
    var toAyah by remember { mutableIntStateOf(fromAyah + 4) }
    var hideAll by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var repeatTarget by remember { mutableIntStateOf(5) }
    var repeatDone by remember { mutableIntStateOf(0) }
    var surahMenu by remember { mutableStateOf(false) }

    val surah = vm.surahs.firstOrNull { it.number == surahNumber }
    val ayahs = remember(surahNumber, fromAyah, toAyah) {
        vm.content.ayahsOfSurah(surahNumber)
            .filter { it.ayah in fromAyah..maxOf(fromAyah, toAyah) }
    }
    val today = LocalDate.now().toEpochDay()
    val dueReview = memo.filter { it.nextReviewDay in 1..today }
    val memorizedCount = memo.count { it.status == "memorized" }
    val dailyGoal = settings["memo_daily_goal"]?.toIntOrNull() ?: 5
    val doneToday = memo.count {
        java.time.Instant.ofEpochMilli(it.updatedAt)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("الحفظ والمراجعة", onBack = { vm.back() },
                subtitle = "محفوظة: ${arabicDigits(memorizedCount)} آية • مستحقة للمراجعة اليوم: ${arabicDigits(dueReview.size)}")
        }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("هدف اليوم: ${arabicDigits(dailyGoal)} آيات — أُنجز ${arabicDigits(doneToday)}",
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (dailyGoal == 0) 0f else (doneToday.toFloat() / dailyGoal).coerceAtMost(1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp), color = Gold
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 5, 10, 20).forEach { goal ->
                            FilterChip(
                                selected = dailyGoal == goal,
                                onClick = { vm.putSetting("memo_daily_goal", "$goal") },
                                label = { Text(arabicDigits(goal)) }
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("اختر المقطع", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    BoxMenu(
                        label = "سورة ${surah?.nameAr ?: ""}",
                        expanded = surahMenu,
                        onExpand = { surahMenu = true },
                        onDismiss = { surahMenu = false }
                    ) {
                        vm.surahs.forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${arabicDigits(s.number)} — سورة ${s.nameAr}") },
                                onClick = {
                                    surahNumber = s.number; fromAyah = 1
                                    toAyah = minOf(5, s.ayahCount); surahMenu = false
                                    revealed = emptySet(); repeatDone = 0
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("من آية", fromAyah, Modifier.weight(1f)) {
                            fromAyah = it.coerceIn(1, surah?.ayahCount ?: 1)
                        }
                        NumberField("إلى آية", toAyah, Modifier.weight(1f)) {
                            toAyah = it.coerceIn(fromAyah, surah?.ayahCount ?: 1)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("تكرار المقطع:")
                        IconButton(onClick = { repeatTarget = (repeatTarget - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                        }
                        Text(arabicDigits(repeatTarget), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { repeatTarget = (repeatTarget + 1).coerceAtMost(100) }) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة")
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = {
                            repeatDone = (repeatDone + 1).coerceAtMost(repeatTarget)
                        }) {
                            Icon(Icons.Filled.Repeat, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("كرّرت ${arabicDigits(repeatDone)}/${arabicDigits(repeatTarget)}")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            hideAll = !hideAll; revealed = emptySet()
                        }, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (hideAll) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = null
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (hideAll) "إظهار النص" else "إخفاء للاختبار")
                        }
                        OutlinedButton(onClick = { repeatDone = 0; revealed = emptySet() },
                            modifier = Modifier.weight(1f)) {
                            Text("تصفير التكرار")
                        }
                    }
                    if (hideAll) {
                        Text(
                            "وضع الاختبار: سمّع من حفظك ثم اضغط الآية لإظهارها والتحقق.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
        items(ayahs) { ayah ->
            val status = memo.firstOrNull { it.ayahId == ayah.id }?.status
            Column {
                AyahRow(
                    ayah, vm.fontSizeSp,
                    hidden = hideAll && ayah.id !in revealed
                ) {
                    if (hideAll) revealed = revealed + ayah.id
                    else vm.navigate(Screen.AyahDetail(ayah.surah, ayah.ayah))
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = status == "learning",
                        onClick = { vm.markMemorization(ayah, "learning") },
                        label = { Text("قيد الحفظ") }
                    )
                    FilterChip(
                        selected = status == "memorized",
                        onClick = { vm.markMemorization(ayah, "memorized") },
                        label = { Text("محفوظة ✓") }
                    )
                    FilterChip(
                        selected = status == "review",
                        onClick = { vm.markMemorization(ayah, "review") },
                        label = { Text("تحتاج مراجعة") }
                    )
                }
            }
        }
        if (dueReview.isNotEmpty()) {
            item {
                Text(
                    "مراجعة مستحقة اليوم", fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
            items(dueReview) { m ->
                val name = vm.surahs.firstOrNull { it.number == m.surah }?.nameAr ?: ""
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { vm.navigate(Screen.AyahDetail(m.surah, m.ayah)) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "سورة $name — الآية ${arabicDigits(m.ayah)}",
                        modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
fun BoxMenu(
    label: String, expanded: Boolean, onExpand: () -> Unit, onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Column {
        OutlinedButton(onClick = onExpand, modifier = Modifier.fillMaxWidth()) {
            Text(label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) { content() }
    }
}

@Composable
fun NumberField(label: String, value: Int, modifier: Modifier, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.filter { c -> c.isDigit() }
            text.toIntOrNull()?.let(onChange)
        },
        label = { Text(label) }, singleLine = true, modifier = modifier
    )
}

// ---------------- Khatmah ----------------

@Composable
fun KhatmahScreen(vm: AppViewModel) {
    val khatmah by vm.khatmah.collectAsState()
    var customDays by remember { mutableStateOf("30") }
    val k = khatmah
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("الختمة", onBack = { vm.back() },
                subtitle = "خطة قراءة يومية حتى إتمام المصحف")
        }
        if (k == null || !k.active && k.completedPages >= 604) {
            item {
                Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        if (k != null && k.completedPages >= 604) {
                            Text("تقبّل الله — أتممت الختمة 🎉", fontWeight = FontWeight.Bold,
                                fontSize = 18.sp, color = Gold)
                            Spacer(Modifier.height(8.dp))
                        }
                        Text("اختر مدة الختمة:", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 15, 30, 60, 90).forEach { days ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.startKhatmah(days) },
                                    label = { Text("${arabicDigits(days)} يوم") }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customDays,
                                onValueChange = { customDays = it.filter { c -> c.isDigit() } },
                                label = { Text("مدة مخصصة (أيام)") },
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                customDays.toIntOrNull()?.takeIf { it in 1..365 }
                                    ?.let { vm.startKhatmah(it) }
                            }) { Text("ابدأ") }
                        }
                    }
                }
            }
        } else {
            item {
                val daily = vm.khatmahDailyPages(k)
                val todayDone = k.lastDoneEpochDay == LocalDate.now().toEpochDay()
                val elapsed = (LocalDate.now().toEpochDay() - k.startEpochDay + 1).toInt()
                Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "ختمة ${arabicDigits(k.days)} يومًا — اليوم ${arabicDigits(elapsed.coerceAtLeast(1))}",
                            fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { k.completedPages / 604f },
                            modifier = Modifier.fillMaxWidth().height(12.dp), color = Gold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات " +
                                "(${arabicDigits((k.completedPages * 100 / 604))}٪) • " +
                                "الصفحة الحالية ${arabicDigits(k.currentPage)} • " +
                                "ورد اليوم ${arabicDigits(daily)} صفحات",
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { vm.khatmahMarkToday() },
                            enabled = !todayDone,
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(if (todayDone) "أنجزت ورد اليوم ✓" else "أنجزت ورد اليوم")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.navigate(Screen.Mushaf(k.currentPage)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("افتح صفحة الورد") }
                            OutlinedButton(
                                onClick = { vm.clearKhatmah() },
                                modifier = Modifier.weight(1f)
                            ) { Text("إلغاء الخطة") }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Adhkar ----------------

@Composable
fun AdhkarScreen(vm: AppViewModel) {
    val (chapters, entries) = remember { vm.content.adhkar() }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("الأذكار — حصن المسلم", onBack = { vm.back() },
                subtitle = "٢٦٧ ذكرًا في ١٣٢ بابًا • يعمل دون إنترنت")
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(onClick = { vm.navigate(Screen.AdhkarChapter(27)) },
                    modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Filled.WbSunny, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("أذكار الصباح")
                }
                Button(onClick = { vm.navigate(Screen.AdhkarChapter(27)) },
                    modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Filled.NightsStay, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("أذكار المساء")
                }
            }
        }
        items(chapters) { chapter ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { vm.navigate(Screen.AdhkarChapter(chapter.number)) },
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AyahNumberBadge(chapter.number)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (chapter.number == 27) "أذكار الصباح والمساء" else chapter.title,
                            fontWeight = FontWeight.SemiBold, fontSize = 16.sp
                        )
                        Text(
                            "${arabicDigits(chapter.count)} ذكرًا",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Text(
                "المصدر: OpenDua dataset v0.0.5 (opendua.org) — حصن المسلم لسعيد بن علي بن وهف القحطاني، " +
                    "بترخيص CC BY 4.0. النصوص كما في المصدر دون تغيير.",
                modifier = Modifier.padding(16.dp), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AdhkarChapterScreen(vm: AppViewModel, chapterNumber: Int) {
    val (chapters, entries) = remember { vm.content.adhkar() }
    val chapter = chapters.firstOrNull { it.number == chapterNumber }
    val chapterEntries = entries.filter { it.chapter == chapterNumber }
    var counters by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                if (chapterNumber == 27) "أذكار الصباح والمساء"
                else "الباب ${arabicDigits(chapterNumber)}",
                onBack = { vm.back() },
                subtitle = chapter?.title
            )
        }
        items(chapterEntries) { entry ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "حصن المسلم — رقم ${arabicDigits(entry.ref.toIntOrNull() ?: 0)}",
                        fontSize = 12.sp, color = Gold, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    entry.texts.forEach { text ->
                        Text(
                            text.arabic, fontFamily = FontFamily.Serif,
                            fontSize = 22.sp, lineHeight = 42.sp
                        )
                        if (text.times > 1) {
                            Text(
                                "يُقال ${arabicDigits(text.times)} مرات",
                                fontSize = 13.sp, color = Gold, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    val target = entry.texts.maxOfOrNull { it.times } ?: 1
                    val done = counters[entry.ref] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                counters = counters + (entry.ref to (done + 1).coerceAtMost(target))
                            },
                            enabled = done < target
                        ) {
                            Text(if (done >= target) "أتممت ✓" else "عدّ: ${arabicDigits(done)}/${arabicDigits(target)}")
                        }
                        Spacer(Modifier.size(8.dp))
                        OutlinedButton(onClick = { counters = counters + (entry.ref to 0) }) {
                            Text("تصفير")
                        }
                    }
                }
            }
        }
    }
}

// ---------------- Tasbih ----------------

@Composable
fun TasbihScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    var label by remember { mutableStateOf(settings["tasbih_label"] ?: "سبحان الله") }
    var count by remember { mutableIntStateOf(settings["tasbih_count"]?.toIntOrNull() ?: 0) }
    var target by remember { mutableIntStateOf(settings["tasbih_target"]?.toIntOrNull() ?: 100) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenHeader("المسبحة الإلكترونية", onBack = { vm.back() })
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = label,
            onValueChange = { label = it; vm.putSetting("tasbih_label", it) },
            label = { Text("الذكر") }, singleLine = true,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 100, 500, 1000).forEach { t ->
                FilterChip(
                    selected = target == t,
                    onClick = { target = t; vm.putSetting("tasbih_target", "$t") },
                    label = { Text(arabicDigits(t)) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Card(
            modifier = Modifier.size(240.dp).clip(CircleShape).clickable {
                count++
                vm.putSetting("tasbih_count", "$count")
                if (count % target == 0) vibrate(context)
            },
            shape = CircleShape,
            colors = CardDefaults.cardColors(containerColor = Emerald)
        ) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(label, color = GoldSoft, fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold, fontSize = 26.sp, textAlign = TextAlign.Center)
                Text(arabicDigits(count), color = Ivory, fontSize = 56.sp,
                    fontWeight = FontWeight.Bold)
                Text("من ${arabicDigits(target)} — اضغط للعدّ", color = Ivory.copy(alpha = 0.8f),
                    fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(
            progress = { ((count % target).toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp).height(10.dp),
            color = Gold
        )
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = {
            count = 0; vm.putSetting("tasbih_count", "0")
        }) { Text("تصفير العدّاد") }
    }
}

private fun vibrate(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}

// ---------------- Hijri ----------------

@Composable
fun HijriScreen(vm: AppViewModel) {
    var monthOffset by remember { mutableIntStateOf(0) }
    val today = HijrahDate.from(LocalDate.now())
    val shown = today.plus(monthOffset.toLong(), ChronoUnit.MONTHS)
    val year = shown.get(ChronoField.YEAR)
    val month = shown.get(ChronoField.MONTH_OF_YEAR)
    val firstOfMonth = HijrahDate.of(year, month, 1)
    val length = firstOfMonth.lengthOfMonth()
    val startDow = LocalDate.from(firstOfMonth).dayOfWeek.value % 7 // Sunday=0
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("التقويم الهجري", onBack = { vm.back() }, subtitle = hijriTodayText())
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = { monthOffset-- }) { Text("الشهر السابق") }
            Text(
                "${HIJRI_MONTHS[month - 1]} ${arabicDigits(year)} هـ",
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp
            )
            OutlinedButton(onClick = { monthOffset++ }) { Text("الشهر التالي") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
                .forEach { day ->
                    Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Gold)
                }
        }
        Spacer(Modifier.height(8.dp))
        val cells = (0 until startDow).map { 0 } + (1..length).toList()
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
                week.forEach { day ->
                    val isToday = monthOffset == 0 &&
                        day == today.get(ChronoField.DAY_OF_MONTH)
                    Card(
                        modifier = Modifier.weight(1f).padding(2.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isToday) Emerald
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Text(
                            if (day == 0) "" else arabicDigits(day),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) GoldSoft else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            "التقويم الهجري الحسابي (أم القرى) كما في نظام أندرويد؛ قد يختلف يوم عن رؤية الهلال المحلية.",
            modifier = Modifier.padding(16.dp), fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------- Audio ----------------

@Composable
fun AudioScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val packages by vm.audioPackages.collectAsState()
    val player by vm.player.collectAsState()
    val settings by vm.settings.collectAsState()
    var importName by remember { mutableStateOf("") }
    var importSlot by remember { mutableStateOf("") }
    var slotMenu by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var ayahRepeat by remember { mutableIntStateOf(1) }
    var rangeRepeat by remember { mutableIntStateOf(1) }
    var fromSurah by remember { mutableIntStateOf(1) }
    var toSurah by remember { mutableIntStateOf(1) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            message = "جارٍ فحص المجلد واستيراد الملفات…"
            vm.importPackage(importName, importSlot, uri) { message = it }
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader("الصوت والتلاوة", onBack = { vm.back() },
                subtitle = "تلاوتك من ملفات هاتفك — دون إنترنت")
        }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("لماذا لا توجد تلاوة مضمّنة؟", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "تسجيلات القرّاء المشهورين لا يوجد لها ترخيص مفتوح يسمح بتضمينها داخل " +
                            "التطبيق، وحجم التلاوة الكاملة يقارب ١٫٦–٢٫٨ غيغابايت. لذلك تستورد " +
                            "حزمة تملك حق استخدامها من هاتفك، ويشغّلها التطبيق آيةً آية مع " +
                            "تمييز الآية والتشغيل في الخلفية وأزرار شاشة القفل. التفاصيل في " +
                            "الإعدادات ← المصادر والتراخيص.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("استيراد حزمة صوتية", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "اختر مجلدًا فيه ملفات بأسماء SSSAAA.mp3 (ملف لكل آية، مثال 001001.mp3) " +
                            "أو SSS.mp3 (ملف لكل سورة). تبقى الملفات على هاتفك؛ التطبيق يحفظ مرجعها فقط.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = importName, onValueChange = { importName = it },
                        label = { Text("اسم الحزمة (اختياري)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    BoxMenu(
                        label = if (importSlot.isEmpty()) "خانة قارئ (اختياري)" else importSlot,
                        expanded = slotMenu,
                        onExpand = { slotMenu = true },
                        onDismiss = { slotMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("بدون خانة — حزمة مخصصة") },
                            onClick = { importSlot = ""; slotMenu = false }
                        )
                        RECITER_SLOTS.forEach { slot ->
                            DropdownMenuItem(
                                text = { Text(slot) },
                                onClick = { importSlot = slot; slotMenu = false }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { folderPicker.launch(null) },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("اختيار مجلد التلاوة من الهاتف")
                    }
                    if (message.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(message, fontSize = 13.sp)
                    }
                }
            }
        }
        if (packages.isEmpty()) {
            item {
                EmptyState(
                    "لا حزم صوتية بعد",
                    "استورد مجلد تلاوة من هاتفك لتبدأ الاستماع. خانات القرّاء العشرة في " +
                        "قائمة الاستيراد جاهزة لتسمية حزمتك باسم القارئ الذي تملك ملفاته."
                )
            }
        }
        items(packages) { pkg ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pkg.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(
                                "${arabicDigits(pkg.fileCount)} ملفًا • مستوردة من هاتفك" +
                                    if (pkg.slot.isNotEmpty()) " • خانة: ${pkg.slot}" else "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { vm.togglePackageFavorite(pkg) }) {
                            Icon(
                                Icons.Filled.Star, contentDescription = "مفضلة",
                                tint = if (pkg.isFavorite) Gold
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { vm.deletePackage(pkg) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف الحزمة")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NumberField("من سورة", fromSurah, Modifier.weight(1f)) {
                            fromSurah = it.coerceIn(1, 114)
                        }
                        NumberField("إلى سورة", toSurah, Modifier.weight(1f)) {
                            toSurah = it.coerceIn(fromSurah, 114)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("تكرار الآية:", fontSize = 13.sp)
                        IconButton(onClick = { ayahRepeat = (ayahRepeat - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                        }
                        Text(arabicDigits(ayahRepeat), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { ayahRepeat = (ayahRepeat + 1).coerceAtMost(100) }) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة")
                        }
                        Text("تكرار المقطع:", fontSize = 13.sp)
                        IconButton(onClick = { rangeRepeat = (rangeRepeat - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                        }
                        Text(arabicDigits(rangeRepeat), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { rangeRepeat = (rangeRepeat + 1).coerceAtMost(100) }) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة")
                        }
                    }
                    Button(
                        onClick = {
                            vm.playPackage(
                                pkg, fromSurah, 1, toSurah, Int.MAX_VALUE,
                                ayahRepeat, rangeRepeat
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("تشغيل")
                    }
                }
            }
        }
        item {
            // Player controls
            Card(
                Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        when {
                            player.currentRef != null -> {
                                val parts = player.currentRef!!.split(":")
                                val name = vm.surahs.firstOrNull {
                                    it.number == parts[0].toIntOrNull()
                                }?.nameAr ?: ""
                                if (parts.getOrNull(1) == "0") "سورة $name"
                                else "سورة $name — الآية ${arabicDigits(parts.getOrNull(1)?.toIntOrNull() ?: 0)}"
                            }
                            settings["listen_ref"] != null -> "آخر استماع محفوظ — اضغط تشغيل حزمة للمتابعة"
                            else -> "المشغّل جاهز عند استيراد حزمة"
                        },
                        color = GoldSoft, fontWeight = FontWeight.Bold
                    )
                    if (player.packageName.isNotEmpty()) {
                        Text(player.packageName, color = Ivory, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(onClick = { vm.previousTrack() }) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "السابق", tint = Ivory)
                        }
                        Button(onClick = { vm.togglePlayPause() }) {
                            Icon(
                                if (player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (player.isPlaying) "إيقاف" else "تشغيل"
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (player.isPlaying) "إيقاف مؤقت" else "تشغيل")
                        }
                        IconButton(onClick = { vm.nextTrack() }) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "التالي", tint = Ivory)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                            FilterChip(
                                selected = player.speed == speed,
                                onClick = { vm.setSpeed(speed) },
                                label = { Text("${speed}×") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = Ivory)
                        Text("مؤقّت النوم:", color = Ivory, fontSize = 13.sp)
                        listOf(5, 15, 30, 60).forEach { minutes ->
                            FilterChip(
                                selected = player.sleepMinutesLeft == minutes,
                                onClick = { vm.setSleepTimer(minutes) },
                                label = { Text("${arabicDigits(minutes)}د") }
                            )
                        }
                        FilterChip(
                            selected = player.sleepMinutesLeft == null,
                            onClick = { vm.setSleepTimer(null) },
                            label = { Text("إيقاف") }
                        )
                    }
                    if (player.sleepMinutesLeft != null) {
                        Text(
                            "سيتوقف التشغيل بعد ${arabicDigits(player.sleepMinutesLeft!!)} دقيقة",
                            color = GoldSoft, fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// ---------------- Settings & Licenses ----------------

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }

    val backupCreator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = vm.exportBackup()
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("تعذّر فتح الملف")
                    message = "تم حفظ النسخة الاحتياطية بنجاح."
                }.onFailure { message = "فشل الحفظ: ${it.message}" }
            }
        }
    }
    val backupOpener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                }.getOrNull()
                message = if (json == null) "تعذّرت قراءة الملف."
                else vm.importBackup(json).fold(
                    onSuccess = { it },
                    onFailure = { "فشلت الاستعادة دون فقد بياناتك الحالية: ${it.message}" }
                )
            }
        }
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Toast.makeText(
            context, "لن تصل التذكيرات دون إذن الإشعارات", Toast.LENGTH_LONG
        ).show()
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("الإعدادات", onBack = { vm.back() }) }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("المظهر", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "حسب النظام", "light" to "فاتح", "dark" to "داكن")
                            .forEach { (value, label) ->
                                FilterChip(
                                    selected = vm.themeMode == value,
                                    onClick = { vm.putSetting("theme", value) },
                                    label = { Text(label) }
                                )
                            }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "حجم خط المصحف: ${arabicDigits(vm.fontSizeSp.toInt())}",
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = vm.fontSizeSp,
                        onValueChange = { vm.putSetting("font_size", "${it.toInt()}") },
                        valueRange = 18f..44f, steps = 25
                    )
                    Text(
                        vm.basmala, fontFamily = FontFamily.Serif,
                        fontSize = vm.fontSizeSp.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("التذكيرات اليومية", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    ReminderRow(
                        title = "تذكير الورد اليومي",
                        enabled = settings["reminder_wird_enabled"] == "1",
                        hour = settings["reminder_wird_hour"]?.toIntOrNull() ?: 6,
                        minute = settings["reminder_wird_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            vm.putSetting("reminder_wird_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_wird_hour", "$hour")
                            vm.putSetting("reminder_wird_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_WIRD, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "تذكير الأذكار",
                        enabled = settings["reminder_adhkar_enabled"] == "1",
                        hour = settings["reminder_adhkar_hour"]?.toIntOrNull() ?: 7,
                        minute = settings["reminder_adhkar_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            vm.putSetting("reminder_adhkar_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_adhkar_hour", "$hour")
                            vm.putSetting("reminder_adhkar_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_ADHKAR, hour, minute, enabled
                            )
                        }
                    )
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("النسخ الاحتياطي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "يحفظ العلامات والتقدّم والإعدادات في ملف تختاره على هاتفك. " +
                            "لا يُرفع أي شيء إلى الإنترنت.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { backupCreator.launch("rattil-backup.json") },
                            modifier = Modifier.weight(1f)
                        ) { Text("تصدير نسخة") }
                        OutlinedButton(
                            onClick = { backupOpener.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("استعادة نسخة") }
                    }
                    if (message.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(message, fontSize = 13.sp)
                    }
                }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clickable { vm.navigate(Screen.Licenses) },
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("المصادر والتراخيص", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "النص: Tanzil • التفسير: مجمع الملك فهد عبر QuranEnc • الأذكار: OpenDua",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "رَتِّل — RATTIL — الإصدار ١٫٠٫٠\nلا إذن إنترنت، لا حسابات، لا إعلانات، لا تتبّع.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                textAlign = TextAlign.Center, fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ReminderRow(
    title: String, enabled: Boolean, hour: Int, minute: Int,
    onChange: (Boolean, Int, Int) -> Unit
) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                "الساعة ${arabicDigits(hour)}:${arabicDigits(minute).padStart(2, '٠')}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = {
            TimePickerDialog(context, { _, h, m -> onChange(enabled, h, m) }, hour, minute, true)
                .show()
        }) { Text("الوقت") }
        Spacer(Modifier.size(8.dp))
        Switch(checked = enabled, onCheckedChange = { onChange(it, hour, minute) })
    }
}

@Composable
fun LicensesScreen(vm: AppViewModel) {
    val meta = remember { vm.content.meta() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("المصادر والتراخيص", onBack = { vm.back() }) }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("النص القرآني والبيانات الوصفية", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "مشروع Tanzil (tanzil.net) — النص العثماني الإصدار ${meta["quran_version"] ?: ""}، " +
                            "بترخيص Creative Commons Attribution 3.0 (CC BY 3.0). يُعرض النص حرفيًا " +
                            "دون أي تغيير، مع الإسناد ورابط المصدر كما تشترط شروط Tanzil.",
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("التفسير الميسّر", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "مجمع الملك فهد لطباعة المصحف الشريف، عبر QuranEnc.com " +
                            "(arabic_moyassar، الإصدار ${meta["tafsir_version"] ?: ""})، يُعرض دون تغيير " +
                            "مع إسناد الناشر والمصدر وذكر الإصدار وفق شروط QuranEnc.",
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("الأذكار", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "OpenDua dataset v0.0.5 (https://opendua.org)، من Ihsan Labs في Human " +
                            "Development Fund، مبني على «حصن المسلم» لسعيد بن علي بن وهف القحطاني. " +
                            "النصوص التحريرية وبنية البيانات مرخّصة CC BY 4.0، ولا يدّعي OpenDua " +
                            "ملكية النصوص الدينية الأصلية.",
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("الصوت", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "لا يوزّع التطبيق أي تسجيلات تلاوة. الصوت كله ملفات يستوردها المستخدم " +
                            "من هاتفه ويتحمّل مسؤولية ترخيصها.",
                        fontSize = 14.sp
                    )
                }
            }
        }
        item {
            Text("نصوص الإشعارات القانونية كاملة", fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp))
        }
        items(listOf("tanzil-notice.txt", "quranenc-muyassar-notice.txt", "opendua-notice.txt")) { file ->
            val text = remember(file) { vm.content.licenseText(file) }
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(text, modifier = Modifier.padding(14.dp), fontSize = 12.sp)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
