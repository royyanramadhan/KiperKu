package com.kiperku.app.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ReminderSchedulerTest {

    private val hour = 60L * 60L * 1000L

    /** 8 Desember 2026 pukul 10:00:00. */
    private fun now(): Calendar = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, 8, 10, 0, 0)
    }

    @Test
    fun `jam yang belum lewat dijadwalkan hari ini`() {
        assertEquals(6 * hour, ReminderScheduler.initialDelayMillis(16, 0, now()))
    }

    @Test
    fun `jam yang sudah lewat dijadwalkan besok`() {
        assertEquals(23 * hour, ReminderScheduler.initialDelayMillis(9, 0, now()))
    }

    @Test
    fun `jam yang persis sama dijadwalkan besok`() {
        assertEquals(24 * hour, ReminderScheduler.initialDelayMillis(10, 0, now()))
    }
}
