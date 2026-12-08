package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.data.repository.MatchRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.PerformanceCalculator
import com.kiperku.app.utils.PerformanceMetric
import com.kiperku.app.utils.TrendSummary
import com.kiperku.app.utils.UiText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

sealed interface PerformanceUiState {
    data object Loading : PerformanceUiState
    data class Error(val message: UiText) : PerformanceUiState
    data object Empty : PerformanceUiState
    data class Content(
        val metric: PerformanceMetric,
        /** Urut dari terlama ke terbaru. */
        val matches: List<MatchRecord>,
        val values: List<Float>,
        val trend: TrendSummary?
    ) : PerformanceUiState
}

/** Riwayat perkembangan performa antar-pertandingan. */
@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceViewModel : ViewModel() {

    private val repository = MatchRepository()
    private val reloadTrigger = MutableStateFlow(0)

    private val _metric = MutableStateFlow(PerformanceMetric.SAVE_PERCENTAGE)
    val metric: StateFlow<PerformanceMetric> = _metric

    private sealed interface Source {
        data object Loading : Source
        data class Error(val message: UiText) : Source
        data class Data(val matches: List<MatchRecord>) : Source
    }

    private val source = reloadTrigger
        .flatMapLatest {
            repository.observeMatches()
                .map<List<MatchRecord>, Source> { Source.Data(PerformanceCalculator.chronological(it)) }
                .onStart { emit(Source.Loading) }
                .catch { emit(Source.Error(ErrorMapper.message(it))) }
        }

    val uiState: StateFlow<PerformanceUiState> = combine(source, _metric) { src, metric ->
        when (src) {
            Source.Loading -> PerformanceUiState.Loading
            is Source.Error -> PerformanceUiState.Error(src.message)
            is Source.Data -> if (src.matches.isEmpty()) {
                PerformanceUiState.Empty
            } else {
                val values = PerformanceCalculator.series(src.matches, metric)
                PerformanceUiState.Content(metric, src.matches, values, PerformanceCalculator.trend(values))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerformanceUiState.Loading)

    fun selectMetric(metric: PerformanceMetric) {
        _metric.value = metric
    }

    fun retry() {
        reloadTrigger.value++
    }
}
