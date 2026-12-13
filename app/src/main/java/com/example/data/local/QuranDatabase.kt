package com.example.data.local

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

@Entity(tableName = "downloaded_surahs")
data class DownloadedSurahEntity(
  @PrimaryKey val compositeKey: String,
  val reciterId: String,
  val reciterName: String,
  val surahNumber: Int,
  val surahName: String,
  val translationLanguage: String,
  val localAudioPath: String,
  val fileSizeBytes: Long,
  val downloadedAt: Long,
)

@Entity(tableName = "cached_ayahs")
data class CachedAyahEntity(
  @PrimaryKey val id: String,
  val surahNumber: Int,
  val numberInSurah: Int,
  val globalNumber: Int,
  val arabicText: String,
  val sindhiText: String?,
  val urduText: String?,
  val englishText: String? = null,
  val urduAudioUrl: String?,
  val juz: Int = 0,
  val page: Int = 0,
  val ruku: Int = 0,
  val manzil: Int = 0,
  val hizbQuarter: Int = 0,
  val wordsJson: String? = null,
)

@Entity(tableName = "local_bookmarks")
data class LocalBookmarkEntity(
  @PrimaryKey val id: String,
  val surahNumber: Int,
  val surahName: String,
  val ayahNumber: Int,
  val ayahSnippet: String,
  val reciterId: String,
  val reciterName: String,
  val translationLanguage: String,
  val bookmarkType: String,
  val note: String? = null,
  val createdAtSec: Long,
  val updatedAtSec: Long,
)

@Entity(tableName = "local_favorites")
data class LocalFavoriteEntity(
  @PrimaryKey val id: String,
  val reciterId: String,
  val reciterName: String,
  val surahNumber: Int,
  val surahName: String,
  val translationLanguage: String,
  val audioUrl: String,
  val createdAtSec: Long,
)

@Entity(tableName = "local_favorite_ayahs")
data class LocalFavoriteAyahEntity(
  @PrimaryKey val keyId: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val arabicSnippet: String,
  val sindhiSnippet: String? = null,
  val urduSnippet: String? = null,
  val englishSnippet: String? = null,
  val pinnedOrder: Int = 0,
  val createdAtMs: Long = 0L,
)

@Entity(tableName = "local_favorite_surahs")
data class LocalFavoriteSurahEntity(
  @PrimaryKey val surahNumber: Int,
  val pinnedOrder: Int = 0,
  val createdAtMs: Long = 0L,
)

@Dao
interface QuranDao {
  @Query("SELECT * FROM downloaded_surahs ORDER BY downloadedAt DESC")
  fun observeDownloadedSurahs(): Flow<List<DownloadedSurahEntity>>

  @Query("SELECT * FROM downloaded_surahs WHERE compositeKey = :key LIMIT 1")
  suspend fun getDownloadByKey(key: String): DownloadedSurahEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownload(entity: DownloadedSurahEntity)

  @Query("DELETE FROM downloaded_surahs WHERE compositeKey = :key")
  suspend fun deleteDownload(key: String)

  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
  suspend fun getCachedAyahs(surahNumber: Int): List<CachedAyahEntity>

