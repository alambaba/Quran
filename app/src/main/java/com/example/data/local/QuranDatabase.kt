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

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAyahs(ayahs: List<CachedAyahEntity>)
}

@Database(
  entities = [DownloadedSurahEntity::class, CachedAyahEntity::class],
  version = 4,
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

    fun getInstance(context: Context): QuranDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                QuranDatabase::class.java,
                "quran_offline_cache.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
