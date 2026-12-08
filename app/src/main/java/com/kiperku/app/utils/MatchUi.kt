package com.kiperku.app.utils

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord

@StringRes
fun MatchRecord.resultLabelRes(): Int = when {
    teamScore > opponentScore -> R.string.result_win
    teamScore < opponentScore -> R.string.result_lose
    else -> R.string.result_draw
}

@ColorRes
fun MatchRecord.resultColorRes(): Int = when {
    teamScore > opponentScore -> R.color.result_win
    teamScore < opponentScore -> R.color.result_lose
    else -> R.color.result_draw
}
