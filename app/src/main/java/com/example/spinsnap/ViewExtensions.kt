package com.example.spinsnap

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Memberi jarak otomatis supaya isi halaman tidak tertutup status bar,
 * navigation bar, maupun keyboard (khusus sisi bawah).
 */
fun View.applySystemBarsPadding(applyTop: Boolean = true, applyBottom: Boolean = true) {
    val startLeft = paddingLeft
    val startTop = paddingTop
    val startRight = paddingRight
    val startBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        val bottomInset = if (applyBottom) maxOf(bars.bottom, ime.bottom) else 0

        v.setPadding(
            startLeft + bars.left,
            startTop + if (applyTop) bars.top else 0,
            startRight + bars.right,
            startBottom + bottomInset
        )
        insets
    }
}