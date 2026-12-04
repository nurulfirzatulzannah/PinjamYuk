package com.example.pinjamyuk.util

import android.os.Handler
import android.os.Looper
import com.google.android.gms.tasks.Task
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Firestore menyimpan perubahan ke cache lokal lebih dulu dan baru dikonfirmasi server
 * ketika perangkat online. Jika perangkat offline, Task tidak selesai sampai online kembali.
 * Fungsi ini menunggu hasil sampai [timeoutMs]; setelah itu [onTimeout] dipanggil
 * (data tetap tersimpan lokal dan akan disinkronkan otomatis).
 * Semua callback dipanggil di main thread, dan hanya salah satunya yang dipanggil.
 */
fun <T> Task<T>.awaitOrTimeout(
    timeoutMs: Long = 8000L,
    onSuccess: () -> Unit,
    onFailure: (Exception) -> Unit,
    onTimeout: () -> Unit
) {
    val handler = Handler(Looper.getMainLooper())
    val finished = AtomicBoolean(false)
    val timeoutTask = Runnable {
        if (finished.compareAndSet(false, true)) onTimeout()
    }
    handler.postDelayed(timeoutTask, timeoutMs)
    addOnCompleteListener { task ->
        if (finished.compareAndSet(false, true)) {
            handler.removeCallbacks(timeoutTask)
            if (task.isSuccessful) {
                onSuccess()
            } else {
                onFailure(task.exception ?: Exception("Unknown error"))
            }
        }
    }
}
