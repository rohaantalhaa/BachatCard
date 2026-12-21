package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.BachatCardApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.model.OrderType
import com.example.geofence.DealNotificationHelper
import com.example.geofence.GeoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class WidgetVerdictSnapshot(
    val brandLabel: String,
    val countryLabel: String,
    val merchantId: String,
    val merchantTitle: String,
    val verdictTitle: String,
    val badgeText: String,
    val subtitle: String,
    val isHighlightDeal: Boolean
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

        // Refined warm-white editorial palette matching the BachatCard app
        val warmCanvas = ColorProvider(Color(0xFFFAF9F6))
        val charcoalInk = ColorProvider(Color(0xFF111827))
        val mutedSlate = ColorProvider(Color(0xFF5A626E))
        val hairline = ColorProvider(Color(0xFFE2DFD6))
        val forestEmerald = ColorProvider(Color(0xFF047857))
        val emeraldTint = ColorProvider(Color(0xFFE6F2EE))
        val neutralPillBg = ColorProvider(Color(0xFFF1EFEA))

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(hairline)
                    .cornerRadius(22.dp)
                    .padding(1.dp)
                    .clickable(actionStartActivity(launchIntent))
            ) {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(warmCanvas)
                        .cornerRadius(21.dp)
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Header row: Brand Icon + BachatCard label left, Discount badge pill right
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Horizontal.Start,
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.bachat_logo_mark),
                            contentDescription = "BachatCard logo",
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier
                                .size(22.dp)
                                .cornerRadius(6.dp)
                        )
                        Spacer(modifier = GlanceModifier.width(7.dp))
                        Column {
                            Text(
                                text = snapshot.brandLabel,
                                style = TextStyle(
                                    color = charcoalInk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = snapshot.countryLabel,
                                style = TextStyle(
                                    color = mutedSlate,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Box(
                            modifier = GlanceModifier
                                .background(if (snapshot.isHighlightDeal) emeraldTint else neutralPillBg)
                                .cornerRadius(999.dp)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = snapshot.badgeText,
                                style = TextStyle(
                                    color = if (snapshot.isHighlightDeal) forestEmerald else charcoalInk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    // Subtle editorial hairline divider
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(hairline)
                    ) {}

                    Spacer(modifier = GlanceModifier.height(9.dp))

                    // Main Verdict Area
                    Text(
                        text = snapshot.merchantTitle,
                        style = TextStyle(
                            color = mutedSlate,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = GlanceModifier.height(1.dp))

                    Text(
                        text = snapshot.verdictTitle,
                        style = TextStyle(
                            color = charcoalInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = GlanceModifier.height(3.dp))

                    Text(
                        text = snapshot.subtitle,
                        style = TextStyle(
                            color = forestEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    private suspend fun buildSnapshot(context: Context): WidgetVerdictSnapshot {
        val app = context.applicationContext as? BachatCardApplication
            ?: return WidgetVerdictSnapshot(
                brandLabel = "BachatCard",
                countryLabel = "Pakistan • PKR",
                merchantId = "kfc_gulberg_lhr",
                merchantTitle = "Your Best Card Today",
                verdictTitle = "Tap to open Radar",
                badgeText = "READY",
                subtitle = "Compare local & FX offers",
                isHighlightDeal = false
            )

        val repo = app.container.repository
        val settings = repo.preferences.getSettingsSnapshot()
        val cards = repo.getWalletCardsOnce()
        val activeCards = cards.filter { it.isEnabled }
        val activeCountry = settings.activeCountry
        val countryLabel = "${activeCountry.displayName} • ${activeCountry.currencyCode}"
        val merchants = repo.getMerchants().filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true)
        }.ifEmpty { repo.getMerchants() }
        val deals = repo.getDeals().filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true) ||
                it.countryCode.equals("GLOBAL", ignoreCase = true)
        }

        if (activeCards.isEmpty()) {
            val topDeal = deals.maxByOrNull { it.discountPercent }
            return WidgetVerdictSnapshot(
                brandLabel = "BachatCard",
                countryLabel = countryLabel,
                merchantId = "",
                merchantTitle = if (topDeal != null) "Up to ${topDeal.discountPercent}% off nearby" else settings.selectedCity,
                verdictTitle = "Add Your Cards",
                badgeText = "+ WALLET",
                subtitle = "Tap to match deals to your wallet",
                isHighlightDeal = false
            )
        }

        val coords = GeoUtils.cityFallbackCoordinates(settings.selectedCity)
        val nearest = merchants.firstOrNull { it.id == settings.lastDetectedMerchantId }
            ?: merchants.minByOrNull { GeoUtils.distanceMeters(coords.first, coords.second, it.latitude, it.longitude) }
            ?: return WidgetVerdictSnapshot(
                brandLabel = "BachatCard",
                countryLabel = countryLabel,
                merchantId = "",
                merchantTitle = settings.selectedCity,
                verdictTitle = "Open Radar",
                badgeText = "${activeCards.size} CARDS",
                subtitle = "Tap to compare bank offers",
                isHighlightDeal = false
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
                brandLabel = "BachatCard",
                countryLabel = countryLabel,
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Use ${best.card.bank} ${best.card.network}",
                badgeText = "${best.deal.discountPercent}% OFF",
                subtitle = "Saves ${DealNotificationHelper.formatMoney(best.savedAmount, activeCountry.currencyCode)} on 3k bill",
                isHighlightDeal = true
            )
        } else if (better != null) {
            WidgetVerdictSnapshot(
                brandLabel = "BachatCard",
                countryLabel = countryLabel,
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Best: ${better.recommendedCardTitle}",
                badgeText = "${better.deal.discountPercent}% OFF",
                subtitle = "Unmatched deal — tap to view",
                isHighlightDeal = true
            )
        } else {
            WidgetVerdictSnapshot(
                brandLabel = "BachatCard",
                countryLabel = countryLabel,
                merchantId = nearest.id,
                merchantTitle = "${nearest.brandName} • ${nearest.city}",
                verdictTitle = "Tap for Radar & FX",
                badgeText = "${activeCards.size} ACTIVE",
                subtitle = "Ready in ${settings.selectedCity}",
                isHighlightDeal = false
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
