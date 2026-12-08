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
import com.kiperku.app.data.model.TrainingCategory
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.databinding.ActivityTrainingFormBinding
import com.kiperku.app.utils.DateFormatter
import com.kiperku.app.utils.NoFilterArrayAdapter
import com.kiperku.app.utils.TrainingFormErrors
import com.kiperku.app.utils.TrainingFormInput
import com.kiperku.app.utils.TrainingValidator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.SaveState
import com.kiperku.app.viewmodel.TrainingFormViewModel

/** Form tambah/edit latihan. Mode edit bila ada [EXTRA_TRAINING] pada Intent. */
class TrainingFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrainingFormBinding
    private val viewModel: TrainingFormViewModel by viewModels()
    private var editing: TrainingRecord? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrainingFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editing = IntentCompat.getParcelableExtra(intent, EXTRA_TRAINING, TrainingRecord::class.java)

        binding.toolbar.setTitle(
            if (editing == null) R.string.training_form_title_add else R.string.training_form_title_edit
        )
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSaveTraining.setText(if (editing == null) R.string.btn_save else R.string.btn_save_changes)

        binding.actCategory.setAdapter(NoFilterArrayAdapter(this, TrainingCategory.ALL))
        binding.sliderIntensity.addOnChangeListener { _, value, _ -> showIntensity(value.toInt()) }
        showIntensity(binding.sliderIntensity.value.toInt())

        // Isi form hanya saat pertama dibuka; saat rotasi, isi field dipulihkan oleh sistem
        if (savedInstanceState == null) {
            editing?.let(::prefill)
        }

        binding.etDate.setOnClickListener { showDatePicker() }
        binding.btnSaveTraining.setOnClickListener { submit() }

        repeatOnStarted {
            viewModel.saveState.collect(::render)
        }
    }

    private fun prefill(training: TrainingRecord) = with(binding) {
        etTitle.setText(training.title)
        actCategory.setText(training.category, false)
        etDate.setText(training.date)
        etDuration.setText(training.durationMinutes.toString())
        sliderIntensity.value = training.intensity.toFloat()
        etNotes.setText(training.notes)
    }

    private fun showIntensity(value: Int) {
        binding.tvIntensityValue.text = getString(R.string.training_intensity_value, value)
    }

    private fun showDatePicker() {
        val current = DateFormatter.parse(binding.etDate.text?.toString().orEmpty())
            ?: MaterialDatePicker.todayInUtcMilliseconds()

        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.training_date_picker_title)
            .setSelection(current)
            .build()
        picker.addOnPositiveButtonClickListener { millis ->
            binding.etDate.setText(DateFormatter.format(millis))
            binding.tilDate.error = null
        }
        picker.show(supportFragmentManager, "date_picker")
    }

    private fun submit() {
        val input = TrainingFormInput(
            title = binding.etTitle.text?.toString().orEmpty(),
            category = binding.actCategory.text?.toString().orEmpty(),
            date = binding.etDate.text?.toString().orEmpty(),
            duration = binding.etDuration.text?.toString().orEmpty(),
            intensity = binding.sliderIntensity.value.toInt(),
            notes = binding.etNotes.text?.toString().orEmpty()
        )

        val validation = TrainingValidator.validate(input, editing)
        showErrors(validation.errors)

        val record = validation.record ?: return
        viewModel.save(record)
    }

    private fun showErrors(errors: TrainingFormErrors) = with(binding) {
        tilTitle.error = errors.title?.asString(this@TrainingFormActivity)
        tilCategory.error = errors.category?.asString(this@TrainingFormActivity)
        tilDate.error = errors.date?.asString(this@TrainingFormActivity)
        tilDuration.error = errors.duration?.asString(this@TrainingFormActivity)
    }

    private fun render(state: SaveState) {
        val saving = state is SaveState.Saving
        binding.progressSave.isVisible = saving
        binding.btnSaveTraining.isEnabled = !saving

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
        const val EXTRA_TRAINING = "extra_training"
    }
}
