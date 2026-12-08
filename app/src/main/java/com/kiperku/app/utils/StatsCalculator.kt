package com.kiperku.app.utils

import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.data.model.MatchStats
import java.util.Locale

/** Menghitung statistik secara otomatis dari daftar pertandingan (bukan input manual). */
object StatsCalculator {

    fun calculate(matches: List<MatchRecord>): MatchStats {
        val totalSaves = matches.sumOf { it.saves }
        val totalConceded = matches.sumOf { it.goalsConceded }
        val totalShots = matches.sumOf { it.shotsOnTarget }
        val cleanSheets = matches.count { it.opponentScore == 0 }
        val savePercentage =
            if (totalShots > 0) (totalSaves.toDouble() / totalShots) * 100.0 else 0.0

        return MatchStats(
            totalMatches = matches.size,
            totalSaves = totalSaves,
            totalGoalsConceded = totalConceded,
            totalCleanSheets = cleanSheets,
            totalShotsOnTarget = totalShots,
            savePercentage = savePercentage
        )
    }

    /** Pertandingan terbaru berdasarkan tanggal, lalu waktu pencatatan. */
    fun latestMatch(matches: List<MatchRecord>): MatchRecord? =
        matches.maxWithOrNull(compareBy<MatchRecord> { it.date }.thenBy { it.createdAt })

    fun formatPercent(value: Double): String = String.format(Locale.getDefault(), "%.1f%%", value)
}
