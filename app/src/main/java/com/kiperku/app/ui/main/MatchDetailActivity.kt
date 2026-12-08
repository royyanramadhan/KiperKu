package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.databinding.ActivityMatchDetailBinding
import com.kiperku.app.utils.PerformanceCalculator
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.StatsCalculator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.utils.resultColorRes
import com.kiperku.app.utils.resultLabelRes
import com.kiperku.app.viewmodel.MatchDetailViewModel
import com.kiperku.app.viewmodel.SaveState
import kotlinx.coroutines.launch

/** Halaman detail pertandingan: rincian statistik + catatan, dengan aksi Edit, Hapus, dan Riwayat. */
class MatchDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMatchDetailBinding
    private val viewModel: MatchDetailViewModel by viewModels()
    private var current: MatchRecord? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getStringExtra(EXTRA_MATCH_ID)
        if (id.isNullOrBlank()) {
            Toast.makeText(this, R.string.match_not_found, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        binding = ActivityMatchDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        viewModel.load(id)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.statSaves.tvStatLabel.setText(R.string.detail_saves)
        binding.statConceded.tvStatLabel.setText(R.string.detail_conceded)
        binding.statShots.tvStatLabel.setText(R.string.detail_shots)
        binding.statSavePct.tvStatLabel.setText(R.string.detail_save_pct)
        binding.statCleanSheet.tvStatLabel.setText(R.string.detail_clean_sheet)

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, PerformanceHistoryActivity::class.java))
        }
        binding.btnEdit.setOnClickListener {
            current?.let {
                startActivity(
                    Intent(this, MatchFormActivity::class.java).putExtra(MatchFormActivity.EXTRA_MATCH, it)
                )
            }
        }
        binding.btnDelete.setOnClickListener { current?.let(::confirmDelete) }

        repeatOnStarted {
            launch { viewModel.state.collect(::renderState) }
            launch { viewModel.deleteState.collect(::renderDelete) }
        }
    }

    private fun renderState(state: Resource<MatchRecord?>) = with(binding) {
        progress.isVisible = state is Resource.Loading
        layoutError.isVisible = state is Resource.Error
        scrollContent.isVisible = state is Resource.Success && state.data != null
        if (state is Resource.Error) tvErrorMessage.text = state.message.asString(this@MatchDetailActivity)

        if (state is Resource.Success) {
            val match = state.data
            current = match
            if (match == null) {
                if (viewModel.deleteState.value is SaveState.Idle) {
                    Toast.makeText(this@MatchDetailActivity, R.string.match_not_found, Toast.LENGTH_LONG).show()
                }
                finish()
            } else {
                bind(match)
            }
        }
    }

    private fun bind(match: MatchRecord) = with(binding) {
        tvOpponent.text = getString(R.string.match_vs, match.opponent)
        tvTournament.text = match.tournament
        tvDate.text = match.date
        tvScore.text = getString(R.string.match_score, match.teamScore, match.opponentScore)
        tvResult.setText(match.resultLabelRes())
        tvResult.setTextColor(ContextCompat.getColor(this@MatchDetailActivity, match.resultColorRes()))

        statSaves.tvStatValue.text = match.saves.toString()
        statConceded.tvStatValue.text = match.goalsConceded.toString()
        statShots.tvStatValue.text = match.shotsOnTarget.toString()
        statSavePct.tvStatValue.text = StatsCalculator.formatPercent(PerformanceCalculator.savePercentage(match))
        statCleanSheet.tvStatValue.setText(if (match.opponentScore == 0) R.string.answer_yes else R.string.answer_no)

        tvNotes.text = match.notes.ifBlank { getString(R.string.match_notes_empty) }
    }

    private fun confirmDelete(match: MatchRecord) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.match_delete_dialog_message, match.opponent, match.date))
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
        const val EXTRA_MATCH_ID = "extra_match_id"
    }
}
