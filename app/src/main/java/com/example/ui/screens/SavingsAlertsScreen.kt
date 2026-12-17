package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeMode
import com.example.domain.model.MerchantCategory
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.components.EditorialGoalRing
import com.example.ui.components.EditorialLineChart
import com.example.ui.components.EditorialSegmentedBar
import com.example.ui.components.SleekPill
import com.example.ui.components.SleekSwitch
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.NumericHeroStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val pakistanCities = listOf("Lahore", "Karachi", "Islamabad", "Rawalpindi", "Multan", "Faisalabad")
private val dwellOptions = listOf(1, 2, 3, 5)
private val weekLabels = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsAlertsScreen(
    uiState: BachatUiState,
    onOpenCountryTravelSheet: () -> Unit,
    onSyncCdnNow: () -> Unit,
    onUpdateCdnBaseUrl: (String) -> Unit,
    onLogTripExpense: (merchantName: String, category: String, foreignAmount: Double, foreignCurrencyCode: String, tripLabel: String, card: WalletCard?) -> Unit,
    onCheckNewOffers: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSyncGeofences: () -> Unit,
    onClearCooldowns: () -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onDwellMinutesChange: (Int) -> Unit,
    onToggleCategory: (String) -> Unit,
    onQuietHoursToggle: (Boolean) -> Unit,
    onCityChange: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onDeleteSavingsRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val settings = uiState.settings
    val context = LocalContext.current
    val checklist = uiState.travelChecklist
    var showLogTripSheet by remember { mutableStateOf(false) }
    var showCdnDialog by remember { mutableStateOf(false) }

    // Build 7-day line chart series from history (plus gentle baseline when empty so chart stays crisp)
    val weekSeries = if (uiState.savingsHistory.isEmpty()) {
        listOf(0.4f, 0.7f, 1.2f, 1.5f, 1.4f, 1.9f, 2.2f)
    } else {
        val base = uiState.savingsHistory.take(7).map { it.savedAmountPkr.toFloat() }.reversed()
        List(7) { idx -> base.getOrElse(idx) { base.lastOrNull() ?: 100f } }
    }
    val prevWeekSeries = weekSeries.mapIndexed { i, v -> v * (0.65f + (i % 2) * 0.15f) }

    val activeCardCount = uiState.walletCards.count { it.isEnabled }
    val lowFxReadyCount = uiState.walletCards.count { it.isEnabled && it.fxMarkupPercent <= 1.5 }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Screen 3 "Statistics" Header Row + Share
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("total_savings_hero"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Statistics",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "PKR ${DealNotificationHelper.formatPkr(uiState.totalSavedPkr)} saved • ${uiState.savingsHistory.size} logged",
                        style = NumericHeroStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                        color = bachatColors.savingsAccent
                    )
                }

                if (uiState.totalSavedPkr > 0) {
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                append("I've saved PKR ${DealNotificationHelper.formatPkr(uiState.totalSavedPkr)} ")
                                append("across ${uiState.savingsHistory.size} purchases using BachatCard!")
                                uiState.topSavingCardTitle?.let { append(" Top card: $it.") }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Savings"))
                        },
                        modifier = Modifier.testTag("share_savings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share savings summary",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Screen 3 Dual-Line Chart ("Week" vs "Last Week")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Week ▾",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "— LAST WEEK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EditorialLineChart(
                    currentValues = weekSeries,
                    previousValues = prevWeekSeries,
                    labels = weekLabels
                )
            }
        }

        // Screen 3 Circular Progress Rings (Savings Goal / Wallet Active / FX Ready)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val goalPurchases = 7
                    val loggedCount = uiState.savingsHistory.size.coerceAtMost(goalPurchases)
                    EditorialGoalRing(
                        title = "Weekly Saves",
                        valueText = "$loggedCount / $goalPurchases",
                        fraction = (loggedCount.toFloat() / goalPurchases.toFloat()).coerceAtLeast(0.14f)
                    )
                    EditorialGoalRing(
                        title = "Active Cards",
                        valueText = "$activeCardCount / ${uiState.walletCards.size.coerceAtLeast(1)}",
                        fraction = (activeCardCount.toFloat() / uiState.walletCards.size.coerceAtLeast(1).toFloat())
                    )
                    EditorialGoalRing(
                        title = "Low-FX Ready",
                        valueText = "$lowFxReadyCount / ${activeCardCount.coerceAtLeast(1)}",
                        fraction = (lowFxReadyCount.toFloat() / activeCardCount.coerceAtLeast(1).toFloat()).coerceAtLeast(0.15f)
                    )
                }
            }
        }

        // Category Breakdown Segmented Bars
        if (uiState.categorySavingsBreakdown.isNotEmpty() && uiState.totalSavedPkr > 0) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "By Category",
                            style = MaterialTheme.typography.titleSmall
                        )
                        uiState.categorySavingsBreakdown.take(4).forEach { (category, amount) ->
                            val segments = ((amount.toFloat() / uiState.totalSavedPkr.toFloat()) * 7f)
                                .toInt()
                                .coerceIn(1, 7)
                            EditorialSegmentedBar(
                                label = category,
                                filledSegments = segments,
                                trailingText = "PKR ${DealNotificationHelper.formatPkr(amount)}"
                            )
                        }
                    }
                }
            }
        }

        // Travel Readiness Checklist Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("travel_checklist_card"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FlightTakeoff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(15.dp)
                            )
                            Text("Travel Checklist", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = if (settings.travelModeEnabled) "${settings.activeCountry.flagEmoji} ${settings.activeCountry.displayName}" else "Configure",
                            style = MaterialTheme.typography.labelMedium,
                            color = bachatColors.savingsAccent,
                            modifier = Modifier
                                .clickable(onClick = onOpenCountryTravelSheet)
                                .testTag("open_travel_checklist_config")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    ChecklistRow(
                        label = "Best Low-FX Card",
                        value = checklist.bestLowFxCard?.let { "${it.shortTitle} (${it.fxMarkupPercent}% FX)" } ?: "Add a card"
                    )
                    ChecklistRow(
                        label = "Airport Lounges",
                        value = if (checklist.loungeCards.isEmpty()) "None in Wallet" else checklist.loungeCards.joinToString(", ") { it.bank }
                    )
                    ChecklistRow(
                        label = "Top Travel Rewards",
                        value = checklist.bestRewardCard?.let { "${it.shortTitle} (${it.rewardRatePercent}% back)" } ?: "Add a card"
                    )
                }
            }
        }

        // Trip Expense Log Card (Dual-Currency Totals + FX Saved)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_expense_log_card"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Trip Expense Log", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Spent PKR ${DealNotificationHelper.formatPkr(uiState.totalTripSpendPkr)} • FX saved PKR ${DealNotificationHelper.formatPkr(uiState.totalTripFxSavedPkr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = bachatColors.savingsAccent
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(28.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(bachatColors.inkCapsuleBg)
                                .clickable { showLogTripSheet = true }
                                .padding(horizontal = 11.dp)
                                .testTag("open_log_trip_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = bachatColors.inkCapsuleFg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Log Trip",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bachatColors.inkCapsuleFg
                                )
                            }
                        }
                    }

                    if (uiState.tripExpenses.isEmpty()) {
                        Text(
                            text = "No trip expenses logged yet. Log AED, GBP, SAR, or USD purchases to track FX savings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        uiState.tripExpenses.take(3).forEach { trip ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${trip.merchantName} • ${trip.tripLabel.ifBlank { trip.cardSummary }}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "${trip.foreignCurrencyCode} ${trip.foreignAmount.roundToInt()} ≈ PKR ${DealNotificationHelper.formatPkr(trip.billAmountPkr)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (trip.fxSavingsPkr > 0) {
                                    Text(
                                        text = "+PKR ${DealNotificationHelper.formatPkr(trip.fxSavingsPkr)} FX",
                                        style = NumericBadgeStyle,
                                        color = bachatColors.savingsAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Grouped Settings
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    CompactSettingRow(
                        title = "Country & Travel Mode",
                        value = if (settings.travelModeEnabled) "✈️ ${settings.activeCountry.displayName}" else "${settings.homeCountry.flagEmoji} ${settings.homeCountry.displayName}",
                        testTag = "settings_country_travel_row",
                        onClick = onOpenCountryTravelSheet
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Arrival Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "6h cooldown per merchant",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SleekSwitch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onNotificationsToggle,
                            modifier = Modifier.testTag("notifications_enabled_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quiet Hours (${settings.quietStartHour}:00–0${settings.quietEndHour}:00)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Silence overnight alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SleekSwitch(
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = onQuietHoursToggle,
                            modifier = Modifier.testTag("quiet_hours_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    CompactSettingRow(
                        title = "Dwell Time",
                        value = "${settings.dwellMinutes} min",
                        testTag = "dwell_${settings.dwellMinutes}_chip",
                        onClick = {
                            val nextIdx = (dwellOptions.indexOf(settings.dwellMinutes) + 1) % dwellOptions.size
                            onDwellMinutesChange(dwellOptions[nextIdx])
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    CompactSettingRow(
                        title = "Home City",
                        value = settings.selectedCity,
                        testTag = "settings_city_cycle",
                        onClick = {
                            val idx = pakistanCities.indexOfFirst { it.equals(settings.selectedCity, ignoreCase = true) }
                            onCityChange(pakistanCities[(idx + 1) % pakistanCities.size])
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    CompactSettingRow(
                        title = "Appearance",
                        value = settings.themeMode.label,
                        testTag = "theme_mode_cycle",
                        onClick = {
                            val next = AppThemeMode.entries[(settings.themeMode.ordinal + 1) % AppThemeMode.entries.size]
                            onThemeModeChange(next)
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Alert Categories",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MerchantCategory.entries.forEach { category ->
                                val enabled = category.displayName in settings.enabledCategories
                                SleekPill(
                                    text = category.displayName,
                                    selected = enabled,
                                    onClick = { onToggleCategory(category.displayName) },
                                    modifier = Modifier.testTag("alert_cat_${category.name.lowercase()}"),
                                    selectedBg = bachatColors.inkCapsuleBg,
                                    selectedFg = bachatColors.inkCapsuleFg
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !uiState.isSyncingDeals, onClick = onSyncCdnNow)
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("sync_cdn_deals_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (uiState.isSyncingDeals) "Syncing manifest..." else "Sync Deals CDN Now",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = settings.lastDealsSyncStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "v${settings.versionForCountry(settings.activeCountry.code)} • Edit",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = bachatColors.savingsAccent,
                            modifier = Modifier
                                .clickable { showCdnDialog = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("edit_cdn_url_button")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCheckNewOffers)
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("check_new_offers_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = bachatColors.savingsAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Check New Offers (Simulate Sync)",
                            style = MaterialTheme.typography.labelLarge,
                            color = bachatColors.savingsAccent
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSendTestNotification)
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("test_notification_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Send Test Arrival Notification",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outline)

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onSyncGeofences)
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .testTag("sync_geofences_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Sync 80 Spots", style = MaterialTheme.typography.labelMedium)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onClearCooldowns)
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .testTag("reset_cooldowns_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Reset Cooldown", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (uiState.savingsHistory.isNotEmpty()) {
            item {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            items(uiState.savingsHistory, key = { it.id }) { record ->
                val dateLabel = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
                    .format(Date(record.timestamp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_history_item_${record.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon(record.category),
                                contentDescription = record.category,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${record.merchantName} • ${record.cardSummary}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "$dateLabel • PKR ${DealNotificationHelper.formatPkr(record.billAmountPkr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "+${DealNotificationHelper.formatPkr(record.savedAmountPkr)}",
                            style = NumericBadgeStyle,
                            color = bachatColors.savingsAccent
                        )

                        IconButton(
                            onClick = { onDeleteSavingsRecord(record.id) },
                            modifier = Modifier.testTag("delete_history_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete history item",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogTripSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var merchantInput by remember { mutableStateOf("") }
        var amountInput by remember { mutableStateOf("") }
        var selectedCurrency by remember { mutableStateOf(settings.activeCountry.currencyCode.let { if (it == "PKR") "AED" else it }) }
        var tripLabelInput by remember { mutableStateOf(settings.activeCountry.displayName) }
        var selectedCard by remember { mutableStateOf(uiState.walletCards.firstOrNull { it.isEnabled }) }
        val tripCurrencies = listOf("AED", "SAR", "GBP", "USD", "SGD", "MYR", "TRY")

        ModalBottomSheet(
            onDismissRequest = { showLogTripSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Log Trip Expense", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = merchantInput,
                    onValueChange = { merchantInput = it.take(36) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Merchant / Place (e.g. Dubai Mall)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw -> amountInput = raw.filter { it.isDigit() || it == '.' }.take(8) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Amount ($selectedCurrency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = tripLabelInput,
                        onValueChange = { tripLabelInput = it.take(24) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Trip Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tripCurrencies.forEach { curr ->
                        SleekPill(
                            text = curr,
                            selected = selectedCurrency == curr,
                            onClick = { selectedCurrency = curr },
                            selectedBg = bachatColors.inkCapsuleBg,
                            selectedFg = bachatColors.inkCapsuleFg
                        )
                    }
                }
                if (uiState.walletCards.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.walletCards.forEach { card ->
                            SleekPill(
                                text = "${card.bank} (${card.fxMarkupPercent}% FX)",
                                selected = selectedCard?.id == card.id,
                                onClick = { selectedCard = card },
                                selectedBg = bachatColors.inkCapsuleBg,
                                selectedFg = bachatColors.inkCapsuleFg
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showLogTripSheet = false }) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .clickable {
                                val amt = amountInput.toDoubleOrNull() ?: 0.0
                                if (merchantInput.isNotBlank() && amt > 0.0) {
                                    onLogTripExpense(
                                        merchantInput,
                                        "Travel",
                                        amt,
                                        selectedCurrency,
                                        tripLabelInput,
                                        selectedCard
                                    )
                                    showLogTripSheet = false
                                }
                            }
                            .padding(horizontal = 18.dp)
                            .testTag("confirm_log_trip_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Expense",
                            style = MaterialTheme.typography.labelLarge,
                            color = bachatColors.inkCapsuleFg
                        )
                    }
                }
            }
        }
    }

    if (showCdnDialog) {
        var urlText by remember { mutableStateOf(settings.cdnBaseUrl) }
        AlertDialog(
            onDismissRequest = { showCdnDialog = false },
            title = { Text("GitHub / Cloudflare CDN URL") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Base URL ending with /data/") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateCdnBaseUrl(urlText)
                        showCdnDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCdnDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChecklistRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CompactSettingRow(
    title: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Change $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
