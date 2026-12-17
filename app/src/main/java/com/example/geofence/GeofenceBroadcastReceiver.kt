package com.example.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.BachatCardApplication
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.model.OrderType
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return

        val transition = geofencingEvent.geofenceTransition
        if (transition != Geofence.GEOFENCE_TRANSITION_DWELL &&
            transition != Geofence.GEOFENCE_TRANSITION_ENTER
        ) {
            return
        }

        val triggeredIds = geofencingEvent.triggeringGeofences
            ?.map { it.requestId }
            .orEmpty()
        if (triggeredIds.isEmpty()) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? BachatCardApplication ?: run {
            pendingResult.finish()
            return
        }
        val repository = app.container.repository

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = repository.preferences.getSettingsSnapshot()
                if (!settings.notificationsEnabled) return@launch

                if (settings.quietHoursEnabled) {
                    val nowHour = LocalTime.now().hour
                    if (GeoUtils.isInsideQuietHours(
                            nowHour,
                            settings.quietStartHour,
                            settings.quietEndHour
                        )
                    ) {
                        return@launch
                    }
                }

                val merchants = repository.getMerchants()
                val merchant = triggeredIds.firstNotNullOfOrNull { id ->
                    merchants.firstOrNull { it.id == id }
                } ?: return@launch

                if (merchant.category !in settings.enabledCategories) return@launch

                // 6-hour per-merchant cooldown check
                if (repository.isMerchantOnCooldown(merchant.brandId)) return@launch

                val walletCards = repository.getWalletCardsOnce()
                val deals = repository.getDeals()
                val benchmarkBill = when (merchant.category) {
                    "Grocery" -> 5000
                    "Fuel" -> 4000
                    "Health" -> 4000
                    "Cinema" -> 2400
                    else -> 3000
                }

                val recommendation = CardRecommenderEngine.recommend(
                    merchantBrandId = merchant.brandId,
                    ownedCards = walletCards,
                    allDeals = deals,
                    billAmountPkr = benchmarkBill,
                    dayOfWeek = LocalDate.now().dayOfWeek,
                    orderType = OrderType.DINE_IN,
                    city = merchant.city,
                    countryCode = merchant.countryCode
                )

                repository.preferences.setLastDetectedMerchantId(merchant.id)
                val posted = DealNotificationHelper.showMerchantDealNotification(
                    context = context,
                    merchant = merchant,
                    result = recommendation
                )
                if (posted) {
                    repository.markMerchantNotified(merchant.brandId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
