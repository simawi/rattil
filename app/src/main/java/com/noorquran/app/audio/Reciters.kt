package com.noorquran.app.audio

import android.content.Context
import java.io.File

/**
 * Recitation catalogue: MP3Quran.net (Hafs murattal, complete 114 surahs,
 * with ayah timings). The app bundles no audio; the user streams or
 * downloads from MP3Quran's CDN at their own request into app-private
 * storage. MP3Quran's published permission (mp3quran.net/privacy-en.html):
 * "All rights are available to everyone, and we allow any visitor or
 * developer to copy any material or use any link on the website."
 * Credit is shown in the app's sources screen; nothing is re-hosted.
 *
 * CDN: https://cdn.mp3quran.net/audio/{code}/r{n}/{SSS}.mp3 (original)
 *      https://cdn.mp3quran.net/audio/{code}/r{n}/{SSS}-64k.mp3 (64 kbps)
 * Timings: https://api.mp3quran.net/v4/recitations/{code}/surahs/{n}/ayah-timings
 */
data class Reciter(
    val code: String,
    val nameAr: String,
    val riwaya: Int,
    /** Known full-Mushaf sizes in MB (HEAD-summed 2026-12-22); null = unknown. */
    val totalOrigMb: Int? = null,
    val total64kMb: Int? = null,
    /** True when the original is already low-bitrate (use it by default). */
    val preferOriginal: Boolean = false
) {
    fun defaultQuality(): String = if (preferOriginal) QUALITY_ORIG else QUALITY_64K
    fun knownTotalMb(quality: String): Int? =
        if (quality == QUALITY_ORIG) totalOrigMb else total64kMb
}

const val QUALITY_64K = "64k"
const val QUALITY_ORIG = "orig"

val RECITERS: List<Reciter> = listOf(
    Reciter("mishary-alafasy", "مشاري راشد العفاسي", 1, totalOrigMb = 1718, total64kMb = 859),
    Reciter("abdulrahman-sudais", "عبدالرحمن السديس", 1, totalOrigMb = 1223, total64kMb = 611),
    Reciter("maher-muaiqly", "ماهر المعيقلي", 1, totalOrigMb = 709, total64kMb = 652),
    Reciter("mahmoud-husary", "محمود خليل الحصري", 1, totalOrigMb = 2470, total64kMb = 1234),
    Reciter(
        "abdulbasit-abdulsamad", "عبدالباسط عبدالصمد", 3,
        totalOrigMb = 449, preferOriginal = true
    ),
    Reciter("muhammad-minshawi", "محمد صديق المنشاوي", 1),
    Reciter("yasser-dosari", "ياسر الدوسري", 1, totalOrigMb = 1440, total64kMb = 742),
    Reciter("fares-abbad", "فارس عباد", 1),
    Reciter("nasser-qatami", "ناصر القطامي", 1),
    Reciter("saud-shuraim", "سعود الشريم", 1),
    Reciter("abubakr-shatri", "أبو بكر الشاطري", 1),
    Reciter("saad-ghamdi", "سعد الغامدي", 1),
    Reciter("ahmad-ajmi", "أحمد بن علي العجمي", 1),
    Reciter("abdullah-basfar", "عبدالله بصفر", 1)
)

fun reciterByCode(code: String): Reciter? = RECITERS.firstOrNull { it.code == code }

fun surahFileStem(surah: Int): String = surah.toString().padStart(3, '0')

fun mp3Url(reciter: Reciter, surah: Int, quality: String): String {
    val stem = surahFileStem(surah)
    val file = if (quality == QUALITY_64K) "$stem-64k.mp3" else "$stem.mp3"
    return "https://cdn.mp3quran.net/audio/${reciter.code}/r${reciter.riwaya}/$file"
}

fun timingsUrl(reciter: Reciter, surah: Int): String =
    "https://api.mp3quran.net/v4/recitations/${reciter.code}/surahs/$surah/ayah-timings"

