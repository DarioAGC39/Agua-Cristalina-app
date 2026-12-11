package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class AguaReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (HydrationNotificationHelper.canSendRandomNotificationNow(applicationContext)) {
            HydrationNotificationHelper.showPlayfulNotification(applicationContext)
        }
        HydrationNotificationHelper.scheduleNextRandomReminder(
            context = applicationContext,
            forceReschedule = true
        )
        return Result.success()
    }
}
