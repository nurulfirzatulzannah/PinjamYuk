package com.example.pinjamyuk.util

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.max

/**
 * Menambahkan padding sebesar status bar / navigation bar / keyboard agar konten
 * tidak tertutup (wajib untuk edge-to-edge pada target SDK 35 ke atas).
 */
fun View.applySystemBarInsets(top: Boolean = true, bottom: Boolean = true) {
    val startLeft = paddingLeft
    val startTop = paddingTop
    val startRight = paddingRight
    val startBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        view.setPadding(
            startLeft + bars.left,
            startTop + if (top) bars.top else 0,
            startRight + bars.right,
            startBottom + if (bottom) max(bars.bottom, ime.bottom) else 0
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}
