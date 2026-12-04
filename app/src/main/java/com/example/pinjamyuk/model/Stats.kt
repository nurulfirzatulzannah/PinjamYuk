package com.example.pinjamyuk.model

/** Ringkasan jumlah peminjaman untuk dashboard beranda. */
data class Stats(
    val total: Int,
    val dipinjam: Int,
    val dikembalikan: Int,
    val terlambat: Int
) {
    companion object {
        fun from(items: List<Peminjaman>, today: Long): Stats {
            var dipinjam = 0
            var dikembalikan = 0
            var terlambat = 0
            for (item in items) {
                when (item.efektifStatus(today)) {
                    Peminjaman.STATUS_DIKEMBALIKAN -> dikembalikan++
                    Peminjaman.STATUS_TERLAMBAT -> terlambat++
                    else -> dipinjam++
                }
            }
            return Stats(items.size, dipinjam, dikembalikan, terlambat)
        }
    }
}
