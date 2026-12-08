package com.kiperku.app.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.R
import com.kiperku.app.data.model.GoalkeeperProfile
import com.kiperku.app.data.repository.AuthRepository
import com.kiperku.app.data.repository.ProfileRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.ImageUtils
import com.kiperku.app.utils.OfflineQueuedException
import com.kiperku.app.utils.Resource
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()
    private val authRepository = AuthRepository()
    private val reloadTrigger = MutableStateFlow(0)

    /** Profil realtime dari Firestore. Data null = profil belum diisi. */
    val profileState: StateFlow<Resource<GoalkeeperProfile?>> = reloadTrigger
        .flatMapLatest {
            profileRepository.observeProfile()
                .map<GoalkeeperProfile?, Resource<GoalkeeperProfile?>> { Resource.Success(it) }
                .onStart { emit(Resource.Loading) }
                .catch { emit(Resource.Error(ErrorMapper.message(it))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Resource.Loading)

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState.asStateFlow()

    /** Agar form hanya diisi otomatis sekali (tidak menimpa ketikan saat rotasi). */
    var formPopulated: Boolean = false

    /** null = belum ditentukan; true = sedang mengedit; false = mode lihat. Aman saat rotasi. */
    var isEditing: Boolean? = null

    val userEmail: String get() = authRepository.currentUser?.email.orEmpty()

    // ---------- Foto profil ----------

    private val _photo = MutableStateFlow("")
    /** Foto yang sedang ditampilkan/akan disimpan (Base64 JPEG). Kosong = tanpa foto. */
    val photo: StateFlow<String> = _photo.asStateFlow()

    private val _photoBusy = MutableStateFlow(false)
    val photoBusy: StateFlow<Boolean> = _photoBusy.asStateFlow()

    private val _photoMessages = Channel<Int>(Channel.BUFFERED)
    /** Pesan satu-kali (id string resource) terkait foto. */
    val photoMessages: Flow<Int> = _photoMessages.receiveAsFlow()

    fun initPhoto(encoded: String) {
        _photo.value = encoded
    }

    fun removePhoto() {
        _photo.value = ""
        sendPhotoMessage(R.string.photo_removed)
    }

    fun onPhotoPicked(resolver: ContentResolver, uri: Uri) {
        if (_photoBusy.value) return
        _photoBusy.value = true
        viewModelScope.launch {
            try {
                _photo.value = ImageUtils.encodeSquareJpegBase64(resolver, uri)
                sendPhotoMessage(R.string.photo_selected)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendPhotoMessage(R.string.photo_failed)
            } catch (e: OutOfMemoryError) {
                sendPhotoMessage(R.string.photo_failed)
            } finally {
                _photoBusy.value = false
            }
        }
    }

    private fun sendPhotoMessage(@StringRes res: Int) {
        _photoMessages.trySend(res)
    }

    // ---------- Aksi ----------

    fun retry() {
        reloadTrigger.value++
    }

    fun saveProfile(profile: GoalkeeperProfile) {
        if (_saveState.value is SaveState.Saving) return
        _saveState.value = SaveState.Saving
        viewModelScope.launch {
            _saveState.value = try {
                profileRepository.saveProfile(profile)
                SaveState.Saved(UiText.of(R.string.profile_saved))
            } catch (e: OfflineQueuedException) {
                SaveState.Saved(OfflineQueuedException.MESSAGE)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SaveState.Error(ErrorMapper.message(e))
            }
        }
    }

    fun consumeSaveState() {
        if (_saveState.value !is SaveState.Saving) _saveState.value = SaveState.Idle
    }

    fun logout() {
        authRepository.logout()
    }
}