  @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber AND numberInSurah = :ayahNumber LIMIT 1")
  suspend fun getCachedAyah(surahNumber: Int, ayahNumber: Int): CachedAyahEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAyah(ayah: CachedAyahEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAyahs(ayahs: List<CachedAyahEntity>)

  @Query("SELECT * FROM local_bookmarks ORDER BY updatedAtSec DESC, createdAtSec DESC")
  fun observeLocalBookmarks(): Flow<List<LocalBookmarkEntity>>

  @Query("SELECT * FROM local_bookmarks WHERE id = :id OR bookmarkType = 'RESUME' ORDER BY updatedAtSec DESC LIMIT 1")
  suspend fun getResumeBookmark(id: String = "current_position"): LocalBookmarkEntity?

  @Query("SELECT * FROM local_bookmarks WHERE id = :id LIMIT 1")
  suspend fun getBookmarkById(id: String): LocalBookmarkEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBookmark(entity: LocalBookmarkEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertBookmarksIfAbsent(entities: List<LocalBookmarkEntity>)

  @Query("DELETE FROM local_bookmarks WHERE id = :id")
  suspend fun deleteBookmark(id: String)

  @Query("SELECT * FROM local_favorites ORDER BY createdAtSec DESC")
  fun observeLocalFavorites(): Flow<List<LocalFavoriteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavorite(entity: LocalFavoriteEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFavoritesIfAbsent(entities: List<LocalFavoriteEntity>)

  @Query("DELETE FROM local_favorites WHERE id = :id")
  suspend fun deleteFavorite(id: String)

  @Query("SELECT * FROM local_favorite_ayahs ORDER BY pinnedOrder ASC, createdAtMs DESC")
  fun observeLocalFavoriteAyahs(): Flow<List<LocalFavoriteAyahEntity>>

  @Query("SELECT * FROM local_favorite_ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
  suspend fun getFavoriteAyah(surahNumber: Int, ayahNumber: Int): LocalFavoriteAyahEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavoriteAyah(entity: LocalFavoriteAyahEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFavoriteAyahsIfAbsent(entities: List<LocalFavoriteAyahEntity>)

  @Query("DELETE FROM local_favorite_ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
  suspend fun deleteFavoriteAyah(surahNumber: Int, ayahNumber: Int)

  @Query("SELECT * FROM local_favorite_surahs ORDER BY pinnedOrder ASC, createdAtMs DESC")
  fun observeLocalFavoriteSurahs(): Flow<List<LocalFavoriteSurahEntity>>

  @Query("SELECT * FROM local_favorite_surahs ORDER BY pinnedOrder ASC, createdAtMs DESC")
  suspend fun getLocalFavoriteSurahsOnce(): List<LocalFavoriteSurahEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFavoriteSurah(entity: LocalFavoriteSurahEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertFavoriteSurahsIfAbsent(entities: List<LocalFavoriteSurahEntity>)

  @Query("DELETE FROM local_favorite_surahs WHERE surahNumber = :surahNumber")
  suspend fun deleteFavoriteSurah(surahNumber: Int)
}

@Database(
  entities = [
    DownloadedSurahEntity::class,
    CachedAyahEntity::class,
    LocalBookmarkEntity::class,
    LocalFavoriteEntity::class,
    LocalFavoriteAyahEntity::class,
    LocalFavoriteSurahEntity::class,
  ],
  version = 5,
  exportSchema = false,
)
abstract class QuranDatabase : RoomDatabase() {
  abstract fun quranDao(): QuranDao

  companion object {
    @Volatile private var INSTANCE: QuranDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN juz INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN page INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN ruku INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN manzil INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN hizbQuarter INTEGER NOT NULL DEFAULT 0")
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN wordsJson TEXT")
        }
      }

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE cached_ayahs ADD COLUMN englishText TEXT")
        }
      }

    private val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_bookmarks (
              id TEXT NOT NULL PRIMARY KEY,
              surahNumber INTEGER NOT NULL,
              surahName TEXT NOT NULL,
              ayahNumber INTEGER NOT NULL,
              ayahSnippet TEXT NOT NULL,
              reciterId TEXT NOT NULL,
              reciterName TEXT NOT NULL,
              translationLanguage TEXT NOT NULL,
              bookmarkType TEXT NOT NULL,
              note TEXT,
              createdAtSec INTEGER NOT NULL,
              updatedAtSec INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_favorites (
              id TEXT NOT NULL PRIMARY KEY,
              reciterId TEXT NOT NULL,
              reciterName TEXT NOT NULL,
              surahNumber INTEGER NOT NULL,
              surahName TEXT NOT NULL,
              translationLanguage TEXT NOT NULL,
              audioUrl TEXT NOT NULL,
              createdAtSec INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_favorite_ayahs (
              keyId TEXT NOT NULL PRIMARY KEY,
              surahNumber INTEGER NOT NULL,
              ayahNumber INTEGER NOT NULL,
              arabicSnippet TEXT NOT NULL,
              sindhiSnippet TEXT,
              urduSnippet TEXT,
              englishSnippet TEXT,
              pinnedOrder INTEGER NOT NULL DEFAULT 0,
              createdAtMs INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_favorite_surahs (
              surahNumber INTEGER NOT NULL PRIMARY KEY,
              pinnedOrder INTEGER NOT NULL DEFAULT 0,
              createdAtMs INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): QuranDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                QuranDatabase::class.java,
                "quran_offline_cache.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
