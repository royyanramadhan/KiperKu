package com.kiperku.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.utils.SessionExpiredException
import com.kiperku.app.utils.awaitOrQueue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MatchRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun matchesCollection(uid: String) =
        db.collection("users").document(uid).collection("matches")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw SessionExpiredException()

    /** Realtime: setiap tambah/ubah/hapus langsung memicu emisi daftar baru. */
    fun observeMatches(): Flow<List<MatchRecord>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(SessionExpiredException())
            return@callbackFlow
        }
        val registration = matchesCollection(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                trySend(snapshot.documents.mapNotNull { MatchRecord.fromSnapshot(it) })
            }
        }
        awaitClose { registration.remove() }
    }

    /** Realtime satu pertandingan. Emit null bila dokumen sudah tidak ada (mis. dihapus). */
    fun observeMatch(matchId: String): Flow<MatchRecord?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            close(SessionExpiredException())
            return@callbackFlow
        }
        val registration = matchesCollection(uid).document(matchId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                if (snapshot.exists()) {
                    trySend(MatchRecord.fromSnapshot(snapshot))
                } else if (!snapshot.metadata.isFromCache || snapshot.metadata.hasPendingWrites()) {
                    // Abaikan "tidak ada" dari cache yang belum sinkron (bukan hasil hapus)
                    trySend(null)
                }
            }
        }
        awaitClose { registration.remove() }
    }

    /** Create bila [MatchRecord.id] kosong, Update bila sudah ada. */
    suspend fun saveMatch(match: MatchRecord) {
        val collection = matchesCollection(requireUid())
        val document = if (match.id.isBlank()) collection.document() else collection.document(match.id)
        document.set(match.toMap()).awaitOrQueue()
    }

    suspend fun deleteMatch(matchId: String) {
        matchesCollection(requireUid()).document(matchId).delete().awaitOrQueue()
    }
}
