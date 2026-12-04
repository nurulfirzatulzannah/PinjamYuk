package com.example.pinjamyuk.data

import com.example.pinjamyuk.model.Peminjaman
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * Satu-satunya pintu akses ke Cloud Firestore untuk data peminjaman.
 * Koleksi: peminjaman/{idPeminjaman}, setiap dokumen memiliki field userId.
 */
object PeminjamanRepository {

    private const val COLLECTION = "peminjaman"

    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private fun DocumentSnapshot.toPeminjaman(): Peminjaman? =
        toObject(Peminjaman::class.java)?.also { it.id = id }

    fun newId(): String = db.collection(COLLECTION).document().id

    /** Mendengarkan seluruh data milik [uid] secara realtime (terbaru lebih dulu). */
    fun listenAll(
        uid: String,
        onData: (items: List<Peminjaman>, fromCache: Boolean) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        db.collection(COLLECTION)
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents
                    ?.mapNotNull { it.toPeminjaman() }
                    ?.sortedWith(
                        compareByDescending<Peminjaman> { it.createdAt }
                            .thenByDescending { it.tanggalPinjam }
                    )
                    ?: emptyList()
                onData(items, snapshot?.metadata?.isFromCache ?: false)
            }

    /** Mendengarkan satu dokumen. [onData] menerima null jika dokumen tidak ada. */
    fun listenOne(
        id: String,
        onData: (Peminjaman?) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        db.collection(COLLECTION).document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }
                onData(if (snapshot != null && snapshot.exists()) snapshot.toPeminjaman() else null)
            }

    fun getOnce(id: String): Task<DocumentSnapshot> =
        db.collection(COLLECTION).document(id).get()

    fun parse(snapshot: DocumentSnapshot): Peminjaman? =
        if (snapshot.exists()) snapshot.toPeminjaman() else null

    fun save(item: Peminjaman): Task<Void> =
        db.collection(COLLECTION).document(item.id).set(item.toMap())

    fun updateStatus(id: String, status: String): Task<Void> =
        db.collection(COLLECTION).document(id).update("status", status)

    fun delete(id: String): Task<Void> =
        db.collection(COLLECTION).document(id).delete()
}
