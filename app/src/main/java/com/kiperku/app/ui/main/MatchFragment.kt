package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.util.Pair
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.kiperku.app.R
import com.kiperku.app.data.model.MatchRecord
import com.kiperku.app.databinding.FragmentMatchBinding
import com.kiperku.app.utils.DateFormatter
import com.kiperku.app.utils.MatchFilter
import com.kiperku.app.utils.NetworkMonitor
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.MatchListUi
import com.kiperku.app.viewmodel.MatchViewModel
import kotlinx.coroutines.launch

class MatchFragment : Fragment() {

    private var _binding: FragmentMatchBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MatchViewModel by activityViewModels()

    private val adapter = MatchAdapter(
        onClick = ::openDetail,
        onEdit = ::openForm,
        onDelete = ::confirmDelete
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvMatches.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMatches.adapter = adapter

        binding.fabAdd.setOnClickListener { openForm(null) }
        binding.btnEmptyAdd.setOnClickListener { openForm(null) }
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        setupSearchAndFilters()

        viewLifecycleOwner.repeatOnStarted {
            launch { viewModel.listUi.collect(::render) }
            launch { viewModel.filter.collect(::renderFilter) }
            launch {
                viewModel.events.collect { message ->
                    Snackbar.make(binding.root, message.asString(requireContext()), Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.fabAdd)
                        .show()
                }
            }
            launch {
                NetworkMonitor.observe(requireContext()).collect { online ->
                    binding.tvOfflineBanner.isVisible = !online
                }
            }
        }
    }

    // ---------- Pencarian & filter ----------

    private fun setupSearchAndFilters() {
        // Pulihkan kata kunci dari ViewModel (view dibuat ulang saat rotasi/pindah tab)
        binding.searchView.setQuery(viewModel.filter.value.query, false)
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.setQuery(newText.orEmpty())
                return true
            }
        })

        binding.chipTournament.setOnClickListener { showTournamentDialog() }
        binding.chipDate.setOnClickListener { showDateRangePicker() }
        binding.chipReset.setOnClickListener { viewModel.clearChipFilters() }
        binding.btnClearFilter.setOnClickListener { viewModel.clearFilters() }
    }

    private fun showTournamentDialog() {
        val tournaments = viewModel.tournaments.value
        if (tournaments.isEmpty()) {
            Snackbar.make(binding.root, R.string.filter_no_tournament, Snackbar.LENGTH_SHORT).show()
            return
        }
        val items = (listOf(getString(R.string.filter_all_tournaments)) + tournaments).toTypedArray()
        val selected = viewModel.filter.value.tournament
            ?.let { current -> tournaments.indexOfFirst { it.equals(current, ignoreCase = true) } + 1 }
            ?: 0

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.filter_tournament_dialog_title)
            .setSingleChoiceItems(items, selected) { dialog, which ->
                viewModel.setTournament(if (which == 0) null else tournaments[which - 1])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun showDateRangePicker() {
        val filter = viewModel.filter.value
        val builder = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(R.string.filter_date_title)

        val start = filter.startDate?.let(DateFormatter::parse)
        val end = filter.endDate?.let(DateFormatter::parse)
        if (start != null && end != null) builder.setSelection(Pair(start, end))

        val picker = builder.build()
        picker.addOnPositiveButtonClickListener { range ->
            val first = range.first
            val second = range.second
            if (first != null && second != null) {
                viewModel.setDateRange(DateFormatter.format(first), DateFormatter.format(second))
            }
        }
        picker.show(childFragmentManager, "date_range_picker")
    }

    private fun renderFilter(filter: MatchFilter) = with(binding) {
        chipTournament.text = filter.tournament
            ?.let { getString(R.string.filter_tournament_selected, it) }
            ?: getString(R.string.filter_tournament)

        chipDate.text = if (filter.hasDateRange) {
            getString(R.string.filter_date_selected, filter.startDate, filter.endDate)
        } else {
            getString(R.string.filter_date)
        }
        chipReset.isVisible = filter.hasChipFilters

        // Sinkronkan kolom pencarian bila filter di-reset dari luar (tombol "Hapus filter")
        if (searchView.query.toString() != filter.query) {
            searchView.setQuery(filter.query, false)
        }
    }

    // ---------- Daftar ----------

    private fun render(state: MatchListUi) = with(binding) {
        progressMatch.isVisible = state is MatchListUi.Loading
        layoutError.isVisible = state is MatchListUi.Error
        layoutEmpty.isVisible = state is MatchListUi.Empty
        layoutNoResults.isVisible = state is MatchListUi.NoResults
        rvMatches.isVisible = state is MatchListUi.Content

        // Pencarian/filter hanya relevan bila sudah ada data
        val hasData = state is MatchListUi.Content || state is MatchListUi.NoResults
        searchView.isVisible = hasData
        scrollFilters.isVisible = hasData

        when (state) {
            is MatchListUi.Error -> tvErrorMessage.text = state.message.asString(requireContext())
            is MatchListUi.Content -> adapter.submitList(state.matches)
            else -> adapter.submitList(emptyList())
        }
    }

    private fun openDetail(match: MatchRecord) {
        startActivity(
            Intent(requireContext(), MatchDetailActivity::class.java)
                .putExtra(MatchDetailActivity.EXTRA_MATCH_ID, match.id)
        )
    }

    /** [match] null = mode tambah, tidak null = mode edit. */
    private fun openForm(match: MatchRecord?) {
        val intent = Intent(requireContext(), MatchFormActivity::class.java)
        if (match != null) intent.putExtra(MatchFormActivity.EXTRA_MATCH, match)
        startActivity(intent)
    }

    private fun confirmDelete(match: MatchRecord) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, match.opponent, match.date))
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_delete) { _, _ -> viewModel.deleteMatch(match) }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvMatches.adapter = null
        _binding = null
    }
}
