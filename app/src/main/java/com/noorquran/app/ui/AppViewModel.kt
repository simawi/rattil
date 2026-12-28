package com.noorquran.app.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.noorquran.app.audio.AudioFiles
import com.noorquran.app.audio.AudioImport
import com.noorquran.app.audio.AyahTiming
import com.noorquran.app.audio.DownloadWorker
import com.noorquran.app.audio.Net
import com.noorquran.app.audio.PlaybackService
import com.noorquran.app.audio.QUALITY_64K
import com.noorquran.app.audio.RECITERS
import com.noorquran.app.audio.Reciter
import com.noorquran.app.audio.SizeCache
import com.noorquran.app.audio.Timings
import com.noorquran.app.audio.mp3Url
import com.noorquran.app.audio.reciterByCode
import com.noorquran.app.audio.timingsUrl
import com.noorquran.app.data.AdhkarChapter
import com.noorquran.app.data.AdhkarEntry
import com.noorquran.app.data.AudioPackageEntity
import com.noorquran.app.data.Ayah
import com.noorquran.app.data.BookmarkEntity
import com.noorquran.app.data.ContentRepository
import com.noorquran.app.data.KhatmahEntity
import com.noorquran.app.data.KvEntity
import com.noorquran.app.data.MemorizationEntity
import com.noorquran.app.data.MushafData
import com.noorquran.app.data.Surah
import com.noorquran.app.data.UserDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.concurrent.TimeUnit

sealed interface Screen {
    data object Home : Screen
    data object Index : Screen
    data class Mushaf(val page: Int, val surah: Int = 0, val ayah: Int = 0) : Screen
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
    /** التلاوة tab: reciter catalogue (MP3Quran stream/download). */
    data object Audio : Screen
    data class ReciterDetail(val code: String) : Screen
    data object Player : Screen
    data object Downloads : Screen
    /** مكتبتي: user-imported audio packages (kept from v1.0.0). */
    data object Library : Screen
    data object More : Screen
    data object Prayer : Screen
    data object Support : Screen
    data object Settings : Screen
    data object Licenses : Screen
}

data class PlayerState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    /** "surah:ayah" currently sounding (ayah 0 = basmalah / whole surah). */
    val currentRef: String? = null,
    val source: String = "none", // none | mp3q | imported
    val reciterCode: String? = null,
    val reciterName: String = "",
    val surah: Int = 0,
    val ayah: Int = 0,
    val packageId: Long? = null,
    val packageName: String = "",
    val speed: Float = 1f,
    val sleepMinutesLeft: Int? = null,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val buffering: Boolean = false,
    val repeatSurah: Boolean = false,
    val error: String? = null
) {
    val hasItem: Boolean get() = source != "none" && surah in 1..114
}

data class DownloadProgress(
    val percent: Int,
    val bytes: Long,
    val total: Long,
    val state: String // enqueued | running | failed
)

data class AyahRepeat(
    val surah: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val remaining: Int
)

