package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class AguaReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!HydrationNotificationHelper.isEnabled(applicationContext)) {
            return Result.success()
        }
        if (!HydrationNotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        if (!HydrationNotificationHelper.isDaytimeInColombia()) {
            return Result.success()
        }
        HydrationNotificationHelper.showPlayfulNotification(applicationContext, isTest = false)
        return Result.success()
    }
}
