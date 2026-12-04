package com.example.pinjamyuk.util

import android.content.Context
import com.example.pinjamyuk.R
import com.google.firebase.auth.FirebaseAuth

object UserUtils {

    /** Nama tampilan: displayName, jika kosong diambil dari bagian depan email. */
    fun displayName(context: Context): String {
        val user = FirebaseAuth.getInstance().currentUser
        val name = user?.displayName?.trim().orEmpty()
        if (name.isNotEmpty()) return name
        val emailName = user?.email?.substringBefore('@')?.trim().orEmpty()
        return emailName.ifEmpty { context.getString(R.string.default_user_name) }
    }
}
