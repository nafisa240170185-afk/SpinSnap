package com.example.spinsnap

import android.content.Context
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

    fun weatherText(context: Context, weather: String?, temperature: Double?): String {
        val parts = listOfNotNull(
            weather?.takeIf { it.isNotBlank() },
            temperature?.let { context.getString(R.string.detail_temp, it.roundToInt()) }
        )
        return if (parts.isEmpty()) {
            context.getString(R.string.detail_weather_none)
        } else {
            parts.joinToString(" · ")
        }
    }

    fun musicText(context: Context, title: String?, artist: String?): String {
        val t = title?.takeIf { it.isNotBlank() }
            ?: return context.getString(R.string.detail_music_none)
        val a = artist?.takeIf { it.isNotBlank() }
        return if (a != null) context.getString(R.string.music_format, t, a) else t
    }
}