package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.kiperku.app.R
import com.kiperku.app.data.model.GoalkeeperProfile
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.data.model.MatchStats
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.databinding.FragmentHomeBinding
import com.kiperku.app.utils.NetworkMonitor
import com.kiperku.app.utils.PerformanceCalculator
import com.kiperku.app.utils.PerformanceMetric
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.StatsCalculator
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.utils.resultColorRes
import com.kiperku.app.utils.resultLabelRes
import com.kiperku.app.viewmodel.MatchViewModel
import com.kiperku.app.viewmodel.ProfileViewModel
import com.kiperku.app.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val matchViewModel: MatchViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by activityViewModels()
    private val trainingViewModel: TrainingViewModel by activityViewModels()

    /** Id pertandingan terakhir yang sedang ditampilkan (untuk membuka detail). */
    private var latestMatchId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.statMatches.tvStatLabel.setText(R.string.stat_matches)
        binding.statSaves.tvStatLabel.setText(R.string.stat_saves)
        binding.statConceded.tvStatLabel.setText(R.string.stat_conceded)
        binding.statCleanSheet.tvStatLabel.setText(R.string.stat_clean_sheet)
        binding.statSavePct.tvStatLabel.setText(R.string.stat_save_pct)

        binding.btnRetry.setOnClickListener { matchViewModel.retry() }
        binding.btnAddFirstMatch.setOnClickListener {
            (requireActivity() as MainActivity).openTab(R.id.nav_match)
        }

        // Alur navigasi: Beranda -> Profil / Riwayat Performa / Detail / Form
        val openProfile = View.OnClickListener {
            (requireActivity() as MainActivity).openTab(R.id.nav_profile)
        }
        binding.tvGreeting.setOnClickListener(openProfile)
        binding.tvGreetingSub.setOnClickListener(openProfile)
        binding.btnHistory.setOnClickListener {
            startActivity(Intent(requireContext(), PerformanceHistoryActivity::class.java))
        }
        binding.cardLatest.setOnClickListener {
            latestMatchId?.let { id ->
                startActivity(
                    Intent(requireContext(), MatchDetailActivity::class.java)
                        .putExtra(MatchDetailActivity.EXTRA_MATCH_ID, id)
                )
            }
        }
        binding.btnQuickMatch.setOnClickListener {
            startActivity(Intent(requireContext(), MatchFormActivity::class.java))
        }
        binding.btnQuickTraining.setOnClickListener {
            startActivity(Intent(requireContext(), TrainingFormActivity::class.java))
        }
        binding.cardTraining.setOnClickListener {
            (requireActivity() as MainActivity).openTab(R.id.nav_training)
        }

        viewLifecycleOwner.repeatOnStarted {
            launch { matchViewModel.matchesState.collect { renderState(it); renderTrend(it) } }
            launch { matchViewModel.stats.collect(::renderStats) }
            launch { matchViewModel.latestMatch.collect(::renderLatest) }
            launch { profileViewModel.profileState.collect(::renderGreeting) }
            launch { trainingViewModel.trainingsState.collect(::renderLatestTraining) }
            launch {
                NetworkMonitor.observe(requireContext()).collect { online ->
                    binding.tvOfflineBanner.isVisible = !online
                }
            }
        }
    }

    private fun renderState(state: Resource<List<MatchRecord>>) = with(binding) {
        progressHome.isVisible = state is Resource.Loading
        layoutError.isVisible = state is Resource.Error
        scrollContent.isVisible = state is Resource.Success
        if (state is Resource.Error) tvErrorMessage.text = state.message.asString(requireContext())
    }

    private fun renderStats(stats: MatchStats) = with(binding) {
        statMatches.tvStatValue.text = stats.totalMatches.toString()
        statSaves.tvStatValue.text = stats.totalSaves.toString()
        statConceded.tvStatValue.text = stats.totalGoalsConceded.toString()
        statCleanSheet.tvStatValue.text = stats.totalCleanSheets.toString()
        statSavePct.tvStatValue.text = StatsCalculator.formatPercent(stats.savePercentage)
    }

    private fun renderLatest(match: MatchRecord?) = with(binding) {
        latestMatchId = match?.id
        groupLatest.isVisible = match != null
        groupLatestEmpty.isVisible = match == null
        if (match == null) return@with

        tvLatestOpponent.text = getString(R.string.match_vs, match.opponent)
        tvLatestTournament.text = match.tournament
        tvLatestDate.text = match.date
        tvLatestScore.text = getString(R.string.match_score, match.teamScore, match.opponentScore)
        tvLatestResult.setText(match.resultLabelRes())
        tvLatestResult.setTextColor(ContextCompat.getColor(requireContext(), match.resultColorRes()))
        tvLatestSummary.text = getString(R.string.match_summary, match.saves, match.goalsConceded)
    }

    /** Grafik mini: save percentage 7 pertandingan terakhir (terlama -> terbaru). */
    private fun renderTrend(state: Resource<List<MatchRecord>>) = with(binding) {
        val matches = (state as? Resource.Success)?.data.orEmpty()
        val recent = PerformanceCalculator.chronological(matches).takeLast(7)
        chartHome.isVisible = recent.isNotEmpty()
        tvTrendEmpty.isVisible = recent.isEmpty()
        if (recent.isEmpty()) return@with
        chartHome.setData(
            values = PerformanceCalculator.series(recent, PerformanceMetric.SAVE_PERCENTAGE),
            labels = recent.map { it.date.takeLast(5) }, // MM-DD
            formatter = { "%.0f%%".format(it) }
        )
    }

    private fun renderLatestTraining(state: Resource<List<TrainingRecord>>) = with(binding) {
        val latest = (state as? Resource.Success)?.data?.firstOrNull() // sudah terurut terbaru
        if (latest == null) {
            tvTrainingName.setText(R.string.home_training_empty)
            tvTrainingMeta.text = ""
            tvTrainingMeta.isVisible = false
            return@with
        }
        tvTrainingMeta.isVisible = true
        tvTrainingName.text = latest.title
        tvTrainingMeta.text = getString(
            R.string.training_item_meta,
            "${latest.category} • ${latest.date}",
            getString(R.string.training_duration_format, latest.durationMinutes)
        )
    }

    private fun renderGreeting(state: Resource<GoalkeeperProfile?>) = with(binding) {
        val name = (state as? Resource.Success)?.data?.fullName?.trim().orEmpty()
        if (name.isNotEmpty()) {
            tvGreeting.text = getString(R.string.home_greeting, name.substringBefore(' '))
            tvGreetingSub.setText(R.string.home_greeting_sub)
        } else {
            tvGreeting.setText(R.string.home_greeting_fallback)
            tvGreetingSub.setText(R.string.home_greeting_sub_fallback)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}