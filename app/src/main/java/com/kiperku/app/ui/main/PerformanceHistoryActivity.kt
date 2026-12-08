package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.kiperku.app.R
import com.kiperku.app.databinding.ActivityPerformanceHistoryBinding
import com.kiperku.app.utils.PerformanceMetric
import com.kiperku.app.utils.StatsCalculator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.PerformanceUiState
import com.kiperku.app.viewmodel.PerformanceViewModel
import java.util.Locale

/** Riwayat perkembangan performa kiper antar-pertandingan: grafik tren + rincian per pertandingan. */
class PerformanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPerformanceHistoryBinding
    private val viewModel: PerformanceViewModel by viewModels()

    private val adapter = HistoryAdapter(onClick = { match ->
        startActivity(
            Intent(this, MatchDetailActivity::class.java).putExtra(MatchDetailActivity.EXTRA_MATCH_ID, match.id)
        )
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPerformanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        binding.rvHistory.adapter = adapter
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        // Pilihan metrik berasal dari ViewModel (tetap saat rotasi)
        binding.chipGroupMetric.check(chipIdFor(viewModel.metric.value))
        binding.chipGroupMetric.setOnCheckedStateChangeListener { _, checkedIds ->
            val metric = when (checkedIds.firstOrNull()) {
                R.id.chipSaves -> PerformanceMetric.SAVES
                R.id.chipConceded -> PerformanceMetric.CONCEDED
                R.id.chipCleanSheets -> PerformanceMetric.CLEAN_SHEETS
                R.id.chipSavePct -> PerformanceMetric.SAVE_PERCENTAGE
                else -> return@setOnCheckedStateChangeListener
            }
            viewModel.selectMetric(metric)
        }

        repeatOnStarted {
            viewModel.uiState.collect(::render)
        }
    }

    private fun chipIdFor(metric: PerformanceMetric): Int = when (metric) {
        PerformanceMetric.SAVE_PERCENTAGE -> R.id.chipSavePct
        PerformanceMetric.SAVES -> R.id.chipSaves
        PerformanceMetric.CONCEDED -> R.id.chipConceded
        PerformanceMetric.CLEAN_SHEETS -> R.id.chipCleanSheets
    }

    private fun metricName(metric: PerformanceMetric): String = getString(
        when (metric) {
            PerformanceMetric.SAVE_PERCENTAGE -> R.string.metric_save_pct
            PerformanceMetric.SAVES -> R.string.metric_saves
            PerformanceMetric.CONCEDED -> R.string.metric_conceded
            PerformanceMetric.CLEAN_SHEETS -> R.string.metric_clean_sheets
        }
    )

    private fun render(state: PerformanceUiState) = with(binding) {
        progress.isVisible = state is PerformanceUiState.Loading
        scrollContent.isVisible = state is PerformanceUiState.Content
        layoutMessage.isVisible = state is PerformanceUiState.Error || state is PerformanceUiState.Empty
        btnRetry.isVisible = state is PerformanceUiState.Error

        when (state) {
            is PerformanceUiState.Error -> tvMessage.text = state.message.asString(this@PerformanceHistoryActivity)
            PerformanceUiState.Empty -> tvMessage.setText(R.string.history_empty)
            is PerformanceUiState.Content -> renderContent(state)
            PerformanceUiState.Loading -> Unit
        }
    }

    private fun renderContent(state: PerformanceUiState.Content) = with(binding) {
        val isPercent = state.metric == PerformanceMetric.SAVE_PERCENTAGE
        val format: (Float) -> String = { value ->
            if (isPercent) StatsCalculator.formatPercent(value.toDouble())
            else if (state.metric == PerformanceMetric.CLEAN_SHEETS) value.toInt().toString()
            else String.format(Locale.getDefault(), "%.1f", value)
        }

        trendChart.setData(state.values, state.matches.map { it.date }, format)
        trendChart.contentDescription =
            getString(R.string.chart_content_desc, metricName(state.metric), state.matches.size)

        // Ringkasan tren
        val trend = state.trend
        if (state.metric == PerformanceMetric.CLEAN_SHEETS) {
            tvTrendSummary.text = getString(
                R.string.history_summary_clean,
                state.values.lastOrNull()?.toInt() ?: 0,
                state.matches.size
            )
            tvTrendPrevious.isVisible = false
        } else if (trend != null) {
            tvTrendSummary.text = getString(
                R.string.history_summary_recent,
                trend.windowSize,
                format(trend.recentAverage)
            )
            tvTrendPrevious.isVisible = true
            tvTrendPrevious.text = trend.previousAverage?.let {
                getString(R.string.history_summary_previous, format(it))
            } ?: getString(R.string.history_summary_no_compare)
        }

        // Daftar rincian: terbaru di atas
        adapter.submitList(state.matches.asReversed())
    }
}
