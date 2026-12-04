package com.example.spinsnap

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

fun View.applySystemBarsPadding(applyTop: Boolean = true, applyBottom: Boolean = true) {
    val startLeft = paddingLeft
    val startTop = paddingTop
    val startRight = paddingRight
    val startBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        v.setPadding(
            startLeft + bars.left,
            startTop + if (applyTop) bars.top else 0,
            startRight + bars.right,
            startBottom + if (applyBottom) bars.bottom else 0
        )
        insets
    }
}