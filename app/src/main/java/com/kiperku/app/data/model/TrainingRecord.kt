package com.kiperku.app.data.model

import android.os.Parcelable
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.parcelize.Parcelize

/** Satu sesi latihan. Path: users/{uid}/trainings/{trainingId}. */
@Parcelize
data class TrainingRecord(
    val id: String = "",
    val title: String = "",
    val category: String = TrainingCategory.OTHER,
    val date: String = "", // format YYYY-MM-DD
    val durationMinutes: Int = 0,
    val intensity: Int = 3, // 1..5
    val notes: String = "", // catatan evaluasi sesi
    val createdAt: Long = 0L
) : Parcelable {

    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "category" to category,
        "date" to date,
        "durationMinutes" to durationMinutes,
        "intensity" to intensity,
        "notes" to notes,
        "createdAt" to createdAt
    )

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): TrainingRecord? {
            if (!doc.exists()) return null
            val category = doc.getString("category").orEmpty()
            return TrainingRecord(
                id = doc.id,
                title = doc.getString("title").orEmpty(),
                category = if (category in TrainingCategory.ALL) category else TrainingCategory.OTHER,
                date = doc.getString("date").orEmpty(),
                durationMinutes = (doc.getLong("durationMinutes") ?: 0L).toInt(),
                intensity = (doc.getLong("intensity") ?: 3L).toInt().coerceIn(1, 5),
                notes = doc.getString("notes").orEmpty(),
                createdAt = doc.getLong("createdAt") ?: 0L
            )
        }
    }
}

/** 6 kategori latihan kiper. */
object TrainingCategory {
    const val REFLEX = "Reflex Training"
    const val DIVING = "Diving Training"
    const val POSITIONING = "Positioning"
    const val ONE_ON_ONE = "One on One"
    const val DISTRIBUTION = "Distribution"
    const val OTHER = "Other"

    val ALL = listOf(REFLEX, DIVING, POSITIONING, ONE_ON_ONE, DISTRIBUTION, OTHER)
}
