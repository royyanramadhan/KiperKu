package com.kiperku.app.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.databinding.ItemMatchBinding
import com.kiperku.app.utils.resultColorRes
import com.kiperku.app.utils.resultLabelRes

class MatchAdapter(
    private val onClick: (MatchRecord) -> Unit,
    private val onEdit: (MatchRecord) -> Unit,
    private val onDelete: (MatchRecord) -> Unit
) : ListAdapter<MatchRecord, MatchAdapter.MatchViewHolder>(DiffCallback) {

    class MatchViewHolder(val binding: ItemMatchBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MatchViewHolder {
        val binding = ItemMatchBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MatchViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MatchViewHolder, position: Int) {
        val match = getItem(position)
        val context = holder.itemView.context
        with(holder.binding) {
            tvOpponent.text = context.getString(R.string.match_vs, match.opponent)
            tvTournament.text = match.tournament
            tvDate.text = match.date
            tvScore.text = context.getString(R.string.match_score, match.teamScore, match.opponentScore)
            tvResult.setText(match.resultLabelRes())
            tvResult.setTextColor(ContextCompat.getColor(context, match.resultColorRes()))
            tvSummary.text = context.getString(R.string.match_summary, match.saves, match.goalsConceded)

            btnEdit.setOnClickListener { onEdit(match) }
            btnDelete.setOnClickListener { onDelete(match) }
            root.setOnClickListener { onClick(match) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<MatchRecord>() {
        override fun areItemsTheSame(oldItem: MatchRecord, newItem: MatchRecord): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: MatchRecord, newItem: MatchRecord): Boolean =
            oldItem == newItem
    }
}
