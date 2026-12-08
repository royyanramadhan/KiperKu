package com.kiperku.app.utils

import com.kiperku.app.R
import com.kiperku.app.data.model.TrainingCategory
import com.kiperku.app.data.model.TrainingRecord

/** Input mentah dari form latihan. */
data class TrainingFormInput(
    val title: String,
    val category: String,
    val date: String,
    val duration: String,
    val intensity: Int,
    val notes: String
)

/** Pesan error (null = valid). Teks ada di strings.xml. */
data class TrainingFormErrors(
    val title: UiText? = null,
    val category: UiText? = null,
    val date: UiText? = null,
    val duration: UiText? = null
) {
    val hasError: Boolean get() = title != null || category != null || date != null || duration != null
}

/** [record] hanya terisi jika tidak ada error. */
class TrainingValidation(val errors: TrainingFormErrors, val record: TrainingRecord?)

object TrainingValidator {

    const val MIN_DURATION = 1
    const val MAX_DURATION = 600

    fun validate(input: TrainingFormInput, existing: TrainingRecord?): TrainingValidation {
        val titleError = if (input.title.isBlank()) UiText.of(R.string.err_title_required) else null
        val categoryError =
            if (input.category !in TrainingCategory.ALL) UiText.of(R.string.err_category_required) else null
        val dateError = when {
            input.date.isBlank() -> UiText.of(R.string.err_date_required)
            !DateFormatter.isValid(input.date) -> UiText.of(R.string.err_date_format)
            else -> null
        }

        val durationText = input.duration.trim()
        val duration = durationText.toIntOrNull()
        val durationError = when {
            durationText.isEmpty() -> UiText.of(R.string.err_duration_required)
            duration == null -> UiText.of(R.string.err_duration_number)
            duration < MIN_DURATION || duration > MAX_DURATION -> UiText.of(R.string.err_duration_range)
            else -> null
        }

        val errors = TrainingFormErrors(titleError, categoryError, dateError, durationError)
        if (errors.hasError) return TrainingValidation(errors, null)

        val record = TrainingRecord(
            id = existing?.id.orEmpty(),
            title = input.title.trim(),
            category = input.category,
            date = input.date.trim(),
            durationMinutes = duration!!,
            intensity = input.intensity.coerceIn(1, 5),
            notes = input.notes.trim(),
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        return TrainingValidation(errors, record)
    }
}
