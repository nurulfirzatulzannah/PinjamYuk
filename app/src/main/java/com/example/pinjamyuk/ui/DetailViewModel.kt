package com.example.pinjamyuk.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pinjamyuk.data.PeminjamanRepository
import com.example.pinjamyuk.model.Peminjaman
import com.google.firebase.firestore.ListenerRegistration

data class DetailState(
    val loading: Boolean = true,
    val item: Peminjaman? = null,
    val notFound: Boolean = false,
    val error: Exception? = null
)

class DetailViewModel : ViewModel() {

    private val _state = MutableLiveData(DetailState())
    val state: LiveData<DetailState> = _state

    private var currentId: String? = null
    private var registration: ListenerRegistration? = null

    /** Mulai mendengarkan dokumen [id]. Aman dipanggil berulang untuk id yang sama. */
    fun start(id: String, force: Boolean = false) {
        if (!force && currentId == id) return
        registration?.remove()
        currentId = id
        _state.value = DetailState(loading = true)
        registration = PeminjamanRepository.listenOne(
            id = id,
            onData = { item ->
                _state.value = if (item == null) {
                    DetailState(loading = false, notFound = true)
                } else {
                    DetailState(loading = false, item = item)
                }
            },
            onError = { error ->
                _state.value = DetailState(loading = false, error = error)
            }
        )
    }

    override fun onCleared() {
        registration?.remove()
        registration = null
        super.onCleared()
    }
}
