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
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val ayahs = remember(surahNumber, fromAyah, toAyah, vm.mushafData) {
        (vm.mushafData?.ayahsOfSurah(surahNumber) ?: emptyList())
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
    val context = LocalContext.current
    val khatmah by vm.khatmah.collectAsState()
    val settings by vm.settings.collectAsState()
    val data = vm.mushafData
    var customDays by remember { mutableStateOf("30") }
    var confirmCancel by remember { mutableStateOf(false) }
    val k = khatmah
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Toast.makeText(
            context, "لن تصل التذكيرات دون إذن الإشعارات", Toast.LENGTH_LONG
        ).show()
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "الختمة", onBack = { vm.back() },
                subtitle = "خطة قراءة يومية حتى إتمام المصحف"
            )
        }
        if (k == null || k.completedPages >= 604) {
            item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        if (k != null && k.completedPages >= 604) {
                            Text(
                                "تقبّل الله — أتممت الختمة",
                                fontWeight = FontWeight.Bold, fontSize = 20.sp,
                                fontFamily = AmiriQuranFamily, color = Gold
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Text("اختر مدة الختمة:", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 15, 30, 60, 90).forEach { days ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.startKhatmah(days) },
                                    label = { Text("${arabicDigits(days)} يوم") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "كلما قصرت المدة زاد ورد اليوم: ٣٠ يومًا تعني نحو " +
                                "٢١ صفحة يوميًا (جزء تقريبًا).",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customDays,
                                onValueChange = {
                                    customDays = it.filter { c -> c.isDigit() }
                                },
                                label = { Text("مدة مخصصة (أيام)") },
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                val days = customDays.toIntOrNull()
                                if (days != null && days in 1..365) {
                                    vm.startKhatmah(days)
                                } else {
                                    vm.showToast("أدخل مدة بين يوم و٣٦٥ يومًا")
                                }
                            }) { Text("ابدأ") }
                        }
                    }
                }
            }
        } else {
            val info = vm.wirdInfo(k)
            val streak = settings["wird_streak"]?.toIntOrNull() ?: 0
            val startAyah = data?.pageFirstAyah?.get(info.startPage)
            val endAyah = data?.pageLastAyah?.get(info.endPage)
            item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            "ختمة ${arabicDigits(k.days)} يومًا — " +
                                "اليوم ${arabicDigits(info.elapsedDays)}",
                            color = GoldSoft, fontFamily = AmiriQuranFamily,
                            fontWeight = FontWeight.Bold, fontSize = 23.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { k.completedPages / 604f },
                            modifier = Modifier.fillMaxWidth().height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = GoldSoft, trackColor = Ivory.copy(alpha = 0.25f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "أنجزت ${arabicDigits(k.completedPages)} من ٦٠٤ صفحات " +
                                "(${arabicDigits(k.completedPages * 100 / 604)}٪)\n" +
                                "أوراد سابقة: ${arabicDigits(info.previousWirds)} • " +
                                "ورد اليوم: صفحات ${arabicDigits(info.startPage)}–" +
                                "${arabicDigits(info.endPage)} • " +
                                "أوراد قادمة: ${arabicDigits(info.upcomingWirds)}\n" +
                                when {
                                    info.lagDays > 0 ->
                                        "متأخر ${arabicDigits(info.lagDays)} يوم عن الخطة"
                                    info.aheadDays > 0 ->
                                        "متقدّم ${arabicDigits(info.aheadDays)} يوم على الخطة"
                                    info.doneToday -> "أتممت ورد اليوم ✓ — على الخطة"
                                    else -> "على الخطة"
                                } +
                                if (streak > 1) {
                                    " • سلسلة ${arabicDigits(streak)} أيام متتالية"
                                } else "",
                            color = Ivory, fontSize = 14.sp, lineHeight = 25.sp
                        )
                        if (startAyah != null && endAyah != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "ورد اليوم من سورة " +
                                    "${data.surah(startAyah.surah)?.nameAr ?: ""}، " +
                                    "الآية ${arabicDigits(startAyah.ayah)} إلى سورة " +
                                    "${data.surah(endAyah.surah)?.nameAr ?: ""}، " +
                                    "الآية ${arabicDigits(endAyah.ayah)}",
                                color = GoldSoft, fontSize = 13.sp
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (startAyah != null) {
                                    vm.navigate(
                                        Screen.Mushaf(
                                            info.startPage,
                                            startAyah.surah, startAyah.ayah
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("اقرأ ورد اليوم")
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.markWirdDone() },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle, contentDescription = null,
                                    tint = GoldSoft
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (info.doneToday) "أتممت وردًا إضافيًا"
                                    else "أتممت القراءة",
                                    color = Ivory
                                )
                            }
                            OutlinedButton(
                                onClick = { confirmCancel = true },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) { Text("إلغاء الخطة", color = Ivory) }
                        }
                    }
                }
            }
            // Upcoming wirds list
            item {
                Text(
                    "الأوراد القادمة", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            val upcoming = (1..minOf(7, info.upcomingWirds)).map { offset ->
                val start = info.endPage + 1 + (offset - 1) * info.dailyPages
                val end = minOf(604, start + info.dailyPages - 1)
                Triple(offset, start, end)
            }
            items(upcoming) { (offset, start, end) ->
                val first = data?.pageFirstAyah?.get(start)
                val last = data?.pageLastAyah?.get(end)
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AyahNumberBadge(info.previousWirds + 1 + offset)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "صفحات ${arabicDigits(start)}–${arabicDigits(end)}",
                                fontWeight = FontWeight.Bold
                            )
                            if (first != null && last != null) {
                                Text(
                                    "من سورة ${data.surah(first.surah)?.nameAr ?: ""} " +
                                        "${arabicDigits(first.ayah)} إلى سورة " +
                                        "${data.surah(last.surah)?.nameAr ?: ""} " +
                                        arabicDigits(last.ayah),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("تذكير الورد اليومي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    ReminderRow(
                        title = "تذكير ورد القراءة",
                        enabled = settings["reminder_wird_enabled"] == "1",
                        hour = settings["reminder_wird_hour"]?.toIntOrNull() ?: 6,
                        minute = settings["reminder_wird_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_wird_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_wird_hour", "$hour")
                            vm.putSetting("reminder_wird_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_WIRD, hour, minute, enabled
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("إلغاء خطة الختمة؟") },
            text = { Text("سيُحذف تقدّم الختمة الحالية. علاماتك وحفظك لا يتأثران.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    vm.clearKhatmah()
                }) { Text("إلغاء الخطة") }
            },
            dismissButton = {
                TextButton(onClick = { confirmCancel = false }) { Text("تراجع") }
            }
        )
    }
}

// ---------------- Adhkar ----------------


/** Arabic Hisn al-Muslim chapter titles (own translation of the chapter
 *  names; entry texts remain verbatim from the licensed source). */
private val ADHKAR_TITLES_AR: List<String> = listOf(
    "أذكار الاستيقاظ من النوم",
    "دعاء لبس الثوب",
    "دعاء لبس الثوب الجديد",
    "الدعاء لمن لبس ثوبًا جديدًا",
    "ما يقول إذا وضع ثوبه",
    "دعاء دخول الخلاء",
    "دعاء الخروج من الخلاء",
    "الذكر قبل الوضوء",
    "الذكر بعد الفراغ من الوضوء",
    "الذكر عند الخروج من المنزل",
    "الذكر عند دخول المنزل",
    "دعاء الذهاب إلى المسجد",
    "دعاء دخول المسجد",
    "دعاء الخروج من المسجد",
    "أذكار الأذان",
    "دعاء الاستفتاح",
    "دعاء الركوع",
    "دعاء الرفع من الركوع",
    "دعاء السجود",
    "دعاء الجلسة بين السجدتين",
    "دعاء سجود التلاوة",
    "التشهد",
    "الصلاة على النبي بعد التشهد",
    "الدعاء بعد التشهد الأخير قبل السلام",
    "الأذكار بعد السلام من الصلاة",
    "دعاء صلاة الاستخارة",
    "أذكار الصباح والمساء",
    "أذكار النوم",
    "الدعاء إذا تقلّب ليلًا",
    "دعاء الفزع في النوم والوحشة",
    "ما يفعل من رأى الرؤيا أو الحلم",
    "دعاء قنوت الوتر",
    "الذكر عقب السلام من الوتر",
    "دعاء الهم والحزن",
    "دعاء الكرب",
    "دعاء لقاء العدو وذوي السلطان",
    "دعاء من خاف ظلم السلطان",
    "الدعاء على العدو",
    "ما يقول من خاف قومًا",
    "دعاء من أصابه شك في الإيمان",
    "دعاء قضاء الدين",
    "دعاء الوسوسة في الصلاة والقراءة",
    "دعاء من استصعب عليه أمر",
    "ما يقول ويفعل من أذنب ذنبًا",
    "دعاء طرد الشيطان ووساوسه",
    "الدعاء حينما يقع ما لا يرضاه أو يُغلب على أمره",
    "تهنئة المولود له وجوابه",
    "ما يعوّذ به الأولاد",
    "الدعاء للمريض في عيادته",
    "فضل عيادة المريض",
    "دعاء المريض الذي يئس من حياته",
    "تلقين المحتضر",
    "دعاء من أصيب بمصيبة",
    "الدعاء عند إغماض الميت",
    "الدعاء للميت في صلاة الجنازة",
    "الدعاء للفرط في صلاة الجنازة",
    "دعاء التعزية",
    "الدعاء عند إدخال الميت القبر",
    "الدعاء بعد دفن الميت",
    "دعاء زيارة القبور",
    "دعاء الريح",
    "دعاء الرعد",
    "من أدعية الاستسقاء",
    "الدعاء إذا نزل المطر",
    "الذكر بعد نزول المطر",
    "من أدعية الاستصحاء",
    "دعاء رؤية الهلال",
    "الدعاء عند إفطار الصائم",
    "الدعاء قبل الطعام",
    "الدعاء عند الفراغ من الطعام",
    "دعاء الضيف لصاحب الطعام",
    "الدعاء لمن سقاه أو أراد سقيه",
    "الدعاء إذا أفطر عند أهل بيت",
    "دعاء الصائم إذا حضر الطعام ولم يفطر",
    "ما يقول الصائم إذا سابّه أحد",
    "الدعاء عند رؤية باكورة الثمر",
    "دعاء العطاس",
    "ما يقال للكافر إذا عطس فحمد الله",
    "الدعاء للمتزوج",
    "دعاء المتزوج وشراء الدابة",
    "الدعاء قبل إتيان الأهل",
    "دعاء الغضب",
    "دعاء من رأى مبتلى",
    "ما يقال في المجلس",
    "كفارة المجلس",
    "الدعاء لمن قال غفر الله لك",
    "الدعاء لمن صنع إليك معروفًا",
    "ما يعصم الله به من الدجال",
    "الدعاء لمن قال إني أحبك في الله",
    "الدعاء لمن عرض عليك ماله",
    "الدعاء لمن أقرض عند القضاء",
    "دعاء الخوف من الشرك",
    "الدعاء لمن قال بارك الله فيك",
    "دعاء كراهية الطيرة",
    "دعاء ركوب الدابة",
    "دعاء السفر",
    "دعاء دخول القرية أو البلدة",
    "دعاء دخول السوق",
    "الدعاء إذا تعس المركوب",
    "دعاء المسافر للمقيم",
    "دعاء المقيم للمسافر",
    "التكبير والتسبيح في سير السفر",
    "دعاء المسافر إذا أسحر",
    "الدعاء إذا نزل منزلًا في سفر أو غيره",
    "ذكر الرجوع من السفر",
    "ما يقول من أتاه أمر يسره أو يكرهه",
    "فضل الصلاة على النبي صلى الله عليه وسلم",
    "إفشاء السلام",
    "كيف يرد السلام على الكافر إذا سلم",
    "الدعاء عند سماع صياح الديك ونهيق الحمار",
    "دعاء نباح الكلاب بالليل",
    "الدعاء لمن سببته",
    "ما يقول المسلم إذا مدح المسلم",
    "ما يقول المسلم إذا زُكّي",
    "كيف يلبي المحرم في الحج أو العمرة",
    "التكبير إذا أتى الركن الأسود",
    "الدعاء بين الركن اليماني والحجر الأسود",
    "الدعاء عند الوقوف على الصفا والمروة",
    "الدعاء يوم عرفة",
    "الذكر عند المشعر الحرام",
    "التكبير عند رمي الجمار مع كل حصاة",
    "دعاء التعجب والأمر السار",
    "ما يفعل من أتاه أمر يسره",
    "ما يقول من أحس وجعًا في جسده",
    "دعاء من خشي أن يصيب شيئًا بعينه",
    "ما يقال عند الفزع",
    "ما يقول عند الذبح أو النحر",
    "ما يقول لرد كيد مردة الشياطين",
    "الاستغفار والتوبة",
    "فضل التسبيح والتحميد والتهليل والتكبير",
    "كيف كان النبي يسبح",
    "من أنواع الخير والآداب الجامعة"
)

fun adhkarTitleAr(chapter: Int): String =
    ADHKAR_TITLES_AR.getOrNull(chapter - 1) ?: "الباب ${arabicDigits(chapter)}"

private data class AdhkarCategory(
    val title: String, val subtitle: String, val chapter: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val gradient: List<Color>
)

@Composable
fun AdhkarScreen(vm: AppViewModel) {
    val adhkar by vm.adhkarData.collectAsState()
    val chapters = adhkar?.first ?: emptyList()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "الأذكار — حصن المسلم", onBack = null,
                subtitle = "٢٦٧ ذكرًا في ١٣٢ بابًا • يعمل دون إنترنت"
            )
        }
        // Featured colourful categories (reference style, own palette),
        // each opening its real Hisn al-Muslim chapter.
        item {
            val categories = listOf(
                AdhkarCategory(
                    "أذكار الصباح", "حصن المسلم • الباب ٢٧", 27, Icons.Filled.WbSunny,
                    listOf(Color(0xFF14477D), Color(0xFF2E8BC7))
                ),
                AdhkarCategory(
                    "أذكار المساء", "حصن المسلم • الباب ٢٧", 27, Icons.Filled.NightsStay,
                    listOf(Color(0xFF4A2A7A), Color(0xFF8E5BC7))
                ),
                AdhkarCategory(
                    "أذكار بعد الصلاة", "الأذكار بعد السلام • الباب ٢٥", 25,
                    Icons.Filled.Favorite,
                    listOf(Color(0xFF14532D), Color(0xFF2E9E5B))
                ),
                AdhkarCategory(
                    "أذكار النوم", "قبل النوم • الباب ٢٨", 28, Icons.Filled.Bedtime,
                    listOf(Color(0xFF8A1458), Color(0xFFD63384))
                ),
                AdhkarCategory(
                    "أذكار المسجد", "دخول المسجد • الباب ١٣", 13, Icons.Filled.Mosque,
                    listOf(Color(0xFF9A4A08), Color(0xFFF08C1E))
                ),
                AdhkarCategory(
                    "أذكار الاستيقاظ", "عند الاستيقاظ • الباب ١", 1, Icons.Filled.Alarm,
                    listOf(Color(0xFF0B5A5E), Color(0xFF17A2A8))
                ),
                AdhkarCategory(
                    "أدعية قرآنية", "دعاء الوسوسة في القراءة • الباب ٤٢", 42,
                    Icons.Filled.MenuBook,
                    listOf(Color(0xFF7A5A08), Color(0xFFD9A91E))
                ),
                AdhkarCategory(
                    "أدعية مأثورة", "فضل الذكر • الباب ١٣٠", 130, Icons.Filled.Star,
                    listOf(Color(0xFF0A3A2B), Color(0xFF17877B))
                ),
                AdhkarCategory(
                    "الرقية الشرعية", "ما يقول من أحس وجعًا • الباب ١٢٤", 124,
                    Icons.Filled.Healing,
                    listOf(Color(0xFF0B5A5E), Color(0xFF1FB6A6))
                ),
                AdhkarCategory(
                    "دعاء السفر", "حصن المسلم • الباب ٩٦", 96, Icons.Filled.Flight,
                    listOf(Color(0xFF6A1B9A), Color(0xFFAB47BC))
                )
            )
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Morning / evening as wide hero cards, rest in pairs.
                for (hero in categories.take(2)) {
                    AdhkarHeroCard(
                        title = hero.title, subtitle = hero.subtitle,
                        icon = hero.icon, gradient = hero.gradient
                    ) { vm.navigate(Screen.AdhkarChapter(hero.chapter)) }
                }
                for (row in categories.drop(2).chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (category in row) {
                            Box(
                                Modifier.weight(1f).height(156.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Brush.linearGradient(category.gradient))
                                    .clickable {
                                        vm.navigate(
                                            Screen.AdhkarChapter(category.chapter)
                                        )
                                    }
                                    .padding(14.dp)
                            ) {
                                Column {
                                    Box(
                                        Modifier.size(48.dp).clip(CircleShape)
                                            .background(Ivory.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            category.icon,
                                            contentDescription = category.title,
                                            tint = Ivory, modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        category.title, color = Ivory,
                                        fontFamily = AmiriQuranFamily,
                                        fontWeight = FontWeight.Bold, fontSize = 18.sp,
                                        maxLines = 2, lineHeight = 21.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        category.subtitle,
                                        color = Ivory.copy(alpha = 0.88f),
                                        fontSize = 11.sp, maxLines = 2, lineHeight = 14.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "كل أبواب حصن المسلم", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
        // Two-column chapter grid (chunked rows inside the LazyColumn).
        val rows = chapters.chunked(2)
        items(rows) { row ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (chapter in row) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(146.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(cardGradient(chapter.number))
                            .clickable {
                                vm.navigate(Screen.AdhkarChapter(chapter.number))
                            }
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    adhkarIcon(chapter.number),
                                    contentDescription = null, tint = GoldSoft,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    arabicDigits(chapter.number), color = GoldSoft,
                                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                adhkarTitleAr(chapter.number),
                                color = Ivory, fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                maxLines = 2, lineHeight = 22.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${arabicDigits(chapter.count)} ذكرًا",
                                color = GoldSoft, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item {
            Text(
                "المصدر: OpenDua dataset v0.0.5 (opendua.org) — حصن المسلم " +
                    "لسعيد بن علي بن وهف القحطاني، بترخيص CC BY 4.0. " +
                    "النصوص كما في المصدر دون تغيير، وعناوين الأبواب مترجمة " +
                    "إلى العربية.",
                modifier = Modifier.padding(16.dp), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AdhkarHeroCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(116.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradient))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(58.dp).clip(CircleShape)
                    .background(Ivory.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = GoldSoft,
                    modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    title, color = Ivory, fontFamily = AmiriQuranFamily,
                    fontWeight = FontWeight.Bold, fontSize = 25.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle, color = Ivory.copy(alpha = 0.88f), fontSize = 12.sp,
                    maxLines = 2, lineHeight = 15.sp, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun adhkarIcon(chapter: Int): androidx.compose.ui.graphics.vector.ImageVector =
    when (chapter % 8) {
        0 -> Icons.Filled.WbSunny
        1 -> Icons.Filled.NightsStay
        2 -> Icons.Filled.Favorite
        3 -> Icons.Filled.Shield
        4 -> Icons.Filled.Home
        5 -> Icons.Filled.DirectionsWalk
        6 -> Icons.Filled.Restaurant
        else -> Icons.Filled.Star
    }

@Composable
fun AdhkarChapterScreen(vm: AppViewModel, chapterNumber: Int) {
    val adhkar by vm.adhkarData.collectAsState()
    val chapters = adhkar?.first ?: emptyList()
    val entries = adhkar?.second ?: emptyList()
    val chapter = chapters.firstOrNull { it.number == chapterNumber }
    val chapterEntries = entries.filter { it.chapter == chapterNumber }
    var counters by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                adhkarTitleAr(chapterNumber),
                onBack = { vm.back() },
                subtitle = "حصن المسلم • الباب ${arabicDigits(chapterNumber)}"
            )
        }
        if (adhkar == null) {
            item {
                Box(
                    Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold)
                }
            }
        }
        items(chapterEntries) { entry ->
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "حصن المسلم — رقم ${arabicDigits(entry.ref.toIntOrNull() ?: 0)}",
                        fontSize = 12.sp, color = Gold, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    entry.texts.forEach { text ->
                        Text(
                            text.arabic, fontFamily = AmiriQuranFamily,
                            fontSize = 24.sp, lineHeight = 48.sp
                        )
                        if (text.times > 1) {
                            Text(
                                "يُقال ${arabicDigits(text.times)} مرات",
                                fontSize = 13.sp, color = Gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    val target = entry.texts.maxOfOrNull { it.times } ?: 1
                    val done = counters[entry.ref] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                counters = counters +
                                    (entry.ref to (done + 1).coerceAtMost(target))
                            },
                            enabled = done < target
                        ) {
                            Text(
                                if (done >= target) "أتممت ✓"
                                else "عدّ: ${arabicDigits(done)}/${arabicDigits(target)}"
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { counters = counters + (entry.ref to 0) }
                        ) {
                            Text("تصفير")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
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
                Text(label, color = GoldSoft, fontFamily = AmiriQuranFamily,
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
    val today = hijriToday()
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
                fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp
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

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = Emerald,
        selectedLabelColor = GoldSoft
    )
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("الإعدادات", onBack = { vm.back() }) }
        item {
            Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("المظهر", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "حسب النظام", "light" to "فاتح", "dark" to "داكن")
                            .forEach { (value, label) ->
                                FilterChip(
                                    selected = vm.themeMode == value,
                                    onClick = { vm.putSetting("theme", value) },
                                    label = { Text(label, fontWeight = FontWeight.Bold) },
                                    colors = chipColors
                                )
                            }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("صفحة المصحف", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "auto" to "حسب المظهر", "paper" to "ورقية فاتحة",
                            "night" to "ليلية داكنة"
                        ).forEach { (value, label) ->
                            FilterChip(
                                selected = vm.readerTheme == value,
                                onClick = { vm.putSetting("reader_theme", value) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("خط المصحف", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = vm.readerFont == READER_FONT_AMIRI,
                            onClick = { vm.putSetting("reader_font", READER_FONT_AMIRI) },
                            label = { Text("أميري قرآن", fontWeight = FontWeight.Bold) }, colors = chipColors
                        )
                        FilterChip(
                            selected = vm.readerFont == READER_FONT_SCHEHERAZADE,
                            onClick = {
                                vm.putSetting("reader_font", READER_FONT_SCHEHERAZADE)
                            },
                            label = { Text("شهرزاد الجديد", fontWeight = FontWeight.Bold) }, colors = chipColors
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "حجم خط المصحف: ${arabicDigits((vm.mushafZoom * 100).toInt())}٪",
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = vm.mushafZoom,
                        onValueChange = { vm.putSetting("mushaf_zoom", "$it") },
                        valueRange = 0.8f..1.3f, steps = 9,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Gold,
                            activeTrackColor = EmeraldLight,
                            inactiveTrackColor =
                                MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("٨٠٪", fontSize = 11.sp)
                        Text("١٣٠٪", fontSize = 11.sp)
                    }
                    Text(
                        vm.basmala, fontFamily = readerFontFamily(vm.readerFont),
                        fontSize = (24f * vm.mushafZoom).sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "حجم خط قارئ السور: ${arabicDigits(vm.fontSizeSp.toInt())}",
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = vm.fontSizeSp,
                        onValueChange = { vm.putSetting("font_size", "${it.toInt()}") },
                        valueRange = 18f..44f, steps = 25,
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Gold,
                            activeTrackColor = EmeraldLight,
                            inactiveTrackColor =
                                MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("١٨", fontSize = 11.sp)
                        Text("٤٤", fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    // Live preview: page style + font + both sizes apply here
                    // immediately, exactly as they will in the Mushaf.
                    val nightPreview = when (vm.readerTheme) {
                        "night" -> true
                        "paper" -> false
                        else -> vm.themeMode == "dark"
                    }
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (nightPreview) Color(0xFF0E1F17)
                                else Color(0xFFFBF6E9)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "معاينة مباشرة", fontSize = 11.sp,
                                color = if (nightPreview) GoldSoft else Emerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                vm.basmala,
                                fontFamily = readerFontFamily(vm.readerFont),
                                fontSize = (vm.fontSizeSp * vm.mushafZoom).sp,
                                lineHeight = (vm.fontSizeSp * vm.mushafZoom * 1.8f).sp,
                                color = if (nightPreview) Ivory else Ink,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("القراءة والتلاوة", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow(
                        title = "متابعة التلاوة في المصحف",
                        subtitle = "تنتقل الصفحة تلقائيًا مع الآية الجارية",
                        checked = vm.followAudio,
                        onChange = { vm.putSetting("follow_audio", if (it) "1" else "0") }
                    )
                    SettingSwitchRow(
                        title = "إبقاء الشاشة مضيئة أثناء القراءة",
                        subtitle = "داخل المصحف فقط",
                        checked = vm.keepAwake,
                        onChange = { vm.putSetting("keep_awake", if (it) "1" else "0") }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("المنبهات والتذكيرات", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    ReminderRow(
                        title = "تذكير الورد اليومي",
                        enabled = settings["reminder_wird_enabled"] == "1",
                        hour = settings["reminder_wird_hour"]?.toIntOrNull() ?: 6,
                        minute = settings["reminder_wird_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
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
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_adhkar_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_adhkar_hour", "$hour")
                            vm.putSetting("reminder_adhkar_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_ADHKAR, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "منبه أذكار الصباح",
                        enabled = settings["reminder_sabah_enabled"] == "1",
                        hour = settings["reminder_sabah_hour"]?.toIntOrNull() ?: 7,
                        minute = settings["reminder_sabah_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_sabah_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_sabah_hour", "$hour")
                            vm.putSetting("reminder_sabah_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_SABAH, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "منبه أذكار المساء",
                        enabled = settings["reminder_masa_enabled"] == "1",
                        hour = settings["reminder_masa_hour"]?.toIntOrNull() ?: 17,
                        minute = settings["reminder_masa_minute"]?.toIntOrNull() ?: 30,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_masa_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_masa_hour", "$hour")
                            vm.putSetting("reminder_masa_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_MASA, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "منبه سورة الملك (كل ليلة)",
                        enabled = settings["reminder_mulk_enabled"] == "1",
                        hour = settings["reminder_mulk_hour"]?.toIntOrNull() ?: 21,
                        minute = settings["reminder_mulk_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_mulk_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_mulk_hour", "$hour")
                            vm.putSetting("reminder_mulk_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_MULK, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "منبه سورة الكهف (الجمعة)",
                        enabled = settings["reminder_kahf_enabled"] == "1",
                        hour = settings["reminder_kahf_hour"]?.toIntOrNull() ?: 7,
                        minute = settings["reminder_kahf_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_kahf_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_kahf_hour", "$hour")
                            vm.putSetting("reminder_kahf_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_KAHF, hour, minute, enabled
                            )
                        }
                    )
                    ReminderRow(
                        title = "منبه سورة البقرة",
                        enabled = settings["reminder_baqara_enabled"] == "1",
                        hour = settings["reminder_baqara_hour"]?.toIntOrNull() ?: 8,
                        minute = settings["reminder_baqara_minute"]?.toIntOrNull() ?: 0,
                        onChange = { enabled, hour, minute ->
                            if (enabled && Build.VERSION.SDK_INT >= 33) {
                                notificationPermission.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            vm.putSetting("reminder_baqara_enabled", if (enabled) "1" else "0")
                            vm.putSetting("reminder_baqara_hour", "$hour")
                            vm.putSetting("reminder_baqara_minute", "$minute")
                            Reminders.saveAndSchedule(
                                context, Reminders.KIND_BAQARA, hour, minute, enabled
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("النسخ الاحتياطي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "يحفظ العلامات والتقدّم والإعدادات في ملف تختاره على هاتفك. " +
                            "لا يُرفع أي شيء إلى الإنترنت. ملفات التلاوة المنزّلة " +
                            "والمستوردة لا تدخل في النسخة.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { backupCreator.launch("rattil-backup.json") },
                            modifier = Modifier.weight(1f)
                        ) { Text("تصدير نسخة") }
                        OutlinedButton(
                            onClick = {
                                backupOpener.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("استعادة نسخة") }
                    }
                    if (message.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(message, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clickable { vm.navigate(Screen.Downloads) },
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("إدارة التنزيلات", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "حجم التلاوات المنزّلة وحذفها من الهاتف",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clickable { vm.navigate(Screen.Licenses) },
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("المصادر والتراخيص", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "النص: Tanzil • التخطيط: QUL • التفسير: QuranEnc • " +
                            "التلاوة: MP3Quran.net • الأذكار: OpenDua • الخطوط: OFL",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "رَتِّل — RATTIL — الإصدار ١٫٢٫٤\n" +
                    "القراءة والتفسير والأذكار دون إنترنت؛ الإنترنت لبثّ التلاوة " +
                    "وتنزيلها بطلبك فقط. لا حسابات، لا إعلانات، لا تتبّع.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                textAlign = TextAlign.Center, fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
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
        Spacer(Modifier.width(8.dp))
        Switch(checked = enabled, onCheckedChange = { onChange(it, hour, minute) })
    }
}

@Composable
fun LicensesScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val meta = vm.metaMap
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            )
        }.onFailure { vm.showToast("تعذّر فتح الرابط") }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("المصادر والتراخيص", onBack = { vm.back() }) }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    LicenseSection(
                        title = "النص القرآني والبيانات الوصفية",
                        body = "مشروع Tanzil (tanzil.net) — النص العثماني الإصدار " +
                            "${meta["quran_version"] ?: ""}، بترخيص Creative Commons " +
                            "Attribution 3.0 (CC BY 3.0). يُعرض النص حرفيًا دون أي " +
                            "تغيير، مع الإسناد ورابط المصدر كما تشترط شروط Tanzil.",
                        linkLabel = "tanzil.net",
                        onLink = { openUrl("https://tanzil.net") }
                    )
                    LicenseSection(
                        title = "تخطيط صفحات المصحف",
                        body = "توزيع الآيات على ٦٠٤ صفحات × ١٥ سطرًا (مصحف المدينة، " +
                            "طبعة مجمع الملك فهد V2 ١٤٢١هـ): Digital Khatt layout " +
                            "من Quranic Universal Library (QUL)، بترخيص CC BY 4.0. " +
                            "حُوّلت البيانات إلى صيغة مدمجة تشير إلى نص Tanzil " +
                            "المضمّن؛ التخطيط نفسه دون تغيير. إطار الصفحة وزخارفه " +
                            "تصميم أصلي للتطبيق.",
                        linkLabel = "qul.tarteel.ai — رخصة التخطيط",
                        onLink = {
                            openUrl(
                                "https://qul.tarteel.ai/resources/mushaf-layout/" +
                                    "digital-khatt-kfgqpc-v2-1421h-print-layout?tab=licence"
                            )
                        }
                    )
                    LicenseSection(
                        title = "التفسير الميسّر",
                        body = "مجمع الملك فهد لطباعة المصحف الشريف، عبر QuranEnc.com " +
                            "(arabic_moyassar، الإصدار ${meta["tafsir_version"] ?: ""})، " +
                            "يُعرض دون تغيير مع إسناد الناشر والمصدر وذكر الإصدار " +
                            "وفق شروط QuranEnc.",
                        linkLabel = "quranenc.com",
                        onLink = { openUrl("https://quranenc.com") }
                    )
                    LicenseSection(
                        title = "التلاوة الصوتية",
                        body = "البثّ والتنزيل من MP3Quran.net بطلبك فقط؛ لا يضمّن " +
                            "التطبيق أي تسجيلات ولا يعيد استضافتها، وتُحفظ " +
                            "الملفات المنزّلة في تخزين التطبيق الخاص على هاتفك. " +
                            "إذن MP3Quran المنشور: «All rights are available to " +
                            "everyone, and we allow any visitor or developer to " +
                            "copy any material or use any link on the website.» " +
                            "توقيتات الآيات من واجهتهم مولّدة آليًا وقد تختلف " +
                            "أجزاءً من الثانية. الحزم المستوردة من هاتفك مسؤولية " +
                            "ترخيصها عليك.",
                        linkLabel = "mp3quran.net",
                        onLink = { openUrl("https://www.mp3quran.net") }
                    )
                    LicenseSection(
                        title = "الأذكار",
                        body = "OpenDua dataset v0.0.5 (opendua.org)، من Ihsan Labs " +
                            "في Human Development Fund، مبني على «حصن المسلم» " +
                            "لسعيد بن علي بن وهف القحطاني. النصوص التحريرية وبنية " +
                            "البيانات مرخّصة CC BY 4.0، ولا يدّعي OpenDua ملكية " +
                            "النصوص الدينية الأصلية.",
                        linkLabel = "opendua.org",
                        onLink = { openUrl("https://opendua.org") }
                    )
                    LicenseSection(
                        title = "الخطوط",
                        body = "أميري قرآن (Amiri Quran) وشهرزاد الجديد " +
                            "(Scheherazade New) — كلاهما برخصة SIL Open Font " +
                            "License 1.1، ونص الرخصة كامل أدناه.",
                        linkLabel = null,
                        onLink = {}
                    )
                }
            }
        }
        item {
            Text(
                "نصوص الإشعارات القانونية كاملة", fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        items(
            listOf(
                "tanzil-notice.txt", "qul-layout-notice.txt",
                "quranenc-muyassar-notice.txt", "opendua-notice.txt",
                "amiri-quran-ofl.txt", "scheherazade-new-ofl.txt"
            )
        ) { file ->
            val text by produceState(initialValue = "", file) {
                value = vm.licenseText(file)
            }
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(file, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Gold)
                    Spacer(Modifier.height(6.dp))
                    Text(text, fontSize = 12.sp)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun LicenseSection(
    title: String,
    body: String,
    linkLabel: String?,
    onLink: () -> Unit
) {
    Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    Spacer(Modifier.height(6.dp))
    Text(body, fontSize = 14.sp, lineHeight = 23.sp)
    if (linkLabel != null) {
        TextButton(onClick = onLink) { Text(linkLabel) }
    }
    Spacer(Modifier.height(12.dp))
}
