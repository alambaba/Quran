package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Mp3QuranRecitersResponse(
  val reciters: List<Mp3QuranReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Mp3QuranReciterDto(
  val id: Int = 0,
  val name: String = "",
  val moshaf: List<Mp3QuranMoshafDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class Mp3QuranMoshafDto(
  val id: Int = 0,
  val name: String = "",
  val server: String = "",
  @Json(name = "surah_list") val surahList: String = "",
)

@JsonClass(generateAdapter = true)
data class AlQuranMultiEditionResponse(
  val code: Int = 0,
  val data: List<AlQuranSurahEditionDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlQuranSingleEditionResponse(
  val code: Int = 0,
  val data: AlQuranSurahEditionDto? = null,
)

@JsonClass(generateAdapter = true)
data class AlQuranSingleAyahMultiResponse(
  val code: Int = 0,
  val data: List<AlQuranAyahDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahEditionDto(
  val number: Int = 0,
  val ayahs: List<AlQuranAyahDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
  val number: Int = 0,
  val text: String = "",
  val numberInSurah: Int = 0,
  val audio: String? = null,
  val juz: Int = 0,
  val manzil: Int = 0,
  val page: Int = 0,
  val ruku: Int = 0,
  val hizbQuarter: Int = 0,
)

@JsonClass(generateAdapter = true)
data class FawazChapterResponse(
  val chapter: List<FawazVerseDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FawazVerseDto(
  val chapter: Int = 0,
  val verse: Int = 0,
  val text: String = "",
)

@JsonClass(generateAdapter = true)
data class Mp3QuranAyahTimingDto(
  val ayah: Int = 0,
  @Json(name = "start_time") val startTime: Long = 0L,
  @Json(name = "end_time") val endTime: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class Mp3QuranTimingReadDto(
  val id: Int = 0,
  val name: String = "",
  val rewaya: String = "",
  @Json(name = "folder_url") val folderUrl: String = "",
)

interface Mp3QuranApi {
  @GET("reciters")
  suspend fun getReciters(@Query("language") language: String = "ar"): Mp3QuranRecitersResponse

  @GET("ayat_timing")
  suspend fun getAyatTimings(
    @Query("surah") surahNumber: Int,
    @Query("read") readId: Int,
  ): List<Mp3QuranAyahTimingDto>

  @GET("ayat_timing/reads")
  suspend fun getAyatTimingReads(): List<Mp3QuranTimingReadDto>
}

interface AlQuranCloudApi {
  @GET("surah/{surahNumber}/editions/quran-uthmani,ur.jalandhry,en.sahih")
  suspend fun getArabicAndUrduSurah(
    @Path("surahNumber") surahNumber: Int
  ): AlQuranMultiEditionResponse

  @GET("surah/{surahNumber}/sd.amroti")
  suspend fun getSindhiSurah(
    @Path("surahNumber") surahNumber: Int
  ): AlQuranSingleEditionResponse

  @GET("surah/{surahNumber}/ur.khan")
  suspend fun getUrduAudioSurah(
    @Path("surahNumber") surahNumber: Int
  ): AlQuranSingleEditionResponse

  @GET("surah/{surahNumber}/{edition}")
  suspend fun getSurahByEdition(
    @Path("surahNumber") surahNumber: Int,
    @Path("edition") edition: String,
  ): AlQuranSingleEditionResponse

  @GET("ayah/{surahNumber}:{ayahNumber}/editions/quran-uthmani,sd.amroti,ur.jalandhry,en.sahih")
  suspend fun getSingleAyahMultiEdition(
    @Path("surahNumber") surahNumber: Int,
    @Path("ayahNumber") ayahNumber: Int,
  ): AlQuranSingleAyahMultiResponse
}

@JsonClass(generateAdapter = true)
data class ElevenLabsVoiceSettings(
  val stability: Double = 0.5,
  @Json(name = "similarity_boost") val similarityBoost: Double = 0.75,
)

@JsonClass(generateAdapter = true)
data class ElevenLabsTtsRequest(
  val text: String,
  @Json(name = "model_id") val modelId: String = "eleven_v4",
  @Json(name = "voice_settings") val voiceSettings: ElevenLabsVoiceSettings? = ElevenLabsVoiceSettings(),
)

interface FawazQuranApi {
  @GET("editions/snd-tajmehmoodamrot/{surahNumber}.json")
  suspend fun getSindhiSurahFallback(
    @Path("surahNumber") surahNumber: Int
  ): FawazChapterResponse
}

@JsonClass(generateAdapter = true)
data class QuranComVersesResponse(
  val verses: List<QuranComVerseDto> = emptyList(),
  val pagination: QuranComPaginationDto? = null,
)

@JsonClass(generateAdapter = true)
data class QuranComPaginationDto(
  @Json(name = "current_page") val currentPage: Int = 1,
  @Json(name = "next_page") val nextPage: Int? = null,
  @Json(name = "total_pages") val totalPages: Int = 1,
)

@JsonClass(generateAdapter = true)
data class QuranComVerseDto(
  val id: Int = 0,
  @Json(name = "verse_number") val verseNumber: Int = 0,
  @Json(name = "verse_key") val verseKey: String = "",
  val words: List<QuranComWordDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class QuranComSingleVerseResponse(
  val verse: QuranComVerseDto? = null,
)

@JsonClass(generateAdapter = true)
data class QuranComWordDto(
  val id: Int = 0,
  val position: Int = 0,
  @Json(name = "char_type_name") val charTypeName: String = "",
  @Json(name = "text_uthmani") val textUthmani: String? = null,
  @Json(name = "text_imlaei") val textImlaei: String? = null,
  val text: String? = null,
  val translation: QuranComWordTranslationDto? = null,
)

@JsonClass(generateAdapter = true)
data class QuranComWordTranslationDto(
  val text: String? = null,
  @Json(name = "language_name") val languageName: String? = null,
)

interface QuranComV4Api {
  @GET("verses/by_chapter/{chapterNumber}")
  suspend fun getChapterWords(
    @Path("chapterNumber") chapterNumber: Int,
    @Query("language") language: String = "ur",
    @Query("words") words: Boolean = true,
    @Query("word_fields") wordFields: String = "text_uthmani,text_imlaei",
    @Query("per_page") perPage: Int = 300,
    @Query("page") page: Int = 1,
  ): QuranComVersesResponse

  @GET("verses/by_key/{verseKey}")
  suspend fun getVerseWords(
    @Path("verseKey") verseKey: String,
    @Query("language") language: String = "ur",
    @Query("words") words: Boolean = true,
    @Query("word_fields") wordFields: String = "text_uthmani,text_imlaei",
  ): QuranComSingleVerseResponse
}

interface ElevenLabsApi {
  @Headers("Accept: audio/mpeg", "Content-Type: application/json")
  @retrofit2.http.Streaming
  @POST("v1/text-to-speech/{voiceId}")
  suspend fun synthesizeSpeech(
    @Path("voiceId") voiceId: String,
    @Header("xi-api-key") apiKey: String,
    @Query("output_format") outputFormat: String = "mp3_44100_128",
    @Body body: ElevenLabsTtsRequest,
  ): ResponseBody
}

object QuranNetworkClients {
  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(45, TimeUnit.SECONDS)
      .build()
  }

  val mp3QuranApi: Mp3QuranApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://www.mp3quran.net/api/v3/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create())
      .build()
      .create(Mp3QuranApi::class.java)
  }

  val alQuranCloudApi: AlQuranCloudApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.alquran.cloud/v1/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create())
      .build()
      .create(AlQuranCloudApi::class.java)
  }

  val fawazQuranApi: FawazQuranApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create())
      .build()
      .create(FawazQuranApi::class.java)
  }

  val quranComV4Api: QuranComV4Api by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.quran.com/api/v4/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create())
      .build()
      .create(QuranComV4Api::class.java)
  }

  val elevenLabsApi: ElevenLabsApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.elevenlabs.io/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create())
      .build()
      .create(ElevenLabsApi::class.java)
  }
}
