package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.data.repository.TrainingRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Daftar latihan (tab Latihan), dibagi lewat activityViewModels. */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModel : ViewModel() {

    private val repository = TrainingRepository()
    private val reloadTrigger = MutableStateFlow(0)

    /** Latihan realtime, terbaru di atas. */
    val trainingsState: StateFlow<Resource<List<TrainingRecord>>> = reloadTrigger
        .flatMapLatest {
            repository.observeTrainings()
                .map<List<TrainingRecord>, Resource<List<TrainingRecord>>> { list ->
                    Resource.Success(
                        list.sortedWith(
                            compareByDescending<TrainingRecord> { it.date }.thenByDescending { it.createdAt }
                        )
                    )
                }
                .onStart { emit(Resource.Loading) }
                .catch { emit(Resource.Error(ErrorMapper.message(it))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Resource.Loading)

    fun retry() {
        reloadTrigger.value++
    }
}
