package com.kiperku.app.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Menyimpan dan menerapkan pilihan tema. Bawaan: mengikuti pengaturan sistem. */
object ThemePreference {

    private const val KEY_NIGHT_MODE = "night_mode"

    fun applySaved(context: Context) {
        val mode = context.appPrefs().getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    /** Mengganti tema; Activity yang tampil otomatis dibuat ulang oleh AppCompat. */
    fun setDarkMode(context: Context, enabled: Boolean) {
        val mode = if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        context.appPrefs().edit().putInt(KEY_NIGHT_MODE, mode).apply()
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
