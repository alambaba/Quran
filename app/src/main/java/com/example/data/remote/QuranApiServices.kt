package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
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

interface Mp3QuranApi {
  @GET("reciters")
  suspend fun getReciters(@Query("language") language: String = "ar"): Mp3QuranRecitersResponse
}

interface AlQuranCloudApi {
  @GET("surah/{surahNumber}/editions/quran-uthmani,ur.jalandhry")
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
}

interface FawazQuranApi {
  @GET("editions/snd-tajmehmoodamrot/{surahNumber}.json")
  suspend fun getSindhiSurahFallback(
    @Path("surahNumber") surahNumber: Int
  ): FawazChapterResponse
}

object QuranNetworkClients {
  val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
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
}
