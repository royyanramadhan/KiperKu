package com.kiperku.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateFormatterTest {

    @Test
    fun `tanggal valid`() {
        assertTrue(DateFormatter.isValid("2026-12-08"))
        assertTrue(DateFormatter.isValid("2028-02-29")) // tahun kabisat
    }

    @Test
    fun `tanggal tidak valid`() {
        assertFalse(DateFormatter.isValid("2026-13-01"))
        assertFalse(DateFormatter.isValid("2026-02-30"))
        assertFalse(DateFormatter.isValid("2026-1-1"))
        assertFalse(DateFormatter.isValid("08-12-2026"))
        assertFalse(DateFormatter.isValid(""))
    }

    @Test
    fun `format dan parse saling berkebalikan`() {
        val millis = DateFormatter.parse("2026-12-08")!!

        assertEquals("2026-12-08", DateFormatter.format(millis))
        assertNull(DateFormatter.parse("bukan tanggal"))
    }
}
