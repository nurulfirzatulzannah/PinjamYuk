package com.example.pinjamyuk

import com.example.pinjamyuk.model.Peminjaman
import com.example.pinjamyuk.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Test

class PeminjamanTest {

    private val day = 24L * 60L * 60L * 1000L
    private val today = 100L * day

    private fun item(status: String, kembali: Long) = Peminjaman(
        id = "x",
        namaBarang = "Buku",
        status = status,
        tanggalPinjam = today - 5 * day,
        tanggalKembali = kembali
    )

    @Test
    fun dipinjamMelewatiTenggatMenjadiTerlambat() {
        val p = item(Peminjaman.STATUS_DIPINJAM, today - day)
        assertEquals(Peminjaman.STATUS_TERLAMBAT, p.efektifStatus(today))
    }

    @Test
    fun dipinjamPadaHariTenggatBelumTerlambat() {
        val p = item(Peminjaman.STATUS_DIPINJAM, today)
        assertEquals(Peminjaman.STATUS_DIPINJAM, p.efektifStatus(today))
    }

    @Test
    fun dikembalikanTidakPernahTerlambat() {
        val p = item(Peminjaman.STATUS_DIKEMBALIKAN, today - 10 * day)
        assertEquals(Peminjaman.STATUS_DIKEMBALIKAN, p.efektifStatus(today))
    }

    @Test
    fun statistikMenghitungSetiapStatus() {
        val items = listOf(
            item(Peminjaman.STATUS_DIPINJAM, today + day),
            item(Peminjaman.STATUS_DIPINJAM, today - day),
            item(Peminjaman.STATUS_DIKEMBALIKAN, today - day),
            item(Peminjaman.STATUS_DIKEMBALIKAN, today)
        )
        val stats = Stats.from(items, today)
        assertEquals(4, stats.total)
        assertEquals(1, stats.dipinjam)
        assertEquals(2, stats.dikembalikan)
        assertEquals(1, stats.terlambat)
    }
}
