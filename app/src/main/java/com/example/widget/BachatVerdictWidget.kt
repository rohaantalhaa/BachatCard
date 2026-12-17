package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.BachatCardApplication
import com.example.MainActivity
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.model.OrderType
import com.example.geofence.DealNotificationHelper
import com.example.geofence.GeoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class WidgetVerdictSnapshot(
    val headerLabel: String,
    val merchantId: String,
    val merchantTitle: String,
    val verdictTitle: String,
    val badgeText: String,
    val subtitle: String
)

class BachatVerdictWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            buildSnapshot(context)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(DealNotificationHelper.EXTRA_MERCHANT_ID, snapshot.merchantId)
        }

        val inkBlack = ColorProvider(Color(0xFF111214))
        val paperWhite = ColorProvider(Color(0xFFFAFAFB))
        val mutedSlate = ColorProvider(Color(0xFF6B7280))
        val emerald = ColorProvider(Color(0xFF16A34A))

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(paperWhite)
                    .cornerRadius(18.dp)
                    .clickable(actionStartActivity(launchIntent))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Horizontal.Start,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(inkBlack)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = snapshot.headerLabel,
                            style = TextStyle(
                                color = paperWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(inkBlack)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = snapshot.badgeText,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFFFFFFF)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Text(
                    text = snapshot.merchantTitle,
                    style = TextStyle(
                        color = mutedSlate,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )

                Text(
                    text = snapshot.verdictTitle,
                    style = TextStyle(
                        color = inkBlack,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.height(2.dp))

                Text(
                    text = snapshot.subtitle,
                    style = TextStyle(
                        color = emerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }

    private suspend fun buildSnapshot(context: Context): WidgetVerdictSnapshot {
        val app = context.applicationContext as? BachatCardApplication
            ?: return WidgetVerdictSnapshot(
                headerLabel = "BACHATCARD",
                merchantId = "kfc_gulberg_lhr",
                merchantTitle = "KFC • Gulberg",
                verdictTitle = "Tap for Best Card",
                badgeText = "READY",
                subtitle = "Open Radar for live verdict"
            )

        val repo = app.container.repository
        val settings = repo.preferences.getSettingsSnapshot()
        val cards = repo.getWalletCardsOnce()
        val activeCountry = settings.activeCountry
        val merchants = repo.getMerchants().filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true)
        }.ifEmpty { repo.getMerchants() }
        val deals = repo.getDeals().filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true) ||
                it.countryCode.equals("GLOBAL", ignoreCase = true)
        }

        val coords = GeoUtils.cityFallbackCoordinates(settings.selectedCity)
        val nearest = merchants.firstOrNull { it.id == settings.lastDetectedMerchantId }
            ?: merchants.minByOrNull { GeoUtils.distanceMeters(coords.first, coords.second, it.latitude, it.longitude) }
            ?: return WidgetVerdictSnapshot(
                headerLabel = "BACHATCARD • ${activeCountry.code}",
                merchantId = "kfc_gulberg_lhr",
                merchantTitle = settings.selectedCity,
                verdictTitle = "Add Wallet Cards",
                badgeText = "${cards.size} CARDS",
                subtitle = "Tap to compare bank deals"
            )

        val rec = CardRecommenderEngine.recommend(
            merchantBrandId = nearest.brandId,
            ownedCards = cards,
            allDeals = deals,
            billAmountPkr = 3000,
            dayOfWeek = LocalDate.now().dayOfWeek,
            orderType = OrderType.DINE_IN,
            city = if (activeCountry.code == "PK") settings.selectedCity else "All",
            countryCode = activeCountry.code
        )

        val best = rec.bestWalletMatch
        val better = rec.betterUnownedOptions.firstOrNull()
        return if (best != null && best.savedAmount > 0) {
            WidgetVerdictSnapshot(
                headerLabel = "BACHATCARD • ${activeCountry.code}",
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Use ${best.card.shortTitle}",
                badgeText = "${best.deal.discountPercent}% OFF",
                subtitle = "Saves ${DealNotificationHelper.formatMoney(best.savedAmount, activeCountry.currencyCode)} on 3k"
            )
        } else if (better != null) {
            WidgetVerdictSnapshot(
                headerLabel = "BACHATCARD • ${activeCountry.code}",
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Best: ${better.recommendedCardTitle}",
                badgeText = "${better.deal.discountPercent}% OFF",
                subtitle = "Tap to view deal or add card"
            )
        } else {
            WidgetVerdictSnapshot(
                headerLabel = "BACHATCARD • ${activeCountry.code}",
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Tap for Radar & FX",
                badgeText = "${cards.count { it.isEnabled }} ACTIVE",
                subtitle = "Ready for ${settings.selectedCity}"
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching { BachatVerdictWidget().updateAll(context) }
        }
    }
}

class BachatVerdictWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BachatVerdictWidget()
}
