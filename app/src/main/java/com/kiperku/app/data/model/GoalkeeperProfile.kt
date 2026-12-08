package com.kiperku.app.data.model

import com.google.firebase.firestore.DocumentSnapshot

/** Profil kiper. Path: users/{uid}/profile/main. */
data class GoalkeeperProfile(
    val fullName: String = "",
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val position: String = DEFAULT_POSITION,
    val dominantFoot: String = FOOT_RIGHT,
    /** Foto profil: JPEG kecil (maks 320 px) yang di-encode Base64. Kosong = belum ada foto. */
    val photoBase64: String = ""
) {

    fun toMap(): Map<String, Any> = mapOf(
        "fullName" to fullName,
        "heightCm" to heightCm,
        "weightKg" to weightKg,
        "position" to position,
        "dominantFoot" to dominantFoot,
        "photoBase64" to photoBase64
    )

    companion object {
        const val FOOT_RIGHT = "Kanan"
        const val FOOT_LEFT = "Kiri"
        const val DEFAULT_POSITION = "Kiper Utama"

        val POSITIONS = listOf("Kiper Utama", "Kiper Cadangan", "Kiper Flying (Kiper-Pemain)")

        fun fromSnapshot(doc: DocumentSnapshot): GoalkeeperProfile? {
            if (!doc.exists()) return null
            return GoalkeeperProfile(
                fullName = doc.getString("fullName").orEmpty(),
                heightCm = doc.getDouble("heightCm") ?: 0.0,
                weightKg = doc.getDouble("weightKg") ?: 0.0,
                position = doc.getString("position")?.takeIf { it.isNotBlank() } ?: DEFAULT_POSITION,
                dominantFoot = doc.getString("dominantFoot")?.takeIf { it.isNotBlank() } ?: FOOT_RIGHT,
                photoBase64 = doc.getString("photoBase64").orEmpty()
            )
        }
    }
}
