package com.kiperku.app.data.model

/** Hasil perhitungan statistik otomatis dari seluruh catatan pertandingan. */
data class MatchStats(
    val totalMatches: Int,
    val totalSaves: Int,
    val totalGoalsConceded: Int,
    val totalCleanSheets: Int,
    val totalShotsOnTarget: Int,
    val savePercentage: Double
) {
    companion object {
        val EMPTY = MatchStats(0, 0, 0, 0, 0, 0.0)
    }
}
