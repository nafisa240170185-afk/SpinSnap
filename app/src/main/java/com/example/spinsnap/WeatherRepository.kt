package com.example.spinsnap

data class WeatherInfo(
    val description: String,
    val temperature: Double,
    val placeName: String? = null
)

object WeatherCodes {
    /** Kode cuaca WMO (dipakai Open-Meteo) menjadi teks. */
    fun describe(code: Int?): String {
        return when (code) {
            0 -> "Cerah"
            1 -> "Cerah berawan"
            2 -> "Berawan sebagian"
            3 -> "Mendung"
            45, 48 -> "Berkabut"
            51, 53, 55 -> "Gerimis"
            56, 57 -> "Gerimis dingin"
            61 -> "Hujan ringan"
            63 -> "Hujan"
            65 -> "Hujan lebat"
            66, 67 -> "Hujan dingin"
            71, 73, 75, 77, 85, 86 -> "Salju"
            80, 81 -> "Hujan singkat"
            82 -> "Hujan deras"
            95 -> "Badai petir"
            96, 99 -> "Badai petir dan hujan es"
            else -> "Cuaca tidak diketahui"
        }
    }
}

object WeatherRepository {

    suspend fun byCoordinates(latitude: Double, longitude: Double): WeatherInfo {
        val current = ApiClient.weather.current(latitude, longitude).current
            ?: throw WeatherUnavailableException()
        val temperature = current.temperature ?: throw WeatherUnavailableException()
        return WeatherInfo(
            description = WeatherCodes.describe(current.weatherCode),
            temperature = temperature
        )
    }

    /** Mengembalikan null kalau kota tidak ditemukan. */
    suspend fun byCity(cityName: String): WeatherInfo? {
        val place = ApiClient.geocoding.search(cityName).results?.firstOrNull() ?: return null
        val lat = place.latitude ?: return null
        val lon = place.longitude ?: return null
        val info = byCoordinates(lat, lon)
        return info.copy(placeName = place.name ?: cityName)
    }
}