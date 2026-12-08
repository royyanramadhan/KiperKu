package com.kiperku.app.utils

import android.util.Patterns
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord

/*
 * Semua validator mengembalikan UiText? (null = valid). Teks error ada di strings.xml.
 */

/** Validasi form Login / Register. */
object AuthValidator {

    fun email(value: String): UiText? = when {
        value.isBlank() -> UiText.of(R.string.auth_email_required)
        !Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches() -> UiText.of(R.string.auth_email_invalid)
        else -> null
    }

    fun loginPassword(value: String): UiText? =
        if (value.isEmpty()) UiText.of(R.string.auth_password_required) else null

    fun newPassword(value: String): UiText? = when {
        value.isEmpty() -> UiText.of(R.string.auth_password_required)
        value.length < 6 -> UiText.of(R.string.auth_password_short)
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): UiText? = when {
        confirm.isEmpty() -> UiText.of(R.string.auth_confirm_required)
        password != confirm -> UiText.of(R.string.auth_confirm_mismatch)
        else -> null
    }
}

/** Hasil validasi form profil. */
data class ProfileErrors(
    val name: UiText? = null,
    val height: UiText? = null,
    val weight: UiText? = null
) {
    val hasError: Boolean get() = name != null || height != null || weight != null
}

object ProfileValidator {

    const val MIN_HEIGHT = 50.0
    const val MAX_HEIGHT = 250.0
    const val MIN_WEIGHT = 20.0
    const val MAX_WEIGHT = 250.0

    /** Menerima koma atau titik sebagai pemisah desimal. */
    fun parseDecimal(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()

    fun validate(name: String, heightRaw: String, weightRaw: String): ProfileErrors =
        ProfileErrors(
            name = if (name.isBlank()) UiText.of(R.string.err_name_required) else null,
            height = measurement(heightRaw, R.string.label_height, MIN_HEIGHT, MAX_HEIGHT, R.string.unit_cm),
            weight = measurement(weightRaw, R.string.label_weight, MIN_WEIGHT, MAX_WEIGHT, R.string.unit_kg)
        )

    private fun measurement(raw: String, labelRes: Int, min: Double, max: Double, unitRes: Int): UiText? {
        val label = UiText.of(labelRes)
        if (raw.isBlank()) return UiText.of(R.string.err_field_required, label)
        val value = parseDecimal(raw) ?: return UiText.of(R.string.err_field_number, label)
        if (value <= 0.0) return UiText.of(R.string.err_field_positive, label)
        if (value < min || value > max) {
            return UiText.of(R.string.err_field_range, label, min.toInt(), max.toInt(), UiText.of(unitRes))
        }
        return null
    }
}

/** Input mentah (String) dari form pertandingan. */
data class MatchFormInput(
    val opponent: String,
    val tournament: String,
    val date: String,
    val teamScore: String,
    val opponentScore: String,
    val saves: String,
    val goalsConceded: String,
    val shotsOnTarget: String,
    val notes: String
)

data class MatchFormErrors(
    val opponent: UiText? = null,
    val tournament: UiText? = null,
    val date: UiText? = null,
    val teamScore: UiText? = null,
    val opponentScore: UiText? = null,
    val saves: UiText? = null,
    val goalsConceded: UiText? = null,
    val shotsOnTarget: UiText? = null
) {
    val hasError: Boolean
        get() = listOf(
            opponent, tournament, date, teamScore, opponentScore, saves, goalsConceded, shotsOnTarget
        ).any { it != null }
}

/** [record] hanya terisi jika tidak ada error. */
class MatchValidation(val errors: MatchFormErrors, val record: MatchRecord?)

object MatchValidator {

    /** Parse angka bulat >= 0; mengembalikan (nilai, error). */
    private fun parseCount(raw: String, labelRes: Int): Pair<Int?, UiText?> {
        val label = UiText.of(labelRes)
        val text = raw.trim()
        if (text.isEmpty()) return null to UiText.of(R.string.err_count_required, label)
        val value = text.toIntOrNull() ?: return null to UiText.of(R.string.err_count_number, label)
        if (value < 0) return null to UiText.of(R.string.err_count_negative, label)
        return value to null
    }

    fun validate(input: MatchFormInput, existing: MatchRecord?): MatchValidation {
        val opponentError = if (input.opponent.isBlank()) UiText.of(R.string.err_opponent_required) else null
        val tournamentError = if (input.tournament.isBlank()) UiText.of(R.string.err_tournament_required) else null
        val dateError = when {
            input.date.isBlank() -> UiText.of(R.string.err_date_required)
            !DateFormatter.isValid(input.date) -> UiText.of(R.string.err_date_format)
            else -> null
        }

        val (teamScore, teamScoreError) = parseCount(input.teamScore, R.string.label_team_score)
        val (opponentScore, opponentScoreError) = parseCount(input.opponentScore, R.string.label_opponent_score)
        val (saves, savesError) = parseCount(input.saves, R.string.label_saves)
        val (conceded, concededError) = parseCount(input.goalsConceded, R.string.label_conceded)
        val (shots, shotsParseError) = parseCount(input.shotsOnTarget, R.string.label_shots)

        // Aturan bisnis: saves + goalsConceded tidak boleh melebihi shotsOnTarget
        var shotsError = shotsParseError
        if (saves != null && conceded != null && shots != null) {
            val total = saves.toLong() + conceded.toLong()
            if (total > shots) {
                shotsError = UiText.of(R.string.err_shots_sum, saves, conceded, total, shots)
            }
        }

        val errors = MatchFormErrors(
            opponent = opponentError,
            tournament = tournamentError,
            date = dateError,
            teamScore = teamScoreError,
            opponentScore = opponentScoreError,
            saves = savesError,
            goalsConceded = concededError,
            shotsOnTarget = shotsError
        )
        if (errors.hasError) return MatchValidation(errors, null)

        val record = MatchRecord(
            id = existing?.id.orEmpty(),
            opponent = input.opponent.trim(),
            tournament = input.tournament.trim(),
            date = input.date.trim(),
            teamScore = teamScore!!,
            opponentScore = opponentScore!!,
            saves = saves!!,
            goalsConceded = conceded!!,
            shotsOnTarget = shots!!,
            notes = input.notes.trim(),
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        return MatchValidation(errors, record)
    }
}
