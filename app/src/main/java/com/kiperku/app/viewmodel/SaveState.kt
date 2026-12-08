package com.kiperku.app.viewmodel

import com.kiperku.app.utils.UiText

/** Status operasi simpan/hapus. Pesan berupa [UiText] (teks dari strings.xml). */
sealed interface SaveState {
    data object Idle : SaveState
    data object Saving : SaveState
    data class Saved(val message: UiText) : SaveState
    data class Error(val message: UiText) : SaveState
}
