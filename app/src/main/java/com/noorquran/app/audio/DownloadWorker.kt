package com.noorquran.app.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.noorquran.app.R
import com.noorquran.app.data.DownloadEntity
import com.noorquran.app.data.UserDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.net.HttpURLConnection

/**
 * Downloads one surah MP3 from MP3Quran's CDN into app-private storage.
 *
 * - Resumable: bytes land in a .part file; a retry sends
 *   "Range: bytes=<have>-" and appends when the server answers 206.
 * - Verified: final size must match Content-Length (when known) before
 *   the .part file is renamed to the finished .mp3.
 * - Ayah timings JSON is fetched alongside and cached next to the audio.
 * - Runs as long-running foreground work with a progress notification;
 *   network loss returns Result.retry() (WorkManager backoff).
 * Pausing = cancelling the work (the .part file stays for resume).
 */
class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val code = inputData.getString(KEY_CODE) ?: return@withContext Result.failure()
        val surah = inputData.getInt(KEY_SURAH, 0)
        val quality = inputData.getString(KEY_QUALITY) ?: QUALITY_64K
        val reciter = reciterByCode(code) ?: return@withContext Result.failure()
        if (surah !in 1..114) return@withContext Result.failure()

        val context = applicationContext
        val target = AudioFiles.audioFile(context, code, surah, quality)
        val part = AudioFiles.partFile(context, code, surah, quality)

        if (target.exists() && target.length() > 0) {
            if (looksLikeMp3(target)) {
                recordDownload(context, code, surah, quality, target.length())
                fetchTimings(context, reciter, surah)
                return@withContext Result.success(
                    workDataOf(KEY_CODE to code, KEY_SURAH to surah, KEY_BYTES to target.length())
                )
            }
            // Never report an existing corrupt/HTML error file as downloaded.
            target.delete()
        }

        val url = mp3Url(reciter, surah, quality)
        var connection: HttpURLConnection? = null
        try {
            val have = if (part.exists()) part.length() else 0L
            connection = Net.open(url)
            if (have > 0) connection.setRequestProperty("Range", "bytes=$have-")
            val response = connection.responseCode
            val append: Boolean
            val total: Long
            when {
                response == HttpURLConnection.HTTP_PARTIAL -> {
                    val range = connection.getHeaderField("Content-Range")
                    val match = Regex("""bytes\\s+(\\d+)-(\\d+)/(\\d+)""", RegexOption.IGNORE_CASE)
                        .matchEntire(range?.trim().orEmpty())
                    val rangeStart = match?.groupValues?.get(1)?.toLongOrNull()
                    val rangeTotal = match?.groupValues?.get(3)?.toLongOrNull()
                    // Appending is safe only when the server confirms the exact
                    // byte offset requested. Otherwise restart from byte zero.
                    if (rangeStart != have || rangeTotal == null || rangeTotal < have) {
                        part.delete()
                        return@withContext Result.retry()
                    }
                    append = true
                    total = rangeTotal
                }
                response in 200..299 -> {
                    append = false
                    total = connection.contentLengthLong
                }
                response == 416 && have > 0 -> {
                    // Range beyond end: the part file may already be complete.
                    val known = Net.headSize(url)
                    if (known != null && known == have) {
                        finishFile(context, code, surah, quality, part, target)
                        fetchTimings(context, reciter, surah)
                        return@withContext Result.success(
                            workDataOf(KEY_CODE to code, KEY_SURAH to surah, KEY_BYTES to have)
                        )
                    }
                    part.delete()
                    return@withContext Result.retry()
                }
                response >= 500 -> return@withContext Result.retry()
                else -> return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "HTTP $response")
                )
            }

            if (total > 0) {
                SizeCache.put(context, code, surah, quality, total)
                val needed = total - (if (append) have else 0L)
                if (needed > Net.freeBytes(context)) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "لا توجد مساحة كافية على الهاتف")
                    )
                }
            }

            setForegroundSafely(reciter, surah, 0)
            var downloaded = if (append) have else 0L
            var lastPercent = -1
            connection.inputStream.use { input ->
                FileOutputStream(part, append).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (isStopped) {
                            // Paused/cancelled: keep .part for resume.
                            return@withContext Result.failure(
                                workDataOf(KEY_ERROR to "paused")
                            )
                        }
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val percent =
                            if (total > 0) (downloaded * 100 / total).toInt() else -1
                        if (percent != lastPercent) {
                            lastPercent = percent
                            setProgress(
                                workDataOf(
                                    KEY_CODE to code, KEY_SURAH to surah,
                                    KEY_PERCENT to percent,
                                    KEY_BYTES to downloaded, KEY_TOTAL to total
                                )
                            )
                            setForegroundSafely(reciter, surah, percent)
                        }
                    }
                }
            }

            if (total > 0 && part.length() != total) {
                // Incomplete (connection dropped mid-stream): resume later.
                return@withContext Result.retry()
            }
            if (!looksLikeMp3(part)) {
                // Size matched but content is not audio (error page etc.):
                // never mark it downloaded; discard and fail clearly.
                part.delete()
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "الملف المنزّل غير صالح — حاول مرة أخرى")
                )
            }
            finishFile(context, code, surah, quality, part, target)
            fetchTimings(context, reciter, surah)
            Result.success(
                workDataOf(KEY_CODE to code, KEY_SURAH to surah, KEY_BYTES to target.length())
            )
        } catch (e: Exception) {
            if (isStopped) {
                Result.failure(workDataOf(KEY_ERROR to "paused"))
            } else {
                // Network loss and friends: WorkManager retries with backoff,
                // and the .part file makes the retry a resume.
                Result.retry()
            }
        } finally {
            connection?.disconnect()
        }
    }

    /** MP3 sanity: ID3 tag or MPEG frame sync at the start of file. */
    private fun looksLikeMp3(file: java.io.File): Boolean {
        if (file.length() < 1024) return false
        val head = ByteArray(3)
        val read = runCatching {
            file.inputStream().use { it.read(head) }
        }.getOrDefault(0)
        if (read < 3) return false
        if (head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() &&
            head[2] == '3'.code.toByte()
        ) return true
        return head[0] == 0xFF.toByte() && (head[1].toInt() and 0xE0) == 0xE0
    }

    private suspend fun finishFile(
        context: Context, code: String, surah: Int, quality: String,
        part: java.io.File, target: java.io.File
    ) {
        if (target.exists()) target.delete()
        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
        recordDownload(context, code, surah, quality, target.length())
    }

    private suspend fun recordDownload(
        context: Context, code: String, surah: Int, quality: String, bytes: Long
    ) {
        runCatching {
            UserDatabase.get(context).dao().upsertDownload(
                DownloadEntity(code = code, surah = surah, quality = quality, sizeBytes = bytes)
            )
        }
    }

    private fun fetchTimings(context: Context, reciter: Reciter, surah: Int) {
        val file = AudioFiles.timingsFile(context, reciter.code, surah)
        if (file.exists() && file.length() > 0) return
        val json = Net.getText(timingsUrl(reciter, surah)) ?: return
        if (Timings.parse(json).isNotEmpty()) {
            runCatching { file.writeText(json) }
        }
    }

    private suspend fun setForegroundSafely(reciter: Reciter, surah: Int, percent: Int) {
        runCatching { setForeground(foregroundInfo(reciter, surah, percent)) }
    }

    private fun foregroundInfo(reciter: Reciter, surah: Int, percent: Int): ForegroundInfo {
        val context = applicationContext
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL, "تنزيل التلاوة", NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val title = "تنزيل تلاوة ${reciter.nameAr}"
        val text = if (percent >= 0) "سورة $surah — $percent٪" else "سورة $surah"
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.splash_logo_art)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, percent.coerceAtLeast(0), percent < 0)
            .build()
        val notificationId = 7000 + (reciter.code.hashCode() and 0x3FF) + surah
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    companion object {
        const val KEY_CODE = "code"
        const val KEY_SURAH = "surah"
        const val KEY_QUALITY = "quality"
        const val KEY_PERCENT = "percent"
        const val KEY_BYTES = "bytes"
        const val KEY_TOTAL = "total"
        const val KEY_ERROR = "error"
        const val TAG = "rattil-download"
        private const val CHANNEL = "downloads"

        fun uniqueName(code: String, surah: Int) = "dl-$code-$surah"
    }
}
