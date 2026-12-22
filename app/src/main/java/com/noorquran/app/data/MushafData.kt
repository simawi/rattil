package com.noorquran.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Madinah Mushaf page layout (604 pages x 15 lines) from
 * assets/mushaf_layout.json.
 *
 * Source: Digital Khatt (KFGQPC V2 1421H print) layout — Quranic Universal
 * Library (QUL), CC BY 4.0. See assets/licenses/qul-layout-notice.txt.
 * Segments reference 0-based inclusive token indices into the Tanzil
 * Uthmani text (content.db ayahs.text_uthmani split on single spaces).
 * A segment with tokenStart == -1 is an ayah-end-marker-only segment
 * (the ayah's words ended on the previous line).
 *
 * Layout pages are authoritative for Mushaf display, jumps and wird:
 * for 56 ayahs the layout page differs by one from the Tanzil metadata
 * page in content.db, so ayah -> page is always derived from segments.
 */
sealed interface MushafLine {
    data class SurahHeader(val surah: Int) : MushafLine
    data class Basmala(val surah: Int) : MushafLine
    data class AyahLine(val centered: Boolean, val segments: List<Segment>) : MushafLine
    data object Empty : MushafLine
}

data class Segment(
    val surah: Int,
    val ayah: Int,
    val tokenStart: Int,
    val tokenEnd: Int,
    val ayahEndsHere: Boolean
) {
    val markerOnly: Boolean get() = tokenStart < 0
    val ref: String get() = "$surah:$ayah"
}

class MushafData private constructor(
    /** pages[0] is page 1; each page has exactly 15 lines. */
    val pages: List<List<MushafLine>>,
    /** All ayahs in mushaf order (id 1..6236). */
    val ayahs: List<Ayah>,
    val surahs: List<Surah>,
    val basmala: String
) {
    private val ayahByRef: Map<String, Ayah> = ayahs.associateBy { it.ref }
    private val tokensByRef: Map<String, List<String>> =
        ayahs.associate { it.ref to it.textUthmani.split(' ') }

    /** ayah ref -> layout page where the ayah starts. */
    val ayahStartPage: Map<String, Int>

    /** surah number -> layout page of its header. */
    val surahStartPage: Map<Int, Int>

    /** page (1..604) -> first / last ayah appearing on it. */
    val pageFirstAyah: Map<Int, Ayah>
    val pageLastAyah: Map<Int, Ayah>

    /** page -> surah numbers whose text appears on the page, in order. */
    val pageSurahs: Map<Int, List<Int>>

    /** juz (1..30) -> first ayah of the juz. */
    val juzStart: Map<Int, Ayah>

    /** hizb (1..60) -> first ayah of the hizb. */
    val hizbStart: Map<Int, Ayah>

    /**
     * ayah ref -> hizb-quarter marker label when this ayah begins a new
     * quarter (1..240). Label kinds: "hizb" (with hizb number), "rub"
     * (quarter), "nisf" (half), "thulatha" (three quarters).
     */
    val quarterMarker: Map<String, QuarterMarker>

    data class QuarterMarker(val kind: String, val hizb: Int)

    init {
        val startPage = HashMap<String, Int>()
        val surahPage = HashMap<Int, Int>()
        val first = HashMap<Int, Ayah>()
        val last = HashMap<Int, Ayah>()
        val surahsOnPage = HashMap<Int, List<Int>>()
        pages.forEachIndexed { index, lines ->
            val page = index + 1
            val seenSurahs = mutableListOf<Int>()
            for (line in lines) {
                when (line) {
                    is MushafLine.SurahHeader -> {
                        surahPage[line.surah] = page
                        if (line.surah !in seenSurahs) seenSurahs += line.surah
                    }
                    is MushafLine.AyahLine -> for (seg in line.segments) {
                        if (seg.ref !in startPage) startPage[seg.ref] = page
                        val ayah = ayahByRef[seg.ref]
                        if (ayah != null) {
                            if (page !in first) first[page] = ayah
                            last[page] = ayah
                            if (seg.surah !in seenSurahs) seenSurahs += seg.surah
                        }
                    }
                    else -> Unit
                }
            }
            surahsOnPage[page] = seenSurahs
        }
        ayahStartPage = startPage
        surahStartPage = surahPage
        pageFirstAyah = first
        pageLastAyah = last
        pageSurahs = surahsOnPage

        val juz = HashMap<Int, Ayah>()
        val hizb = HashMap<Int, Ayah>()
        val markers = HashMap<String, QuarterMarker>()
        var prevQuarter = 0
        for (ayah in ayahs) {
            if (ayah.juz !in juz) juz[ayah.juz] = ayah
            val q = ayah.hizbQuarter ?: continue
            if (q != prevQuarter) {
                val hizbNumber = (q - 1) / 4 + 1
                if ((q - 1) % 4 == 0 && hizbNumber !in hizb) hizb[hizbNumber] = ayah
                if (q > 1) {
                    val kind = when ((q - 1) % 4) {
                        0 -> "hizb"
                        1 -> "rub"
                        2 -> "nisf"
                        else -> "thulatha"
                    }
                    markers[ayah.ref] = QuarterMarker(kind, hizbNumber)
                }
                prevQuarter = q
            }
        }
        juzStart = juz
        hizbStart = hizb
        quarterMarker = markers
    }

    fun ayah(surah: Int, ayah: Int): Ayah? = ayahByRef["$surah:$ayah"]

    fun ayahsOfSurah(surah: Int): List<Ayah> = ayahs.filter { it.surah == surah }

    fun surah(number: Int): Surah? = surahs.firstOrNull { it.number == number }

    fun pageOfAyah(surah: Int, ayah: Int): Int = ayahStartPage["$surah:$ayah"] ?: 1

    fun pageOfSurah(surah: Int): Int = surahStartPage[surah] ?: 1

    /** Verbatim words of a segment (empty for marker-only segments). */
    fun segmentWords(segment: Segment): List<String> {
        if (segment.markerOnly) return emptyList()
        val tokens = tokensByRef[segment.ref] ?: return emptyList()
        val from = segment.tokenStart.coerceIn(0, tokens.size - 1)
        val to = segment.tokenEnd.coerceIn(from, tokens.size - 1)
        return tokens.subList(from, to + 1)
    }

    companion object {
        /** Parses the layout asset; call on a background thread. */
        fun load(content: ContentRepository): MushafData {
            val root = JSONObject(content.mushafLayoutJson())
            val pagesJson = root.getJSONArray("pages")
            val pages = ArrayList<List<MushafLine>>(pagesJson.length())
            for (p in 0 until pagesJson.length()) {
                val linesJson = pagesJson.getJSONArray(p)
                val lines = ArrayList<MushafLine>(linesJson.length())
                for (l in 0 until linesJson.length()) {
                    lines += parseLine(linesJson.getJSONArray(l))
                }
                pages += lines
            }
            val ayahs = content.allAyahs()
            val basmala = ayahs.firstOrNull { it.surah == 1 && it.ayah == 1 }
                ?.textUthmani ?: ""
            return MushafData(pages, ayahs, content.surahs(), basmala)
        }

        private fun parseLine(line: JSONArray): MushafLine =
            when (line.optString(0)) {
                "s" -> MushafLine.SurahHeader(line.optInt(1))
                "b" -> MushafLine.Basmala(line.optInt(1))
                "a" -> {
                    val centered = line.optInt(1) == 1
                    val segsJson = line.optJSONArray(2) ?: JSONArray()
                    val segments = ArrayList<Segment>(segsJson.length())
                    for (i in 0 until segsJson.length()) {
                        val s = segsJson.getJSONArray(i)
                        segments += Segment(
                            surah = s.optInt(0),
                            ayah = s.optInt(1),
                            tokenStart = s.optInt(2),
                            tokenEnd = s.optInt(3),
                            ayahEndsHere = s.optInt(4) == 1
                        )
                    }
                    MushafLine.AyahLine(centered, segments)
                }
                else -> MushafLine.Empty
            }
    }
}
