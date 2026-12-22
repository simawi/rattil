package com.noorquran.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Read-only access to the prepackaged content.db (Tanzil Uthmani text +
 * metadata + QuranEnc Tafsir al-Muyassar). The asset is copied once to
 * internal storage and opened read-only; the Quranic text is never modified.
 *
 * Raw SQLite is used here instead of Room because the prebuilt schema
 * (verbatim from the seed pipeline, incl. its index names and nullable
 * meta key) does not pass Room's identity-hash schema validation; the user
 * database does use Room (see UserDb.kt). See docs/DATABASE.md.
 */
class ContentRepository(private val context: Context) {

    private val db: SQLiteDatabase by lazy { open() }

    private fun open(): SQLiteDatabase {
        val dir = File(context.filesDir, "content")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "content.db")
        val marker = File(dir, "content.version")
        val assetVersion = "2026-12-22-1"
        if (!file.exists() || !marker.exists() || marker.readText() != assetVersion) {
            context.assets.open("content.db").use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            }
            marker.writeText(assetVersion)
        }
        return SQLiteDatabase.openDatabase(
            file.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        )
    }

    fun surahs(): List<Surah> {
        val out = mutableListOf<Surah>()
        db.rawQuery(
            "SELECT number,name_ar,name_en,revelation_ar,ayah_count,start_page,start_juz " +
                "FROM surahs ORDER BY number", null
        ).use { c ->
            while (c.moveToNext()) {
                out += Surah(
                    c.getInt(0), c.getString(1),
                    if (c.isNull(2)) null else c.getString(2),
                    if (c.isNull(3)) null else c.getString(3),
                    c.getInt(4), c.getInt(5), c.getInt(6)
                )
            }
        }
        return out
    }

    fun surah(number: Int): Surah? = surahs().firstOrNull { it.number == number }

    private fun readAyahs(sql: String, args: Array<String>): List<Ayah> {
        val out = mutableListOf<Ayah>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out += Ayah(
                    id = c.getInt(0), surah = c.getInt(1), ayah = c.getInt(2),
                    textUthmani = c.getString(3), page = c.getInt(4), juz = c.getInt(5),
                    hizbQuarter = if (c.isNull(6)) null else c.getInt(6),
                    sajda = c.getInt(7) == 1
                )
            }
        }
        return out
    }

    private val ayahCols = "id,surah,ayah,text_uthmani,page,juz,hizb_quarter,sajda"

    fun ayahsOfSurah(surah: Int): List<Ayah> =
        readAyahs("SELECT $ayahCols FROM ayahs WHERE surah=? ORDER BY ayah", arrayOf("$surah"))

    fun ayahsOfPage(page: Int): List<Ayah> =
        readAyahs("SELECT $ayahCols FROM ayahs WHERE page=? ORDER BY id", arrayOf("$page"))

    fun ayah(surah: Int, ayah: Int): Ayah? =
        readAyahs(
            "SELECT $ayahCols FROM ayahs WHERE surah=? AND ayah=?",
            arrayOf("$surah", "$ayah")
        ).firstOrNull()

    fun ayahById(id: Int): Ayah? =
        readAyahs("SELECT $ayahCols FROM ayahs WHERE id=?", arrayOf("$id")).firstOrNull()

    fun firstAyahOfJuz(juz: Int): Ayah? =
        readAyahs(
            "SELECT $ayahCols FROM ayahs WHERE juz=? ORDER BY id LIMIT 1", arrayOf("$juz")
        ).firstOrNull()

    fun firstAyahOfPage(page: Int): Ayah? =
        readAyahs(
            "SELECT $ayahCols FROM ayahs WHERE page=? ORDER BY id LIMIT 1", arrayOf("$page")
        ).firstOrNull()

    fun tafsir(surah: Int, ayah: Int): String? {
        db.rawQuery(
            "SELECT text FROM tafsir_muyassar WHERE surah=? AND ayah=?",
            arrayOf("$surah", "$ayah")
        ).use { c -> return if (c.moveToFirst()) c.getString(0) else null }
    }

    /** Verbatim basmala, taken from ayah 1:1 itself (never typed by hand). */
    fun basmala(): String = ayah(1, 1)?.textUthmani ?: ""

    fun search(query: String, limit: Int = 100): List<Ayah> {
        val normalized = ArabicSearch.normalize(query)
        if (normalized.isBlank()) return emptyList()
        val direct = readAyahs(
            "SELECT $ayahCols FROM ayahs WHERE text_normalized LIKE ? ORDER BY id LIMIT ?",
            arrayOf("%$normalized%", "$limit")
        )
        if (direct.isNotEmpty()) return direct
        val fallback = ArabicSearch.alefDropped(normalized)
        if (fallback.isBlank() || fallback == normalized) return direct
        return readAyahs(
            "SELECT $ayahCols FROM ayahs WHERE text_normalized LIKE ? ORDER BY id LIMIT ?",
            arrayOf("%$fallback%", "$limit")
        )
    }

    fun meta(): Map<String, String> {
        val out = mutableMapOf<String, String>()
        db.rawQuery("SELECT key,value FROM meta", null).use { c ->
            while (c.moveToNext()) out[c.getString(0)] = c.getString(1) ?: ""
        }
        return out
    }

    // ---- Adhkar (OpenDua Hisn al-Muslim, bundled asset, CC BY 4.0) ----

    private var adhkarCache: Pair<List<AdhkarChapter>, List<AdhkarEntry>>? = null

    fun adhkar(): Pair<List<AdhkarChapter>, List<AdhkarEntry>> {
        adhkarCache?.let { return it }
        val json = context.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val chapters = mutableListOf<AdhkarChapter>()
        val chArr = root.getJSONArray("chapters")
        for (i in 0 until chArr.length()) {
            val o = chArr.getJSONObject(i)
            chapters += AdhkarChapter(o.getInt("n"), o.getString("title"), o.getInt("count"))
        }
        val entries = mutableListOf<AdhkarEntry>()
        val enArr = root.getJSONArray("entries")
        for (i in 0 until enArr.length()) {
            val o = enArr.getJSONObject(i)
            val texts = mutableListOf<AdhkarText>()
            val tArr = o.getJSONArray("texts")
            for (t in 0 until tArr.length()) {
                val to = tArr.getJSONObject(t)
                texts += AdhkarText(to.getString("ar"), to.optInt("times", 1))
            }
            entries += AdhkarEntry(
                ref = o.getString("ref"), chapter = o.getInt("ch"),
                title = o.getString("title"), type = o.getString("type"), texts = texts
            )
        }
        val result = chapters to entries
        adhkarCache = result
        return result
    }

    /** All 6236 ayahs in order; loaded once on a background thread at startup. */
    fun allAyahs(): List<Ayah> =
        readAyahs("SELECT $ayahCols FROM ayahs ORDER BY id", emptyArray())

    /** Raw mushaf_layout.json (QUL Digital Khatt layout, CC BY 4.0). */
    fun mushafLayoutJson(): String =
        context.assets.open("mushaf_layout.json").bufferedReader().use { it.readText() }

    fun licenseText(fileName: String): String =
        runCatching {
            context.assets.open("licenses/$fileName").bufferedReader().use { it.readText() }
        }.getOrDefault("")
}
