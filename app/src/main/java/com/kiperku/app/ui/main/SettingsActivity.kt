package com.kiperku.app.ui.main

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.kiperku.app.R
import com.kiperku.app.databinding.ActivitySettingsBinding
import com.kiperku.app.reminder.NotificationHelper
import com.kiperku.app.reminder.ReminderPreferences
import com.kiperku.app.reminder.ReminderScheduler
import com.kiperku.app.utils.ThemePreference
import kotlinx.coroutines.launch

/**
 * Pengaturan aplikasi: mode gelap + pengingat latihan harian (notifikasi lokal terjadwal).
 * Izin notifikasi (Android 13+) diminta saat runtime; bila ditolak aplikasi tetap berjalan normal.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    /** Aksi yang menunggu hasil permintaan izin (mengaktifkan pengingat atau notifikasi uji). */
    private var actionAfterGrant: (() -> Unit)? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val action = actionAfterGrant
            actionAfterGrant = null
            if (granted) action?.invoke() else onNotificationPermissionDenied()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        setupDarkMode()
        setupReminder()
    }

    // ---------- Mode gelap ----------

    private fun setupDarkMode() {
        val nightNow = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        binding.switchDarkMode.isChecked = nightNow
        binding.switchDarkMode.setOnCheckedChangeListener { _, checked ->
            ThemePreference.setDarkMode(this, checked) // Activity dibuat ulang otomatis
        }
    }

    // ---------- Pengingat latihan ----------

    private fun setupReminder() {
        // Izin bisa dicabut dari pengaturan sistem: bila begitu, matikan pengingat agar konsisten
        if (ReminderPreferences.isEnabled(this) && !NotificationHelper.hasPermission(this)) {
            ReminderPreferences.setEnabled(this, false)
            ReminderScheduler.cancel(this)
        }

        showReminderSwitch(ReminderPreferences.isEnabled(this))
        updateTimeButton()

        binding.btnReminderTime.setOnClickListener { showTimePicker() }
        binding.btnTestNotification.setOnClickListener { sendTestNotification() }

    }
    /** Mengubah posisi switch tanpa memicu listener. */
    private fun showReminderSwitch(checked: Boolean) = with(binding.switchReminder) {
        setOnCheckedChangeListener(null)
        isChecked = checked
        setOnCheckedChangeListener { _, isOn -> if (isOn) enableReminder() else disableReminder() }
    }

    private fun enableReminder() {
        withNotificationPermission {
            ReminderPreferences.setEnabled(this, true)
            ReminderScheduler.schedule(this, ReminderPreferences.hour(this), ReminderPreferences.minute(this))
            showReminderSwitch(true)
            showMessage(getString(R.string.reminder_enabled, ReminderPreferences.formattedTime(this)))
        }
    }

    private fun disableReminder() {
        ReminderPreferences.setEnabled(this, false)
        ReminderScheduler.cancel(this)
        showMessage(getString(R.string.reminder_disabled))
    }

    private fun showTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(ReminderPreferences.hour(this))
            .setMinute(ReminderPreferences.minute(this))
            .setTitleText(R.string.settings_reminder_time_title)
            .build()
        picker.addOnPositiveButtonClickListener {
            ReminderPreferences.setTime(this, picker.hour, picker.minute)
            updateTimeButton()
            if (ReminderPreferences.isEnabled(this)) {
                ReminderScheduler.schedule(this, picker.hour, picker.minute)
                showMessage(getString(R.string.reminder_enabled, ReminderPreferences.formattedTime(this)))
            }
        }
        picker.show(supportFragmentManager, "reminder_time_picker")
    }

    private fun updateTimeButton() {
        binding.btnReminderTime.text =
            getString(R.string.settings_reminder_time, ReminderPreferences.formattedTime(this))
    }

    private fun sendTestNotification() {
        withNotificationPermission {
            if (NotificationHelper.showTrainingReminder(this)) {
                showMessage(getString(R.string.notif_test_sent))
            }
        }
    }

    // ---------- Izin notifikasi (runtime) ----------

    /** Menjalankan [action] bila izin sudah ada; bila belum, minta izin dulu. */
    private fun withNotificationPermission(action: () -> Unit) {
        if (NotificationHelper.hasPermission(this)) {
            action()
        } else {
            actionAfterGrant = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Izin ditolak: beri informasi; aplikasi tetap normal dan pengingat tidak diaktifkan. */
    private fun onNotificationPermissionDenied() {
        showReminderSwitch(ReminderPreferences.isEnabled(this))

        // Setelah pernah diminta, rationale = false berarti pengguna memilih "jangan tanya lagi"
        val permanent = !ActivityCompat.shouldShowRequestPermissionRationale(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        )
        if (permanent) {
            Snackbar.make(binding.root, R.string.notif_permission_denied_permanent, Snackbar.LENGTH_LONG)
                .setAction(R.string.btn_settings) { openAppSettings() }
                .show()
        } else {
            Snackbar.make(binding.root, R.string.notif_permission_denied, Snackbar.LENGTH_LONG).show()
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

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }
}
