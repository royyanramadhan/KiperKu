package com.kiperku.app

import android.app.Application
import com.kiperku.app.utils.ThemePreference

/** Dijalankan sekali saat proses aplikasi dimulai: menerapkan tema terang/gelap pilihan pengguna. */
class KiperKuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePreference.applySaved(this)
    }
}
