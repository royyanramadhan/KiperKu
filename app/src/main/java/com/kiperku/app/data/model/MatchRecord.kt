package com.kiperku.app.data.model

import android.os.Parcelable
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.parcelize.Parcelize

/** Catatan satu pertandingan. Path: users/{uid}/matches/{matchId}. */
@Parcelize
data class MatchRecord(
    val id: String = "",
    val opponent: String = "",
    val tournament: String = "",
    val date: String = "", // format YYYY-MM-DD
    val teamScore: Int = 0,
    val opponentScore: Int = 0,
    val saves: Int = 0,
    val goalsConceded: Int = 0,
    val shotsOnTarget: Int = 0,
    val notes: String = "",
    val createdAt: Long = 0L
) : Parcelable {

    fun toMap(): Map<String, Any> = mapOf(
        "opponent" to opponent,
        "tournament" to tournament,
        "date" to date,
        "teamScore" to teamScore,
        "opponentScore" to opponentScore,
        "saves" to saves,
        "goalsConceded" to goalsConceded,
        "shotsOnTarget" to shotsOnTarget,
        "notes" to notes,
        "createdAt" to createdAt
    )

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): MatchRecord? {
            if (!doc.exists()) return null
            return MatchRecord(
                id = doc.id,
                opponent = doc.getString("opponent").orEmpty(),
                tournament = doc.getString("tournament").orEmpty(),
                date = doc.getString("date").orEmpty(),
                teamScore = (doc.getLong("teamScore") ?: 0L).toInt(),
                opponentScore = (doc.getLong("opponentScore") ?: 0L).toInt(),
                saves = (doc.getLong("saves") ?: 0L).toInt(),
                goalsConceded = (doc.getLong("goalsConceded") ?: 0L).toInt(),
                shotsOnTarget = (doc.getLong("shotsOnTarget") ?: 0L).toInt(),
                notes = doc.getString("notes").orEmpty(),
                createdAt = doc.getLong("createdAt") ?: 0L
            )
        }
    }
}
