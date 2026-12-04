package com.example.pinjamyuk

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.pinjamyuk.databinding.ActivityRegisterBinding
import com.example.pinjamyuk.util.ErrorMessages
import com.example.pinjamyuk.util.applySystemBarInsets
import com.example.pinjamyuk.util.awaitOrTimeout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarInsets()

        binding.edtNama.doAfterTextChanged { binding.tilNama.error = null }
        binding.edtEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.edtPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.edtKonfirmasiPassword.doAfterTextChanged { binding.tilKonfirmasiPassword.error = null }

        binding.btnDaftar.setOnClickListener { attemptRegister() }
        binding.tvLogin.setOnClickListener { finish() }
    }

    private fun attemptRegister() {
        val nama = binding.edtNama.text.toString().trim()
        val email = binding.edtEmail.text.toString().trim()
        val password = binding.edtPassword.text.toString()
        val konfirmasi = binding.edtKonfirmasiPassword.text.toString()

        var valid = true
        if (nama.length < 2) {
            binding.tilNama.error = getString(R.string.err_name_required)
            valid = false
        }
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.err_email_required)
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.err_invalid_email)
            valid = false
        }
        if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.err_password_min)
            valid = false
        }
        if (konfirmasi.isEmpty()) {
            binding.tilKonfirmasiPassword.error = getString(R.string.err_confirm_required)
            valid = false
        } else if (password != konfirmasi) {
            binding.tilKonfirmasiPassword.error = getString(R.string.err_password_mismatch)
            valid = false
        }
        if (!valid) return

        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { task ->
            val user = if (task.isSuccessful) task.result?.user else null
            if (user != null) {
                saveProfile(user, nama, email)
            } else {
                setLoading(false)
                Toast.makeText(
                    this,
                    ErrorMessages.auth(this, task.exception),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /** Menyimpan nama ke profil Firebase Auth dan dokumen users/{uid} di Firestore. */
    private fun saveProfile(user: FirebaseUser, nama: String, email: String) {
        val request = UserProfileChangeRequest.Builder().setDisplayName(nama).build()
        user.updateProfile(request)

        val profile = mapOf(
            "uid" to user.uid,
            "nama" to nama,
            "email" to email,
            "createdAt" to System.currentTimeMillis()
        )
        FirebaseFirestore.getInstance().collection("users").document(user.uid)
            .set(profile)
            .awaitOrTimeout(
                timeoutMs = 6000L,
                onSuccess = { finishRegistration(nama, profileSaved = true) },
                onFailure = { finishRegistration(nama, profileSaved = false) },
                onTimeout = { finishRegistration(nama, profileSaved = true) }
            )
    }

    private fun finishRegistration(nama: String, profileSaved: Boolean) {
        val message = if (profileSaved) {
            getString(R.string.register_success, nama)
        } else {
            getString(R.string.register_profile_failed)
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnDaftar.isEnabled = !loading
    }
}