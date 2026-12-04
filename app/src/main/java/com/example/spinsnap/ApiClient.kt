package com.example.spinsnap

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.util.concurrent.TimeUnit

// ---------- Musik: iTunes Search API ----------

data class ItunesResponse(
    val resultCount: Int = 0,
    val results: List<ItunesTrack>? = null
)

data class ItunesTrack(
    val trackId: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val artworkUrl100: String? = null,
    val previewUrl: String? = null
)

/** Model yang dipakai di aplikasi (sudah dibersihkan dari nilai kosong). */
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val previewUrl: String?
)

fun ItunesTrack.toTrack(): Track? {
    val id = trackId ?: return null
    val title = trackName?.takeIf { it.isNotBlank() } ?: return null
    val artist = artistName?.takeIf { it.isNotBlank() } ?: return null
    return Track(id, title, artist, artworkUrl100, previewUrl)
}

interface ItunesApi {
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25
    ): ItunesResponse
}

// ---------- Cuaca: Open-Meteo ----------

data class ForecastResponse(
    val current: CurrentWeather? = null
)

data class CurrentWeather(
    @SerializedName("temperature_2m") val temperature: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun current(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("timezone") timezone: String = "auto"
    ): ForecastResponse
}

// ---------- Cari kota: Open-Meteo Geocoding ----------

data class GeocodingResponse(
    val results: List<GeoPlace>? = null
)

data class GeoPlace(
    val name: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val admin1: String? = null,
    val country: String? = null
)

interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 1,
        @Query("language") language: String = "id",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

// ---------- Pembuat Retrofit ----------

object ApiClient {

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val itunes: ItunesApi by lazy {
        retrofit("https://itunes.apple.com/").create(ItunesApi::class.java)
    }

    val weather: OpenMeteoApi by lazy {
        retrofit("https://api.open-meteo.com/").create(OpenMeteoApi::class.java)
    }

    val geocoding: GeocodingApi by lazy {
        retrofit("https://geocoding-api.open-meteo.com/").create(GeocodingApi::class.java)
    }
}

// ---------- Pesan error ----------

class WeatherUnavailableException : Exception("Data cuaca kosong")

object NetworkErrors {
    fun message(e: Throwable): String {
        return when (e) {
            is IOException ->
                "Tidak ada koneksi internet. Periksa jaringanmu lalu coba lagi."
            is HttpException ->
                if (e.code() == 403 || e.code() == 429) {
                    "Terlalu banyak permintaan. Tunggu sebentar lalu coba lagi."
                } else {
                    "Server sedang bermasalah (kode ${e.code()}). Coba lagi nanti."
                }
            is WeatherUnavailableException ->
                "Data cuaca belum tersedia untuk lokasi ini."
            else ->
                "Terjadi kesalahan. Coba lagi ya."
        }
    }
}