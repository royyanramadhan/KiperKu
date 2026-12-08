package com.kiperku.app.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.kiperku.app.R
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.databinding.ItemTrainingBinding
import android.content.res.ColorStateList
import com.kiperku.app.utils.categoryColorRes

class TrainingAdapter(
    private val onClick: (TrainingRecord) -> Unit
) : ListAdapter<TrainingRecord, TrainingAdapter.TrainingViewHolder>(DiffCallback) {

    class TrainingViewHolder(val binding: ItemTrainingBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrainingViewHolder {
        val binding = ItemTrainingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TrainingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TrainingViewHolder, position: Int) {
        val training = getItem(position)
        val context = holder.itemView.context
        with(holder.binding) {
            tvCategory.text = training.category
            tvCategory.backgroundTintList =
                ColorStateList.valueOf(androidx.core.content.ContextCompat.getColor(context, categoryColorRes(training.category)))
            tvCategory.setTextColor(android.graphics.Color.WHITE)
            tvTitle.text = training.title
            tvDate.text = training.date
            tvMeta.text = context.getString(
                R.string.training_item_meta,
                context.getString(R.string.training_duration_format, training.durationMinutes),
                context.getString(R.string.training_intensity_short, training.intensity)
            )
            root.setOnClickListener { onClick(training) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<TrainingRecord>() {
        override fun areItemsTheSame(oldItem: TrainingRecord, newItem: TrainingRecord) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: TrainingRecord, newItem: TrainingRecord) = oldItem == newItem
    }
}
