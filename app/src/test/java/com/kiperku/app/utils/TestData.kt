package com.kiperku.app.utils

import com.kiperku.app.data.model.MatchRecord

/** Pembuat data pertandingan untuk test. */
fun testMatch(
    opponent: String = "Garuda FC",
    tournament: String = "Liga Kampus",
    date: String = "2026-01-01",
    teamScore: Int = 1,
    opponentScore: Int = 0,
    saves: Int = 0,
    conceded: Int = 0,
    shots: Int = 0,
    createdAt: Long = 0L
) = MatchRecord(
    id = "$opponent-$date-$createdAt",
    opponent = opponent,
    tournament = tournament,
    date = date,
    teamScore = teamScore,
    opponentScore = opponentScore,
    saves = saves,
    goalsConceded = conceded,
    shotsOnTarget = shots,
    createdAt = createdAt
)
