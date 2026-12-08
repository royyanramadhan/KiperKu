package com.kiperku.app.utils

import android.content.Context
import android.content.SharedPreferences

/** Pengaturan ringan perangkat (tema, pengingat). Data pengguna (profil, pertandingan) ada di Firestore. */
fun Context.appPrefs(): SharedPreferences =
    applicationContext.getSharedPreferences("kiperku_prefs", Context.MODE_PRIVATE)
