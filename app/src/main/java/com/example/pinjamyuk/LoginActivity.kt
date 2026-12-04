package com.example.pinjamyuk

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.example.pinjamyuk.databinding.ActivityLoginBinding
import com.example.pinjamyuk.util.ErrorMessages
import com.example.pinjamyuk.util.ThemeManager
import com.example.pinjamyuk.util.applySystemBarInsets
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)

        // Sesi login tersimpan oleh Firebase: langsung masuk jika sudah login.
        if (auth.currentUser != null) {
            goToMain()
            return
        }

        enableEdgeToEdge()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarInsets()

        binding.edtEmail.doAfterTextChanged {
            binding.tilEmail.error = null
        }

        binding.edtPassword.doAfterTextChanged {
            binding.tilPassword.error = null
        }

        binding.edtPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.btnLogin.setOnClickListener {
            attemptLogin()
        }

        binding.tvDaftar.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun attemptLogin() {
        val email = binding.edtEmail.text.toString().trim()
        val password = binding.edtPassword.text.toString()

        var valid = true

        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.err_email_required)
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.err_invalid_email)
            valid = false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.err_password_required)
            valid = false
        }

        if (!valid) return

        setLoading(true)

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    goToMain()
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

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility =
            if (loading) View.VISIBLE else View.GONE

        binding.btnLogin.isEnabled = !loading
        binding.tilEmail.isEnabled = !loading
        binding.tilPassword.isEnabled = !loading
    }

    private fun goToMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                )
        )
        finish()
    }
}
