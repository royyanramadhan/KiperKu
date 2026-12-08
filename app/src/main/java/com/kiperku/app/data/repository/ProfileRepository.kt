package com.kiperku.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kiperku.app.data.model.GoalkeeperProfile
import com.kiperku.app.utils.SessionExpiredException
import com.kiperku.app.utils.awaitOrQueue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ProfileRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun profileDoc(uid: String) =
        db.collection("users").document(uid).collection("profile").document("main")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw SessionExpiredException()

    /** Realtime: emit null bila profil belum pernah diisi. */
    fun observeProfile(): Flow<GoalkeeperProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(SessionExpiredException())
            return@callbackFlow
        }
        val registration = profileDoc(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(if (snapshot.exists()) GoalkeeperProfile.fromSnapshot(snapshot) else null)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun saveProfile(profile: GoalkeeperProfile) {
        profileDoc(requireUid()).set(profile.toMap()).awaitOrQueue()
    }
}
