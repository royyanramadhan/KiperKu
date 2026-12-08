package com.kiperku.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchFilterTest {

    private val matches = listOf(
        testMatch(opponent = "Garuda FC", tournament = "Liga Kampus", date = "2026-01-10"),
        testMatch(opponent = "Elang Muda", tournament = "Piala Rektor", date = "2026-02-15"),
        testMatch(opponent = "Garuda Putih", tournament = "Piala Rektor", date = "2026-03-20")
    )

    private fun names(filter: MatchFilter) = filter.filter(matches).map { it.opponent }

    @Test
    fun `tanpa filter semua tampil`() {
        assertEquals(3, names(MatchFilter()).size)
        assertFalse(MatchFilter().isActive)
    }

    @Test
    fun `cari nama lawan tidak peka huruf besar kecil`() {
        assertEquals(listOf("Garuda FC", "Garuda Putih"), names(MatchFilter(query = "gARuda")))
    }

    @Test
    fun `filter turnamen`() {
        assertEquals(listOf("Elang Muda", "Garuda Putih"), names(MatchFilter(tournament = "Piala Rektor")))
    }

    @Test
    fun `filter rentang tanggal inklusif`() {
        val filter = MatchFilter(startDate = "2026-02-15", endDate = "2026-03-20")

        assertEquals(listOf("Elang Muda", "Garuda Putih"), names(filter))
        assertTrue(filter.hasDateRange)
    }

    @Test
    fun `gabungan pencarian dan filter`() {
        val filter = MatchFilter(query = "garuda", tournament = "Piala Rektor")

        assertEquals(listOf("Garuda Putih"), names(filter))
        assertTrue(filter.isActive)
    }

    @Test
    fun `hasil kosong bila tidak ada yang cocok`() {
        assertTrue(names(MatchFilter(query = "tidak ada")).isEmpty())
    }
}
