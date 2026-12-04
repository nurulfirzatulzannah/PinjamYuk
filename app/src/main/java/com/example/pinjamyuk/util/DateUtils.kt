package com.example.pinjamyuk.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Semua tanggal disimpan sebagai 00:00 UTC agar tidak bergeser oleh zona waktu. */
object DateUtils {

    const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val locale: Locale = Locale.forLanguageTag("id-ID")

    fun format(millis: Long): String {
        if (millis <= 0L) return "-"
        val formatter = SimpleDateFormat("dd MMM yyyy", locale)
        formatter.timeZone = utc
        return formatter.format(Date(millis))
    }

    /** Hari ini (menurut kalender perangkat) sebagai 00:00 UTC. */
    fun todayUtc(): Long {
        val local = Calendar.getInstance()
        val result = Calendar.getInstance(utc)
        result.clear()
        result.set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH)
        )
        return result.timeInMillis
    }
}
