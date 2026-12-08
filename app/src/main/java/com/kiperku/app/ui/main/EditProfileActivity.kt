package com.kiperku.app.ui.main

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.kiperku.app.R
import com.kiperku.app.data.model.GoalkeeperProfile
import com.kiperku.app.databinding.ActivityEditProfileBinding
import com.kiperku.app.utils.ImageUtils
import com.kiperku.app.utils.NoFilterArrayAdapter
import com.kiperku.app.utils.ProfileValidator
import com.kiperku.app.utils.Resource
import com.kiperku.app.utils.repeatOnStarted
import com.kiperku.app.viewmodel.ProfileViewModel
import com.kiperku.app.viewmodel.SaveState
import kotlinx.coroutines.launch

/**
 * Halaman edit profil: ubah foto dan data profil, lalu simpan ke Firestore.
 * Izin galeri diminta saat runtime; bila ditolak, data profil tetap bisa disimpan.
 */
class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val viewModel: ProfileViewModel by viewModels()

    /** Izin baca foto: READ_MEDIA_IMAGES (Android 13+) atau READ_EXTERNAL_STORAGE (Android 12 ke bawah). */
    private val photoPermission: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) openGallery() else onPermissionDenied()
        }

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            // uri null = pengguna membatalkan pemilihan: tidak ada yang berubah
            if (uri != null) viewModel.onPhotoPicked(applicationContext.contentResolver, uri)
        }

    /** Cache untuk menghindari decode ulang foto yang sama. */
    private var shownPhoto: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnCancel.setOnClickListener { finish() }

        binding.actPosition.setAdapter(NoFilterArrayAdapter(this, GoalkeeperProfile.POSITIONS))
        if (binding.actPosition.text.isNullOrEmpty()) {
            binding.actPosition.setText(GoalkeeperProfile.DEFAULT_POSITION, false)
        }

        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnChoosePhoto.setOnClickListener { onChoosePhoto() }
        binding.btnRemovePhoto.setOnClickListener { viewModel.removePhoto() }

        repeatOnStarted {
            launch { viewModel.profileState.collect(::renderProfile) }
            launch { viewModel.saveState.collect(::renderSave) }
            launch { viewModel.photo.collect(::renderPhoto) }
            launch { viewModel.photoBusy.collect { binding.btnChoosePhoto.isEnabled = !it } }
            launch { viewModel.photoMessages.collect { showMessage(getString(it)) } }
        }
    }

    // ---------- Foto profil & izin runtime ----------

    private fun onChoosePhoto() {
        val granted = ContextCompat.checkSelfPermission(this, photoPermission) ==
                PackageManager.PERMISSION_GRANTED
        when {
            granted -> openGallery()
            shouldShowRequestPermissionRationale(photoPermission) -> {
                // Pernah ditolak: jelaskan dulu mengapa izin diperlukan
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.permission_title)
                    .setMessage(R.string.permission_rationale)
                    .setNegativeButton(R.string.btn_cancel) { _, _ -> onPermissionDenied() }
                    .setPositiveButton(R.string.btn_allow) { _, _ -> permissionLauncher.launch(photoPermission) }
                    .show()
            }
            else -> permissionLauncher.launch(photoPermission)
        }
    }

    private fun openGallery() {
        try {
            galleryLauncher.launch("image/*")
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.gallery_unavailable))
        }
    }

    /** Izin ditolak: beri informasi, aplikasi & penyimpanan profil tetap berjalan normal. */
    private fun onPermissionDenied() {
        // Setelah pernah diminta, rationale = false berarti pengguna memilih "jangan tanya lagi"
        val permanent = !shouldShowRequestPermissionRationale(photoPermission)
        if (permanent) {
            Snackbar.make(binding.root, R.string.permission_denied_permanent, Snackbar.LENGTH_LONG)
                .setAction(R.string.btn_settings) { openAppSettings() }
                .show()
        } else {
            Snackbar.make(binding.root, R.string.permission_denied, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", packageName, null))
            )
        } catch (e: ActivityNotFoundException) {
            // Perangkat tanpa halaman pengaturan aplikasi: abaikan, pesan sudah ditampilkan
        }
    }

    private fun renderPhoto(encoded: String) = with(binding) {
        btnRemovePhoto.isVisible = encoded.isNotEmpty()
        if (encoded == shownPhoto) return@with
        shownPhoto = encoded

        val bitmap = if (encoded.isEmpty()) null else ImageUtils.decodeBase64(encoded)
        if (bitmap != null) {
            ivAvatar.setImageBitmap(bitmap)
        } else {
            ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder)
        }
    }

    // ---------- Data profil ----------

    private fun renderProfile(state: Resource<GoalkeeperProfile?>) = with(binding) {
        // Isi form hanya sekali, supaya ketikan pengguna (dan rotasi layar) tidak tertimpa
        val profile = (state as? Resource.Success)?.data
        if (profile != null && !viewModel.formPopulated) {
            viewModel.formPopulated = true
            etName.setText(profile.fullName)
            etHeight.setText(formatNumber(profile.heightCm))
            etWeight.setText(formatNumber(profile.weightKg))
            actPosition.setText(profile.position, false)
            if (profile.dominantFoot == GoalkeeperProfile.FOOT_LEFT) rbLeft.isChecked = true else rbRight.isChecked = true
            viewModel.initPhoto(profile.photoBase64)
        }
    }

    private fun renderSave(state: SaveState) {
        val saving = state is SaveState.Saving
        binding.progressProfile.isVisible = saving
        binding.btnSaveProfile.isEnabled = !saving

        when (state) {
            is SaveState.Saved -> {
                Toast.makeText(this, state.message.asString(this), Toast.LENGTH_SHORT).show()
                viewModel.consumeSaveState()
                finish() // kembali ke halaman Profil yang menampilkan data terbaru
            }
            is SaveState.Error -> {
                showMessage(state.message.asString(this))
                viewModel.consumeSaveState()
            }
            else -> Unit
        }
    }

    private fun saveProfile() {
        val name = binding.etName.text?.toString().orEmpty().trim()
        val heightRaw = binding.etHeight.text?.toString().orEmpty()
        val weightRaw = binding.etWeight.text?.toString().orEmpty()

        val errors = ProfileValidator.validate(name, heightRaw, weightRaw)
        binding.tilName.error = errors.name?.asString(this)
        binding.tilHeight.error = errors.height?.asString(this)
        binding.tilWeight.error = errors.weight?.asString(this)
        if (errors.hasError) return

        val foot = if (binding.rbLeft.isChecked) GoalkeeperProfile.FOOT_LEFT else GoalkeeperProfile.FOOT_RIGHT
        val position = binding.actPosition.text?.toString().orEmpty()
            .ifBlank { GoalkeeperProfile.DEFAULT_POSITION }

        viewModel.saveProfile(
            GoalkeeperProfile(
                fullName = name,
                heightCm = ProfileValidator.parseDecimal(heightRaw) ?: 0.0,
                weightKg = ProfileValidator.parseDecimal(weightRaw) ?: 0.0,
                position = position,
                dominantFoot = foot,
                photoBase64 = viewModel.photo.value
            )
        )
    }

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}