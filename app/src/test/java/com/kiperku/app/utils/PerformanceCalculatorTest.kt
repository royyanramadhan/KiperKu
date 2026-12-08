package com.kiperku.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PerformanceCalculatorTest {

    @Test
    fun `save percentage per pertandingan`() {
        assertEquals(75.0, PerformanceCalculator.savePercentage(testMatch(saves = 3, shots = 4)), 0.0001)
        assertEquals(0.0, PerformanceCalculator.savePercentage(testMatch(saves = 0, shots = 0)), 0.0)
    }

    @Test
    fun `urutan kronologis dari terlama ke terbaru`() {
        val sorted = PerformanceCalculator.chronological(
            listOf(
                testMatch(opponent = "B", date = "2026-02-01"),
                testMatch(opponent = "A", date = "2026-01-01"),
                testMatch(opponent = "C", date = "2026-03-01")
            )
        )

        assertEquals(listOf("A", "B", "C"), sorted.map { it.opponent })
    }

    @Test
    fun `seri penyelamatan dan kebobolan mengikuti urutan`() {
        val matches = listOf(testMatch(saves = 5, conceded = 1), testMatch(saves = 7, conceded = 3))

        assertEquals(listOf(5f, 7f), PerformanceCalculator.series(matches, PerformanceMetric.SAVES))
        assertEquals(listOf(1f, 3f), PerformanceCalculator.series(matches, PerformanceMetric.CONCEDED))
    }

    @Test
    fun `clean sheet dihitung kumulatif`() {
        val matches = listOf(
            testMatch(opponentScore = 0),
            testMatch(opponentScore = 2),
            testMatch(opponentScore = 0)
        )

        assertEquals(listOf(1f, 1f, 2f), PerformanceCalculator.series(matches, PerformanceMetric.CLEAN_SHEETS))
    }

    @Test
    fun `tren membandingkan lima laga terakhir dengan sebelumnya`() {
        val trend = PerformanceCalculator.trend(listOf(1f, 2f, 3f, 4f, 5f, 6f, 7f))!!

        assertEquals(5, trend.windowSize)
        assertEquals(5f, trend.recentAverage, 0.0001f) // rata-rata 3..7
        assertEquals(1.5f, trend.previousAverage!!, 0.0001f) // rata-rata 1..2
    }

    @Test
    fun `tren tanpa pembanding bila data sedikit atau kosong`() {
        val single = PerformanceCalculator.trend(listOf(4f))!!
        assertEquals(1, single.windowSize)
        assertNull(single.previousAverage)

        assertNull(PerformanceCalculator.trend(emptyList()))
    }
}
