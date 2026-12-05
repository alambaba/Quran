package com.example.data

import android.content.Context
import com.example.data.local.CachedAyahEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.QuranDao
import com.example.data.local.QuranDatabase
import com.example.data.remote.QuranNetworkClients
import com.example.model.AyahItem
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class QuranRepository(
  private val context: Context,
  private val dao: QuranDao = QuranDatabase.getInstance(context).quranDao(),
) {
  private val downloadsDir: File by lazy {
    File(context.applicationContext.filesDir, "quran_audio").apply { mkdirs() }
  }

  fun observeDownloadedSurahs(): Flow<List<DownloadedSurahEntity>> = dao.observeDownloadedSurahs()

  fun downloadKey(
    reciterId: String,
    surahNumber: Int,
    language: TranslationLanguage,
  ): String = "${reciterId}_${surahNumber}_${language.code}"

  suspend fun getLocalAudioPathIfDownloaded(
    reciterId: String,
    surahNumber: Int,
    language: TranslationLanguage,
  ): String? =
    withContext(Dispatchers.IO) {
      val exact = dao.getDownloadByKey(downloadKey(reciterId, surahNumber, language))
      val fallbackNone =
        exact ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.NONE))
      val entity =
        fallbackNone
          ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.SINDHI))
          ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.URDU))
      val path = entity?.localAudioPath
      if (path != null && File(path).exists() && File(path).length() > 0L) path else null
    }

  suspend fun fetchReciters(): List<Reciter> =
    withContext(Dispatchers.IO) {
      val curated = SurahCatalog.famousFallbackReciters
      try {
        val response = QuranNetworkClients.mp3QuranApi.getReciters(language = "ar")
        val remoteReciters =
          response.reciters.mapNotNull { dto ->
            val moshaf = dto.moshaf.firstOrNull { it.server.isNotBlank() } ?: return@mapNotNull null
            val surahSet =
              moshaf.surahList
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..114 }
                .toSet()
                .ifEmpty { (1..114).toSet() }
            Reciter(
              id = "mp3_${dto.id}",
              name = dto.name.trim(),
              riwayat = moshaf.name.trim().ifBlank { "حفص عن عاصم" },
              serverUrl = moshaf.server.trim(),
              availableSurahs = surahSet,
            )
          }
        if (remoteReciters.isEmpty()) {
          curated
        } else {
          // Put curated famous Qaris first, then append unique remote Qaris
          val curatedNames = curated.map { it.name.take(12) }.toSet()
          val extra = remoteReciters.filter { it.name.take(12) !in curatedNames }
          curated + extra
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        curated
      }
    }

  suspend fun fetchSurahAyahs(surahNumber: Int): Result<List<AyahItem>> =
    withContext(Dispatchers.IO) {
      try {
        val cached = dao.getCachedAyahs(surahNumber)
        if (cached.isNotEmpty() && cached.any { !it.sindhiText.isNullOrBlank() } && cached.first().juz > 0) {
          return@withContext Result.success(cached.map { it.toModel() })
        }

        val items = coroutineScope {
          val multiDeferred = async {
            QuranNetworkClients.alQuranCloudApi.getArabicAndUrduSurah(surahNumber)
          }
          val sindhiDeferred = async { fetchSindhiVerses(surahNumber) }
          val urduAudioDeferred = async {
            try {
              QuranNetworkClients.alQuranCloudApi
                .getUrduAudioSurah(surahNumber)
                .data
                ?.ayahs
                ?.associate { it.numberInSurah to it.audio }
                ?: emptyMap()
            } catch (_: Exception) {
              emptyMap()
            }
          }

          val multiResp = multiDeferred.await()
          val sindhiMap = sindhiDeferred.await()
          val urduAudioMap = urduAudioDeferred.await()

          val arabicAyahs = multiResp.data.getOrNull(0)?.ayahs.orEmpty()
          val urduAyahs = multiResp.data.getOrNull(1)?.ayahs.orEmpty()
          val urduTextMap = urduAyahs.associate { it.numberInSurah to it.text }

          arabicAyahs.map { ayah ->
            AyahItem(
              numberInSurah = ayah.numberInSurah,
              globalNumber = ayah.number,
              arabicText = ayah.text,
              sindhiText = sindhiMap[ayah.numberInSurah],
              urduText = urduTextMap[ayah.numberInSurah],
              urduAudioUrl = urduAudioMap[ayah.numberInSurah],
              juz = ayah.juz,
              page = ayah.page,
              ruku = ayah.ruku,
              manzil = ayah.manzil,
              hizbQuarter = ayah.hizbQuarter,
            )
          }
        }

        if (items.isNotEmpty()) {
          dao.upsertAyahs(
            items.map { item ->
              CachedAyahEntity(
                id = "${surahNumber}_${item.numberInSurah}",
                surahNumber = surahNumber,
                numberInSurah = item.numberInSurah,
                globalNumber = item.globalNumber,
                arabicText = item.arabicText,
                sindhiText = item.sindhiText,
                urduText = item.urduText,
                urduAudioUrl = item.urduAudioUrl,
                juz = item.juz,
                page = item.page,
                ruku = item.ruku,
                manzil = item.manzil,
                hizbQuarter = item.hizbQuarter,
              )
            }
          )
        }
        Result.success(items)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val cachedFallback = dao.getCachedAyahs(surahNumber)
        if (cachedFallback.isNotEmpty()) {
          Result.success(cachedFallback.map { it.toModel() })
        } else {
          Result.failure(e)
        }
      }
    }

  suspend fun fetchReciterAyahAudioMap(
    surahNumber: Int,
    reciter: Reciter,
    ayahs: List<AyahItem>,
  ): Map<Int, String> =
    withContext(Dispatchers.IO) {
      val edition = SurahCatalog.resolveAyahEdition(reciter)
      val remoteMap =
        try {
          QuranNetworkClients.alQuranCloudApi
            .getSurahByEdition(surahNumber, edition)
            .data
            ?.ayahs
            ?.mapNotNull { dto ->
              val url = dto.audio?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              dto.numberInSurah to url
            }
            ?.toMap()
            ?: emptyMap()
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          emptyMap()
        }

      if (remoteMap.isNotEmpty()) {
        remoteMap
      } else {
        ayahs.associate { ayah ->
          ayah.numberInSurah to
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/${ayah.globalNumber}.mp3"
        }
      }
    }

  private fun CachedAyahEntity.toModel(): AyahItem =
    AyahItem(
      numberInSurah = numberInSurah,
      globalNumber = globalNumber,
      arabicText = arabicText,
      sindhiText = sindhiText,
      urduText = urduText,
      urduAudioUrl = urduAudioUrl,
      juz = juz,
      page = page,
      ruku = ruku,
      manzil = manzil,
      hizbQuarter = hizbQuarter,
    )

  private suspend fun fetchSindhiVerses(surahNumber: Int): Map<Int, String> {
    try {
      val primary = QuranNetworkClients.alQuranCloudApi.getSindhiSurah(surahNumber)
      val ayahs = primary.data?.ayahs.orEmpty()
      if (ayahs.isNotEmpty()) {
        return ayahs.associate { it.numberInSurah to it.text }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Fallback to fawazahmed0/quran-api Sindhi Taj Mehmood Amroti dataset
    }

    return try {
      val fallback = QuranNetworkClients.fawazQuranApi.getSindhiSurahFallback(surahNumber)
      fallback.chapter.associate { it.verse to it.text }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyMap()
    }
  }

  suspend fun downloadSurahOffline(
    reciter: Reciter,
    surah: SurahInfo,
    language: TranslationLanguage,
    onProgress: (Float) -> Unit,
  ): Result<DownloadedSurahEntity> =
    withContext(Dispatchers.IO) {
      try {
        // Also ensure Surah text + Sindhi/Urdu translations are cached for offline reading
        fetchSurahAyahs(surah.number)

        val safeReciter = reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val fileName = "${safeReciter}_${surah.number.toString().padStart(3, '0')}.mp3"
        val destFile = File(downloadsDir, fileName)
        val tempFile = File(downloadsDir, "$fileName.part")

        val url = reciter.surahAudioUrl(surah.number)
        val request = Request.Builder().url(url).build()
        QuranNetworkClients.okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("HTTP ${response.code}: ڊائون لوڊ ناڪام ٿيو")
          }
          val body = response.body ?: error("آڊيو فائل خالي آهي")
          val totalBytes = body.contentLength()
          var downloadedBytes = 0L
          val buffer = ByteArray(16 * 1024)

          body.byteStream().use { input ->
            FileOutputStream(tempFile).use { output ->
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloadedBytes += read
                if (totalBytes > 0L) {
                  onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                } else {
                  onProgress(0.5f)
                }
              }
              output.flush()
            }
          }
        }

        if (destFile.exists()) destFile.delete()
        if (!tempFile.renameTo(destFile)) {
          tempFile.copyTo(destFile, overwrite = true)
          tempFile.delete()
        }

        val entity =
          DownloadedSurahEntity(
            compositeKey = downloadKey(reciter.id, surah.number, language),
            reciterId = reciter.id,
            reciterName = reciter.name,
            surahNumber = surah.number,
            surahName = surah.nameArabic,
            translationLanguage = language.code,
            localAudioPath = destFile.absolutePath,
            fileSizeBytes = destFile.length(),
            downloadedAt = System.currentTimeMillis(),
          )
        dao.upsertDownload(entity)
        onProgress(1f)
        Result.success(entity)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteOfflineDownload(entity: DownloadedSurahEntity) =
    withContext(Dispatchers.IO) {
      runCatching { File(entity.localAudioPath).delete() }
      dao.deleteDownload(entity.compositeKey)
    }
}
