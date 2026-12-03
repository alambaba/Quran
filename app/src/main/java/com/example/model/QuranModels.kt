package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TranslationLanguage(val sindhiLabel: String, val code: String) {
  NONE("بنا ترجمي (صرف تلاوت)", "NONE"),
  SINDHI("سنڌي ترجمو", "SINDHI"),
  URDU("اردو ترجمو", "URDU");

  companion object {
    fun fromCode(raw: String?): TranslationLanguage =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: SINDHI
  }
}

data class Reciter(
  val id: String,
  val name: String,
  val riwayat: String,
  val serverUrl: String,
  val availableSurahs: Set<Int> = (1..114).toSet(),
  val isUrduAudioEdition: Boolean = false,
) {
  fun surahAudioUrl(surahNumber: Int): String {
    val padded = surahNumber.toString().padStart(3, '0')
    val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    return "$base$padded.mp3"
  }
}

data class SurahInfo(
  val number: Int,
  val nameArabic: String,
  val englishName: String,
  val ayahCount: Int,
  val revelationPlaceSindhi: String,
)

data class AyahItem(
  val numberInSurah: Int,
  val globalNumber: Int,
  val arabicText: String,
  val sindhiText: String?,
  val urduText: String?,
  val urduAudioUrl: String? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteRecitation(
  @DocumentId val id: String = "",
  val userId: String = "",
  val reciterId: String = "",
  val reciterName: String = "",
  val surahNumber: Long = 1L,
  val surahName: String = "",
  val translationLanguage: String = TranslationLanguage.SINDHI.code,
  val audioUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
  val userId: String = "",
  val readerFontSizeSp: Long = 30L,
  val preferredLanguage: String = TranslationLanguage.SINDHI.code,
  val lastReciterId: String? = null,
  val lastSurahNumber: Long? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface DownloadState {
  data object Idle : DownloadState
  data class Downloading(val progress: Float) : DownloadState
  data class Downloaded(val localPath: String, val sizeBytes: Long) : DownloadState
  data class Failed(val message: String) : DownloadState
}

data class PlaybackUiState(
  val isVisible: Boolean = false,
  val isExpanded: Boolean = false,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val reciter: Reciter? = null,
  val surah: SurahInfo? = null,
  val translationLanguage: TranslationLanguage = TranslationLanguage.SINDHI,
  val useUrduAudioTrack: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val isOfflineSource: Boolean = false,
  val errorMessage: String? = null,
)
