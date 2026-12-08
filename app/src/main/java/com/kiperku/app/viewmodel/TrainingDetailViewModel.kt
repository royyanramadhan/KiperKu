package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.R
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.data.repository.TrainingRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.OfflineQueuedException
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Halaman detail latihan: membaca realtime + hapus. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingDetailViewModel : ViewModel() {

    private val repository = TrainingRepository()
    private val trainingId = MutableStateFlow<String?>(null)

    /** Success(null) = dokumen tidak ditemukan / sudah dihapus. */
    val state: StateFlow<Resource<TrainingRecord?>> = trainingId
        .filterNotNull()
        .flatMapLatest { id ->
            repository.observeTraining(id)
                .map<TrainingRecord?, Resource<TrainingRecord?>> { Resource.Success(it) }
                .onStart { emit(Resource.Loading) }
                .catch { emit(Resource.Error(ErrorMapper.message(it))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Resource.Loading)

    private val _deleteState = MutableStateFlow<SaveState>(SaveState.Idle)
    val deleteState: StateFlow<SaveState> = _deleteState.asStateFlow()

    fun load(id: String) {
        if (trainingId.value != id) trainingId.value = id
    }

    fun delete() {
        val id = trainingId.value ?: return
        if (_deleteState.value is SaveState.Saving) return
        _deleteState.value = SaveState.Saving
        viewModelScope.launch {
            _deleteState.value = try {
                repository.deleteTraining(id)
                SaveState.Saved(UiText.of(R.string.training_deleted))
            } catch (e: OfflineQueuedException) {
                SaveState.Saved(OfflineQueuedException.MESSAGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SaveState.Error(ErrorMapper.message(e))
            }
        }
    }

    fun consumeError() {
        if (_deleteState.value is SaveState.Error) _deleteState.value = SaveState.Idle
    }
}
