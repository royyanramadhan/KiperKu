package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.data.model.MatchStats
import com.kiperku.app.data.repository.MatchRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.MatchFilter
import com.kiperku.app.utils.OfflineQueuedException
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.StatsCalculator
import com.kiperku.app.utils.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Status daftar pertandingan di tab Pertandingan (sudah memperhitungkan pencarian/filter). */
sealed interface MatchListUi {
    data object Loading : MatchListUi
    data class Error(val message: UiText) : MatchListUi
    /** Belum ada data sama sekali. */
    data object Empty : MatchListUi
    /** Ada data, tetapi tidak ada yang cocok dengan pencarian/filter. */
    data object NoResults : MatchListUi
    data class Content(val matches: List<MatchRecord>) : MatchListUi
}

/** ViewModel bersama untuk Beranda dan Pertandingan (dibagi lewat activityViewModels). */
@OptIn(ExperimentalCoroutinesApi::class)
class MatchViewModel : ViewModel() {

    private val repository = MatchRepository()
    private val reloadTrigger = MutableStateFlow(0)

    /** Seluruh pertandingan realtime (tanpa filter), terbaru di atas. Dipakai Beranda & statistik. */
    val matchesState: StateFlow<Resource<List<MatchRecord>>> = reloadTrigger
        .flatMapLatest {
            repository.observeMatches()
                .map<List<MatchRecord>, Resource<List<MatchRecord>>> { list ->
                    Resource.Success(
                        list.sortedWith(
                            compareByDescending<MatchRecord> { it.date }.thenByDescending { it.createdAt }
                        )
                    )
                }
                .onStart { emit(Resource.Loading) }
                .catch { emit(Resource.Error(ErrorMapper.message(it))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Resource.Loading)

    /** Statistik otomatis dari SEMUA pertandingan (tidak terpengaruh filter). */
    val stats: StateFlow<MatchStats> = matchesState
        .map { state ->
            if (state is Resource.Success) StatsCalculator.calculate(state.data) else MatchStats.EMPTY
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchStats.EMPTY)

    val latestMatch: StateFlow<MatchRecord?> = matchesState
        .map { state ->
            if (state is Resource.Success) StatsCalculator.latestMatch(state.data) else null
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---------- Pencarian & filter (disimpan di ViewModel: aman saat rotasi & pindah tab) ----------

    private val _filter = MutableStateFlow(MatchFilter())
    val filter: StateFlow<MatchFilter> = _filter.asStateFlow()

    /** Daftar turnamen unik untuk pilihan filter. */
    val tournaments: StateFlow<List<String>> = matchesState
        .map { state ->
            if (state is Resource.Success) {
                state.data.map { it.tournament.trim() }.filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
                    .sortedBy { it.lowercase() }
            } else {
                emptyList()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val listUi: StateFlow<MatchListUi> = combine(matchesState, _filter) { state, filter ->
        when (state) {
            Resource.Loading -> MatchListUi.Loading
            is Resource.Error -> MatchListUi.Error(state.message)
            is Resource.Success -> when {
                state.data.isEmpty() -> MatchListUi.Empty
                else -> {
                    val visible = filter.filter(state.data)
                    if (visible.isEmpty()) MatchListUi.NoResults else MatchListUi.Content(visible)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MatchListUi.Loading)

    fun setQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun setTournament(tournament: String?) {
        _filter.value = _filter.value.copy(tournament = tournament)
    }

    fun setDateRange(startDate: String?, endDate: String?) {
        _filter.value = _filter.value.copy(startDate = startDate, endDate = endDate)
    }

    /** Reset kata kunci dan semua filter. */
    fun clearFilters() {
        _filter.value = MatchFilter()
    }

    /** Reset filter turnamen/tanggal saja (kata kunci tetap). */
    fun clearChipFilters() {
        _filter.value = _filter.value.copy(tournament = null, startDate = null, endDate = null)
    }

    // ---------- Aksi ----------

    private val _events = Channel<UiText>(Channel.BUFFERED)
    /** Pesan satu-kali (mis. hasil hapus) untuk ditampilkan sebagai Snackbar. */
    val events: Flow<UiText> = _events.receiveAsFlow()

    fun retry() {
        reloadTrigger.value++
    }

    fun deleteMatch(match: MatchRecord) {
        viewModelScope.launch {
            val message: UiText = try {
                repository.deleteMatch(match.id)
                UiText.of(R.string.match_deleted_named, match.opponent)
            } catch (e: OfflineQueuedException) {
                OfflineQueuedException.MESSAGE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UiText.of(R.string.err_delete_failed, ErrorMapper.message(e))
            }
            _events.send(message)
        }
    }
}
