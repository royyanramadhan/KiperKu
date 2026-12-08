package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.kiperku.app.R
import com.kiperku.app.data.repository.AuthRepository
import com.kiperku.app.databinding.ActivityMainBinding
import com.kiperku.app.ui.auth.LoginActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Jaga-jaga bila sesi sudah tidak valid
        if (!AuthRepository().isLoggedIn) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> showFragment(TAG_HOME) { HomeFragment() }
                R.id.nav_training -> showFragment(TAG_TRAINING) { TrainingFragment() }
                R.id.nav_match -> showFragment(TAG_MATCH) { MatchFragment() }
                R.id.nav_profile -> showFragment(TAG_PROFILE) { ProfileFragment() }
                else -> return@setOnItemSelectedListener false
            }
            true
        }

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        }

        // Tombol back: dari tab lain kembali ke Beranda dulu, baru keluar dari aplikasi
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNav.selectedItemId != R.id.nav_home) {
                    binding.bottomNav.selectedItemId = R.id.nav_home
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    /** Dipakai fragment untuk berpindah tab (mis. tombol "Tambah Pertandingan" di Beranda). */
    fun openTab(menuId: Int) {
        binding.bottomNav.selectedItemId = menuId
    }

    /** Fragment di-hide/show (bukan replace) agar state tiap tab tetap terjaga. */
    private fun showFragment(tag: String, factory: () -> Fragment) {
        val fm = supportFragmentManager
        val transaction = fm.beginTransaction().setReorderingAllowed(true)
        fm.fragments.forEach { transaction.hide(it) }

        val existing = fm.findFragmentByTag(tag)
        if (existing == null) {
            transaction.add(R.id.fragmentContainer, factory(), tag)
        } else {
            transaction.show(existing)
        }
        transaction.commit()
    }

    private companion object {
        const val TAG_HOME = "tab_home"
        const val TAG_TRAINING = "tab_training"
        const val TAG_MATCH = "tab_match"
        const val TAG_PROFILE = "tab_profile"
    }
}
