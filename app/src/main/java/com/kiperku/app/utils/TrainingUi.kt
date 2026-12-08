package com.kiperku.app.utils

import androidx.annotation.ColorRes
import com.kiperku.app.R
import com.kiperku.app.data.model.TrainingCategory

/** Warna label per kategori latihan. */
@ColorRes
fun categoryColorRes(category: String): Int = when (category) {
    TrainingCategory.REFLEX -> R.color.cat_reflex
    TrainingCategory.DIVING -> R.color.cat_diving
    TrainingCategory.POSITIONING -> R.color.cat_positioning
    TrainingCategory.ONE_ON_ONE -> R.color.cat_one_on_one
    TrainingCategory.DISTRIBUTION -> R.color.cat_distribution
    else -> R.color.cat_other
}