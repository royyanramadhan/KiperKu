package com.kiperku.app.utils

/** Status pemuatan data untuk UI: loading / sukses / error. */
sealed interface Resource<out T> {
    data object Loading : Resource<Nothing>
    data class Success<out T>(val data: T) : Resource<T>
    data class Error(val message: UiText) : Resource<Nothing>
}
