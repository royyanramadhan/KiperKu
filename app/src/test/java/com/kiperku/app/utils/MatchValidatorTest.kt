package com.kiperku.app.utils

import com.kiperku.app.data.model.MatchRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MatchValidatorTest {

    private fun input(
        opponent: String = "Garuda FC",
        tournament: String = "Liga Kampus",
        date: String = "2026-12-01",
        teamScore: String = "3",
        opponentScore: String = "2",
        saves: String = "8",
        conceded: String = "2",
        shots: String = "10",
        notes: String = " bagus "
    ) = MatchFormInput(opponent, tournament, date, teamScore, opponentScore, saves, conceded, shots, notes)

    @Test
    fun `input valid menghasilkan record`() {
        val result = MatchValidator.validate(input(), existing = null)

        assertFalse(result.errors.hasError)
        assertNotNull(result.record)
        assertEquals("Garuda FC", result.record!!.opponent)
        assertEquals("bagus", result.record!!.notes) // di-trim
    }

    @Test
    fun `field wajib kosong ditolak`() {
        val result = MatchValidator.validate(input(opponent = " ", tournament = "", date = ""), null)

        assertNotNull(result.errors.opponent)
        assertNotNull(result.errors.tournament)
        assertNotNull(result.errors.date)
        assertNull(result.record)
    }

    @Test
    fun `angka negatif ditolak`() {
        val result = MatchValidator.validate(input(teamScore = "-1"), null)

        assertNotNull(result.errors.teamScore)
        assertNull(result.record)
    }

    @Test
    fun `bukan angka ditolak`() {
        val result = MatchValidator.validate(input(saves = "abc", shots = ""), null)

        assertNotNull(result.errors.saves)
        assertNotNull(result.errors.shotsOnTarget)
    }

    @Test
    fun `saves ditambah kebobolan tidak boleh melebihi tembakan tepat sasaran`() {
        val result = MatchValidator.validate(input(saves = "8", conceded = "5", shots = "10"), null)

        assertNotNull(result.errors.shotsOnTarget)
        assertNull(result.record)
    }

    @Test
    fun `saves ditambah kebobolan sama dengan tembakan diperbolehkan`() {
        val result = MatchValidator.validate(input(saves = "6", conceded = "4", shots = "10"), null)

        assertFalse(result.errors.hasError)
    }

    @Test
    fun `format tanggal harus YYYY-MM-DD dan nyata`() {
        assertNotNull(MatchValidator.validate(input(date = "01-12-2026"), null).errors.date)
        assertNotNull(MatchValidator.validate(input(date = "2026-02-30"), null).errors.date)
        assertNull(MatchValidator.validate(input(date = "2026-02-28"), null).errors.date)
    }

    @Test
    fun `edit mempertahankan id dan waktu pembuatan`() {
        val existing = MatchRecord(id = "abc", createdAt = 123L)

        val record = MatchValidator.validate(input(), existing).record!!

        assertEquals("abc", record.id)
        assertEquals(123L, record.createdAt)
    }
}
