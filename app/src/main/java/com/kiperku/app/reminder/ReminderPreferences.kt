package com.kiperku.app.reminder

import android.content.Context
import com.kiperku.app.utils.appPrefs
import java.util.Locale

/** Menyimpan pengaturan pengingat latihan: aktif/tidak dan jam pengingat. */
object ReminderPreferences {

    private const val KEY_ENABLED = "reminder_enabled"
    private const val KEY_HOUR = "reminder_hour"
    private const val KEY_MINUTE = "reminder_minute"

    private const val DEFAULT_HOUR = 16
    private const val DEFAULT_MINUTE = 0

    fun isEnabled(context: Context): Boolean = context.appPrefs().getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.appPrefs().edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun hour(context: Context): Int = context.appPrefs().getInt(KEY_HOUR, DEFAULT_HOUR)

    fun minute(context: Context): Int = context.appPrefs().getInt(KEY_MINUTE, DEFAULT_MINUTE)

    fun setTime(context: Context, hour: Int, minute: Int) {
        context.appPrefs().edit().putInt(KEY_HOUR, hour).putInt(KEY_MINUTE, minute).apply()
    }

    /** Contoh: "16:00". */
    fun formattedTime(context: Context): String =
        String.format(Locale.getDefault(), "%02d:%02d", hour(context), minute(context))
}
