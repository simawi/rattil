@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.noorquran.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorquran.app.audio.AudioFiles
import com.noorquran.app.audio.Net
import com.noorquran.app.audio.QUALITY_64K
import com.noorquran.app.audio.QUALITY_ORIG
import com.noorquran.app.audio.RECITERS
import com.noorquran.app.audio.RECITER_SLOTS
import com.noorquran.app.audio.Reciter
import com.noorquran.app.audio.formatBytes
import com.noorquran.app.audio.reciterByCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// التلاوة tab: reciter catalogue (MP3Quran.net stream / download)
// ---------------------------------------------------------------------------

@Composable
fun AudioScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val downloads by vm.downloads.collectAsState()
    val progress by vm.downloadProgress.collectAsState()
    var query by remember { mutableStateOf("") }
    val activeDownloads = progress.values.count { it.state != "failed" }

    // Downloaded counts/sizes per reciter, refreshed as downloads change.
    val stats by produceState<Map<String, Pair<Int, Long>>>(
        initialValue = emptyMap(), downloads, progress
    ) {
        value = withContext(Dispatchers.IO) {
            RECITERS.associate { reciter ->
                reciter.code to (
                    AudioFiles.downloadedSurahs(context, reciter.code).size to
                        AudioFiles.downloadedBytes(context, reciter.code)
                    )
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                "التلاوة", onBack = null,
                subtitle = "استمع مباشرة أو نزّل للاستماع دون إنترنت"
            )
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "تلاوة كاملة لكل قارئ", color = GoldSoft,
                        fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                        fontSize = 23.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "اختر قارئًا ثم أي سورة: تُشغَّل مباشرة من MP3Quran.net أو " +
                            "تُنزَّل على هاتفك (سورة واحدة أو المصحف كاملًا) مع " +
                            "استئناف التنزيل عند انقطاع الشبكة، وتمييز الآية " +
                            "الجارية في المصحف.",
                        color = Ivory, fontSize = 14.sp, lineHeight = 23.sp
                    )
                    if (activeDownloads > 0) {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { vm.navigate(Screen.Downloads) }) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "تنزيلات جارية: ${arabicDigits(activeDownloads)} — إدارتها"
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("ابحث عن قارئ") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
        val filtered = RECITERS.filter {
            query.isBlank() || it.nameAr.contains(query.trim())
        }
        items(filtered) { reciter ->
            val (count, bytes) = stats[reciter.code] ?: (0 to 0L)
            val quality = vm.qualityFor(reciter)
            val knownTotal = reciter.knownTotalMb(quality)
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
                    .clickable { vm.navigate(Screen.ReciterDetail(reciter.code)) },
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Emerald, EmeraldLight))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Headphones,
                            contentDescription = reciter.nameAr, tint = GoldSoft
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            reciter.nameAr, fontFamily = AmiriQuranFamily,
                            fontWeight = FontWeight.Bold, fontSize = 21.sp
                        )
                        Text(
                            buildString {
                                append("حفص مرتّل • ١١٤ سورة")
                                if (count > 0) {
                                    append(
                                        " • منزّل: ${arabicDigits(count)} سورة" +
                                            " (${formatBytes(bytes)})"
                                    )
                                }
                                if (knownTotal != null) {
                                    append(
                                        " • الحجم الكامل تقريبًا " +
                                            "${arabicDigits(knownTotal)} ميغابايت"
                                    )
                                }
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        vm.playReciter(reciter, 1, quality) { vm.showToast(it) }
                    }) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "تشغيل تلاوة ${reciter.nameAr} من الفاتحة",
                            tint = Gold
                        )
                    }
                }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp)
                    .clickable { vm.navigate(Screen.Library) },
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.FolderOpen, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("مكتبتي", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            "حزم صوتية استوردتها من هاتفك بنفسك",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Text(
                "مصدر التلاوة: MP3Quran.net — يُبثّ الصوت ويُنزَّل من خوادمهم " +
                    "بطلبك فقط ويُحفظ على هاتفك، ولا يوزّع التطبيق أي تسجيلات. " +
                    "توقيتات الآيات مولّدة آليًا وقد تختلف أجزاءً من الثانية.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// One reciter: 114 surahs, stream/download/pause/delete
// ---------------------------------------------------------------------------

private data class PendingDownload(val surah: Int?, val quality: String)

@Composable
fun ReciterScreen(vm: AppViewModel, code: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reciter = reciterByCode(code)
    if (reciter == null) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("القارئ", onBack = { vm.back() })
            EmptyState("غير موجود", "لم يتم العثور على هذا القارئ.")
        }
        return
    }
    val downloads by vm.downloads.collectAsState()
    val progress by vm.downloadProgress.collectAsState()
    val settings by vm.settings.collectAsState()
    val quality = vm.qualityFor(reciter)
    var query by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<PendingDownload?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var fetchingSizes by remember { mutableStateOf(false) }
    var sizesFetched by remember { mutableIntStateOf(0) }
    var sizesVersion by remember { mutableIntStateOf(0) }

    val downloadedSet by produceState<Set<Int>>(
        initialValue = emptySet(), downloads, progress, code
    ) {
        value = withContext(Dispatchers.IO) {
            AudioFiles.downloadedSurahs(context, code)
        }
    }
    val downloadedBytes by produceState<Long>(
        initialValue = 0L, downloads, progress, code
    ) {
        value = withContext(Dispatchers.IO) {
            AudioFiles.downloadedBytes(context, code)
        }
    }
    val freeBytes = remember(downloads) { Net.freeBytes(context) }
    val metered = remember { Net.isMetered(context) }
    val knownTotal = reciter.knownTotalMb(quality)

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            ScreenHeader(
                reciter.nameAr, onBack = { vm.back() },
                subtitle = "حفص مرتّل • منزّل ${arabicDigits(downloadedSet.size)}" +
                    " من ١١٤ سورة (${formatBytes(downloadedBytes)})"
            )
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("جودة الصوت", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = quality == QUALITY_64K,
                            onClick = { vm.setQuality(reciter, QUALITY_64K) },
                            label = { Text("٦٤ كيلوبت (أصغر حجمًا)") }
                        )
                        FilterChip(
                            selected = quality == QUALITY_ORIG,
                            onClick = { vm.setQuality(reciter, QUALITY_ORIG) },
                            label = { Text("الجودة الأصلية") }
                        )
                    }
                    if (reciter.preferOriginal) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "تسجيل هذا القارئ الأصلي منخفض الحجم أصلًا، " +
                                "لذلك الجودة الأصلية هي الافتراضية.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        buildString {
                            if (knownTotal != null) {
                                append(
                                    "حجم المصحف كاملًا بهذه الجودة تقريبًا " +
                                        "${arabicDigits(knownTotal)} ميغابايت. "
                                )
                            } else {
                                append("حجم كل سورة يظهر قبل تنزيلها. ")
                            }
                            append("المساحة الحرة على الهاتف: ${formatBytes(freeBytes)}.")
                            if (metered) {
                                append(" أنت على بيانات الهاتف — التنزيل يستهلك من باقتك.")
                            }
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { pending = PendingDownload(null, quality) },
                            modifier = Modifier.weight(1f).height(50.dp),
                            enabled = downloadedSet.size < 114
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (downloadedSet.isEmpty()) "تنزيل المصحف كاملًا"
                                else "تنزيل الباقي (${arabicDigits(114 - downloadedSet.size)})"
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                fetchingSizes = true
                                sizesFetched = 0
                                scope.launch {
                                    val total = vm.fetchAllSizes(reciter, quality) {
                                        sizesFetched = it
                                    }
                                    fetchingSizes = false
                                    sizesVersion++
                                    vm.showToast(
                                        "حجم المصحف كاملًا بهذه الجودة: " +
                                            formatBytes(total)
                                    )
                                }
                            },
                            enabled = !fetchingSizes,
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text(
                                if (fetchingSizes) {
                                    "جارٍ الحساب ${arabicDigits(sizesFetched)}/١١٤"
                                } else "احسب الأحجام"
                            )
                        }
                    }
                    if (downloadedSet.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { confirmDeleteAll = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("حذف كل المنزّل لهذا القارئ")
                        }
                    }
                }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("ابحث عن سورة بالاسم أو الرقم") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
        val surahs = vm.surahs.filter { surah ->
            query.isBlank() || surah.nameAr.contains(query.trim()) ||
                surah.number.toString() == query.trim()
        }
        items(surahs) { surah ->
            val isDownloaded = surah.number in downloadedSet
            val downloadRow = downloads.firstOrNull {
                it.code == code && it.surah == surah.number
            }
            val prog = progress["$code:${surah.number}"]
            val cachedSize = remember(surah.number, quality, sizesVersion) {
                vm.cachedSurahSize(reciter, surah.number, quality)
            }
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable {
                        vm.playReciter(reciter, surah.number, quality) {
                            vm.showToast(it)
                        }
                    },
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AyahNumberBadge(surah.number)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "سورة ${surah.nameAr}", fontFamily = AmiriQuranFamily,
                                fontWeight = FontWeight.Bold, fontSize = 20.sp
                            )
                            Text(
                                buildString {
                                    append("${arabicDigits(surah.ayahCount)} آية")
                                    when {
                                        isDownloaded && downloadRow != null -> append(
                                            " • منزّلة (${formatBytes(downloadRow.sizeBytes)})"
                                        )
                                        isDownloaded -> append(" • منزّلة")
                                        cachedSize != null -> append(
                                            " • حجمها ${formatBytes(cachedSize)}"
                                        )
                                    }
                                    if (prog != null) {
                                        append(
                                            when (prog.state) {
                                                "running" ->
                                                    if (prog.percent >= 0) {
                                                        " • يُنزَّل الآن ${arabicDigits(prog.percent)}٪"
                                                    } else " • يُنزَّل الآن"
                                                "enqueued" -> " • في قائمة التنزيل"
                                                else -> " • فشل التنزيل — اضغط للمتابعة"
                                            }
                                        )
                                    }
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            vm.playReciter(reciter, surah.number, quality) {
                                vm.showToast(it)
                            }
                        }) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = "تشغيل سورة ${surah.nameAr}",
                                tint = Gold
                            )
                        }
                        when {
                            prog != null && prog.state != "failed" -> {
                                IconButton(onClick = {
                                    vm.pauseDownload(code, surah.number)
                                    vm.showToast("أُوقف التنزيل مؤقتًا — يمكن استئنافه")
                                }) {
                                    Icon(
                                        Icons.Filled.Pause,
                                        contentDescription = "إيقاف تنزيل سورة ${surah.nameAr} مؤقتًا"
                                    )
                                }
                                IconButton(onClick = {
                                    vm.cancelDownload(code, surah.number)
                                }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "إلغاء تنزيل سورة ${surah.nameAr}"
                                    )
                                }
                            }
                            isDownloaded -> {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "منزّلة",
                                    tint = EmeraldLight
                                )
                                IconButton(onClick = {
                                    vm.deleteDownloaded(code, surah.number)
                                    vm.showToast("حُذفت سورة ${surah.nameAr} من الهاتف")
                                }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "حذف سورة ${surah.nameAr} المنزّلة"
                                    )
                                }
                            }
                            else -> IconButton(onClick = {
                                pending = PendingDownload(surah.number, quality)
                            }) {
                                Icon(
                                    Icons.Filled.Download,
                                    contentDescription = "تنزيل سورة ${surah.nameAr}"
                                )
                            }
                        }
                    }
                    if (prog != null && prog.state == "running") {
                        Spacer(Modifier.height(8.dp))
                        if (prog.percent >= 0) {
                            LinearProgressIndicator(
                                progress = { prog.percent / 100f },
                                modifier = Modifier.fillMaxWidth().height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Gold
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Gold
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    pending?.let { request ->
        DownloadConfirmDialog(
            vm = vm, reciter = reciter, surah = request.surah,
            quality = request.quality,
            onDismiss = { pending = null },
            onConfirm = {
                pending = null
                if (request.surah == null) {
                    vm.enqueueDownloadAll(reciter, request.quality)
                    vm.showToast("بدأ تنزيل المصحف — تابع التقدّم من إدارة التنزيلات")
                } else {
                    vm.enqueueDownload(reciter, request.surah, request.quality)
                    vm.showToast("بدأ التنزيل في الخلفية")
                }
            }
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("حذف كل المنزّل؟") },
            text = {
                Text(
                    "سيُحذف ${arabicDigits(downloadedSet.size)} سورة منزّلة " +
                        "للقارئ ${reciter.nameAr} (${formatBytes(downloadedBytes)}) " +
                        "من هاتفك. يمكنك تنزيلها من جديد في أي وقت."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAll = false
                    vm.deleteAllDownloaded(code)
                    vm.showToast("حُذفت التلاوات المنزّلة لهذا القارئ")
                }) { Text("حذف الكل") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DownloadConfirmDialog(
    vm: AppViewModel,
    reciter: Reciter,
    surah: Int?,
    quality: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    val freeBytes = remember { Net.freeBytes(context) }
    val metered = remember { Net.isMetered(context) }
    val size by produceState<Long?>(initialValue = null, surah, quality) {
        value = if (surah != null) {
            vm.surahSize(reciter, surah, quality)
        } else {
            reciter.knownTotalMb(quality)?.let { it * 1024L * 1024L }
        }
    }
    val surahName = surah?.let { n ->
        vm.surahs.firstOrNull { it.number == n }?.nameAr
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (surah == null) "تنزيل المصحف كاملًا"
                else "تنزيل سورة $surahName"
            )
        },
        text = {
            Column {
                Text(
                    buildString {
                        append("القارئ: ${reciter.nameAr}\n")
                        append(
                            "الجودة: " +
                                if (quality == QUALITY_64K) "٦٤ كيلوبت" else "الأصلية"
                        )
                        append("\nالحجم: ")
                        append(
                            when {
                                size != null -> formatBytes(size!!) +
                                    if (surah == null) " تقريبًا" else ""
                                surah == null ->
                                    "غير معروف مسبقًا — يظهر حجم كل سورة قبل تنزيلها، " +
                                        "ويمكن إيقاف التنزيل في أي وقت"
                                else -> "جارٍ جلبه من الخادم…"
                            }
                        )
                        append("\nالمساحة الحرة: ${formatBytes(freeBytes)}")
                        if (metered) {
                            append(
                                "\n\nتنبيه: أنت على بيانات الهاتف، " +
                                    "وسيُخصم حجم التنزيل من باقتك."
                            )
                        }
                        if (size != null && size!! > freeBytes) {
                            append("\n\nالمساحة الحرة لا تكفي لهذا التنزيل.")
                        }
                    },
                    lineHeight = 23.sp
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = size == null || size!! <= freeBytes
            ) { Text("ابدأ التنزيل") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

// ---------------------------------------------------------------------------
// Full player
// ---------------------------------------------------------------------------

@Composable
fun PlayerScreen(vm: AppViewModel) {
    val data = vm.mushafData
    val player by vm.player.collectAsState()
    val ayahRepeat by vm.ayahRepeat.collectAsState()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var repeatFrom by remember(player.surah) {
        mutableIntStateOf(maxOf(1, player.ayah))
    }
    var repeatTo by remember(player.surah) {
        mutableIntStateOf(maxOf(1, player.ayah))
    }
    var repeatCount by remember { mutableIntStateOf(3) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("المشغّل", onBack = { vm.back() })
        if (!player.hasItem) {
            EmptyState(
                "لا تلاوة جارية",
                "اختر قارئًا وسورة من تبويب التلاوة لبدء الاستماع."
            )
            Button(
                onClick = { vm.selectTab(Screen.Audio) },
                modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth()
            ) { Text("إلى التلاوة") }
            return@Column
        }
        val surahName = vm.surahs.firstOrNull { it.number == player.surah }?.nameAr ?: ""
        val ayahCount = vm.surahs.firstOrNull { it.number == player.surah }?.ayahCount ?: 1
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Card(
                    Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Emerald)
                ) {
                    Column(
                        Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.Headphones, contentDescription = null,
                            tint = GoldSoft, modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "سورة $surahName", color = Ivory,
                            fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                            fontSize = 30.sp
                        )
                        Text(
                            when {
                                player.source == "mp3q" -> player.reciterName
                                else -> player.packageName
                            },
                            color = GoldSoft, fontSize = 15.sp
                        )
                        Text(
                            when {
                                player.buffering -> "جارٍ التحميل…"
                                player.ayah >= 1 ->
                                    "الآية ${arabicDigits(player.ayah)} من " +
                                        arabicDigits(ayahCount)
                                player.source == "imported" -> "ملف سورة كاملة"
                                else -> "البسملة"
                            },
                            color = Ivory.copy(alpha = 0.9f), fontSize = 14.sp
                        )
                        if (player.error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                player.error!!, color = GoldSoft, fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        val fraction = if (player.durationMs > 0) {
                            (player.positionMs.toFloat() / player.durationMs)
                                .coerceIn(0f, 1f)
                        } else 0f
                        Slider(
                            value = if (dragging) dragFraction else fraction,
                            onValueChange = {
                                dragging = true
                                dragFraction = it
                            },
                            onValueChangeFinished = {
                                dragging = false
                                if (player.durationMs > 0) {
                                    vm.seekToMs(
                                        (dragFraction * player.durationMs).toLong()
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                formatClock(
                                    if (dragging) {
                                        (dragFraction * player.durationMs).toLong()
                                    } else player.positionMs
                                ),
                                color = Ivory, fontSize = 13.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                formatClock(player.durationMs),
                                color = Ivory.copy(alpha = 0.8f), fontSize = 13.sp
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(onClick = { vm.previousTrack() }) {
                                Icon(
                                    Icons.Filled.SkipPrevious,
                                    contentDescription = "السورة السابقة",
                                    tint = Ivory, modifier = Modifier.size(34.dp)
                                )
                            }
                            Box(
                                Modifier.size(72.dp).clip(CircleShape)
                                    .background(Gold)
                                    .clickable { vm.togglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (player.buffering && !player.isPlaying) {
                                    CircularProgressIndicator(
                                        color = Emerald, modifier = Modifier.size(30.dp)
                                    )
                                } else {
                                    Icon(
                                        if (player.isPlaying) Icons.Filled.Pause
                                        else Icons.Filled.PlayArrow,
                                        contentDescription = if (player.isPlaying) {
                                            "إيقاف مؤقت"
                                        } else "تشغيل",
                                        tint = Emerald, modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { vm.nextTrack() }) {
                                Icon(
                                    Icons.Filled.SkipNext,
                                    contentDescription = "السورة التالية",
                                    tint = Ivory, modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                val page = if (player.ayah >= 1 && data != null) {
                                    data.pageOfAyah(player.surah, player.ayah)
                                } else {
                                    data?.pageOfSurah(player.surah) ?: 1
                                }
                                vm.navigate(
                                    Screen.Mushaf(
                                        page, player.surah, maxOf(1, player.ayah)
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("افتح في المصحف")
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
                        Text("سرعة التشغيل", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                                FilterChip(
                                    selected = player.speed == speed,
                                    onClick = { vm.setSpeed(speed) },
                                    label = { Text("${speed}×") }
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Repeat, contentDescription = null)
                            Text("تكرار السورة", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            FilterChip(
                                selected = player.repeatSurah,
                                onClick = { vm.setRepeatSurah(!player.repeatSurah) },
                                label = {
                                    Text(if (player.repeatSurah) "يعمل" else "متوقف")
                                }
                            )
                        }
                        if (player.source == "mp3q") {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "تكرار مقطع آيات (بتوقيتات الآيات)",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumberField("من آية", repeatFrom, Modifier.weight(1f)) {
                                    repeatFrom = it.coerceIn(1, ayahCount)
                                }
                                NumberField("إلى آية", repeatTo, Modifier.weight(1f)) {
                                    repeatTo = it.coerceIn(repeatFrom, ayahCount)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("مرات", fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            repeatCount = (repeatCount - 1).coerceAtLeast(1)
                                        }) {
                                            Icon(
                                                Icons.Filled.Remove,
                                                contentDescription = "إنقاص مرات التكرار"
                                            )
                                        }
                                        Text(
                                            arabicDigits(repeatCount),
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = {
                                            repeatCount = (repeatCount + 1).coerceAtMost(100)
                                        }) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = "زيادة مرات التكرار"
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (ayahRepeat == null) {
                                Button(
                                    onClick = {
                                        vm.setAyahRepeat(
                                            AyahRepeat(
                                                player.surah, repeatFrom,
                                                maxOf(repeatFrom, repeatTo), repeatCount
                                            )
                                        )
                                        vm.showToast(
                                            "سيُكرَّر المقطع ${arabicDigits(repeatCount)} مرات"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("تفعيل تكرار المقطع") }
                            } else {
                                OutlinedButton(
                                    onClick = { vm.setAyahRepeat(null) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "إيقاف التكرار (متبقٍّ " +
                                            "${arabicDigits(ayahRepeat!!.remaining)} مرات)"
                                    )
                                }
                            }
                            Text(
                                "توقيتات الآيات مولّدة آليًا من MP3Quran.net " +
                                    "وقد تختلف أجزاءً من الثانية عن بداية الآية.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null)
                            Text("مؤقّت النوم", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 30, 60).forEach { minutes ->
                                FilterChip(
                                    selected = player.sleepMinutesLeft == minutes,
                                    onClick = { vm.setSleepTimer(minutes) },
                                    label = { Text("${arabicDigits(minutes)} دقيقة") }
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
                                "سيتوقف التشغيل بعد " +
                                    "${arabicDigits(player.sleepMinutesLeft!!)} دقيقة",
                                fontSize = 12.sp, color = Gold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Downloads management
// ---------------------------------------------------------------------------

@Composable
fun DownloadsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val downloads by vm.downloads.collectAsState()
    val progress by vm.downloadProgress.collectAsState()
    var confirmDeleteCode by remember { mutableStateOf<String?>(null) }

    val stats by produceState<Map<String, Pair<Int, Long>>>(
        initialValue = emptyMap(), downloads, progress
    ) {
        value = withContext(Dispatchers.IO) {
            RECITERS.associate { reciter ->
                reciter.code to (
                    AudioFiles.downloadedSurahs(context, reciter.code).size to
                        AudioFiles.downloadedBytes(context, reciter.code)
                    )
            }.filterValues { it.first > 0 }
        }
    }
    val totalBytes = stats.values.sumOf { it.second }
    val freeBytes = remember(downloads) { Net.freeBytes(context) }

    LazyColumn(Modifier.fillMaxSize()) {
        item { ScreenHeader("إدارة التنزيلات", onBack = { vm.back() }) }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Emerald)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "التلاوات المنزّلة على هاتفك", color = GoldSoft,
                        fontFamily = AmiriQuranFamily, fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "الحجم الكلي: ${formatBytes(totalBytes)} • " +
                            "المساحة الحرة: ${formatBytes(freeBytes)}\n" +
                            "تُحفظ الملفات في تخزين التطبيق الخاص على هاتفك " +
                            "وتعمل دون إنترنت، وتُحذف بحذف التطبيق.",
                        color = Ivory, fontSize = 14.sp, lineHeight = 23.sp
                    )
                }
            }
        }
        if (progress.isNotEmpty()) {
            item {
                Text(
                    "تنزيلات جارية", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            items(progress.entries.toList()) { (key, prog) ->
                val code = key.substringBefore(':')
                val surah = key.substringAfter(':').toIntOrNull() ?: 0
                val reciterName = reciterByCode(code)?.nameAr ?: code
                val surahName = vm.surahs.firstOrNull { it.number == surah }?.nameAr ?: ""
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "سورة $surahName — $reciterName",
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    when (prog.state) {
                                        "running" ->
                                            if (prog.percent >= 0) {
                                                "${arabicDigits(prog.percent)}٪ • " +
                                                    "${formatBytes(prog.bytes)} من " +
                                                    formatBytes(prog.total)
                                            } else "يُنزَّل الآن…"
                                        "enqueued" -> "في قائمة الانتظار"
                                        else -> "فشل — سيُستأنف تلقائيًا أو اضغط إلغاء"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { vm.pauseDownload(code, surah) }) {
                                Icon(
                                    Icons.Filled.Pause,
                                    contentDescription = "إيقاف مؤقت"
                                )
                            }
                            IconButton(onClick = { vm.cancelDownload(code, surah) }) {
                                Icon(Icons.Filled.Close, contentDescription = "إلغاء")
                            }
                        }
                        if (prog.state == "running" && prog.percent >= 0) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { prog.percent / 100f },
                                modifier = Modifier.fillMaxWidth().height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Gold
                            )
                        }
                    }
                }
            }
        }
        if (stats.isEmpty() && progress.isEmpty()) {
            item {
                EmptyState(
                    "لا تنزيلات بعد",
                    "من تبويب التلاوة اختر قارئًا ونزّل سورة أو المصحف كاملًا " +
                        "للاستماع دون إنترنت."
                )
            }
        }
        items(stats.entries.toList()) { (code, pair) ->
            val reciter = reciterByCode(code)
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { vm.navigate(Screen.ReciterDetail(code)) },
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            reciter?.nameAr ?: code, fontFamily = AmiriQuranFamily,
                            fontWeight = FontWeight.Bold, fontSize = 20.sp
                        )
                        Text(
                            "${arabicDigits(pair.first)} سورة منزّلة • " +
                                formatBytes(pair.second),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { confirmDeleteCode = code }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "حذف تنزيلات ${reciter?.nameAr ?: code}"
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    confirmDeleteCode?.let { code ->
        val reciter = reciterByCode(code)
        AlertDialog(
            onDismissRequest = { confirmDeleteCode = null },
            title = { Text("حذف التنزيلات؟") },
            text = {
                Text(
                    "ستُحذف كل السور المنزّلة للقارئ ${reciter?.nameAr ?: code} " +
                        "من هاتفك. يمكنك تنزيلها من جديد في أي وقت."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteCode = null
                    vm.deleteAllDownloaded(code)
                    vm.showToast("حُذفت التنزيلات")
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCode = null }) { Text("إلغاء") }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// مكتبتي: user-imported packages (kept from v1.0.0, data untouched)
// ---------------------------------------------------------------------------

@Composable
fun LibraryScreen(vm: AppViewModel) {
    val packages by vm.audioPackages.collectAsState()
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
            ScreenHeader(
                "مكتبتي", onBack = { vm.back() },
                subtitle = "تلاوتك المستوردة من ملفات هاتفك — دون إنترنت"
            )
        }
        item {
            Card(
                Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("استيراد حزمة صوتية", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "اختر مجلدًا فيه ملفات بأسماء SSSAAA.mp3 (ملف لكل آية، " +
                            "مثال 001001.mp3) أو SSS.mp3 (ملف لكل سورة). تبقى " +
                            "الملفات على هاتفك؛ التطبيق يحفظ مرجعها فقط، " +
                            "ومسؤولية ترخيصها عليك.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = importName, onValueChange = { importName = it },
                        label = { Text("اسم الحزمة (اختياري)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    BoxMenu(
                        label = if (importSlot.isEmpty()) {
                            "خانة قارئ (اختياري)"
                        } else importSlot,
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
                        Spacer(Modifier.width(8.dp))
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
                    "لا حزم مستوردة بعد",
                    "استورد مجلد تلاوة من هاتفك، أو استخدم تبويب التلاوة " +
                        "للبثّ والتنزيل من MP3Quran.net."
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
                                    if (pkg.slot.isNotEmpty()) " • خانة: ${pkg.slot}"
                                    else "",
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
                        IconButton(onClick = {
                            ayahRepeat = (ayahRepeat - 1).coerceAtLeast(1)
                        }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                        }
                        Text(arabicDigits(ayahRepeat), fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            ayahRepeat = (ayahRepeat + 1).coerceAtMost(100)
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "زيادة")
                        }
                        Text("تكرار المقطع:", fontSize = 13.sp)
                        IconButton(onClick = {
                            rangeRepeat = (rangeRepeat - 1).coerceAtLeast(1)
                        }) {
                            Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                        }
                        Text(arabicDigits(rangeRepeat), fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            rangeRepeat = (rangeRepeat + 1).coerceAtMost(100)
                        }) {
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
                        Spacer(Modifier.width(8.dp))
                        Text("تشغيل")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
