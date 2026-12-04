package com.example.pinjamyuk.ui

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pinjamyuk.model.Peminjaman

/** Menyimpan state form (tanggal, status, foto) agar tidak hilang saat layar diputar. */
class FormViewModel : ViewModel() {
    var initialized = false
    var docId: String? = null
    var createdAt = 0L
    var tanggalPinjam = 0L
    var tanggalKembali = 0L
    var status: String = Peminjaman.STATUS_DIPINJAM
    val foto = MutableLiveData("")
}
