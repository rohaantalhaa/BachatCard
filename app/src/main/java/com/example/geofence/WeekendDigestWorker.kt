package com.example.geofence

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BachatCardApplication
import com.example.domain.engine.CardRecommenderEngine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.concurrent.TimeUnit

class WeekendDigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            sendDigestIfDue(applicationContext, forcePreview = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "bachat_weekend_digest"
        private const val DEFAULT_DIGEST_BILL_PKR = 3000

        fun schedulePeriodic(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<WeekendDigestWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        suspend fun sendDigestIfDue(context: Context, forcePreview: Boolean): Boolean {
            val app = context.applicationContext as? BachatCardApplication ?: return false
            val repo = app.container.repository
            val settings = repo.preferences.getSettingsSnapshot()

            val today = LocalDate.now()
            val nowTime = LocalTime.now()
            val weekKey = "${today.year}-W${today.get(WeekFields.of(Locale.US).weekOfWeekBasedYear())}"

            if (!forcePreview) {
                if (!settings.notificationsEnabled || !settings.weekendDigestEnabled) return false
                if (today.dayOfWeek != DayOfWeek.FRIDAY || nowTime.hour < 17) return false
                if (repo.preferences.getLastWeekendDigestKey() == weekKey) return false
            }

            val activeCards = repo.getWalletCardsOnce().filter { it.isEnabled }
            if (activeCards.isEmpty()) return false

            val activeCountry = settings.activeCountry
            val deals = repo.getDeals().filter {
                it.countryCode.equals(activeCountry.code, ignoreCase = true) ||
                    it.countryCode.equals("GLOBAL", ignoreCase = true)
            }

            val weekendMatches = deals.filter { deal ->
                val isDiningOrCinema = deal.category.equals("Dining", true) || deal.category.equals("Cinema", true)
                val validWeekend = deal.validDays.isEmpty() ||
                    deal.validDays.any { it.equals("FRI", true) || it.equals("SAT", true) || it.equals("SUN", true) }
                isDiningOrCinema && validWeekend && activeCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }
            }.sortedWith(
                compareByDescending<com.example.domain.model.BankDeal> {
                    CardRecommenderEngine.calculateExactSavingsAmount(DEFAULT_DIGEST_BILL_PKR, it)
                }.thenByDescending { it.discountPercent }
            )

            val expiringSoon = deals.count { deal ->
                (deal.endsInDays ?: 99) in 0..3 && activeCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }
            }

            val lines = weekendMatches.distinctBy { it.merchantId }.take(3).map { deal ->
                "• ${deal.merchantName}: ${deal.discountPercent}% off (${deal.bank})"
            }
            if (lines.isEmpty()) return false

            val sent = DealNotificationHelper.showWeekendDigestNotification(context, lines, expiringSoon)
            if (sent && !forcePreview) {
                repo.preferences.setLastWeekendDigestKey(weekKey)
            }
            return sent
        }
    }
}
