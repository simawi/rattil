package com.noorquran.app.audio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.noorquran.app.data.AudioFileEntity

data class ImportReport(
    val accepted: List<AudioFileEntity>,
    val rejected: List<String>
)

/** The 10 reciter slots named in the spec. Slots only — no recordings are bundled. */
val RECITER_SLOTS = listOf(
    "عبد الباسط عبد الصمد",
    "مشاري راشد العفاسي",
    "ماهر المعيقلي",
    "عبد الرحمن السديس",
    "سعود الشريم",
    "محمود خليل الحصري",
    "محمد صديق المنشاوي",
    "ياسر الدوسري",
    "فارس عباد",
    "ناصر القطامي"
)

private val AYAH_FILE = Regex("^(\\d{3})(\\d{3})\\.(mp3|m4a|aac|ogg|wav)$", RegexOption.IGNORE_CASE)
private val SURAH_FILE = Regex("^(\\d{3})\\.(mp3|m4a|aac|ogg|wav)$", RegexOption.IGNORE_CASE)

/**
 * Scans a user-picked folder (Storage Access Framework) for SSSAAA.mp3
 * (per-ayah) and SSS.mp3 (per-surah) files. Files stay on the user's
 * device; the app keeps a persistable URI reference only.
 */
object AudioImport {

    fun scanTree(context: Context, treeUri: Uri, surahAyahCounts: Map<Int, Int>): ImportReport {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return ImportReport(emptyList(), listOf("تعذّر فتح المجلد المختار"))
        val accepted = mutableListOf<AudioFileEntity>()
        val rejected = mutableListOf<String>()

        fun visit(dir: DocumentFile, depth: Int) {
            if (depth > 3) return
            for (child in dir.listFiles()) {
                if (child.isDirectory) {
                    visit(child, depth + 1)
                    continue
                }
                val name = child.name ?: continue
                val ayahMatch = AYAH_FILE.matchEntire(name)
                val surahMatch = SURAH_FILE.matchEntire(name)
                when {
                    ayahMatch != null -> {
                        val surah = ayahMatch.groupValues[1].toInt()
                        val ayah = ayahMatch.groupValues[2].toInt()
                        val max = surahAyahCounts[surah]
                        if (max != null && ayah in 1..max) {
                            accepted += AudioFileEntity(
                                packageId = 0, surah = surah, ayah = ayah,
                                uri = child.uri.toString(), fileName = name
                            )
                        } else {
                            rejected += "$name — رقم سورة/آية غير صحيح"
                        }
                    }
                    surahMatch != null -> {
                        val surah = surahMatch.groupValues[1].toInt()
                        if (surah in 1..114) {
                            accepted += AudioFileEntity(
                                packageId = 0, surah = surah, ayah = 0,
                                uri = child.uri.toString(), fileName = name
                            )
                        } else {
                            rejected += "$name — رقم سورة غير صحيح"
                        }
                    }
                    name.endsWith(".mp3", true) || name.endsWith(".m4a", true) -> {
                        rejected += "$name — الاسم لا يطابق SSSAAA.mp3 أو SSS.mp3"
                    }
                }
            }
        }
        visit(root, 0)
        val deduped = accepted
            .groupBy { it.surah to it.ayah }
            .values.map { it.first() }
            .sortedWith(compareBy({ it.surah }, { it.ayah }))
        return ImportReport(deduped, rejected)
    }
}
