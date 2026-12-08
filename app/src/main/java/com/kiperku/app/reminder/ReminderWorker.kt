package com.kiperku.app.reminder

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

/** Dijalankan WorkManager setiap hari pada jam yang dipilih pengguna. */
class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        if (ReminderPreferences.isEnabled(applicationContext)) {
            NotificationHelper.showTrainingReminder(applicationContext)
        }
        return Result.success()
    }
}
