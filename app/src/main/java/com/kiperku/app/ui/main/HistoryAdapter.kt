package com.kiperku.app.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.databinding.ItemHistoryBinding
import com.kiperku.app.utils.PerformanceCalculator
import com.kiperku.app.utils.StatsCalculator

/** Rincian per pertandingan pada halaman Riwayat Performa. */
class HistoryAdapter(
    private val onClick: (MatchRecord) -> Unit
) : ListAdapter<MatchRecord, HistoryAdapter.HistoryViewHolder>(DiffCallback) {

    class HistoryViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val match = getItem(position)
        val context = holder.itemView.context
        with(holder.binding) {
            tvOpponent.text = context.getString(R.string.match_vs, match.opponent)
            tvDate.text = context.getString(R.string.training_item_meta, match.date, match.tournament)
            tvScore.text = context.getString(R.string.match_score, match.teamScore, match.opponentScore)
            tvStats.text = context.getString(
                R.string.history_row_stats,
                StatsCalculator.formatPercent(PerformanceCalculator.savePercentage(match)),
                match.saves,
                match.goalsConceded
            )
            tvCleanBadge.isVisible = match.opponentScore == 0
            root.setOnClickListener { onClick(match) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<MatchRecord>() {
        override fun areItemsTheSame(oldItem: MatchRecord, newItem: MatchRecord) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: MatchRecord, newItem: MatchRecord) = oldItem == newItem
    }
}
