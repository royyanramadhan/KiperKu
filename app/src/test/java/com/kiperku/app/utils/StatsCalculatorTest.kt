package com.kiperku.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun `statistik dihitung dari seluruh pertandingan`() {
        val matches = listOf(
            testMatch(opponentScore = 2, saves = 8, conceded = 2, shots = 10),
            testMatch(opponentScore = 0, saves = 5, conceded = 0, shots = 5)
        )

        val stats = StatsCalculator.calculate(matches)

        assertEquals(2, stats.totalMatches)
        assertEquals(13, stats.totalSaves)
        assertEquals(2, stats.totalGoalsConceded)
        assertEquals(1, stats.totalCleanSheets) // hanya pertandingan dengan opponentScore == 0
        assertEquals(15, stats.totalShotsOnTarget)
        assertEquals(13.0 / 15.0 * 100.0, stats.savePercentage, 0.0001)
    }

    @Test
    fun `tanpa data semua statistik nol`() {
        val stats = StatsCalculator.calculate(emptyList())

        assertEquals(0, stats.totalMatches)
        assertEquals(0.0, stats.savePercentage, 0.0)
    }

    @Test
    fun `save percentage nol bila total tembakan nol`() {
        val stats = StatsCalculator.calculate(listOf(testMatch(saves = 0, shots = 0)))

        assertEquals(0.0, stats.savePercentage, 0.0)
    }

    @Test
    fun `pertandingan terakhir berdasarkan tanggal lalu waktu catat`() {
        val older = testMatch(opponent = "A", date = "2026-01-01")
        val newest = testMatch(opponent = "B", date = "2026-03-01")
        val middle = testMatch(opponent = "C", date = "2026-02-01")

        assertEquals("B", StatsCalculator.latestMatch(listOf(older, newest, middle))?.opponent)

        val sameDayEarly = testMatch(opponent = "D", date = "2026-03-01", createdAt = 1L)
        val sameDayLate = testMatch(opponent = "E", date = "2026-03-01", createdAt = 2L)
        assertEquals("E", StatsCalculator.latestMatch(listOf(sameDayEarly, sameDayLate))?.opponent)
    }

    @Test
    fun `pertandingan terakhir null bila belum ada data`() {
        assertNull(StatsCalculator.latestMatch(emptyList()))
    }

    @Test
    fun `format persen satu desimal`() {
        // Pemisah desimal mengikuti locale perangkat, jadi disamakan dulu
        assertEquals("0.0%", StatsCalculator.formatPercent(0.0).replace(',', '.'))
        assertEquals("86.7%", StatsCalculator.formatPercent(86.6667).replace(',', '.'))
    }
}
