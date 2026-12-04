package com.example.pinjamyuk.model

import java.io.Serializable

/**
 * Data peminjaman barang. Disimpan di koleksi Firestore "peminjaman".
 * Tanggal disimpan sebagai milidetik UTC (00:00 UTC pada tanggal yang dipilih).
 */
data class Peminjaman(
    var id: String = "",
    var namaBarang: String = "",
    var namaPeminjam: String = "",
    var nomorTelepon: String = "",
    var tanggalPinjam: Long = 0L,
    var tanggalKembali: Long = 0L,
    var status: String = STATUS_DIPINJAM,
    var keterangan: String = "",
    /** Foto barang (JPEG terkompresi) dalam Base64, kosong jika tidak ada foto. */
    var fotoBase64: String = "",
    var userId: String = "",
    var createdAt: Long = 0L
) : Serializable {

    /**
     * Status yang ditampilkan ke pengguna. Barang yang masih berstatus "Dipinjam"
     * tetapi sudah melewati tanggal pengembalian otomatis dianggap "Terlambat".
     */
    fun efektifStatus(today: Long): String =
        if (status == STATUS_DIPINJAM && tanggalKembali in 1L until today) {
            STATUS_TERLAMBAT
        } else {
            status
        }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "namaBarang" to namaBarang,
        "namaPeminjam" to namaPeminjam,
        "nomorTelepon" to nomorTelepon,
        "tanggalPinjam" to tanggalPinjam,
        "tanggalKembali" to tanggalKembali,
        "status" to status,
        "keterangan" to keterangan,
        "fotoBase64" to fotoBase64,
        "userId" to userId,
        "createdAt" to createdAt
    )

    companion object {
        const val STATUS_DIPINJAM = "Dipinjam"
        const val STATUS_DIKEMBALIKAN = "Dikembalikan"
        const val STATUS_TERLAMBAT = "Terlambat"

        val ALL_STATUS = listOf(STATUS_DIPINJAM, STATUS_DIKEMBALIKAN, STATUS_TERLAMBAT)
    }
}
