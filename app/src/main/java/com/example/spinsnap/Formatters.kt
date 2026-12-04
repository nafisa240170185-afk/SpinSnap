package com.example.spinsnap

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {

    private val localeId: Locale = Locale.forLanguageTag("id-ID")

    fun date(millis: Long): String {
        return SimpleDateFormat("d MMMM yyyy", localeId).format(Date(millis))
    }

    // Teks utama kartu: hasil spin kalau ada, kalau tidak judul
    fun primaryLabel(m: Moment): String {
        return m.spinResult?.takeIf { it.isNotBlank() } ?: m.title
    }

    fun weatherText(weather: String?, temperature: Double?): String {
        val parts = listOfNotNull(
            weather?.takeIf { it.isNotBlank() },
            temperature?.let { "${it.roundToInt()}°C" }
        )
        return if (parts.isEmpty()) "Belum ada info cuaca" else parts.joinToString(" · ")
    }

    fun weatherText(m: Moment): String = weatherText(m.weather, m.temperature)

    fun musicText(title: String?, artist: String?): String {
        val t = title?.takeIf { it.isNotBlank() } ?: return "Belum ada musik"
        val a = artist?.takeIf { it.isNotBlank() }
        return if (a != null) "$t — $a" else t
    }

    fun musicText(m: Moment): String = musicText(m.music, m.artist)
}