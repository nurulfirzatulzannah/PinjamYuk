package com.example.pinjamyuk.util

import android.content.res.ColorStateList
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.pinjamyuk.R
import com.example.pinjamyuk.model.Peminjaman

/** Memberi warna badge sesuai status peminjaman. */
object StatusUi {

    fun apply(view: TextView, status: String) {
        val (background, foreground) = when (status) {
            Peminjaman.STATUS_DIKEMBALIKAN ->
                R.color.badge_returned_bg to R.color.badge_returned_text
            Peminjaman.STATUS_TERLAMBAT ->
                R.color.badge_late_bg to R.color.badge_late_text
            else ->
                R.color.badge_borrowed_bg to R.color.badge_borrowed_text
        }
        val context = view.context
        view.text = status
        view.setTextColor(ContextCompat.getColor(context, foreground))
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, background))
    }
}
