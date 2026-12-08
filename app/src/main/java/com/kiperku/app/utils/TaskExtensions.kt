package com.kiperku.app.utils

import com.google.android.gms.tasks.Task
import com.kiperku.app.R
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Dilempar saat penulisan Firestore belum dikonfirmasi server (biasanya karena offline).
 * Firestore tetap menyimpan perubahan di cache lokal dan menyinkronkannya saat online.
 */
class OfflineQueuedException : Exception() {
    companion object {
        val MESSAGE: UiText = UiText.of(R.string.msg_offline_queued)
    }
}

/** await() dengan batas waktu agar UI tidak menggantung saat offline. */
suspend fun <T> Task<T>.awaitOrQueue(timeoutMillis: Long = 7_000L): T =
    try {
        withTimeout(timeoutMillis) { await() }
    } catch (e: TimeoutCancellationException) {
        throw OfflineQueuedException()
    }
