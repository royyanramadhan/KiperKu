package com.kiperku.app.utils

import com.kiperku.app.data.model.MatchRecord

/** Metrik yang bisa ditampilkan pada riwayat perkembangan performa. */
enum class PerformanceMetric { SAVE_PERCENTAGE, SAVES, CONCEDED, CLEAN_SHEETS }

/** Ringkasan tren: rata-rata laga terbaru vs rata-rata laga sebelumnya (null bila belum ada pembanding). */
data class TrendSummary(val windowSize: Int, val recentAverage: Float, val previousAverage: Float?)

object PerformanceCalculator {

    const val RECENT_WINDOW = 5

    fun savePercentage(match: MatchRecord): Double =
        if (match.shotsOnTarget > 0) match.saves.toDouble() / match.shotsOnTarget * 100.0 else 0.0

    /** Urutkan dari pertandingan terlama ke terbaru (untuk grafik). */
    fun chronological(matches: List<MatchRecord>): List<MatchRecord> =
        matches.sortedWith(compareBy<MatchRecord> { it.date }.thenBy { it.createdAt })

    /** Nilai metrik per pertandingan; CLEAN_SHEETS berupa total kumulatif. */
    fun series(chronologicalMatches: List<MatchRecord>, metric: PerformanceMetric): List<Float> =
        when (metric) {
            PerformanceMetric.SAVE_PERCENTAGE -> chronologicalMatches.map { savePercentage(it).toFloat() }
            PerformanceMetric.SAVES -> chronologicalMatches.map { it.saves.toFloat() }
            PerformanceMetric.CONCEDED -> chronologicalMatches.map { it.goalsConceded.toFloat() }
            PerformanceMetric.CLEAN_SHEETS -> {
                var total = 0
                chronologicalMatches.map { match ->
                    if (match.opponentScore == 0) total++
                    total.toFloat()
                }
            }
        }

    fun trend(values: List<Float>): TrendSummary? {
        if (values.isEmpty()) return null
        val window = minOf(RECENT_WINDOW, values.size)
        val recent = values.takeLast(window)
        val previous = values.dropLast(window)
        return TrendSummary(
            windowSize = window,
            recentAverage = recent.average().toFloat(),
            previousAverage = previous.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        )
    }
}
