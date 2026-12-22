package com.noorquran.app.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.noorquran.app.audio.AudioImport
import com.noorquran.app.audio.PlaybackService
import com.noorquran.app.data.AudioPackageEntity
import com.noorquran.app.data.Ayah
import com.noorquran.app.data.BookmarkEntity
import com.noorquran.app.data.ContentRepository
import com.noorquran.app.data.KhatmahEntity
import com.noorquran.app.data.KvEntity
import com.noorquran.app.data.MemorizationEntity
import com.noorquran.app.data.Surah
import com.noorquran.app.data.UserDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

sealed interface Screen {
    data object Home : Screen
    data object Index : Screen
    data class Mushaf(val page: Int) : Screen
    data class SurahReader(val surah: Int, val ayah: Int = 1) : Screen
    data class AyahDetail(val surah: Int, val ayah: Int) : Screen
    data object Search : Screen
    data object Bookmarks : Screen
    data object Memorization : Screen
    data object Khatmah : Screen
    data object Adhkar : Screen
    data class AdhkarChapter(val chapter: Int) : Screen
    data object Tasbih : Screen
    data object Hijri : Screen
    data object Audio : Screen
    data object Settings : Screen
    data object Licenses : Screen
}

data class PlayerState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val currentRef: String? = null, // "surah:ayah" or "surah:0"
    val packageId: Long? = null,
    val packageName: String = "",
    val speed: Float = 1f,
    val sleepMinutesLeft: Int? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    val content = ContentRepository(application)
    private val dao = UserDatabase.get(application).dao()

    val surahs: List<Surah> by lazy { content.surahs() }
    val basmala: String by lazy { content.basmala() }

    private val _stack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val stack: StateFlow<List<Screen>> = _stack
    val screen: Screen get() = _stack.value.last()

    fun navigate(to: Screen) { _stack.value = _stack.value + to }
    fun replaceTop(to: Screen) { _stack.value = _stack.value.dropLast(1) + to }
    fun back(): Boolean {
        if (_stack.value.size <= 1) return false
        _stack.value = _stack.value.dropLast(1)
        return true
    }

    val bookmarks = dao.bookmarks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val memorization = dao.memorization()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val khatmah = dao.khatmah()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val audioPackages = dao.audioPackages()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _settings = MutableStateFlow<Map<String, String>>(emptyMap())
    val settings: StateFlow<Map<String, String>> = _settings

    init {
        viewModelScope.launch {
            dao.kvAll().collect { list ->
                _settings.value = list.associate { it.key to it.value }
            }
        }
    }

    fun setting(key: String, default: String = ""): String = _settings.value[key] ?: default

    fun putSetting(key: String, value: String) {
        _settings.value = _settings.value + (key to value)
        viewModelScope.launch { dao.putKv(KvEntity(key, value)) }
    }

    val fontSizeSp: Float get() = setting("font_size", "26").toFloatOrNull() ?: 26f
    val themeMode: String get() = setting("theme", "system")

    fun saveLastRead(surah: Int, ayah: Int, page: Int) {
        putSetting("last_surah", "$surah")
        putSetting("last_ayah", "$ayah")
        putSetting("last_page", "$page")
    }

    fun toggleBookmark(surah: Int, ayah: Int, kind: String) {
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.surah == surah && it.ayah == ayah && it.kind == kind }
            if (exists) dao.deleteBookmark(surah, ayah, kind)
            else dao.insertBookmark(BookmarkEntity(surah = surah, ayah = ayah, kind = kind))
        }
    }

    fun isBookmarked(surah: Int, ayah: Int, kind: String): Boolean =
        bookmarks.value.any { it.surah == surah && it.ayah == ayah && it.kind == kind }

    fun dailyVerse(): Ayah? {
        val day = LocalDate.now().toEpochDay()
        val id = ((day % 6236) + 6236) % 6236 + 1
        return content.ayahById(id.toInt())
    }

    // ---------- Memorization ----------
    fun markMemorization(ayah: Ayah, status: String) {
        viewModelScope.launch {
            val existing = memorization.value.firstOrNull { it.ayahId == ayah.id }
            val reps = (existing?.repetitions ?: 0) + 1
            val interval = when {
                status != "memorized" -> 1L
                reps <= 1 -> 1L
                reps == 2 -> 3L
                reps == 3 -> 7L
                reps == 4 -> 14L
                else -> 30L
            }
            dao.upsertMemorization(
                MemorizationEntity(
                    ayahId = ayah.id, surah = ayah.surah, ayah = ayah.ayah,
                    status = status, repetitions = reps,
                    nextReviewDay = LocalDate.now().toEpochDay() + interval
                )
            )
        }
    }

    // ---------- Khatmah ----------
    fun startKhatmah(days: Int) {
        viewModelScope.launch {
            dao.upsertKhatmah(
                KhatmahEntity(
                    startEpochDay = LocalDate.now().toEpochDay(),
                    days = days, currentPage = 1, completedPages = 0, active = true
                )
            )
        }
    }

    fun khatmahDailyPages(k: KhatmahEntity): Int =
        maxOf(1, (604 + k.days - 1) / k.days)

    fun khatmahMarkToday() {
        val k = khatmah.value ?: return
        val today = LocalDate.now().toEpochDay()
        if (k.lastDoneEpochDay == today) return
        val add = minOf(khatmahDailyPages(k), 604 - k.completedPages)
        viewModelScope.launch {
            dao.upsertKhatmah(
                k.copy(
                    completedPages = k.completedPages + add,
                    currentPage = minOf(604, k.completedPages + add + 1),
                    lastDoneEpochDay = today,
                    active = k.completedPages + add < 604
                )
            )
        }
    }

    fun clearKhatmah() { viewModelScope.launch { dao.clearKhatmah() } }

    // ---------- Audio ----------
    private var controller: MediaController? = null
    private val _player = MutableStateFlow(PlayerState())
    val player: StateFlow<PlayerState> = _player
    private var sleepJob: Job? = null

    fun connectPlayer() {
        if (controller != null) return
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                val c = future.get()
                controller = c
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _player.value = _player.value.copy(isPlaying = isPlaying)
                        saveListeningPosition()
                    }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        _player.value = _player.value.copy(currentRef = mediaItem?.mediaId)
                        saveListeningPosition()
                    }
                })
                _player.value = _player.value.copy(
                    connected = true,
                    isPlaying = c.isPlaying,
                    currentRef = c.currentMediaItem?.mediaId
                )
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun saveListeningPosition() {
        val c = controller ?: return
        val ref = c.currentMediaItem?.mediaId ?: return
        putSetting("listen_ref", ref)
        putSetting("listen_position_ms", "${c.currentPosition}")
        _player.value.packageId?.let { putSetting("listen_package", "$it") }
    }

    /**
     * Plays imported audio. [ayahRepeat] repeats each ayah file, [rangeRepeat]
     * repeats the whole selected range. Only packages whose licenseStatus is
     * user_imported/licensed are playable (the licensing gate).
     */
    fun playPackage(
        pkg: AudioPackageEntity,
        fromSurah: Int,
        fromAyah: Int,
        toSurah: Int = fromSurah,
        toAyah: Int = Int.MAX_VALUE,
        ayahRepeat: Int = 1,
        rangeRepeat: Int = 1,
        startPositionMs: Long = 0
    ) {
        if (pkg.licenseStatus != "user_imported" && pkg.licenseStatus != "licensed") return
        connectPlayer()
        viewModelScope.launch {
            val files = withContext(Dispatchers.IO) { dao.audioFiles(pkg.id) }
            val selected = files.filter { f ->
                val afterFrom = f.surah > fromSurah || (f.surah == fromSurah && (f.ayah == 0 || f.ayah >= fromAyah))
                val beforeTo = f.surah < toSurah || (f.surah == toSurah && (f.ayah == 0 || f.ayah <= toAyah))
                afterFrom && beforeTo
            }
            if (selected.isEmpty()) return@launch
            val items = mutableListOf<MediaItem>()
            repeat(rangeRepeat.coerceIn(1, 100)) {
                for (f in selected) {
                    val surahName = surahs.firstOrNull { it.number == f.surah }?.nameAr ?: ""
                    val title = if (f.ayah == 0) "سورة $surahName" else "سورة $surahName — الآية ${f.ayah}"
                    repeat(if (f.ayah == 0) 1 else ayahRepeat.coerceIn(1, 100)) {
                        items += MediaItem.Builder()
                            .setMediaId("${f.surah}:${f.ayah}")
                            .setUri(Uri.parse(f.uri))
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(title)
                                    .setArtist(pkg.name)
                                    .setAlbumTitle("رَتِّل")
                                    .build()
                            )
                            .build()
                    }
                }
            }
            // Wait briefly for the controller connection if needed.
            var waited = 0
            while (controller == null && waited < 50) { delay(100); waited++ }
            val c = controller ?: return@launch
            c.setMediaItems(items, 0, startPositionMs)
            c.playbackParameters = PlaybackParameters(_player.value.speed)
            c.prepare()
            c.play()
            _player.value = _player.value.copy(
                packageId = pkg.id, packageName = pkg.name,
                currentRef = items.firstOrNull()?.mediaId
            )
            putSetting("listen_package", "${pkg.id}")
        }
    }

    fun togglePlayPause() {
        val c = controller ?: run { connectPlayer(); return }
        if (c.isPlaying) c.pause() else c.play()
    }

    fun nextTrack() { controller?.seekToNextMediaItem() }
    fun previousTrack() { controller?.seekToPreviousMediaItem() }

    fun setSpeed(speed: Float) {
        _player.value = _player.value.copy(speed = speed)
        controller?.playbackParameters = PlaybackParameters(speed)
        putSetting("audio_speed", "$speed")
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        _player.value = _player.value.copy(sleepMinutesLeft = minutes)
        if (minutes == null) return
        sleepJob = viewModelScope.launch {
            var left = minutes
            while (left > 0) {
                delay(60_000)
                left--
                _player.value = _player.value.copy(sleepMinutesLeft = left)
            }
            controller?.pause()
            _player.value = _player.value.copy(sleepMinutesLeft = null)
        }
    }

    fun importPackage(name: String, slot: String, treeUri: Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val counts = surahs.associate { it.number to it.ayahCount }
            val report = withContext(Dispatchers.IO) {
                AudioImport.scanTree(getApplication(), treeUri, counts)
            }
            if (report.accepted.isEmpty()) {
                onDone(
                    "لم يُعثر على ملفات صالحة. تأكد من التسمية SSSAAA.mp3 أو SSS.mp3." +
                        if (report.rejected.isNotEmpty())
                            "\nأمثلة مرفوضة:\n" + report.rejected.take(5).joinToString("\n")
                        else ""
                )
                return@launch
            }
            val packageId = dao.insertPackage(
                AudioPackageEntity(
                    name = name.ifBlank { slot.ifBlank { "حزمة مستوردة" } },
                    slot = slot,
                    licenseStatus = "user_imported",
                    fileCount = report.accepted.size
                )
            )
            dao.insertAudioFiles(report.accepted.map { it.copy(packageId = packageId) })
            onDone(
                "تم استيراد ${report.accepted.size} ملفًا بنجاح." +
                    if (report.rejected.isNotEmpty())
                        "\nرُفض ${report.rejected.size} ملفًا، منها:\n" +
                            report.rejected.take(5).joinToString("\n")
                    else ""
            )
        }
    }

    fun deletePackage(pkg: AudioPackageEntity) {
        viewModelScope.launch {
            dao.deletePackageFiles(pkg.id)
            dao.deletePackage(pkg.id)
        }
    }

    fun togglePackageFavorite(pkg: AudioPackageEntity) {
        viewModelScope.launch { dao.setPackageFavorite(pkg.id, !pkg.isFavorite) }
    }

    // ---------- Backup / restore (user data only, JSON) ----------
    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "rattil")
        root.put("backup_version", 1)
        root.put("created_at", System.currentTimeMillis())
        root.put("content_version", content.meta()["quran_version"] ?: "")
        root.put("bookmarks", JSONArray().apply {
            dao.bookmarksOnce().forEach { b ->
                put(JSONObject().apply {
                    put("surah", b.surah); put("ayah", b.ayah); put("kind", b.kind)
                    put("note", b.note); put("created_at", b.createdAt)
                })
            }
        })
        root.put("settings", JSONObject().apply {
            dao.kvOnce().forEach { put(it.key, it.value) }
        })
        root.put("memorization", JSONArray().apply {
            dao.memorizationOnce().forEach { m ->
                put(JSONObject().apply {
                    put("ayah_id", m.ayahId); put("surah", m.surah); put("ayah", m.ayah)
                    put("status", m.status); put("repetitions", m.repetitions)
                    put("next_review_day", m.nextReviewDay)
                })
            }
        })
        dao.khatmahOnce().firstOrNull()?.let { k ->
            root.put("khatmah", JSONObject().apply {
                put("start_epoch_day", k.startEpochDay); put("days", k.days)
                put("current_page", k.currentPage); put("completed_pages", k.completedPages)
                put("last_done_epoch_day", k.lastDoneEpochDay); put("active", k.active)
            })
        }
        root.put("audio_package_names", JSONArray().apply {
            audioPackages.value.forEach { put(it.name) }
        })
        root.toString(2)
    }

    suspend fun importBackup(json: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(json)
            require(root.optString("app") in setOf("rattil", "noor-quran")) { "ملف غير متوافق" } // الاسم القديم مقبول لاستعادة نسخ ما قبل إعادة التسمية
            require(root.optInt("backup_version", -1) == 1) { "إصدار نسخة غير مدعوم" }
            // Parse everything first; only then replace (all-or-nothing).
            val bookmarks = mutableListOf<BookmarkEntity>()
            root.optJSONArray("bookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    bookmarks += BookmarkEntity(
                        surah = o.getInt("surah"), ayah = o.getInt("ayah"),
                        kind = o.getString("kind"), note = o.optString("note"),
                        createdAt = o.optLong("created_at", System.currentTimeMillis())
                    )
                }
            }
            val kv = mutableListOf<KvEntity>()
            root.optJSONObject("settings")?.let { obj ->
                obj.keys().forEach { key -> kv += KvEntity(key, obj.getString(key)) }
            }
            val memo = mutableListOf<MemorizationEntity>()
            root.optJSONArray("memorization")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    memo += MemorizationEntity(
                        ayahId = o.getInt("ayah_id"), surah = o.getInt("surah"),
                        ayah = o.getInt("ayah"), status = o.getString("status"),
                        repetitions = o.optInt("repetitions"),
                        nextReviewDay = o.optLong("next_review_day")
                    )
                }
            }
            val khatmah = root.optJSONObject("khatmah")?.let { o ->
                KhatmahEntity(
                    startEpochDay = o.getLong("start_epoch_day"), days = o.getInt("days"),
                    currentPage = o.optInt("current_page", 1),
                    completedPages = o.optInt("completed_pages"),
                    lastDoneEpochDay = o.optLong("last_done_epoch_day"),
                    active = o.optBoolean("active", true)
                )
            }
            dao.clearBookmarks(); dao.clearKv(); dao.clearMemorization(); dao.clearKhatmah()
            bookmarks.forEach { dao.insertBookmark(it) }
            kv.forEach { dao.putKv(it) }
            memo.forEach { dao.upsertMemorization(it) }
            khatmah?.let { dao.upsertKhatmah(it) }
            "تمت استعادة النسخة الاحتياطية بنجاح. ملفات الصوت تُستورد يدويًا من جديد عند الحاجة."
        }
    }

    override fun onCleared() {
        saveListeningPosition()
        controller?.release()
        super.onCleared()
    }
}
