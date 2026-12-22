package com.noorquran.app.data

data class Surah(
    val number: Int,
    val nameAr: String,
    val nameEn: String?,
    val revelationAr: String?,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int
)

data class Ayah(
    val id: Int,
    val surah: Int,
    val ayah: Int,
    val textUthmani: String,
    val page: Int,
    val juz: Int,
    val hizbQuarter: Int?,
    val sajda: Boolean
) {
    val ref: String get() = "$surah:$ayah"
}

data class AdhkarChapter(val number: Int, val title: String, val count: Int)
data class AdhkarText(val arabic: String, val times: Int)
data class AdhkarEntry(
    val ref: String,
    val chapter: Int,
    val title: String,
    val type: String,
    val texts: List<AdhkarText>
)

/** Arabic search normalization mirroring the content.db build rules (search only). */
object ArabicSearch {
    fun normalize(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            when {
                ch in '\u064B'..'\u065F' -> Unit
                ch in '\u06D6'..'\u06ED' -> Unit
                ch == '\u0640' || ch == '\u0670' -> Unit
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> sb.append('ا')
                ch == 'ة' -> sb.append('ه')
                ch == 'ى' -> sb.append('ي')
                ch == 'ؤ' -> sb.append('و')
                ch == 'ئ' -> sb.append('ي')
                ch in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    /** Fallback for dagger-alef words indexed without alef (e.g. العالمين -> العلمين). */
    fun alefDropped(normalized: String): String =
        normalized.replace("الا", "ال").replace("ا", "")
}
