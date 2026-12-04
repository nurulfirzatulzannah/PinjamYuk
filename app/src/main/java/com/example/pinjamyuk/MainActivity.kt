package com.example.pinjamyuk

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.pinjamyuk.databinding.ActivityMainBinding
import com.example.pinjamyuk.ui.HomeFragment
import com.example.pinjamyuk.ui.ListFragment
import com.example.pinjamyuk.ui.PeminjamanViewModel
import com.example.pinjamyuk.ui.ProfileFragment
import com.example.pinjamyuk.util.applySystemBarInsets
import com.example.pinjamyuk.util.ThemeManager
import com.google.firebase.auth.FirebaseAuth

/**
 * Halaman utama dengan BottomNavigationView: Beranda, Daftar, dan Profil.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)

        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Bagian bawah ditangani oleh BottomNavigationView sendiri.
        binding.root.applySystemBarInsets(top = true, bottom = false)

        // Membuat ViewModel bersama lebih awal agar data mulai dimuat.
        ViewModelProvider(this)[PeminjamanViewModel::class.java]

        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }

        if (savedInstanceState == null) {
            showTab(R.id.nav_home)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNav.selectedItemId != R.id.nav_home) {
                    binding.bottomNav.selectedItemId = R.id.nav_home
                } else {
                    finish()
                }
            }
        })
    }

    /**
     * Dipanggil fragment untuk berpindah tab.
     */
    fun selectTab(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    private fun showTab(itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.nav_list -> ListFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> HomeFragment()
        }

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
