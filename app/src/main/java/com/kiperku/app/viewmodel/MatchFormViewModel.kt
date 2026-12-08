package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.data.repository.MatchRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.OfflineQueuedException
import com.kiperku.app.utils.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** ViewModel untuk form tambah/edit pertandingan. */
class MatchFormViewModel : ViewModel() {

    private val repository = MatchRepository()

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    fun save(record: MatchRecord) {
        if (_saveState.value is SaveState.Saving) return
        _saveState.value = SaveState.Saving
        val isEdit = record.id.isNotBlank()
        viewModelScope.launch {
            _saveState.value = try {
                repository.saveMatch(record)
                SaveState.Saved(
                    UiText.of(if (isEdit) R.string.match_saved_edit else R.string.match_saved_add)
                )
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
        if (_saveState.value is SaveState.Error) _saveState.value = SaveState.Idle
    }
}
