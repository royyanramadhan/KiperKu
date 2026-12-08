package com.kiperku.app.utils

import com.kiperku.app.data.model.MatchRecord

/** Kriteria pencarian & filter daftar pertandingan. Tanggal berformat YYYY-MM-DD. */
data class MatchFilter(
    val query: String = "",
    val tournament: String? = null,
    val startDate: String? = null,
    val endDate: String? = null
) {
    val hasDateRange: Boolean get() = startDate != null && endDate != null

    /** Ada filter selain kata kunci (tampil sebagai chip). */
    val hasChipFilters: Boolean get() = tournament != null || hasDateRange

    val isActive: Boolean get() = query.isNotBlank() || hasChipFilters

    fun filter(matches: List<MatchRecord>): List<MatchRecord> {
        val q = query.trim().lowercase()
        return matches.filter { match ->
            (q.isEmpty() || match.opponent.lowercase().contains(q)) &&
                (tournament == null || match.tournament.equals(tournament, ignoreCase = true)) &&
                (!hasDateRange || (match.date >= startDate!! && match.date <= endDate!!))
        }
    }
}
