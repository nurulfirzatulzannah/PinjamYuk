package com.example.pinjamyuk.ui

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pinjamyuk.data.PeminjamanRepository
import com.example.pinjamyuk.model.Peminjaman
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration

/** Kondisi layar yang memakai data peminjaman: memuat, error, atau data. */
data class UiState(
    val loading: Boolean = true,
    val error: Exception? = null,
    val items: List<Peminjaman> = emptyList()
)

/**
 * ViewModel yang dibagikan oleh Beranda dan Daftar. Data dimuat realtime dari Firestore dan
 * tetap ada saat layar diputar. Pencarian dan filter disimpan di sini agar tidak hilang.
 */
class PeminjamanViewModel : ViewModel() {

    private val _state = MutableLiveData(UiState())
    val state: LiveData<UiState> = _state

    var query: String = ""
    var filter: String? = null

    private var registration: ListenerRegistration? = null
    private val handler = Handler(Looper.getMainLooper())
    private var serverDataReceived = false

    private val settleLoading = Runnable {
        val current = _state.value ?: UiState()
        if (current.loading) _state.value = current.copy(loading = false)
    }

    init {
        start()
    }

    fun start() {
        registration?.remove()
        registration = null
        serverDataReceived = false
        handler.removeCallbacks(settleLoading)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            _state.value = UiState(loading = false, error = IllegalStateException("Belum login"))
            return
        }

        _state.value = UiState(loading = true)
        // Jika data server belum datang (mis. offline), berhenti menampilkan loading setelah 4 detik.
        handler.postDelayed(settleLoading, 4000L)

        registration = PeminjamanRepository.listenAll(
            uid = uid,
            onData = { items, fromCache ->
                if (!fromCache) serverDataReceived = true
                if (items.isEmpty() && fromCache && !serverDataReceived) {
                    // Cache kosong sementara; tunggu data server agar tidak berkedip "kosong".
                    _state.value = (_state.value ?: UiState()).copy(items = items, error = null)
                } else {
                    handler.removeCallbacks(settleLoading)
                    _state.value = UiState(loading = false, error = null, items = items)
                }
            },
            onError = { error ->
                handler.removeCallbacks(settleLoading)
                _state.value = UiState(loading = false, error = error, items = emptyList())
            }
        )
    }

    override fun onCleared() {
        registration?.remove()
        registration = null
        handler.removeCallbacksAndMessages(null)
        super.onCleared()
    }
}
