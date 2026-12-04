package com.example.pinjamyuk.util

import android.content.Context
import com.example.pinjamyuk.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code

/** Menerjemahkan exception Firebase menjadi pesan yang mudah dipahami pengguna. */
object ErrorMessages {

    fun auth(context: Context, e: Exception?): String {
        val resId = when (e) {
            is FirebaseNetworkException -> R.string.err_network
            is FirebaseTooManyRequestsException -> R.string.err_too_many_requests
            is FirebaseAuthWeakPasswordException -> R.string.err_weak_password
            is FirebaseAuthUserCollisionException -> R.string.err_email_in_use
            is FirebaseAuthInvalidUserException -> R.string.err_wrong_credentials
            is FirebaseAuthInvalidCredentialsException ->
                if (e.errorCode == "ERROR_INVALID_EMAIL") {
                    R.string.err_invalid_email
                } else {
                    R.string.err_wrong_credentials
                }
            else -> R.string.err_generic
        }
        return context.getString(resId)
    }

    fun firestore(context: Context, e: Exception?): String {
        val resId = if (e is FirebaseFirestoreException) {
            when (e.code) {
                Code.PERMISSION_DENIED -> R.string.err_permission_denied
                Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> R.string.err_network
                Code.UNAUTHENTICATED -> R.string.err_session_expired
                else -> R.string.err_generic
            }
        } else {
            R.string.err_generic
        }
        return context.getString(resId)
    }
}
