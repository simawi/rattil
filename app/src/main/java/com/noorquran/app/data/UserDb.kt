package com.noorquran.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val ayah: Int,
    val kind: String, // "bookmark" | "favorite"
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kv")
data class KvEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "memorization")
data class MemorizationEntity(
    @PrimaryKey val ayahId: Int,
    val surah: Int,
    val ayah: Int,
    val status: String, // learning | memorized | review
    val repetitions: Int = 0,
    val nextReviewDay: Long = 0, // epoch day
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "khatmah")
data class KhatmahEntity(
    @PrimaryKey val id: Int = 1,
    val startEpochDay: Long,
    val days: Int,
    val currentPage: Int = 1,
    val completedPages: Int = 0,
    val lastDoneEpochDay: Long = 0,
    val active: Boolean = true
)

@Entity(tableName = "audio_packages")
data class AudioPackageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val slot: String = "", // named reciter slot this package fills, or "" for custom
    val licenseStatus: String = "user_imported", // gate: only user_imported/licensed may play
    val isFavorite: Boolean = false,
    val importedAt: Long = System.currentTimeMillis(),
    val fileCount: Int = 0
)

@Entity(tableName = "audio_files")
data class AudioFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageId: Long,
    val surah: Int,
    val ayah: Int, // 0 = whole-surah file SSS.mp3
    val uri: String,
    val fileName: String
)

/**
 * A recitation surah downloaded by the user from MP3Quran.net into
 * app-private storage (filesDir/audio/{code}/). The file on disk is the
 * source of truth for playback; this row records size/quality for the
 * downloads management screen. Added in schema v2 (additive only).
 */
@Entity(tableName = "downloads", primaryKeys = ["code", "surah"])
data class DownloadEntity(
    val code: String,
    val surah: Int,
    val quality: String, // "64k" | "orig"
    val sizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Dao
interface UserDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun bookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(b: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE surah=:surah AND ayah=:ayah AND kind=:kind")
    suspend fun deleteBookmark(surah: Int, ayah: Int, kind: String)

    @Query(
        "UPDATE bookmarks SET note=:note " +
            "WHERE surah=:surah AND ayah=:ayah AND kind=:kind"
    )
    suspend fun updateBookmarkNote(surah: Int, ayah: Int, kind: String, note: String)

    @Query("SELECT * FROM kv")
    fun kvAll(): Flow<List<KvEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putKv(kv: KvEntity)

    @Query("SELECT * FROM memorization ORDER BY surah, ayah")
    fun memorization(): Flow<List<MemorizationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemorization(m: MemorizationEntity)

    @Query("SELECT * FROM khatmah WHERE id=1")
    fun khatmah(): Flow<KhatmahEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatmah(k: KhatmahEntity)

    @Query("DELETE FROM khatmah")
    suspend fun clearKhatmah()

    @Query("SELECT * FROM audio_packages ORDER BY isFavorite DESC, importedAt DESC")
    fun audioPackages(): Flow<List<AudioPackageEntity>>

    @Insert
    suspend fun insertPackage(p: AudioPackageEntity): Long

    @Query("UPDATE audio_packages SET isFavorite=:fav WHERE id=:id")
    suspend fun setPackageFavorite(id: Long, fav: Boolean)

    @Query("DELETE FROM audio_packages WHERE id=:id")
    suspend fun deletePackage(id: Long)

    @Query("DELETE FROM audio_files WHERE packageId=:id")
    suspend fun deletePackageFiles(id: Long)

    @Insert
    suspend fun insertAudioFiles(files: List<AudioFileEntity>)

    @Query("SELECT * FROM audio_files WHERE packageId=:packageId ORDER BY surah, ayah")
    suspend fun audioFiles(packageId: Long): List<AudioFileEntity>

    // ---- downloads (v2) ----
    @Query("SELECT * FROM downloads ORDER BY code, surah")
    fun downloads(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(d: DownloadEntity)

    @Query("DELETE FROM downloads WHERE code=:code AND surah=:surah")
    suspend fun deleteDownload(code: String, surah: Int)

    @Query("DELETE FROM downloads WHERE code=:code")
    suspend fun deleteDownloadsOf(code: String)

    // ---- backup helpers (one-shot reads) ----
    @Query("SELECT * FROM bookmarks")
    suspend fun bookmarksOnce(): List<BookmarkEntity>

    @Query("SELECT * FROM kv")
    suspend fun kvOnce(): List<KvEntity>

    @Query("SELECT * FROM memorization")
    suspend fun memorizationOnce(): List<MemorizationEntity>

    @Query("SELECT * FROM khatmah")
    suspend fun khatmahOnce(): List<KhatmahEntity>

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM kv")
    suspend fun clearKv()

    @Query("DELETE FROM memorization")
    suspend fun clearMemorization()
}

@Database(
    entities = [
        BookmarkEntity::class, KvEntity::class, MemorizationEntity::class,
        KhatmahEntity::class, AudioPackageEntity::class, AudioFileEntity::class,
        DownloadEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun dao(): UserDao

    companion object {
        @Volatile private var instance: UserDatabase? = null
        fun get(context: Context): UserDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, UserDatabase::class.java, "user.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}

/**
 * v1 -> v2: adds the downloads table only. No existing table is touched,
 * so bookmarks, memorization, khatmah, settings and imported audio
 * packages are preserved exactly.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `downloads` (" +
                "`code` TEXT NOT NULL, `surah` INTEGER NOT NULL, " +
                "`quality` TEXT NOT NULL, `sizeBytes` INTEGER NOT NULL, " +
                "`downloadedAt` INTEGER NOT NULL, PRIMARY KEY(`code`, `surah`))"
        )
    }
}
