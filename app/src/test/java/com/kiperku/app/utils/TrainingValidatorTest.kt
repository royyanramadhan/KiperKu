package com.kiperku.app.utils

import com.kiperku.app.data.model.TrainingCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingValidatorTest {

    private fun input(
        title: String = "Refleks jarak dekat",
        category: String = TrainingCategory.REFLEX,
        date: String = "2026-12-01",
        duration: String = "60",
        intensity: Int = 4,
        notes: String = ""
    ) = TrainingFormInput(title, category, date, duration, intensity, notes)

    @Test
    fun `input valid menghasilkan record`() {
        val result = TrainingValidator.validate(input(), existing = null)

        assertFalse(result.errors.hasError)
        assertEquals(60, result.record!!.durationMinutes)
    }

    @Test
    fun `ada enam kategori latihan`() {
        assertEquals(6, TrainingCategory.ALL.size)
    }

    @Test
    fun `judul kosong dan kategori tidak dikenal ditolak`() {
        val result = TrainingValidator.validate(input(title = " ", category = "Lainnya"), null)

        assertNotNull(result.errors.title)
        assertNotNull(result.errors.category)
        assertNull(result.record)
    }

    @Test
    fun `durasi harus angka dalam rentang 1 sampai 600`() {
        assertNotNull(TrainingValidator.validate(input(duration = ""), null).errors.duration)
        assertNotNull(TrainingValidator.validate(input(duration = "abc"), null).errors.duration)
        assertNotNull(TrainingValidator.validate(input(duration = "0"), null).errors.duration)
        assertNotNull(TrainingValidator.validate(input(duration = "601"), null).errors.duration)
        assertNull(TrainingValidator.validate(input(duration = "1"), null).errors.duration)
        assertNull(TrainingValidator.validate(input(duration = "600"), null).errors.duration)
    }

    @Test
    fun `tanggal tidak valid ditolak`() {
        assertTrue(TrainingValidator.validate(input(date = "2026-13-01"), null).errors.hasError)
    }

    @Test
    fun `intensitas dibatasi 1 sampai 5`() {
        assertEquals(5, TrainingValidator.validate(input(intensity = 9), null).record!!.intensity)
        assertEquals(1, TrainingValidator.validate(input(intensity = 0), null).record!!.intensity)
    }
}