data class WirdInfo(
    val dailyPages: Int,
    val startPage: Int,
    val endPage: Int,
    val totalWirds: Int,
    val previousWirds: Int,
    val upcomingWirds: Int,
    val elapsedDays: Int,
    val lagDays: Int,
    val aheadDays: Int,
    val doneToday: Boolean,
    val finished: Boolean,
    val furthestPage: Int,
    val progressInWird: Int,
    val wirdPages: Int
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    val content = ContentRepository(application)
    private val userDb = UserDatabase.get(application)
    private val dao = userDb.dao()
    private val appContext: Application get() = getApplication()

    // ---- Content loaded once on IO (no SQLite on the main thread) ----
    @Volatile
    var mushafData: MushafData? = null
        private set

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    private val _adhkar = MutableStateFlow<Pair<List<AdhkarChapter>, List<AdhkarEntry>>?>(null)
    val adhkarData: StateFlow<Pair<List<AdhkarChapter>, List<AdhkarEntry>>?> = _adhkar

    @Volatile
    var metaMap: Map<String, String> = emptyMap()
        private set

    val surahs: List<Surah> get() = mushafData?.surahs ?: emptyList()
    val basmala: String get() = mushafData?.basmala ?: ""

    // ---- Navigation ----
    private val _stack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val stack: StateFlow<List<Screen>> = _stack
    val screen: Screen get() = _stack.value.last()

    fun navigate(to: Screen) {
        // Double-tap guard: never push the same screen twice in a row.
        if (_stack.value.lastOrNull() == to) return
        _stack.value = _stack.value + to
    }
    fun replaceTop(to: Screen) { _stack.value = _stack.value.dropLast(1) + to }
    fun selectTab(to: Screen) { _stack.value = listOf(to) }
    fun back(): Boolean {
        if (_stack.value.size <= 1) return false
        _stack.value = _stack.value.dropLast(1)
        return true
    }

    // ---- User data flows ----
    val bookmarks = dao.bookmarks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val memorization = dao.memorization()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val khatmah = dao.khatmah()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val audioPackages = dao.audioPackages()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val downloads = dao.downloads()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _settings = MutableStateFlow<Map<String, String>>(emptyMap())
    val settings: StateFlow<Map<String, String>> = _settings

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast
    fun showToast(message: String) { _toast.value = message }
    fun clearToast() { _toast.value = null }

    init {
        viewModelScope.launch {
            dao.kvAll().collect { list ->
                _settings.value = list.associate { it.key to it.value }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                mushafData = MushafData.load(content)
                _adhkar.value = content.adhkar()
                metaMap = content.meta()
            }
            _ready.value = true
        }
        pollDownloads()
        pollPlayer()
    }

    fun setting(key: String, default: String = ""): String = _settings.value[key] ?: default

    fun putSetting(key: String, value: String) {
        _settings.value = _settings.value + (key to value)
        viewModelScope.launch { dao.putKv(KvEntity(key, value)) }
    }

    val fontSizeSp: Float get() = setting("font_size", "26").toFloatOrNull() ?: 26f
    val themeMode: String get() = setting("theme", "system")
    val readerFont: String get() = setting("reader_font", READER_FONT_AMIRI)
    val mushafZoom: Float
        get() = (setting("mushaf_zoom", "1").toFloatOrNull() ?: 1f).coerceIn(0.8f, 1.3f)
    val followAudio: Boolean get() = setting("follow_audio", "1") == "1"
    val keepAwake: Boolean get() = setting("keep_awake", "1") == "1"
    val readerTheme: String get() = setting("reader_theme", "auto") // auto|paper|night

    fun saveLastRead(surah: Int, ayah: Int, page: Int) {
        putSetting("last_surah", "$surah")
        putSetting("last_ayah", "$ayah")
        putSetting("last_page", "$page")
    }

    fun toggleBookmark(surah: Int, ayah: Int, kind: String) {
        viewModelScope.launch {
            val exists = bookmarks.value.any {
                it.surah == surah && it.ayah == ayah && it.kind == kind
            }
            if (exists) dao.deleteBookmark(surah, ayah, kind)
            else dao.insertBookmark(BookmarkEntity(surah = surah, ayah = ayah, kind = kind))
        }
    }

    fun renameBookmark(surah: Int, ayah: Int, kind: String, note: String) {
        viewModelScope.launch {
            dao.updateBookmarkNote(surah, ayah, kind, note.trim())
            showToast("حُفظ اسم العلامة")
        }
    }

    fun isBookmarked(surah: Int, ayah: Int, kind: String): Boolean =
        bookmarks.value.any { it.surah == surah && it.ayah == ayah && it.kind == kind }

    fun dailyVerse(): Ayah? {
        val data = mushafData ?: return null
        val day = LocalDate.now().toEpochDay()
        val index = (((day % 6236) + 6236) % 6236).toInt()
        return data.ayahs.getOrNull(index)
    }

    suspend fun tafsir(surah: Int, ayah: Int): String? =
        withContext(Dispatchers.IO) { content.tafsir(surah, ayah) }

    suspend fun search(query: String): List<Ayah> =
        withContext(Dispatchers.IO) { content.search(query) }

    suspend fun licenseText(fileName: String): String =
        withContext(Dispatchers.IO) { content.licenseText(fileName) }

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

    // ---------- Khatmah / wird ----------
    fun startKhatmah(days: Int) {
        putSetting("wird_furthest_page", "0")
        putSetting("wird_furthest_start", "0")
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

    fun wirdInfo(k: KhatmahEntity): WirdInfo {
        val daily = khatmahDailyPages(k)
        val finished = k.completedPages >= 604
        val start = minOf(604, k.completedPages + 1)
        val end = minOf(604, k.completedPages + daily)
        val totalWirds = (604 + daily - 1) / daily
        val previous = if (k.completedPages == 0) 0
            else (k.completedPages + daily - 1) / daily
        val upcoming = maxOf(0, totalWirds - previous - if (finished) 0 else 1)
        val today = LocalDate.now().toEpochDay()
        val elapsed = maxOf(1L, today - k.startEpochDay + 1).toInt()
        val expectedBeforeToday = daily * (elapsed - 1)
        val offset = Math.floorDiv(k.completedPages - expectedBeforeToday, daily)
        val furthestStored = setting("wird_furthest_page").toIntOrNull() ?: 0
        val furthestStart = setting("wird_furthest_start").toIntOrNull() ?: 0
        val furthest = if (furthestStart == start && furthestStored in start..end) {
            furthestStored
        } else start - 1
        return WirdInfo(
            dailyPages = daily,
            startPage = start,
            endPage = end,
            totalWirds = totalWirds,
            previousWirds = previous,
            upcomingWirds = upcoming,
            elapsedDays = elapsed,
            lagDays = maxOf(0, -offset),
            aheadDays = maxOf(0, offset - 1),
            doneToday = k.lastDoneEpochDay == today,
            finished = finished,
            furthestPage = furthest,
            progressInWird = if (furthest >= start) furthest - start + 1 else 0,
            wirdPages = end - start + 1
        )
    }

    /** Marks the current wird complete and advances to the next one. */
    fun markWirdDone() {
        val k = khatmah.value ?: return
        if (k.completedPages >= 604) return
        val info = wirdInfo(k)
        val today = LocalDate.now().toEpochDay()
        val streakDay = setting("wird_streak_day").toLongOrNull() ?: 0L
        val streak = setting("wird_streak").toIntOrNull() ?: 0
        if (streakDay != today) {
            putSetting("wird_streak", "${if (streakDay == today - 1) streak + 1 else 1}")
            putSetting("wird_streak_day", "$today")
        }
        putSetting("wird_furthest_page", "0")
        putSetting("wird_furthest_start", "0")
        viewModelScope.launch {
            dao.upsertKhatmah(
                k.copy(
                    completedPages = info.endPage,
                    currentPage = minOf(604, info.endPage + 1),
                    lastDoneEpochDay = today,
                    active = info.endPage < 604
                )
            )
        }
        showToast(
            if (info.endPage >= 604) "تقبّل الله — أتممت الختمة"
            else "أتممت ورد اليوم — تقبّل الله"
        )
    }

    fun khatmahMarkToday() = markWirdDone()

    /**
     * Page-turn credit: reading inside the current wird range advances the
     * wird progress; turning sequentially past the wird's last page
     * completes the wird automatically.
     */
    fun onMushafPageSettled(page: Int, previousPage: Int) {
        val k = khatmah.value ?: return
        if (!k.active || k.completedPages >= 604) return
        val info = wirdInfo(k)
        when {
            page in info.startPage..info.endPage && page > info.furthestPage -> {
                putSetting("wird_furthest_page", "$page")
                putSetting("wird_furthest_start", "${info.startPage}")
            }
            previousPage == info.endPage && page == info.endPage + 1 -> markWirdDone()
        }
    }

    fun clearKhatmah() { viewModelScope.launch { dao.clearKhatmah() } }

    // ---------- Downloads ----------
    private val _downloadProgress =
        MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, DownloadProgress>> = _downloadProgress

    private fun pollDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                runCatching {
                    val infos = WorkManager.getInstance(appContext)
                        .getWorkInfosByTag(DownloadWorker.TAG).get()
                    val map = mutableMapOf<String, DownloadProgress>()
                    for (info in infos) {
                        val data = if (info.state == WorkInfo.State.FAILED) {
                            info.outputData
                        } else info.progress
                        val code = data.getString(DownloadWorker.KEY_CODE) ?: continue
                        val surah = data.getInt(DownloadWorker.KEY_SURAH, 0)
                        if (surah !in 1..114) continue
                        val state = when (info.state) {
                            WorkInfo.State.RUNNING -> "running"
                            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> "enqueued"
                            WorkInfo.State.FAILED -> "failed"
                            else -> continue
                        }
                        map["$code:$surah"] = DownloadProgress(
                            percent = data.getInt(DownloadWorker.KEY_PERCENT, -1),
                            bytes = data.getLong(DownloadWorker.KEY_BYTES, 0L),
                            total = data.getLong(DownloadWorker.KEY_TOTAL, 0L),
                            state = state
                        )
                    }
                    _downloadProgress.value = map
                }
                delay(900)
            }
        }
    }

    fun qualityFor(reciter: Reciter): String =
        setting("quality_${reciter.code}", reciter.defaultQuality())

    fun setQuality(reciter: Reciter, quality: String) =
        putSetting("quality_${reciter.code}", quality)

    fun lastReciter(): Reciter =
        reciterByCode(setting("listen_code")) ?: RECITERS.first()

    fun enqueueDownload(reciter: Reciter, surah: Int, quality: String) {
        val workManager = WorkManager.getInstance(appContext)
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(
                    workDataOf(
                        DownloadWorker.KEY_CODE to reciter.code,
                        DownloadWorker.KEY_SURAH to surah,
                        DownloadWorker.KEY_QUALITY to quality
                    )
                )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .addTag(DownloadWorker.TAG)
                .build()
        // Long-running foreground work (the worker promotes itself with a
        // progress notification); expedited jobs have execution limits
        // unsuited to full-Mushaf downloads.
        workManager.enqueueUniqueWork(
            DownloadWorker.uniqueName(reciter.code, surah),
            ExistingWorkPolicy.KEEP, request
        )
        _downloadProgress.value = _downloadProgress.value +
            ("${reciter.code}:$surah" to DownloadProgress(-1, 0, 0, "enqueued"))
    }

    fun enqueueDownloadAll(reciter: Reciter, quality: String) {
        for (surah in 1..114) {
            if (!AudioFiles.isDownloaded(appContext, reciter.code, surah)) {
                enqueueDownload(reciter, surah, quality)
            }
        }
    }

    /** Pause: cancels the work; the .part file stays for resume. */
    fun pauseDownload(code: String, surah: Int) {
        WorkManager.getInstance(appContext)
            .cancelUniqueWork(DownloadWorker.uniqueName(code, surah))
        _downloadProgress.value = _downloadProgress.value - "$code:$surah"
    }

    /** Cancel and discard partial data. */
    fun cancelDownload(code: String, surah: Int) {
        pauseDownload(code, surah)
        viewModelScope.launch(Dispatchers.IO) {
            AudioFiles.partFile(appContext, code, surah, QUALITY_64K).delete()
            AudioFiles.partFile(appContext, code, surah, "orig").delete()
        }
    }

    fun deleteDownloaded(code: String, surah: Int) {
        pauseDownload(code, surah)
        viewModelScope.launch(Dispatchers.IO) {
            AudioFiles.deleteSurah(appContext, code, surah)
            dao.deleteDownload(code, surah)
        }
    }

    fun deleteAllDownloaded(code: String) {
        for (surah in 1..114) pauseDownload(code, surah)
        viewModelScope.launch(Dispatchers.IO) {
            for (surah in 1..114) AudioFiles.deleteSurah(appContext, code, surah)
            dao.deleteDownloadsOf(code)
        }
    }

    /** Live HEAD size for one surah (cached after first success). */
    suspend fun surahSize(reciter: Reciter, surah: Int, quality: String): Long? =
        withContext(Dispatchers.IO) {
            SizeCache.get(appContext, reciter.code, surah, quality)
                ?: Net.headSize(mp3Url(reciter, surah, quality))?.also {
                    SizeCache.put(appContext, reciter.code, surah, quality, it)
                }
        }

    fun cachedSurahSize(reciter: Reciter, surah: Int, quality: String): Long? =
        SizeCache.get(appContext, reciter.code, surah, quality)

    /** Fetches HEAD sizes for all 114 surahs (bounded concurrency). */
    suspend fun fetchAllSizes(
        reciter: Reciter, quality: String, onProgress: (Int) -> Unit
    ): Long = coroutineScope {
        val semaphore = Semaphore(8)
        var done = 0
        val jobs = (1..114).map { surah ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val size = surahSize(reciter, surah, quality)
                    synchronized(this@AppViewModel) {
                        done++
                        onProgress(done)
                    }
                    size ?: 0L
                }
            }
        }
        jobs.awaitAll().sum()
    }

    // ---------- Player ----------
    private var controller: MediaController? = null
    private val _player = MutableStateFlow(PlayerState())
    val player: StateFlow<PlayerState> = _player
    private val _miniPlayerVisible = MutableStateFlow(true)
    val miniPlayerVisible: StateFlow<Boolean> = _miniPlayerVisible
    fun dismissMiniPlayer() { _miniPlayerVisible.value = false }
    private var sleepJob: Job? = null
    private var restoredOnce = false

    @Volatile
    private var currentTimings: List<AyahTiming> = emptyList()
    @Volatile
    private var currentTimingsKey: String = ""

    private val _ayahRepeat = MutableStateFlow<AyahRepeat?>(null)
    val ayahRepeat: StateFlow<AyahRepeat?> = _ayahRepeat

    fun connectPlayer() {
        if (controller != null) return
        val token = SessionToken(
            appContext, ComponentName(appContext, PlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            runCatching {
                val c = future.get()
                controller = c
                c.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _player.value = _player.value.copy(isPlaying = isPlaying)
                        if (!isPlaying) saveListeningPosition()
                    }

                    override fun onMediaItemTransition(
                        mediaItem: MediaItem?, reason: Int
                    ) {
                        onItemChanged(mediaItem)
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        _player.value = _player.value.copy(
                            buffering = playbackState == Player.STATE_BUFFERING,
                            durationMs = c.duration.coerceAtLeast(0)
                        )
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _player.value = _player.value.copy(
                            buffering = false,
                            error = "تعذّر التشغيل — تحقق من الاتصال بالإنترنت " +
                                "أو نزّل السورة أولًا للاستماع دون إنترنت."
                        )
                    }
                })
                val speed = setting("audio_speed", "1").toFloatOrNull() ?: 1f
                _player.value = _player.value.copy(
                    connected = true, isPlaying = c.isPlaying, speed = speed
                )
                if (c.currentMediaItem != null) {
                    onItemChanged(c.currentMediaItem)
                } else if (!restoredOnce) {
                    restoredOnce = true
                    restoreLastListening(c)
                }
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun onItemChanged(mediaItem: MediaItem?) {
        val mediaId = mediaItem?.mediaId ?: return
        _miniPlayerVisible.value = true
        val parts = mediaId.split("|")
        if (parts.size == 4 && parts[0] == "mp3q") {
            val code = parts[1]
            val surah = parts[2].toIntOrNull() ?: 0
            _player.value = _player.value.copy(
                source = "mp3q", reciterCode = code,
                reciterName = reciterByCode(code)?.nameAr ?: "",
                surah = surah, ayah = 0, currentRef = "$surah:0",
                packageId = null, packageName = "", error = null
            )
            loadTimings(code, surah)
        } else {
            val ref = mediaId.split(":")
            val surah = ref.getOrNull(0)?.toIntOrNull() ?: 0
            val ayah = ref.getOrNull(1)?.toIntOrNull() ?: 0
            _player.value = _player.value.copy(
                source = "imported", surah = surah, ayah = ayah,
                currentRef = mediaId, reciterCode = null, error = null
            )
            currentTimings = emptyList()
            currentTimingsKey = ""
        }
        saveListeningPosition()
    }

    private fun loadTimings(code: String, surah: Int) {
        val key = "$code:$surah"
        if (currentTimingsKey == key) return
        currentTimingsKey = key
        currentTimings = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            var timings = Timings.loadCached(appContext, code, surah)
            if (timings == null && Net.isOnline(appContext)) {
                val reciter = reciterByCode(code)
                if (reciter != null) {
                    val json = Net.getText(timingsUrl(reciter, surah))
                    if (json != null) {
                        val parsed = Timings.parse(json)
                        if (parsed.isNotEmpty()) {
                            runCatching {
                                AudioFiles.timingsFile(appContext, code, surah)
                                    .writeText(json)
                            }
                            timings = parsed
                        }
                    }
                }
            }
            if (currentTimingsKey == key) currentTimings = timings ?: emptyList()
        }
    }

    private fun pollPlayer() {
        viewModelScope.launch {
            var ticks = 0
            var bufferingSinceMs = 0L
            while (true) {
                delay(500)
                val c = controller ?: continue
                val state = _player.value
                if (!state.hasItem) continue
                val position = c.currentPosition.coerceAtLeast(0)
                var ayah = state.ayah
                if (state.source == "mp3q" && currentTimings.isNotEmpty()) {
                    ayah = Timings.ayahAt(currentTimings, position) ?: 0
                }
                val isBuffering = c.playbackState == Player.STATE_BUFFERING
                if (isBuffering && !c.isPlaying) {
                    if (bufferingSinceMs == 0L) {
                        bufferingSinceMs = System.currentTimeMillis()
                    } else if (System.currentTimeMillis() - bufferingSinceMs > 35_000) {
                        // Never leave the player stuck on "loading":
                        // stop and surface a real, actionable error.
                        bufferingSinceMs = 0L
                        c.pause()
                        _player.value = state.copy(
                            buffering = false, isPlaying = false,
                            error = "توقف التحميل — تحقق من الاتصال بالإنترنت " +
                                "ثم اضغط تشغيل، أو نزّل السورة للاستماع دون إنترنت."
                        )
                        showToast("توقف تحميل التلاوة — تحقق من الاتصال")
                        continue
                    }
                } else {
                    bufferingSinceMs = 0L
                }
                _player.value = state.copy(
                    positionMs = position,
                    durationMs = c.duration.coerceAtLeast(0),
                    buffering = isBuffering,
                    ayah = ayah,
                    currentRef = "${state.surah}:$ayah"
                )
                checkAyahRepeat(position)
                ticks++
                if (c.isPlaying && ticks % 10 == 0) saveListeningPosition()
            }
        }
    }

    private fun checkAyahRepeat(positionMs: Long) {
        val repeat = _ayahRepeat.value ?: return
        val state = _player.value
        if (state.source != "mp3q" || state.surah != repeat.surah) return
        if (currentTimings.isEmpty()) return
        val end = currentTimings.firstOrNull { it.ayah == repeat.toAyah }?.endMs ?: return
        if (positionMs < end) return
        if (repeat.remaining > 1) {
            val start = currentTimings.firstOrNull { it.ayah == repeat.fromAyah }
                ?.startMs ?: 0L
            controller?.seekTo(start)
            _ayahRepeat.value = repeat.copy(remaining = repeat.remaining - 1)
        } else {
            _ayahRepeat.value = null
        }
    }

    fun setAyahRepeat(repeat: AyahRepeat?) { _ayahRepeat.value = repeat }

    private fun saveListeningPosition() {
        val c = controller ?: return
        val state = _player.value
        if (!state.hasItem) return
        putSetting("listen_ref", state.currentRef ?: "")
        putSetting("listen_position_ms", "${c.currentPosition.coerceAtLeast(0)}")
        putSetting("listen_source", state.source)
        state.reciterCode?.let { putSetting("listen_code", it) }
        if (state.surah in 1..114) putSetting("listen_surah", "${state.surah}")
        state.packageId?.let { putSetting("listen_package", "$it") }
    }

    /** Restores the last MP3Quran queue paused at the saved position. */
    private fun restoreLastListening(c: MediaController) {
        if (setting("listen_source") != "mp3q") return
        val reciter = reciterByCode(setting("listen_code")) ?: return
        val surah = setting("listen_surah").toIntOrNull() ?: return
        if (surah !in 1..114) return
        val position = setting("listen_position_ms").toLongOrNull() ?: 0L
        val quality = qualityFor(reciter)
        val items = buildReciterQueue(reciter, surah, quality, singleSurah = false)
        if (items.isEmpty()) return
        c.setMediaItems(items, 0, position)
        c.playbackParameters = PlaybackParameters(_player.value.speed)
        c.prepare()
        _player.value = _player.value.copy(
            source = "mp3q", reciterCode = reciter.code,
            reciterName = reciter.nameAr, surah = surah, ayah = 0,
            currentRef = "$surah:0", positionMs = position
        )
        loadTimings(reciter.code, surah)
    }

    private fun buildReciterQueue(
        reciter: Reciter, fromSurah: Int, quality: String, singleSurah: Boolean
    ): List<MediaItem> {
        val last = if (singleSurah) fromSurah else 114
        return (fromSurah..last).map { surah ->
            val downloaded = AudioFiles.downloadedFile(appContext, reciter.code, surah, quality)
            val uri = if (downloaded != null) {
                Uri.fromFile(downloaded.first).toString()
            } else {
                mp3Url(reciter, surah, quality)
            }
            val surahName = surahs.firstOrNull { it.number == surah }?.nameAr ?: ""
            MediaItem.Builder()
                .setMediaId("mp3q|${reciter.code}|$surah|$quality")
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("سورة $surahName")
                        .setArtist(reciter.nameAr)
                        .setAlbumTitle("رَتِّل")
                        .build()
                )
                .build()
        }
    }

    /**
     * Plays a reciter from [fromSurah] (queue to 114 unless [singleSurah]),
     * downloaded file when present, otherwise streaming from MP3Quran CDN.
     * [startAyah] > 1 seeks using ayah timings when available.
     */
    fun playReciter(
        reciter: Reciter,
        fromSurah: Int,
        quality: String,
        startAyah: Int = 0,
        singleSurah: Boolean = false,
        onMessage: (String) -> Unit = {}
    ) {
        connectPlayer()
        viewModelScope.launch {
            val downloaded =
                AudioFiles.downloadedFile(appContext, reciter.code, fromSurah, quality)
            val online = withContext(Dispatchers.IO) { Net.isOnline(appContext) }
            if (downloaded == null && !online) {
                onMessage("لا اتصال بالإنترنت، وهذه السورة غير منزّلة. نزّلها أولًا للاستماع دون إنترنت.")
                return@launch
            }
            var startPositionMs = 0L
            if (startAyah > 1) {
                val timings = withContext(Dispatchers.IO) {
                    var cached = Timings.loadCached(appContext, reciter.code, fromSurah)
                    if (cached == null && online) {
                        val json = Net.getText(timingsUrl(reciter, fromSurah))
                        if (json != null) {
                            val parsed = Timings.parse(json)
                            if (parsed.isNotEmpty()) {
                                runCatching {
                                    AudioFiles.timingsFile(appContext, reciter.code, fromSurah)
                                        .writeText(json)
                                }
                                cached = parsed
                            }
                        }
                    }
                    cached
                }
                val timing = timings?.firstOrNull { it.ayah == startAyah }
                if (timing != null) {
                    startPositionMs = timing.startMs
                } else {
                    onMessage("تعذّر جلب توقيتات الآيات، سيبدأ التشغيل من أول السورة.")
                }
            }
            var waited = 0
            while (controller == null && waited < 50) { delay(100); waited++ }
            val c = controller ?: run {
                onMessage("المشغّل غير جاهز بعد، حاول مرة أخرى.")
                return@launch
            }
            val items = buildReciterQueue(reciter, fromSurah, quality, singleSurah)
            c.setMediaItems(items, 0, startPositionMs)
            c.playbackParameters = PlaybackParameters(_player.value.speed)
            c.repeatMode = if (_player.value.repeatSurah) {
                Player.REPEAT_MODE_ONE
            } else Player.REPEAT_MODE_OFF
            c.prepare()
            c.play()
            _player.value = _player.value.copy(
                source = "mp3q", reciterCode = reciter.code,
                reciterName = reciter.nameAr, surah = fromSurah,
                ayah = if (startAyah > 0) startAyah else 0,
                currentRef = "$fromSurah:${if (startAyah > 0) startAyah else 0}",
                packageId = null, packageName = "", error = null,
                positionMs = startPositionMs
            )
            putSetting("listen_code", reciter.code)
            putSetting("listen_surah", "$fromSurah")
            putSetting("listen_source", "mp3q")
            loadTimings(reciter.code, fromSurah)
        }
    }

    /** Play from an ayah with the last-used (or default) reciter. */
    fun playFromAyah(surah: Int, ayah: Int, onMessage: (String) -> Unit = {}) {
        val reciter = lastReciter()
        playReciter(reciter, surah, qualityFor(reciter), startAyah = ayah, onMessage = onMessage)
    }

    /**
     * Plays imported audio. [ayahRepeatCount] repeats each ayah file,
     * [rangeRepeat] repeats the whole selected range. Only packages whose
     * licenseStatus is user_imported/licensed are playable (the gate).
     */
    fun playPackage(
        pkg: AudioPackageEntity,
        fromSurah: Int,
        fromAyah: Int,
        toSurah: Int = fromSurah,
        toAyah: Int = Int.MAX_VALUE,
        ayahRepeatCount: Int = 1,
        rangeRepeat: Int = 1,
        startPositionMs: Long = 0
    ) {
        if (pkg.licenseStatus != "user_imported" && pkg.licenseStatus != "licensed") return
        connectPlayer()
        viewModelScope.launch {
            val files = withContext(Dispatchers.IO) { dao.audioFiles(pkg.id) }
            val selected = files.filter { f ->
                val afterFrom = f.surah > fromSurah ||
                    (f.surah == fromSurah && (f.ayah == 0 || f.ayah >= fromAyah))
                val beforeTo = f.surah < toSurah ||
                    (f.surah == toSurah && (f.ayah == 0 || f.ayah <= toAyah))
                afterFrom && beforeTo
            }
            if (selected.isEmpty()) {
                showToast("لا ملفات صوتية لهذا الموضع في الحزمة المستوردة.")
                return@launch
            }
            val items = mutableListOf<MediaItem>()
            repeat(rangeRepeat.coerceIn(1, 100)) {
                for (f in selected) {
                    val surahName = surahs.firstOrNull { it.number == f.surah }?.nameAr ?: ""
                    val title = if (f.ayah == 0) "سورة $surahName"
                        else "سورة $surahName — الآية ${f.ayah}"
                    repeat(if (f.ayah == 0) 1 else ayahRepeatCount.coerceIn(1, 100)) {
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
            var waited = 0
            while (controller == null && waited < 50) { delay(100); waited++ }
            val c = controller ?: return@launch
            c.setMediaItems(items, 0, startPositionMs)
            c.playbackParameters = PlaybackParameters(_player.value.speed)
            c.prepare()
            c.play()
            val first = selected.first()
            _player.value = _player.value.copy(
                source = "imported", packageId = pkg.id, packageName = pkg.name,
                reciterCode = null, reciterName = "",
                surah = first.surah, ayah = first.ayah,
                currentRef = "${first.surah}:${first.ayah}", error = null
            )
            putSetting("listen_package", "${pkg.id}")
            putSetting("listen_source", "imported")
        }
    }

    fun togglePlayPause() {
        val c = controller ?: run { connectPlayer(); return }
        if (c.isPlaying) c.pause() else c.play()
    }

    fun nextTrack() { controller?.seekToNextMediaItem() }
    fun previousTrack() { controller?.seekToPreviousMediaItem() }
    fun seekToMs(positionMs: Long) { controller?.seekTo(positionMs.coerceAtLeast(0)) }

    fun setRepeatSurah(repeat: Boolean) {
        _player.value = _player.value.copy(repeatSurah = repeat)
        controller?.repeatMode =
            if (repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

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
                AudioImport.scanTree(appContext, treeUri, counts)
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
        root.put("content_version", metaMap["quran_version"] ?: "")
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
        // Downloaded recitation files are not backed up (they can be
        // re-downloaded); only their catalogue is noted for reference.
        root.put("downloaded_surahs", JSONArray().apply {
            downloads.value.forEach { d ->
                put(JSONObject().apply {
                    put("code", d.code); put("surah", d.surah); put("quality", d.quality)
                })
            }
        })
        root.toString(2)
    }

    suspend fun importBackup(json: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(json)
            require(root.optString("app") in setOf("rattil", "noor-quran")) { "ملف غير متوافق" }
            require(root.optInt("backup_version", -1) == 1) { "إصدار نسخة غير مدعوم" }
            val bookmarks = mutableListOf<BookmarkEntity>()
            root.optJSONArray("bookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val surah = o.getInt("surah")
                    val ayah = o.getInt("ayah")
                    val kind = o.getString("kind")
                    require(surah in 1..114 && ayah >= 1) { "موضع علامة غير صالح" }
                    require(kind == "bookmark" || kind == "favorite") { "نوع علامة غير صالح" }
                    bookmarks += BookmarkEntity(
                        surah = surah, ayah = ayah, kind = kind,
                        note = o.optString("note"),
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
                    val surah = o.getInt("surah")
                    val ayah = o.getInt("ayah")
                    val status = o.getString("status")
                    require(surah in 1..114 && ayah >= 1) { "موضع حفظ غير صالح" }
                    require(status in setOf("learning", "memorized", "review")) { "حالة حفظ غير صالحة" }
                    memo += MemorizationEntity(
                        ayahId = o.getInt("ayah_id"), surah = surah,
                        ayah = ayah, status = status,
                        repetitions = o.optInt("repetitions").coerceAtLeast(0),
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
            khatmah?.let {
                require(it.days in 1..3650 && it.currentPage in 1..604 &&
                    it.completedPages in 0..604) { "بيانات الختمة غير صالحة" }
            }
            // Validate the entire backup before touching current data, then
            // replace supported user data atomically. Any DB failure rolls back.
            userDb.withTransaction {
                dao.clearBookmarks()
                dao.clearKv()
                dao.clearMemorization()
                dao.clearKhatmah()
                bookmarks.forEach { dao.insertBookmark(it) }
                kv.forEach { dao.putKv(it) }
                memo.forEach { dao.upsertMemorization(it) }
                khatmah?.let { dao.upsertKhatmah(it) }
            }
            "تمت استعادة النسخة الاحتياطية بنجاح. ملفات الصوت المستوردة والمنزّلة " +
                "لا تدخل في النسخة؛ استوردها أو نزّلها من جديد عند الحاجة."
        }
    }

    override fun onCleared() {
        saveListeningPosition()
        controller?.release()
        super.onCleared()
    }
}
