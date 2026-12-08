package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.kiperku.app.R
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.databinding.ActivityTrainingDetailBinding
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.SaveState
import com.kiperku.app.viewmodel.TrainingDetailViewModel
import kotlinx.coroutines.launch

/** Halaman detail latihan: info lengkap + catatan evaluasi, dengan aksi Edit dan Hapus. */
class TrainingDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrainingDetailBinding
    private val viewModel: TrainingDetailViewModel by viewModels()
    private var current: TrainingRecord? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getStringExtra(EXTRA_TRAINING_ID)
        if (id.isNullOrBlank()) {
            Toast.makeText(this, R.string.training_not_found, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        binding = ActivityTrainingDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        viewModel.load(id)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.infoDate.tvStatLabel.setText(R.string.detail_date_label)
        binding.infoDuration.tvStatLabel.setText(R.string.detail_duration_label)
        binding.infoIntensity.tvStatLabel.setText(R.string.detail_intensity_label)

        binding.btnEdit.setOnClickListener {
            current?.let {
                startActivity(
                    Intent(this, TrainingFormActivity::class.java)
                        .putExtra(TrainingFormActivity.EXTRA_TRAINING, it)
                )
            }
        }
        binding.btnDelete.setOnClickListener { current?.let(::confirmDelete) }

        repeatOnStarted {
            launch { viewModel.state.collect(::renderState) }
            launch { viewModel.deleteState.collect(::renderDelete) }
        }
    }

    private fun renderState(state: Resource<TrainingRecord?>) = with(binding) {
        progress.isVisible = state is Resource.Loading
        layoutError.isVisible = state is Resource.Error
        scrollContent.isVisible = state is Resource.Success && state.data != null
        if (state is Resource.Error) tvErrorMessage.text = state.message.asString(this@TrainingDetailActivity)

        if (state is Resource.Success) {
            val training = state.data
            current = training
            if (training == null) {
                // Dokumen hilang. Bila akibat hapus dari layar ini, pesan ditangani renderDelete().
                if (viewModel.deleteState.value is SaveState.Idle) {
                    Toast.makeText(this@TrainingDetailActivity, R.string.training_not_found, Toast.LENGTH_LONG).show()
                }
                finish()
            } else {
                bind(training)
            }
        }
    }

    private fun bind(training: TrainingRecord) = with(binding) {
        tvCategory.text = training.category
        tvTitle.text = training.title
        infoDate.tvStatValue.text = training.date
        infoDuration.tvStatValue.text = getString(R.string.training_duration_format, training.durationMinutes)
        infoIntensity.tvStatValue.text = getString(R.string.training_intensity_short, training.intensity)
        tvNotes.text = training.notes.ifBlank { getString(R.string.training_notes_empty) }
    }

    private fun confirmDelete(training: TrainingRecord) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.training_delete_title)
            .setMessage(getString(R.string.training_delete_message, training.title, training.date))
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_delete) { _, _ -> viewModel.delete() }
            .show()
    }

    private fun renderDelete(state: SaveState) {
        binding.btnDelete.isEnabled = state !is SaveState.Saving
        binding.btnEdit.isEnabled = state !is SaveState.Saving
        when (state) {
            is SaveState.Saved -> {
                Toast.makeText(this, state.message.asString(this), Toast.LENGTH_LONG).show()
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
        const val EXTRA_TRAINING_ID = "extra_training_id"
    }
}
