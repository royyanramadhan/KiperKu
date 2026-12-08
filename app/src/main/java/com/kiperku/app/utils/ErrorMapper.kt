package com.kiperku.app.utils

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.kiperku.app.R

/** Mengubah exception Firebase menjadi pesan yang ramah pengguna (teks dari strings.xml). */
object ErrorMapper {

    fun message(t: Throwable): UiText = when (t) {
        is SessionExpiredException -> UiText.of(R.string.err_session_expired)
        is FirebaseNetworkException -> UiText.of(R.string.err_network)
        // WeakPassword adalah turunan InvalidCredentials, jadi harus dicek lebih dulu
        is FirebaseAuthWeakPasswordException -> UiText.of(R.string.err_weak_password)
        is FirebaseAuthInvalidUserException -> UiText.of(R.string.err_user_not_found)
        is FirebaseAuthInvalidCredentialsException -> UiText.of(R.string.err_invalid_credentials)
        is FirebaseAuthUserCollisionException -> UiText.of(R.string.err_email_collision)
        is FirebaseTooManyRequestsException -> UiText.of(R.string.err_too_many_requests)
        is FirebaseAuthException -> UiText.of(R.string.err_auth_generic, t.errorCode)
        is FirebaseFirestoreException -> when (t.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> UiText.of(R.string.err_network)
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> UiText.of(R.string.err_permission_denied)
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> UiText.of(R.string.err_session_expired)
            else -> UiText.of(R.string.err_firestore_generic, t.code.name)
        }
        else -> t.localizedMessage?.let { UiText.Plain(it) } ?: UiText.of(R.string.err_unknown)
    }
}
