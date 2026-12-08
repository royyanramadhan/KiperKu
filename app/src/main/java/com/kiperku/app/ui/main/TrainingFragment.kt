package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.kiperku.app.data.model.TrainingRecord
import com.kiperku.app.databinding.FragmentTrainingBinding
import com.kiperku.app.utils.NetworkMonitor
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch

/** Tab Latihan: daftar sesi latihan (Read), tombol tambah (Create), klik item -> detail. */
class TrainingFragment : Fragment() {

    private var _binding: FragmentTrainingBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TrainingViewModel by activityViewModels()

    private val adapter = TrainingAdapter(onClick = ::openDetail)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrainingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvTrainings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTrainings.adapter = adapter

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), TrainingFormActivity::class.java))
        }
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.repeatOnStarted {
            launch { viewModel.trainingsState.collect(::render) }
            launch {
                NetworkMonitor.observe(requireContext()).collect { online ->
                    binding.tvOfflineBanner.isVisible = !online
                }
            }
        }
    }

    private fun render(state: Resource<List<TrainingRecord>>) = with(binding) {
        val items = (state as? Resource.Success)?.data.orEmpty()

        progressTraining.isVisible = state is Resource.Loading
        layoutError.isVisible = state is Resource.Error
        layoutEmpty.isVisible = state is Resource.Success && items.isEmpty()
        rvTrainings.isVisible = state is Resource.Success && items.isNotEmpty()
        if (state is Resource.Error) tvErrorMessage.text = state.message.asString(requireContext())

        adapter.submitList(items)
    }

    private fun openDetail(training: TrainingRecord) {
        startActivity(
            Intent(requireContext(), TrainingDetailActivity::class.java)
                .putExtra(TrainingDetailActivity.EXTRA_TRAINING_ID, training.id)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvTrainings.adapter = null
        _binding = null
    }
}
