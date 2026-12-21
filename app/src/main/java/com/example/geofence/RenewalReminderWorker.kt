package com.example.geofence

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BachatCardApplication
import com.example.domain.model.WalletCard
import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class RenewalReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            checkAndNotify(applicationContext, forcePreview = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "bachat_renewal_reminders"

        fun scheduleDaily(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<RenewalReminderWorker>(1, TimeUnit.DAYS).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun daysUntilRenewalMonth(renewalMonthText: String, today: LocalDate = LocalDate.now()): Long? {
            val month = parseMonth(renewalMonthText) ?: return null
            var target = LocalDate.of(today.year, month, 1)
            if (target.isBefore(today)) {
                target = target.plusYears(1)
            }
            return ChronoUnit.DAYS.between(today, target)
        }

        fun reminderWindowTag(daysUntilRenewal: Long): String? = when (daysUntilRenewal) {
            in 8..30 -> "30d"
            in 0..7 -> "7d"
            else -> null
        }

        internal fun parseMonth(raw: String): Month? {
            val clean = raw.trim().lowercase()
            if (clean.isEmpty()) return null
            return when {
                clean.startsWith("jan") -> Month.JANUARY
                clean.startsWith("feb") -> Month.FEBRUARY
                clean.startsWith("mar") -> Month.MARCH
                clean.startsWith("apr") -> Month.APRIL
                clean.startsWith("may") -> Month.MAY
                clean.startsWith("jun") -> Month.JUNE
                clean.startsWith("jul") -> Month.JULY
                clean.startsWith("aug") -> Month.AUGUST
                clean.startsWith("sep") -> Month.SEPTEMBER
                clean.startsWith("oct") -> Month.OCTOBER
                clean.startsWith("nov") -> Month.NOVEMBER
                clean.startsWith("dec") -> Month.DECEMBER
                else -> null
            }
        }

        suspend fun checkAndNotify(context: Context, forcePreview: Boolean): Int {
            val app = context.applicationContext as? BachatCardApplication ?: return 0
            val repo = app.container.repository
            val settings = repo.preferences.getSettingsSnapshot()
            if (!forcePreview && (!settings.notificationsEnabled || !settings.renewalRemindersEnabled)) {
                return 0
            }

            val today = LocalDate.now()
            repo.resetDueCardCycles(today)
            val cards = repo.getWalletCardsOnce().filter {
                it.isEnabled && it.hasFeeWaiverTracker && !it.feeWaived && it.renewalMonth.isNotBlank()
            }
            if (cards.isEmpty()) return 0

            val remindedKeys = repo.preferences.getLastRenewalRemindedKeys()
            var sentCount = 0

            for (card in cards) {
                val days = daysUntilRenewalMonth(card.renewalMonth, today) ?: continue
                val windowTag = reminderWindowTag(days)

                if (forcePreview) {
                    if (DealNotificationHelper.showRenewalReminderNotification(context, card, days)) {
                        sentCount++
                        break
                    }
                } else if (windowTag != null) {
                    val key = "${card.id}_${today.year}_${card.renewalMonth.lowercase()}_$windowTag"
                    if (key !in remindedKeys) {
                        if (DealNotificationHelper.showRenewalReminderNotification(context, card, days)) {
                            repo.preferences.addRenewalRemindedKey(key)
                            sentCount++
                        }
                    }
                }
            }
            return sentCount
        }
    }
}
