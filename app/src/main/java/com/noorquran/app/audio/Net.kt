package com.noorquran.app.audio

import android.content.Context
import android.net.ConnectivityManager
import android.os.StatFs
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Small network helpers (HttpURLConnection only, no extra dependency).
 * Network is touched exclusively for user-requested recitation
 * streaming/downloads from MP3Quran.net.
 */
object Net {
    private const val USER_AGENT = "Rattil/1.1.0 (Android)"

    fun isOnline(context: Context): Boolean {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
        return manager.activeNetwork != null
    }

    fun isMetered(context: Context): Boolean {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
        return manager.isActiveNetworkMetered
    }

    fun freeBytes(context: Context): Long = runCatching {
        StatFs(context.filesDir.absolutePath).availableBytes
    }.getOrDefault(0L)

    /** HEAD request for Content-Length; null when unknown/unreachable. */
    fun headSize(url: String): Long? = runCatching {
        val connection = open(url)
        connection.requestMethod = "HEAD"
        try {
            if (connection.responseCode in 200..299) {
                connection.getHeaderFieldLong("Content-Length", -1L)
                    .takeIf { it > 0 }
            } else null
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun getText(url: String): String? = runCatching {
        val connection = open(url)
        try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun open(url: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", USER_AGENT)
        return connection
    }
}

/**
 * Cache of per-surah file sizes learned from HEAD requests, stored in
 * filesDir/audio/sizes.json so sizes are shown without re-asking.
 * Sizes are never invented: unknown stays unknown until a HEAD succeeds.
 */
object SizeCache {
    private var cache: MutableMap<String, Long>? = null

    private fun file(context: Context): File =
        File(File(context.filesDir, "audio").apply { mkdirs() }, "sizes.json")

    @Synchronized
    private fun load(context: Context): MutableMap<String, Long> {
        cache?.let { return it }
        val map = mutableMapOf<String, Long>()
        runCatching {
            val f = file(context)
            if (f.exists()) {
                val root = JSONObject(f.readText())
                root.keys().forEach { key -> map[key] = root.optLong(key) }
            }
        }
        cache = map
        return map
    }

    private fun key(code: String, surah: Int, quality: String) = "$code/$quality/$surah"

    fun get(context: Context, code: String, surah: Int, quality: String): Long? =
        load(context)[key(code, surah, quality)]?.takeIf { it > 0 }

    @Synchronized
    fun put(context: Context, code: String, surah: Int, quality: String, bytes: Long) {
        if (bytes <= 0) return
        val map = load(context)
        map[key(code, surah, quality)] = bytes
        runCatching {
            val root = JSONObject()
            map.forEach { (k, v) -> root.put(k, v) }
            file(context).writeText(root.toString())
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "٠"
    val mb = bytes / (1024.0 * 1024.0)
    return when {
        mb >= 1024 -> String.format(java.util.Locale.US, "%.2f", mb / 1024) + " غيغابايت"
        mb >= 10 -> String.format(java.util.Locale.US, "%.0f", mb) + " ميغابايت"
        mb >= 1 -> String.format(java.util.Locale.US, "%.1f", mb) + " ميغابايت"
        else -> String.format(java.util.Locale.US, "%.0f", bytes / 1024.0) + " كيلوبايت"
    }
}
