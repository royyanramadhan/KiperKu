package com.kiperku.app.utils

import android.content.Context
import androidx.annotation.StringRes

/**
 * Teks untuk UI yang dibawa dari ViewModel/validator TANPA memegang Context.
 * Teks aslinya selalu berasal dari strings.xml; baru diubah menjadi String di layer UI
 * lewat [asString]. Argumen boleh berupa [UiText] lain (nested).
 */
sealed interface UiText {

    /** Teks mentah dari luar aplikasi (mis. pesan bawaan library). */
    data class Plain(val value: String) : UiText

    /** Teks dari strings.xml, dengan argumen format opsional. */
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText

    fun asString(context: Context): String = when (this) {
        is Plain -> value
        is Res -> if (args.isEmpty()) {
            context.getString(id)
        } else {
            context.getString(id, *args.map { if (it is UiText) it.asString(context) else it }.toTypedArray())
        }
    }

    companion object {
        fun of(@StringRes id: Int, vararg args: Any): UiText = Res(id, args.toList())
    }
}
