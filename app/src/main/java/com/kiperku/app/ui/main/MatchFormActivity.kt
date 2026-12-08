package com.kiperku.app.ui.main

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import androidx.core.view.isVisible
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.databinding.ActivityMatchFormBinding
import com.kiperku.app.utils.DateFormatter
import com.kiperku.app.utils.MatchFormErrors
import com.kiperku.app.utils.MatchFormInput
import com.kiperku.app.utils.MatchValidator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.MatchFormViewModel
import com.kiperku.app.viewmodel.SaveState

/** Form tambah/edit pertandingan. Edit bila ada [EXTRA_MATCH] pada Intent. */
class MatchFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMatchFormBinding
    private val viewModel: MatchFormViewModel by viewModels()
    private var editing: MatchRecord? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMatchFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editing = IntentCompat.getParcelableExtra(intent, EXTRA_MATCH, MatchRecord::class.java)

        binding.toolbar.setTitle(if (editing == null) R.string.form_title_add else R.string.form_title_edit)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSaveMatch.setText(if (editing == null) R.string.btn_save else R.string.btn_save_changes)

        // Isi form hanya saat pertama dibuka; saat rotasi, isi field dipulihkan otomatis oleh sistem
        if (savedInstanceState == null) {
            editing?.let(::prefill)
        }

        binding.etDate.setOnClickListener { showDatePicker() }
        binding.btnSaveMatch.setOnClickListener { submit() }

        repeatOnStarted {
            viewModel.saveState.collect(::render)
        }
    }

    private fun prefill(match: MatchRecord) = with(binding) {
        etOpponent.setText(match.opponent)
        etTournament.setText(match.tournament)
        etDate.setText(match.date)
        etTeamScore.setText(match.teamScore.toString())
        etOpponentScore.setText(match.opponentScore.toString())
        etSaves.setText(match.saves.toString())
        etGoalsConceded.setText(match.goalsConceded.toString())
        etShots.setText(match.shotsOnTarget.toString())
        etNotes.setText(match.notes)
    }

    private fun showDatePicker() {
        val current = DateFormatter.parse(binding.etDate.text?.toString().orEmpty())
            ?: MaterialDatePicker.todayInUtcMilliseconds()

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.date_picker_title)
            .setSelection(current)
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            binding.etDate.setText(DateFormatter.format(millis))
            binding.tilDate.error = null
        }
        picker.show(supportFragmentManager, "date_picker")
    }

    private fun submit() {
        val input = MatchFormInput(
            opponent = binding.etOpponent.text?.toString().orEmpty(),
            tournament = binding.etTournament.text?.toString().orEmpty(),
            date = binding.etDate.text?.toString().orEmpty(),
            teamScore = binding.etTeamScore.text?.toString().orEmpty(),
            opponentScore = binding.etOpponentScore.text?.toString().orEmpty(),
            saves = binding.etSaves.text?.toString().orEmpty(),
            goalsConceded = binding.etGoalsConceded.text?.toString().orEmpty(),
            shotsOnTarget = binding.etShots.text?.toString().orEmpty(),
            notes = binding.etNotes.text?.toString().orEmpty()
        )

        val validation = MatchValidator.validate(input, editing)
        showErrors(validation.errors)

        val record = validation.record ?: return
        viewModel.save(record)
    }

    private fun showErrors(errors: MatchFormErrors) = with(binding) {
        tilOpponent.error = errors.opponent?.asString(this@MatchFormActivity)
        tilTournament.error = errors.tournament?.asString(this@MatchFormActivity)
        tilDate.error = errors.date?.asString(this@MatchFormActivity)
        tilTeamScore.error = errors.teamScore?.asString(this@MatchFormActivity)
        tilOpponentScore.error = errors.opponentScore?.asString(this@MatchFormActivity)
        tilSaves.error = errors.saves?.asString(this@MatchFormActivity)
        tilGoalsConceded.error = errors.goalsConceded?.asString(this@MatchFormActivity)
        tilShots.error = errors.shotsOnTarget?.asString(this@MatchFormActivity)
    }

    private fun render(state: SaveState) {
        val saving = state is SaveState.Saving
        binding.progressSave.isVisible = saving
        binding.btnSaveMatch.isEnabled = !saving

        when (state) {
            is SaveState.Saved -> {
                Toast.makeText(this, state.message.asString(this), Toast.LENGTH_LONG).show()
                setResult(Activity.RESULT_OK)
                finish()
            }
            is SaveState.Error -> {
                Snackbar.make(binding.root, state.message.asString(this), Snackbar.LENGTH_LONG).show()
                viewModel.consumeError()
            }
            else -> Unit
        }
    }

    companion object {
        const val EXTRA_MATCH = "extra_match"
    }
}