/** App-private audio storage: filesDir/audio/{code}/ */
object AudioFiles {
    fun dir(context: Context, code: String): File =
        File(File(context.filesDir, "audio"), code).apply { mkdirs() }

    fun audioFile(context: Context, code: String, surah: Int, quality: String): File {
        val stem = surahFileStem(surah)
        val name = if (quality == QUALITY_64K) "$stem-64k.mp3" else "$stem.mp3"
        return File(dir(context, code), name)
    }

    fun partFile(context: Context, code: String, surah: Int, quality: String): File =
        File(dir(context, code), audioFile(context, code, surah, quality).name + ".part")

    fun timingsFile(context: Context, code: String, surah: Int): File =
        File(dir(context, code), "${surahFileStem(surah)}.timings.json")

    /** Downloaded file for a surah in either quality, preferring [quality]. */
    fun downloadedFile(
        context: Context, code: String, surah: Int, quality: String
    ): Pair<File, String>? {
        val preferred = audioFile(context, code, surah, quality)
        if (preferred.exists() && preferred.length() > 0) return preferred to quality
        val otherQuality = if (quality == QUALITY_64K) QUALITY_ORIG else QUALITY_64K
        val other = audioFile(context, code, surah, otherQuality)
        if (other.exists() && other.length() > 0) return other to otherQuality
        return null
    }

    fun isDownloaded(context: Context, code: String, surah: Int): Boolean =
        downloadedFile(context, code, surah, QUALITY_64K) != null

    /** Total bytes of completed downloads for one reciter (excludes .part). */
    fun downloadedBytes(context: Context, code: String): Long {
        val dir = File(File(context.filesDir, "audio"), code)
        val files = dir.listFiles() ?: return 0L
        return files.filter { it.name.endsWith(".mp3") }.sumOf { it.length() }
    }

    fun downloadedSurahs(context: Context, code: String): Set<Int> {
        val dir = File(File(context.filesDir, "audio"), code)
        val files = dir.listFiles() ?: return emptySet()
        return files.mapNotNull { file ->
            val stem = file.name.removeSuffix(".mp3").removeSuffix("-64k")
            if (file.name.endsWith(".mp3")) stem.toIntOrNull() else null
        }.filter { it in 1..114 }.toSet()
    }

    fun deleteSurah(context: Context, code: String, surah: Int) {
        audioFile(context, code, surah, QUALITY_64K).delete()
        audioFile(context, code, surah, QUALITY_ORIG).delete()
        partFile(context, code, surah, QUALITY_64K).delete()
        partFile(context, code, surah, QUALITY_ORIG).delete()
        timingsFile(context, code, surah).delete()
    }
}

/** One ayah timing row; ayah 0 is the basmalah. Times are milliseconds. */
data class AyahTiming(val ayah: Int, val startMs: Long, val endMs: Long)

object Timings {
    /** Parses [[ayah, start_ms, end_ms], ...] (auto-generated by MP3Quran). */
    fun parse(json: String): List<AyahTiming> {
        val root = org.json.JSONArray(json)
        val out = ArrayList<AyahTiming>(root.length())
        for (i in 0 until root.length()) {
            val row = root.optJSONArray(i) ?: continue
            if (row.length() < 3) continue
            out += AyahTiming(row.optInt(0), row.optLong(1), row.optLong(2))
        }
        return out.sortedBy { it.startMs }
    }

    fun loadCached(context: Context, code: String, surah: Int): List<AyahTiming>? {
        val file = AudioFiles.timingsFile(context, code, surah)
        if (!file.exists() || file.length() == 0L) return null
        return runCatching { parse(file.readText()) }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
    }

    /** Ayah sounding at [positionMs]; 0 during basmalah, null before start. */
    fun ayahAt(timings: List<AyahTiming>, positionMs: Long): Int? {
        var current: Int? = null
        for (timing in timings) {
            if (positionMs >= timing.startMs) current = timing.ayah else break
        }
        return current
    }
}
