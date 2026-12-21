package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BachatCardApplication
import com.example.widget.BachatVerdictWidget
import java.util.concurrent.TimeUnit

class DealsSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BachatCardApplication ?: return Result.success()
        val outcome = app.container.dealsSyncManager.syncRelevantCountries(force = true)
        if (outcome is DealsSyncOutcome.Updated) {
            runCatching { BachatVerdictWidget.refreshAll(applicationContext) }
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "bachat_cdn_daily_sync"

        fun schedulePeriodicSync(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()

                val request = PeriodicWorkRequestBuilder<DealsSyncWorker>(24, TimeUnit.HOURS)
                    .setConstraints(constraints)
                    .build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}
