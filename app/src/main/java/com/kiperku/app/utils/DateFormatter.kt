package com.kiperku.app.utils

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Format tanggal YYYY-MM-DD (UTC agar konsisten dengan MaterialDatePicker). */
object DateFormatter {

    private const val PATTERN = "yyyy-MM-dd"
    private val REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

    private fun formatter() = SimpleDateFormat(PATTERN, Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }

    fun format(millis: Long): String = formatter().format(Date(millis))

    fun parse(text: String): Long? = try {
        formatter().parse(text.trim())?.time
    } catch (e: ParseException) {
        null
    }

    fun isValid(text: String): Boolean = REGEX.matches(text.trim()) && parse(text) != null
}
