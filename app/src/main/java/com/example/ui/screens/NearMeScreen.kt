package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.FxRecommendationResult
import com.example.domain.engine.MissedDealOption
import com.example.domain.engine.WalletCardMatch
import com.example.domain.model.AppCountry
import com.example.domain.model.OrderType
import com.example.domain.model.globalOnlineMerchants
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.NearbyMerchantPreview
import com.example.ui.RadarMode
import com.example.ui.components.EditorialSegmentedBar
import com.example.ui.components.ReceiptScannerSheet
import com.example.ui.components.SleekPill
import com.example.ui.components.WalletCardCompactTile
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.NumericHeroStyle
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val pkrBillPresets = listOf("1500" to "1.5k", "3000" to "3k", "5000" to "5k", "10000" to "10k")
private val foreignBillPresets = listOf("50" to "50", "100" to "100", "250" to "250", "500" to "500")
private val onlineCurrencies = listOf("USD", "AED", "GBP", "SAR", "PKR")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearMeScreen(
    uiState: BachatUiState,
    onAcceptGpsCountryPrompt: () -> Unit,
    onDismissGpsCountryPrompt: () -> Unit,
    onRadarModeChange: (RadarMode) -> Unit,
    onSelectOnlineBrand: (String) -> Unit,
    onOnlineAmountChange: (String) -> Unit,
    onOnlineCurrencyChange: (String) -> Unit,
    onLogFxSavings: () -> Unit,
    onSimulateBrand: (String) -> Unit,
    onSelectMerchant: (String) -> Unit,
    onBillAmountChange: (String) -> Unit,
    onSplitCountChange: (Int) -> Unit,
    onApplyScannedReceipt: (brandId: String?, amountText: String) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onDayOfWeekChange: (DayOfWeek) -> Unit,
    onLogSavings: () -> Unit,
    onQuickAddCard: (bank: String, network: String, type: String, tier: String) -> Unit,
    onNavigateToCards: () -> Unit,
    onRequestForegroundLocation: () -> Unit,
    onRequestBackgroundLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onSyncGeofences: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val haptic = LocalHapticFeedback.current
    val settings = uiState.settings
    val activeCountry = settings.activeCountry
    val activeMerchant = uiState.activeMerchant
    val recommendation = uiState.recommendation
    var showAllBetterDeals by remember { mutableStateOf(false) }
    var showOutletPicker by remember { mutableStateOf(false) }
    var showReceiptScanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Subtle editorial sub-header line + GPS Status Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (settings.travelModeEnabled) {
                        "Travel • ${activeCountry.displayName} (${activeCountry.currencyCode})"
                    } else {
                        "${settings.selectedCity} • ${uiState.walletCards.count { it.isEnabled }} active cards"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .clickable { showReceiptScanner = true }
                            .padding(horizontal = 9.dp)
                            .testTag("scan_receipt_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = "Scan bill or receipt",
                                tint = bachatColors.inkCapsuleFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Scan",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.inkCapsuleFg
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (uiState.hasFineLocation) bachatColors.savingsContainer
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                0.7.dp,
                                if (uiState.hasFineLocation) bachatColors.savingsAccent.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                when {
                                    !uiState.hasFineLocation -> onRequestForegroundLocation()
                                    !uiState.hasBackgroundLocation -> onRequestBackgroundLocation()
                                    !uiState.hasNotificationPermission -> onRequestNotifications()
                                    else -> onSyncGeofences()
                                }
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("geofence_status_pill"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.hasFineLocation) Icons.Filled.MyLocation else Icons.Filled.NotificationsNone,
                                contentDescription = "GPS alerts status",
                                tint = if (uiState.hasFineLocation) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    !uiState.hasFineLocation -> "Enable GPS"
                                    !uiState.hasBackgroundLocation -> "Always On"
                                    !uiState.hasNotificationPermission -> "Alerts"
                                    uiState.settings.registeredGeofenceCount > 0 -> "${uiState.settings.registeredGeofenceCount} live"
                                    else -> "Live"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (uiState.hasFineLocation) bachatColors.onSavingsContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Auto-Detect Country GPS Arrival Prompt Banner
        if (settings.autoDetectLocation && settings.simulatedGpsPromptCountryCode != null) {
            val detected = AppCountry.fromCode(settings.simulatedGpsPromptCountryCode)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gps_country_prompt_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Looks like you're in ${detected.sampleCity}!",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Switch to Travel Mode (${detected.currencyCode})?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SleekPill(
                            text = "Switch",
                            selected = true,
                            onClick = onAcceptGpsCountryPrompt,
                            selectedBg = bachatColors.inkCapsuleBg,
                            selectedFg = bachatColors.inkCapsuleFg,
                            modifier = Modifier.testTag("accept_gps_switch_button")
                        )
                        IconButton(
                            onClick = onDismissGpsCountryPrompt,
                            modifier = Modifier.testTag("dismiss_gps_switch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss location prompt",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Sleek 2-way Capsule Mode Toggle (In-Store vs Online & FX)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                RadarMode.entries.forEach { mode ->
                    val selected = uiState.nearMeControls.radarMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) bachatColors.inkCapsuleBg else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRadarModeChange(mode)
                            }
                            .testTag("radar_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (selected) bachatColors.inkCapsuleFg
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (uiState.nearMeControls.radarMode == RadarMode.ONLINE_FX) {
            item {
                OnlineFxCheckerSection(
                    uiState = uiState,
                    onSelectOnlineBrand = onSelectOnlineBrand,
                    onAmountChange = onOnlineAmountChange,
                    onCurrencyChange = onOnlineCurrencyChange,
                    onLogFxSavings = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLogFxSavings()
                    },
                    onManageCards = onNavigateToCards,
                    onQuickAddCard = onQuickAddCard
                )
            }
        } else {
            // Screen 2 Inspired 3x2 Compact Rounded-Square Quick Merchant Grid
            if (uiState.nearbyMerchants.isNotEmpty()) {
                item {
                    QuickMerchantGrid(
                        previews = uiState.nearbyMerchants.take(5),
                        activeMerchantId = activeMerchant?.id,
                        onSelectMerchant = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMerchant(id)
                        },
                        onOpenPicker = { showOutletPicker = true }
                    )
                }
            }

            // Unified Smart Verdict Card
            if (activeMerchant != null && recommendation != null) {
                item {
                    SmartVerdictPass(
                        merchantName = activeMerchant.brandName,
                        branchAndCity = "${activeMerchant.branchName} • ${uiState.activeDistanceLabel}",
                        category = activeMerchant.category,
                        currencyCode = activeCountry.currencyCode,
                        rateToPkr = settings.rateToPkr(activeCountry.currencyCode),
                        billText = uiState.nearMeControls.billAmountText,
                        splitCount = uiState.nearMeControls.splitCount,
                        orderType = uiState.nearMeControls.orderType,
                        dayOfWeek = uiState.nearMeControls.dayOfWeek,
                        bestMatch = recommendation.bestWalletMatch,
                        otherMatches = recommendation.otherWalletMatches,
                        travelFxResult = uiState.travelInStoreFxResult,
                        onOpenOutletPicker = { showOutletPicker = true },
                        onBillChange = onBillAmountChange,
                        onSplitCountChange = onSplitCountChange,
                        onOrderTypeChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOrderTypeChange(it)
                        },
                        onDayCycle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextOrdinal = (uiState.nearMeControls.dayOfWeek.ordinal + 1) % DayOfWeek.entries.size
                            onDayOfWeekChange(DayOfWeek.entries[nextOrdinal])
                        },
                        onLogSavings = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLogSavings()
                        },
                        onManageCards = onNavigateToCards
                    )
                }

                if (recommendation.betterUnownedOptions.isNotEmpty()) {
                    item {
                        QuietBetterDealsCard(
                            options = recommendation.betterUnownedOptions,
                            currencyCode = recommendation.currencyCode,
                            expanded = showAllBetterDeals,
                            onToggleExpand = { showAllBetterDeals = !showAllBetterDeals },
                            onQuickAddCard = { option ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val network = option.deal.eligibleNetworks.firstOrNull() ?: "Visa"
                                val type = option.deal.eligibleTypes.firstOrNull() ?: "Credit"
                                val tier = option.deal.eligibleTiers.firstOrNull() ?: "Platinum"
                                onQuickAddCard(option.deal.bank, network, type, tier)
                            }
                        )
                    }
                }
            }

            // Screen 2 "This week" style Segmented Bars showing Wallet Deal Strength by Card
            if (uiState.walletCards.any { it.isEnabled }) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Wallet strength",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        uiState.walletCards.filter { it.isEnabled }.take(4).forEach { card ->
                            val dealsCount = uiState.cardTopDealsById[card.id]?.size ?: 0
                            val maxDiscount = uiState.cardTopDealsById[card.id]?.maxOfOrNull { it.discountPercent } ?: 0
                            val segments = when {
                                maxDiscount >= 40 -> 7
                                maxDiscount >= 30 -> 6
                                maxDiscount >= 20 -> 5
                                dealsCount > 0 -> 3
                                card.fxMarkupPercent <= 1.5 -> 5
                                else -> 2
                            }
                            EditorialSegmentedBar(
                                label = card.bank,
                                filledSegments = segments,
                                trailingText = if (maxDiscount > 0) "$maxDiscount%" else "${card.fxMarkupPercent}% FX"
                            )
                        }
                    }
                }
            }

            // Discreet bottom arrival simulator strip
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Test Alert",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val primarySimBrand = if (activeCountry == AppCountry.UAE) "dubai_mall" else "kfc"
                            val primarySimLabel = if (activeCountry == AppCountry.UAE) "Simulate Dubai Mall" else "Simulate KFC"
                            SleekPill(
                                text = primarySimLabel,
                                selected = false,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSimulateBrand(primarySimBrand)
                                },
                                modifier = Modifier.testTag("simulate_kfc_button")
                            )
                            if (activeCountry == AppCountry.PAKISTAN) {
                                SleekPill(
                                    text = "Simulate Mall",
                                    selected = false,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSimulateBrand("carrefour")
                                    },
                                    modifier = Modifier.testTag("simulate_mall_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOutletPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var outletQuery by remember { mutableStateOf("") }
        val filteredOutlets = remember(outletQuery, uiState.allMerchantPreviews) {
            val q = outletQuery.trim().lowercase()
            if (q.isEmpty()) uiState.allMerchantPreviews
            else uiState.allMerchantPreviews.filter {
                it.merchant.brandName.lowercase().contains(q) ||
                    it.merchant.branchName.lowercase().contains(q) ||
                    it.merchant.city.lowercase().contains(q) ||
                    it.merchant.category.lowercase().contains(q)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showOutletPicker = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Outlet", style = MaterialTheme.typography.titleLarge)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search outlets",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (outletQuery.isEmpty()) {
                                Text(
                                    "Search brand, city, or mall",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = outletQuery,
                                onValueChange = { outletQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(bachatColors.savingsAccent)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredOutlets, key = { it.merchant.id }) { preview ->
                        val m = preview.merchant
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectMerchant(m.id)
                                    showOutletPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(m.category),
                                contentDescription = m.category,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${m.brandName} • ${m.branchName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${m.city} • ${preview.distanceLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (preview.bestWalletDiscountPercent > 0) {
                                Text(
                                    text = "${preview.bestWalletDiscountPercent}% off",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = bachatColors.savingsAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReceiptScanner) {
        ReceiptScannerSheet(
            knownMerchants = uiState.allMerchants,
            onDismiss = { showReceiptScanner = false },
            onApplyScan = onApplyScannedReceipt
        )
    }
}

/**
 * 3x2 compact rounded-square grid matching Screen 2 ("MY HABITS") with solid ink '+' tile.
 */
@Composable
private fun QuickMerchantGrid(
    previews: List<NearbyMerchantPreview>,
    activeMerchantId: String?,
    onSelectMerchant: (String) -> Unit,
    onOpenPicker: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val slots = previews.take(5)
    val firstRow = slots.take(3)
    val secondRow = slots.drop(3)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            firstRow.forEach { preview ->
                MerchantGridTile(
                    preview = preview,
                    selected = preview.merchant.id == activeMerchantId,
                    onClick = { onSelectMerchant(preview.merchant.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            repeat(3 - firstRow.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            secondRow.forEach { preview ->
                MerchantGridTile(
                    preview = preview,
                    selected = preview.merchant.id == activeMerchantId,
                    onClick = { onSelectMerchant(preview.merchant.id) },
                    modifier = Modifier.weight(1f)
                )
            }
            repeat((2 - secondRow.size).coerceAtLeast(0)) {
                Spacer(modifier = Modifier.weight(1f))
            }
            // Ink-black '+' tile matching Screen 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bachatColors.inkCapsuleBg)
                    .clickable(onClick = onOpenPicker)
                    .testTag("see_all_outlets_button"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "All outlets",
                        tint = bachatColors.inkCapsuleFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "All Spots",
                        style = MaterialTheme.typography.labelSmall,
                        color = bachatColors.inkCapsuleFg.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MerchantGridTile(
    preview: NearbyMerchantPreview,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val m = preview.merchant
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(64.dp)
            .testTag("nearby_merchant_${m.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = m.brandName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (preview.bestWalletDiscountPercent > 0) "${preview.bestWalletDiscountPercent}% off" else m.city,
                style = MaterialTheme.typography.labelSmall,
                color = if (preview.bestWalletDiscountPercent > 0) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartVerdictPass(
    merchantName: String,
    branchAndCity: String,
    category: String,
    currencyCode: String,
    rateToPkr: Double,
    billText: String,
    splitCount: Int,
    orderType: OrderType,
    dayOfWeek: DayOfWeek,
    bestMatch: WalletCardMatch?,
    otherMatches: List<WalletCardMatch>,
    travelFxResult: FxRecommendationResult?,
    onOpenOutletPicker: () -> Unit,
    onBillChange: (String) -> Unit,
    onSplitCountChange: (Int) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onDayCycle: () -> Unit,
    onLogSavings: () -> Unit,
    onManageCards: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val context = LocalContext.current
    val presets = if (currencyCode.equals("PKR", true)) pkrBillPresets else foreignBillPresets

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("best_wallet_verdict_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenOutletPicker)
                        .testTag("merchant_picker_trigger")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = category,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(text = merchantName, style = MaterialTheme.typography.titleMedium)
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Switch outlet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = branchAndCity,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(26.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onDayCycle)
                        .padding(horizontal = 10.dp)
                        .testTag("day_cycle_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                OrderType.entries.forEach { option ->
                    val selected = option == orderType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { onOrderTypeChange(option) }
                            .testTag("order_type_${option.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bill",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!currencyCode.equals("PKR", true)) {
                            val rawAmt = billText.toDoubleOrNull() ?: 0.0
                            val pkrEq = (rawAmt * rateToPkr).roundToInt()
                            Text(
                                text = "≈ PKR ${DealNotificationHelper.formatPkr(pkrEq)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = bachatColors.savingsAccent
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currencyCode,
                            style = NumericBadgeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BasicTextField(
                            value = billText,
                            onValueChange = onBillChange,
                            modifier = Modifier
                                .width(72.dp)
                                .testTag("bill_amount_input"),
                            textStyle = NumericBadgeStyle.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (amount, label) ->
                        val active = billText == amount
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(24.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) bachatColors.inkCapsuleBg
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { onBillChange(amount) }
                                .padding(horizontal = 10.dp)
                                .testTag("bill_preset_$amount"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) bachatColors.inkCapsuleFg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (bestMatch != null && bestMatch.savedAmount > 0) {
                WalletCardCompactTile(
                    card = bestMatch.card,
                    badgeText = "${bestMatch.deal.discountPercent}% OFF",
                    onClick = onManageCards
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pay ${DealNotificationHelper.formatMoney(bestMatch.netPayableAmount, currencyCode)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Save ${DealNotificationHelper.formatMoney(bestMatch.savedAmount, currencyCode)}",
                            style = NumericHeroStyle,
                            color = bachatColors.savingsAccent
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .clickable(onClick = onLogSavings)
                            .padding(horizontal = 15.dp)
                            .testTag("log_savings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Log Saved",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = bachatColors.inkCapsuleFg
                        )
                    }
                }

                // Compact Group Bill Splitter (Split ÷)
                val rawBillVal = billText.toIntOrNull() ?: 0
                val netPayable = bestMatch.netPayableAmount.coerceAtLeast(0)
                val perPerson = (netPayable.toDouble() / splitCount.coerceAtLeast(1)).roundToInt()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (splitCount > 1) {
                                "Each pays ${DealNotificationHelper.formatMoney(perPerson, currencyCode)} (÷ $splitCount)"
                            } else {
                                "Group Bill Splitter (÷)"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (splitCount > 1) {
                            Text(
                                text = "After ${bestMatch.deal.discountPercent}% off on ${DealNotificationHelper.formatMoney(rawBillVal, currencyCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onSplitCountChange((splitCount - 1).coerceAtLeast(1)) }
                                .testTag("split_decrement_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease split", modifier = Modifier.size(14.dp))
                        }

                        Text(
                            text = "÷$splitCount",
                            style = NumericBadgeStyle,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(bachatColors.inkCapsuleBg)
                                .clickable { onSplitCountChange(splitCount + 1) }
                                .testTag("split_increment_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "Increase split",
                                tint = bachatColors.inkCapsuleFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (splitCount > 1) {
                            IconButton(
                                onClick = {
                                    val shareBody = "$merchantName Bill Split ($splitCount ways)\n" +
                                        "Total: ${DealNotificationHelper.formatMoney(rawBillVal, currencyCode)}\n" +
                                        "Paid via ${bestMatch.card.shortTitle} (${bestMatch.deal.discountPercent}% off): " +
                                        "${DealNotificationHelper.formatMoney(netPayable, currencyCode)}\n" +
                                        "Each pays: ${DealNotificationHelper.formatMoney(perPerson, currencyCode)}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Split"))
                                },
                                modifier = Modifier.testTag("share_bill_split_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share bill split",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (otherMatches.isNotEmpty()) {
                    Text(
                        text = "Also works: ${otherMatches.first().card.shortTitle} (${DealNotificationHelper.formatMoney(otherMatches.first().savedAmount, currencyCode)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (travelFxResult != null && travelFxResult.bestCard != null) {
                val bestFx = travelFxResult.bestCard
                WalletCardCompactTile(
                    card = bestFx.card,
                    badgeText = "${bestFx.card.fxMarkupPercent}% FX",
                    onClick = onManageCards
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Net PKR Cost (incl. FX & WHT)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "PKR ${DealNotificationHelper.formatPkr(bestFx.netEffectiveCostPkr)}",
                            style = NumericHeroStyle,
                            color = bachatColors.savingsAccent
                        )
                    }
                    if (travelFxResult.savingsVsWorstCardPkr > 0 && travelFxResult.worstCard != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(bachatColors.savingsContainer)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Saves PKR ${DealNotificationHelper.formatPkr(travelFxResult.savingsVsWorstCardPkr)} vs ${travelFxResult.worstCard.card.bank}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.onSavingsContainer
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No matching wallet card",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (bestMatch != null && !bestMatch.meetsMinSpend) {
                                "Min spend ${DealNotificationHelper.formatMoney(bestMatch.deal.minSpendAmount, currencyCode)}"
                            } else {
                                "Add a partner card in Wallet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onManageCards,
                        modifier = Modifier.testTag("add_matching_card_cta")
                    ) {
                        Text("Wallet")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineFxCheckerSection(
    uiState: BachatUiState,
    onSelectOnlineBrand: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onLogFxSavings: () -> Unit,
    onManageCards: () -> Unit,
    onQuickAddCard: (bank: String, network: String, type: String, tier: String) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val controls = uiState.nearMeControls
    val fxResult = uiState.fxComparisonResult
    val selectedBrand = globalOnlineMerchants.firstOrNull { it.brandId == controls.selectedOnlineBrandId }
        ?: globalOnlineMerchants.first()
    val rate = uiState.settings.rateToPkr(controls.onlineCurrencyCode)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            globalOnlineMerchants.forEach { preset ->
                SleekPill(
                    text = preset.brandName,
                    selected = preset.brandId == controls.selectedOnlineBrandId,
                    onClick = { onSelectOnlineBrand(preset.brandId) },
                    modifier = Modifier.testTag("online_merchant_${preset.brandId}"),
                    selectedBg = bachatColors.inkCapsuleBg,
                    selectedFg = bachatColors.inkCapsuleFg
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("online_fx_verdict_card"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CurrencyExchange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(selectedBrand.brandName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "1 ${controls.onlineCurrencyCode} ≈ PKR $rate • ${uiState.settings.withholdingTaxPercent}% WHT",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Spend Amount", style = MaterialTheme.typography.labelMedium)
                            if (fxResult != null && !controls.onlineCurrencyCode.equals("PKR", true)) {
                                Text(
                                    text = "Base ≈ PKR ${DealNotificationHelper.formatPkr(fxResult.basePkr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bachatColors.savingsAccent
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = controls.onlineCurrencyCode,
                                style = NumericBadgeStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BasicTextField(
                                value = controls.onlineAmountText,
                                onValueChange = onAmountChange,
                                modifier = Modifier
                                    .width(70.dp)
                                    .testTag("online_fx_amount_input"),
                                textStyle = NumericBadgeStyle.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        onlineCurrencies.forEach { curr ->
                            SleekPill(
                                text = curr,
                                selected = controls.onlineCurrencyCode == curr,
                                onClick = { onCurrencyChange(curr) },
                                modifier = Modifier.testTag("online_curr_${curr.lowercase()}"),
                                selectedBg = bachatColors.inkCapsuleBg,
                                selectedFg = bachatColors.inkCapsuleFg
                            )
                        }
                    }
                }

                if (fxResult != null && fxResult.bestCard != null) {
                    val best = fxResult.bestCard
                    WalletCardCompactTile(
                        card = best.card,
                        badgeText = best.matchedDeal?.let { "${it.discountPercent}% DEAL" } ?: "${best.card.fxMarkupPercent}% FX",
                        onClick = onManageCards
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cheapest Net Cost",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "PKR ${DealNotificationHelper.formatPkr(best.netEffectiveCostPkr)}",
                                style = NumericHeroStyle,
                                color = bachatColors.savingsAccent
                            )
                            if (fxResult.savingsVsWorstCardPkr > 0 && fxResult.worstCard != null) {
                                Text(
                                    text = "Saves PKR ${DealNotificationHelper.formatPkr(fxResult.savingsVsWorstCardPkr)} vs ${fxResult.worstCard.card.bank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bachatColors.savingsAccent
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(bachatColors.inkCapsuleBg)
                                .clickable(onClick = onLogFxSavings)
                                .padding(horizontal = 15.dp)
                                .testTag("log_fx_savings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Log FX",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.inkCapsuleFg
                            )
                        }
                    }
                }
            }
        }

        if (fxResult != null && fxResult.rankedCards.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = "Wallet Cost Comparison",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    fxResult.rankedCards.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${item.card.shortTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (idx == 0) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = buildString {
                                        append("FX ${item.card.fxMarkupPercent}% (+PKR ${item.fxFeePkr})")
                                        if (item.whtPkr > 0) append(" • WHT +${item.whtPkr}")
                                        if (item.dealOrRewardSavingsPkr > 0) append(" • Back -${item.dealOrRewardSavingsPkr}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "PKR ${DealNotificationHelper.formatPkr(item.netEffectiveCostPkr)}",
                                style = NumericBadgeStyle,
                                color = if (idx == 0) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (idx < fxResult.rankedCards.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        fxResult?.betterUnownedOption?.let { opt ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = bachatColors.missedDealContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lower FX / Promo: ${opt.recommendedCardTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = bachatColors.onMissedDealContainer
                        )
                        Text(
                            text = opt.deal.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = bachatColors.onMissedDealContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(26.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.missedDealAccent)
                            .clickable {
                                val net = opt.deal.eligibleNetworks.firstOrNull() ?: "Visa"
                                val typ = opt.deal.eligibleTypes.firstOrNull() ?: "Debit"
                                val tier = opt.deal.eligibleTiers.firstOrNull() ?: "Classic"
                                onQuickAddCard(opt.deal.bank, net, typ, tier)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+ Have It",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuietBetterDealsCard(
    options: List<MissedDealOption>,
    currencyCode: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onQuickAddCard: (MissedDealOption) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val top = options.first()

    Surface(
        onClick = onToggleExpand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("better_unowned_deals_card"),
        shape = RoundedCornerShape(14.dp),
        color = bachatColors.missedDealContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = bachatColors.missedDealAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Column {
                        Text(
                            text = "Better: ${top.recommendedCardTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = bachatColors.onMissedDealContainer
                        )
                        Text(
                            text = "${top.deal.discountPercent}% off • ${DealNotificationHelper.formatMoney(top.savedAmount, currencyCode)}" +
                                if (top.extraSavingsOverBestWallet > 0) " (+${DealNotificationHelper.formatMoney(top.extraSavingsOverBestWallet, currencyCode)})" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = bachatColors.onMissedDealContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Show less" else "Show options",
                    tint = bachatColors.onMissedDealContainer,
                    modifier = Modifier.size(17.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = bachatColors.missedDealAccent.copy(alpha = 0.2f))
                    options.forEach { opt ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${opt.recommendedCardTitle} (${opt.deal.discountPercent}%)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bachatColors.onMissedDealContainer
                                )
                                Text(
                                    text = "Saves ${DealNotificationHelper.formatMoney(opt.savedAmount, currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bachatColors.onMissedDealContainer.copy(alpha = 0.8f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(25.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(bachatColors.missedDealAccent)
                                    .clickable { onQuickAddCard(opt) }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add card",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Have It",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
