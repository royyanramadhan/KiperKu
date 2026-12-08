package com.kiperku.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.kiperku.app.R
import com.kiperku.app.data.model.GoalkeeperProfile
import com.kiperku.app.databinding.FragmentProfileBinding
import com.kiperku.app.ui.auth.LoginActivity
import com.kiperku.app.utils.ImageUtils
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

/**
 * Halaman profil (hanya baca): foto, nama, email, dan info profil dalam bentuk kartu.
 * Pengubahan data dilakukan di [EditProfileActivity].
 */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by activityViewModels()

    /** Cache untuk menghindari decode ulang foto yang sama. */
    private var shownPhoto: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvAccountEmail.text = viewModel.userEmail

        binding.rowName.tvInfoLabel.setText(R.string.label_full_name)
        binding.rowHeight.tvInfoLabel.setText(R.string.label_height)
        binding.rowWeight.tvInfoLabel.setText(R.string.label_weight)
        binding.rowPosition.tvInfoLabel.setText(R.string.hint_position)
        binding.rowFoot.tvInfoLabel.setText(R.string.label_dominant_foot)

        binding.btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }
        binding.btnOpenSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        binding.btnLogout.setOnClickListener { confirmLogout() }
        binding.btnProfileRetry.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.repeatOnStarted {
            launch { viewModel.profileState.collect(::renderProfile) }
        }
    }

    private fun renderProfile(state: Resource<GoalkeeperProfile?>) = with(binding) {
        progressProfile.isVisible = state is Resource.Loading
        layoutProfileError.isVisible = state is Resource.Error
        if (state is Resource.Error) tvProfileError.text = state.message.asString(requireContext())
        if (state !is Resource.Success) return@with

        val profile = state.data
        val empty = getString(R.string.profile_not_filled)

        tvProfileName.text = profile?.fullName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.profile_name_fallback)
        rowName.tvInfoValue.text = profile?.fullName?.takeIf { it.isNotBlank() } ?: empty

        if (profile == null || profile.fullName.isBlank()) {
            rowHeight.tvInfoValue.text = empty
            rowWeight.tvInfoValue.text = empty
            rowPosition.tvInfoValue.text = empty
            rowFoot.tvInfoValue.text = empty
        } else {
            rowHeight.tvInfoValue.text = getString(R.string.profile_height_value, formatNumber(profile.heightCm))
            rowWeight.tvInfoValue.text = getString(R.string.profile_weight_value, formatNumber(profile.weightKg))
            rowPosition.tvInfoValue.text = profile.position
            rowFoot.tvInfoValue.text = profile.dominantFoot
        }

        renderPhoto(profile?.photoBase64.orEmpty())
    }

    private fun renderPhoto(encoded: String) = with(binding) {
        if (encoded == shownPhoto) return@with
        shownPhoto = encoded

        val bitmap = if (encoded.isEmpty()) null else ImageUtils.decodeBase64(encoded)
        if (bitmap != null) {
            ivAvatar.setImageBitmap(bitmap)
        } else {
            ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder)
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_logout) { _, _ ->
                viewModel.logout()
                startActivity(
                    Intent(requireContext(), LoginActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                requireActivity().finish()
            }
            .show()
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

    override fun onDestroyView() {
        super.onDestroyView()
        shownPhoto = null
        _binding = null
    }
}