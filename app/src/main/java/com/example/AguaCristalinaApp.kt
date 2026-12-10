package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.OperationsRepository
import com.example.data.repository.PlantCashFinanceRepository
import com.example.notifications.HydrationNotificationHelper

class AguaCristalinaApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val authRepository: AuthRepository by lazy { AuthRepository(database) }
    val operationsRepository: OperationsRepository by lazy { OperationsRepository(database) }
    val plantFinanceRepository: PlantCashFinanceRepository by lazy { PlantCashFinanceRepository(database, operationsRepository) }

    override fun onCreate() {
        super.onCreate()
        HydrationNotificationHelper.ensureChannel(this)
        if (HydrationNotificationHelper.isEnabled(this)) {
            HydrationNotificationHelper.scheduleReminders(this, forceUpdate = false)
        }
    }
}
