package com.kiperku.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.utils.SessionExpiredException
import com.kiperku.app.utils.awaitOrQueue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TrainingRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun collection(uid: String) =
        db.collection("users").document(uid).collection("trainings")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw SessionExpiredException()

    fun observeTrainings(): Flow<List<TrainingRecord>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(SessionExpiredException())
            return@callbackFlow
        }
        val registration = collection(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.mapNotNull { TrainingRecord.fromSnapshot(it) })
            }
        }
        awaitClose { registration.remove() }
    }

    /** Realtime satu latihan. Emit null bila dokumen sudah tidak ada (mis. dihapus). */
    fun observeTraining(id: String): Flow<TrainingRecord?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(SessionExpiredException())
            return@callbackFlow
        }
        val registration = collection(uid).document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                if (snapshot.exists()) {
                    trySend(TrainingRecord.fromSnapshot(snapshot))
                } else if (!snapshot.metadata.isFromCache || snapshot.metadata.hasPendingWrites()) {
                    // Abaikan "tidak ada" dari cache yang belum sinkron (bukan hasil hapus)
                    trySend(null)
                }
            }
        }
        awaitClose { registration.remove() }
    }

    /** Create bila [TrainingRecord.id] kosong, Update bila sudah ada. */
    suspend fun saveTraining(training: TrainingRecord) {
        val col = collection(requireUid())
        val document = if (training.id.isBlank()) col.document() else col.document(training.id)
        document.set(training.toMap()).awaitOrQueue()
    }

    suspend fun deleteTraining(id: String) {
        collection(requireUid()).document(id).delete().awaitOrQueue()
    }
}
