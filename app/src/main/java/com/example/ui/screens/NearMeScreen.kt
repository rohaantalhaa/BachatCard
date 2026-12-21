package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.RecommendationResult
import com.example.domain.model.AppCountry
import com.example.domain.model.MerchantLocation
import com.example.domain.model.OrderType
import com.example.domain.model.globalOnlineMerchants
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.RadarMode
import com.example.ui.components.CardMiniThumbnail
import com.example.ui.components.MerchantBrandMark
import com.example.ui.components.ReceiptScannerSheet
import com.example.ui.components.SapphireGradientButton
import com.example.ui.components.SleekPill
import com.example.ui.components.StatementCheckerSheet
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialInsetBorder
import com.example.ui.theme.EditorialInsetWell
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.EditorialSerifSubHeroStyle
import com.example.ui.theme.EditorialShadowTint
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val pkrBillPresets = listOf("1500" to "1.5k", "2500" to "2.5k", "5000" to "5k", "10000" to "10k")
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
    onSelectMerchant: (String) -> Unit,
    onBillAmountChange: (String) -> Unit,
    onSplitCountChange: (Int) -> Unit,
    onApplyScannedReceipt: (brandId: String?, amountText: String) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onDayOfWeekChange: (DayOfWeek) -> Unit,
    onLogSavings: () -> Unit,
    onQuickAddCard: (bank: String, network: String, type: String, tier: String) -> Unit,
    onNavigateToCards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val settings = uiState.settings
    val activeCountry = settings.activeCountry
    val activeMerchant = uiState.activeMerchant
    val recommendation = uiState.recommendation

    var showOutletPicker by remember { mutableStateOf(false) }
    var showReceiptScanner by remember { mutableStateOf(false) }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showStatementChecker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        if (settings.autoDetectLocation && settings.simulatedGpsPromptCountryCode != null) {
            val detected = AppCountry.fromCode(settings.simulatedGpsPromptCountryCode)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gps_country_prompt_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, bachatColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Arrived in ${detected.sampleCity}?",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Switch to ${detected.currencyCode} Travel Mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SleekPill(
                            text = "Switch",
                            selected = true,
                            onClick = onAcceptGpsCountryPrompt,
                            modifier = Modifier.testTag("accept_gps_switch_button")
                        )
                        IconButton(
                            onClick = onDismissGpsCountryPrompt,
                            modifier = Modifier.testTag("dismiss_gps_switch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss location prompt",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.nearMeControls.radarMode == RadarMode.ONLINE_FX) {
            item {
                OnlineFxEditorSection(
                    uiState = uiState,
                    onBackToInStore = { onRadarModeChange(RadarMode.IN_STORE) },
                    onSelectOnlineBrand = onSelectOnlineBrand,
                    onAmountChange = onOnlineAmountChange,
                    onCurrencyChange = onOnlineCurrencyChange,
                    onLogFxSavings = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLogFxSavings()
                    },
                    onManageCards = onNavigateToCards,
                    onQuickAddCard = onQuickAddCard,
                    onOpenStatementChecker = { showStatementChecker = true }
                )
            }
        } else {
            // 1. Premium Editorial Hero Section ("Your Best Card Today")
            if (activeMerchant != null && recommendation != null) {
                item {
                    val bestMatch = recommendation.bestWalletMatch
                    val betterOption = recommendation.betterUnownedOptions.firstOrNull()
                    val currencyCode = activeCountry.currencyCode
                    val rawBill = uiState.nearMeControls.billAmountText.toIntOrNull() ?: 0

                    val discountBadgePercent = when {
                        bestMatch != null && bestMatch.deal.discountPercent > 0 -> bestMatch.deal.discountPercent
                        betterOption != null && betterOption.deal.discountPercent > 0 -> betterOption.deal.discountPercent
                        else -> 0
                    }

                    val eyebrowLabel = when {
                        bestMatch != null -> "BEST IN WALLET"
                        betterOption != null -> "TOP BANK OFFER"
                        else -> "CHECKOUT RADAR"
                    }

                    val recommendationTitle = when {
                        bestMatch != null -> "${bestMatch.card.bank} ${bestMatch.card.network}"
                        betterOption != null -> betterOption.recommendedCardTitle
                        else -> "Compare Cards at ${activeMerchant.brandName}"
                    }

                    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                    val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                    val secondaryInk = if (isLight) Color(0xFF5A626E) else MaterialTheme.colorScheme.onSurfaceVariant
                    val emerald = if (isLight) Color(0xFF047857) else MaterialTheme.colorScheme.primary
                    val emeraldDeep = if (isLight) Color(0xFF084D3A) else Color(0xFF065F46)
                    val cardTopBg = if (isLight) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surface
                    val cardBottomBg = if (isLight) Color(0xFFF9F8F4) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    val cardBorderBrush = if (isLight) {
                        Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFDCD8CE))
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), bachatColors.cardBorder)
                        )
                    }
                    val insetWellBg = if (isLight) EditorialInsetWell else MaterialTheme.colorScheme.surfaceVariant
                    val insetWellBorder = if (isLight) EditorialInsetBorder else bachatColors.cardBorder
                    val innerHairline = if (isLight) Color(0xFFE7E4DC) else bachatColors.cardBorder

                    val metaAnnotated = buildAnnotatedString {
                        when {
                            bestMatch != null && bestMatch.savedAmount > 0 -> {
                                withStyle(SpanStyle(color = emerald, fontWeight = FontWeight.Bold)) {
                                    append("Saves ${DealNotificationHelper.formatMoney(bestMatch.savedAmount, currencyCode)}")
                                }
                                withStyle(SpanStyle(color = secondaryInk, fontWeight = FontWeight.Medium)) {
                                    append(" • Pay ${DealNotificationHelper.formatMoney(bestMatch.netPayableAmount, currencyCode)}")
                                }
                            }
                            bestMatch != null && !bestMatch.meetsMinSpend -> {
                                withStyle(SpanStyle(color = secondaryInk, fontWeight = FontWeight.Medium)) {
                                    append("Min ${DealNotificationHelper.formatMoney(bestMatch.deal.minSpendAmount, currencyCode)} • Bill ${DealNotificationHelper.formatMoney(rawBill, currencyCode)}")
                                }
                            }
                            betterOption != null -> {
                                withStyle(SpanStyle(color = emerald, fontWeight = FontWeight.Bold)) {
                                    append("Saves ${DealNotificationHelper.formatMoney(betterOption.savedAmount, currencyCode)}")
                                }
                                withStyle(SpanStyle(color = secondaryInk, fontWeight = FontWeight.Medium)) {
                                    append(" • ${betterOption.deal.bank}")
                                }
                            }
                            else -> {
                                withStyle(SpanStyle(color = secondaryInk, fontWeight = FontWeight.Medium)) {
                                    if (uiState.allDeals.isEmpty()) {
                                        append("No verified live offers synced yet")
                                    } else {
                                        append("Bill ${DealNotificationHelper.formatMoney(rawBill, currencyCode)}")
                                    }
                                }
                            }
                        }
                    }

                    val spotMetaLine = buildString {
                        append(activeMerchant.category)
                        if (activeMerchant.city.isNotBlank()) {
                            append(" • ${activeMerchant.city}")
                        }
                        if (uiState.activeDistanceLabel.isNotBlank()) {
                            append(" • ${uiState.activeDistanceLabel}")
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("best_wallet_verdict_card")
                    ) {
                        Text(
                            text = "Your Best Card Today",
                            style = EditorialSerifHeroStyle.copy(
                                fontSize = 31.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.7).sp
                            ),
                            color = primaryInk
                        )

                        Spacer(Modifier.height(14.dp))

                        AnimatedContent(
                            targetState = activeMerchant.id,
                            transitionSpec = {
                                fadeIn(tween(220)).togetherWith(fadeOut(tween(160)))
                            },
                            label = "hero_merchant_switch"
                        ) { _ ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                // Subtle 3D stacked backing card peeking beneath the hero card
                                if (isLight) {
                                    Surface(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .padding(horizontal = 14.dp)
                                            .offset(y = 8.dp)
                                            .shadow(
                                                elevation = 10.dp,
                                                shape = RoundedCornerShape(24.dp),
                                                ambientColor = EditorialShadowTint.copy(alpha = 0.14f),
                                                spotColor = EditorialShadowTint.copy(alpha = 0.22f)
                                            ),
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color(0xFFE6ECE8),
                                        border = BorderStroke(1.dp, Color(0xFFD2DDD7))
                                    ) {}
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(
                                            elevation = if (isLight) 16.dp else 0.dp,
                                            shape = RoundedCornerShape(24.dp),
                                            ambientColor = EditorialShadowTint.copy(alpha = 0.14f),
                                            spotColor = EditorialShadowTint.copy(alpha = 0.20f)
                                        ),
                                    shape = RoundedCornerShape(24.dp),
                                    shadowElevation = 0.dp,
                                    border = BorderStroke(1.2.dp, cardBorderBrush),
                                    color = Color.Transparent
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(cardTopBg, cardBottomBg)
                                                )
                                            )
                                            .padding(horizontal = 18.dp, vertical = 16.dp)
                                    ) {
                                        // Top Row: 3D Ceramic Merchant Logo Tile + Brand Name + Elevated Emerald Offer Pill
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .pressScaleClickable(scaleDown = 0.98f) { showOutletPicker = true }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .shadow(
                                                        elevation = if (isLight) 7.dp else 0.dp,
                                                        shape = RoundedCornerShape(16.dp),
                                                        ambientColor = EditorialShadowTint.copy(alpha = 0.12f),
                                                        spotColor = EditorialShadowTint.copy(alpha = 0.18f)
                                                    ),
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, if (isLight) Color(0xFFE6E3DB) else innerHairline)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    MerchantBrandMark(
                                                        brandId = activeMerchant.brandId,
                                                        brandName = activeMerchant.brandName,
                                                        category = activeMerchant.category,
                                                        size = 38.dp
                                                    )
                                                }
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = activeMerchant.brandName,
                                                    style = EditorialSerifSubHeroStyle.copy(
                                                        fontSize = 22.sp,
                                                        lineHeight = 25.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = (-0.3).sp
                                                    ),
                                                    color = primaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = spotMetaLine,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = secondaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (discountBadgePercent > 0) {
                                                Surface(
                                                    modifier = Modifier.shadow(
                                                        elevation = if (isLight) 6.dp else 0.dp,
                                                        shape = RoundedCornerShape(50),
                                                        ambientColor = emeraldDeep.copy(alpha = 0.28f),
                                                        spotColor = emeraldDeep.copy(alpha = 0.36f)
                                                    ),
                                                    shape = RoundedCornerShape(50),
                                                    color = Color.Transparent
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .background(
                                                                Brush.horizontalGradient(
                                                                    colors = listOf(emeraldDeep, emerald)
                                                                )
                                                            )
                                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "$discountBadgePercent% OFF",
                                                            style = NumericBadgeStyle.copy(
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                letterSpacing = 0.2.sp
                                                            ),
                                                            color = Color.White,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(14.dp))

                                        // Sculpted Inset Verdict Well: breaks up the white space with tactile emerald-pearl depth
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .pressScaleClickable(scaleDown = 0.98f) { showCheckoutSheet = true },
                                            shape = RoundedCornerShape(16.dp),
                                            color = insetWellBg,
                                            border = BorderStroke(1.dp, insetWellBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = eyebrowLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            letterSpacing = 1.1.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = emerald
                                                    )
                                                    Text(
                                                        text = recommendationTitle,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 16.5.sp,
                                                            letterSpacing = (-0.2).sp
                                                        ),
                                                        color = primaryInk,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = metaAnnotated,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontSize = 12.5.sp,
                                                            letterSpacing = (-0.1).sp
                                                        ),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (bestMatch != null) {
                                                    CardMiniThumbnail(
                                                        card = bestMatch.card,
                                                        modifier = Modifier
                                                            .shadow(
                                                                elevation = 6.dp,
                                                                shape = RoundedCornerShape(7.dp),
                                                                ambientColor = EditorialShadowTint.copy(alpha = 0.22f),
                                                                spotColor = EditorialShadowTint.copy(alpha = 0.28f)
                                                            )
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .pressScaleClickable(scaleDown = 0.92f) { onNavigateToCards() }
                                                    )
                                                } else {
                                                    val fallbackCard = uiState.walletCards.firstOrNull { it.isEnabled }
                                                    if (fallbackCard != null) {
                                                        CardMiniThumbnail(
                                                            card = fallbackCard,
                                                            modifier = Modifier
                                                                .shadow(
                                                                    elevation = 6.dp,
                                                                    shape = RoundedCornerShape(7.dp),
                                                                    ambientColor = EditorialShadowTint.copy(alpha = 0.22f),
                                                                    spotColor = EditorialShadowTint.copy(alpha = 0.28f)
                                                                )
                                                                .clip(RoundedCornerShape(7.dp))
                                                                .pressScaleClickable(scaleDown = 0.92f) { onNavigateToCards() }
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clip(RoundedCornerShape(50))
                                                                .pressScaleClickable(scaleDown = 0.93f) { onNavigateToCards() }
                                                                .testTag("hero_add_card_cta"),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Surface(
                                                                modifier = Modifier.shadow(
                                                                    elevation = if (isLight) 6.dp else 0.dp,
                                                                    shape = RoundedCornerShape(50),
                                                                    ambientColor = emeraldDeep.copy(alpha = 0.26f),
                                                                    spotColor = emeraldDeep.copy(alpha = 0.34f)
                                                                ),
                                                                shape = RoundedCornerShape(50),
                                                                color = emerald
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Filled.Add,
                                                                        contentDescription = null,
                                                                        tint = Color.White,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                    Text(
                                                                        text = "Add",
                                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                                            fontSize = 12.5.sp,
                                                                            fontWeight = FontWeight.Bold
                                                                        ),
                                                                        color = Color.White
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))

                                        // Clean Bottom Action Row: Tactile Scan Chip + Switch Spot
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .shadow(
                                                        elevation = if (isLight) 3.dp else 0.dp,
                                                        shape = RoundedCornerShape(50),
                                                        ambientColor = EditorialShadowTint.copy(alpha = 0.10f),
                                                        spotColor = EditorialShadowTint.copy(alpha = 0.14f)
                                                    )
                                                    .clip(RoundedCornerShape(50))
                                                    .pressScaleClickable(scaleDown = 0.94f) { showCheckoutSheet = true }
                                                    .testTag("edit_scan_action"),
                                                shape = RoundedCornerShape(50),
                                                color = if (isLight) Color.White else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, innerHairline)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DocumentScanner,
                                                        contentDescription = null,
                                                        tint = emerald,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Edit / Scan Bill",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp
                                                        ),
                                                        color = emerald
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(50))
                                                    .pressScaleClickable(scaleDown = 0.94f) { showOutletPicker = true }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                                    .testTag("switch_spot_hero_action"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "Switch Spot",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.5.sp
                                                    ),
                                                    color = secondaryInk
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = secondaryInk,
                                                    modifier = Modifier.size(16.dp)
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

            // 2. Nearby Spots (Open Horizontal Strip — Harmonious 36dp Bounding Boxes)
            if (uiState.nearbyMerchants.isNotEmpty()) {
                item {
                    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                    val primaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                    val secondaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF4B5563) else MaterialTheme.colorScheme.onSurfaceVariant

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nearby Spots",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.5.sp
                                ),
                                color = primaryInk
                            )
                            Text(
                                text = "See All",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .pressScaleClickable(scaleDown = 0.93f) { showOutletPicker = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("see_all_outlets_button")
                            )
                        }

                        val cityScopedSpots = remember(uiState.nearbyMerchants, uiState.effectiveCity, activeCountry) {
                            val inCity = if (activeCountry == AppCountry.PAKISTAN) {
                                uiState.nearbyMerchants.filter { it.merchant.city.equals(uiState.effectiveCity, ignoreCase = true) }
                            } else {
                                uiState.nearbyMerchants
                            }
                            inCity.ifEmpty { uiState.nearbyMerchants }
                                .distinctBy { it.merchant.brandId.lowercase() }
                                .take(12)
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            items(cityScopedSpots, key = { it.merchant.id }) { preview ->
                                val m = preview.merchant
                                val selected = m.id == activeMerchant?.id
                                val perkLabel = when {
                                    preview.bestWalletDiscountPercent > 0 -> "${preview.bestWalletDiscountPercent}% Off"
                                    preview.bestMarketDiscountPercent > 0 -> "Up to ${preview.bestMarketDiscountPercent}%"
                                    else -> preview.distanceLabel
                                }
                                val tileBg = when {
                                    selected && isLight -> Color(0xFFF0FAF5)
                                    selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    isLight -> Color.White
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val tileBorder = when {
                                    selected -> BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
                                    isLight -> BorderStroke(1.dp, Color(0xFFE3E0D7))
                                    else -> BorderStroke(1.dp, bachatColors.cardBorder)
                                }

                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 66.dp, max = 78.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .pressScaleClickable(scaleDown = 0.92f) { onSelectMerchant(m.id) }
                                        .testTag("nearby_merchant_${m.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .shadow(
                                                elevation = if (isLight) (if (selected) 10.dp else 6.dp) else 0.dp,
                                                shape = RoundedCornerShape(18.dp),
                                                ambientColor = EditorialShadowTint.copy(alpha = if (selected) 0.16f else 0.10f),
                                                spotColor = EditorialShadowTint.copy(alpha = if (selected) 0.24f else 0.14f)
                                            ),
                                        shape = RoundedCornerShape(18.dp),
                                        color = tileBg,
                                        border = tileBorder
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            MerchantBrandMark(
                                                brandId = m.brandId,
                                                brandName = m.brandName,
                                                category = m.category,
                                                size = 38.dp
                                            )
                                        }
                                    }
                                    Text(
                                        text = m.brandName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                        ),
                                        color = primaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = perkLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.primary else secondaryInk,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Online & FX Card Ranking (Sculpted 3D White Card)
            val fxRanked = uiState.fxComparisonResult?.rankedCards.orEmpty().take(3)
            item {
                val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                val secondaryInk = if (isLight) Color(0xFF56606B) else MaterialTheme.colorScheme.onSurfaceVariant
                val emerald = if (isLight) Color(0xFF047857) else MaterialTheme.colorScheme.primary
                val cardBorderBrush = if (isLight) {
                    Brush.verticalGradient(colors = listOf(Color.White, Color(0xFFDCD8CE)))
                } else {
                    Brush.verticalGradient(colors = listOf(Color.White.copy(alpha = 0.14f), bachatColors.cardBorder))
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = if (isLight) 12.dp else 0.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = EditorialShadowTint.copy(alpha = 0.12f),
                            spotColor = EditorialShadowTint.copy(alpha = 0.18f)
                        ),
                    shape = RoundedCornerShape(22.dp),
                    color = if (isLight) Color.White else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, cardBorderBrush)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isLight) {
                                        listOf(Color.White, Color(0xFFF8F7F2))
                                    } else {
                                        listOf(
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .pressScaleClickable(scaleDown = 0.98f) {
                                    if (fxRanked.isEmpty()) onNavigateToCards()
                                    else onRadarModeChange(RadarMode.ONLINE_FX)
                                }
                                .testTag("open_fx_calculator_link"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Online & FX Card Ranking",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        letterSpacing = (-0.2).sp
                                    ),
                                    color = primaryInk
                                )
                                val activeRate = uiState.settings.rateToPkr(uiState.nearMeControls.onlineCurrencyCode)
                                val whtRate = uiState.settings.withholdingTaxPercent.let {
                                    if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                }
                                Text(
                                    text = "${uiState.nearMeControls.onlineCurrencyCode} 1 ≈ PKR $activeRate • $whtRate% WHT • ${uiState.settings.lastFxSyncStatus}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isLight) EditorialInsetWell else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, if (isLight) EditorialInsetBorder else bachatColors.cardBorder)
                            ) {
                                Text(
                                    text = if (fxRanked.isEmpty()) "+ Add" else "Compare",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = emerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (fxRanked.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .pressScaleClickable(scaleDown = 0.98f) { onNavigateToCards() },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isLight) EditorialInsetWell else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (isLight) EditorialInsetBorder else bachatColors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Add your debit or credit cards to rank foreign FX markup, WHT tax, and online rewards.",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = secondaryInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = emerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                fxRanked.forEachIndexed { idx, item ->
                                    val whtPct = uiState.settings.withholdingTaxPercent.let {
                                        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                    }
                                    val fxPct = item.card.fxMarkupPercent.let {
                                        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                    }
                                    val metaSub = buildString {
                                        append("$fxPct% FX")
                                        if (item.whtPkr > 0) append(" + $whtPct% WHT")
                                        if (item.card.rewardRatePercent > 0.0) {
                                            val cb = item.card.rewardRatePercent.let {
                                                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                            }
                                            append(" • $cb% back")
                                        }
                                        if (idx == 0) append(" • Best rate")
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .pressScaleClickable(scaleDown = 0.98f) { onRadarModeChange(RadarMode.ONLINE_FX) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (idx == 0) {
                                            if (isLight) EditorialInsetWell else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        } else {
                                            if (isLight) Color(0xFFFAF9F5) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (idx == 0 && isLight) EditorialInsetBorder
                                            else if (isLight) Color(0xFFE7E4DC)
                                            else bachatColors.cardBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(26.dp),
                                                shape = CircleShape,
                                                color = if (idx == 0) emerald else (if (isLight) Color(0xFFEAE7DF) else bachatColors.subtleSurface)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (idx == 0) Color.White else primaryInk
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.card.bank} ${item.card.network}",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = primaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = metaSub,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                    color = secondaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "PKR ${DealNotificationHelper.formatPkr(item.netEffectiveCostPkr)}",
                                                style = NumericBadgeStyle.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (idx == 0) emerald else primaryInk,
                                                maxLines = 1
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
    }

    // Interactive Checkout, Bill Editor, Split & Receipt Scan Sheet
    if (showStatementChecker) {
        StatementCheckerSheet(
            walletCards = uiState.walletCards,
            settings = settings,
            onDismiss = { showStatementChecker = false }
        )
    }

    if (showCheckoutSheet && activeMerchant != null && recommendation != null) {
        CheckoutBillEditorSheet(
            merchant = activeMerchant,
            recommendation = recommendation,
            currencyCode = activeCountry.currencyCode,
            billText = uiState.nearMeControls.billAmountText,
            splitCount = uiState.nearMeControls.splitCount,
            orderType = uiState.nearMeControls.orderType,
            dayOfWeek = uiState.nearMeControls.dayOfWeek,
            onDismiss = { showCheckoutSheet = false },
            onBillChange = onBillAmountChange,
            onSplitCountChange = onSplitCountChange,
            onOrderTypeChange = onOrderTypeChange,
            onDayChange = onDayOfWeekChange,
            onOpenScanner = {
                showCheckoutSheet = false
                showReceiptScanner = true
            },
            onOpenOutletPicker = {
                showCheckoutSheet = false
                showOutletPicker = true
            },
            onQuickAddCard = { bank, net, type, tier ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onQuickAddCard(bank, net, type, tier)
            },
            onLogSavings = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLogSavings()
                showCheckoutSheet = false
            }
        )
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
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Select Outlet", style = MaterialTheme.typography.titleLarge)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.75.dp, bachatColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search outlets",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (outletQuery.isEmpty()) {
                                Text(
                                    "Search brand, city (e.g. Attock), or mall",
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
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredOutlets, key = { it.merchant.id }) { preview ->
                        val m = preview.merchant
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectMerchant(m.id)
                                    showOutletPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MerchantBrandMark(
                                brandId = m.brandId,
                                brandName = m.brandName,
                                category = m.category,
                                size = 36.dp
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
                                    text = "${preview.bestWalletDiscountPercent}% OFF",
                                    style = NumericBadgeStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBillEditorSheet(
    merchant: MerchantLocation,
    recommendation: RecommendationResult,
    currencyCode: String,
    billText: String,
    splitCount: Int,
    orderType: OrderType,
    dayOfWeek: DayOfWeek,
    onDismiss: () -> Unit,
    onBillChange: (String) -> Unit,
    onSplitCountChange: (Int) -> Unit,
    onOrderTypeChange: (OrderType) -> Unit,
    onDayChange: (DayOfWeek) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenOutletPicker: () -> Unit,
    onQuickAddCard: (bank: String, network: String, type: String, tier: String) -> Unit,
    onLogSavings: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bestMatch = recommendation.bestWalletMatch
    val presets = if (currencyCode.equals("PKR", true)) pkrBillPresets else foreignBillPresets
    val rawBill = billText.toIntOrNull() ?: 0
    val netPayable = bestMatch?.netPayableAmount ?: rawBill
    val perPerson = netPayable.toDouble() / splitCount.coerceAtLeast(1)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${merchant.brandName} Checkout",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${merchant.branchName} • ${merchant.city}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenOutletPicker)
                    )
                }

                SleekPill(
                    text = "Scan Receipt",
                    selected = false,
                    onClick = onOpenScanner,
                    modifier = Modifier.testTag("scan_receipt_button")
                )
            }

            HorizontalDivider(color = bachatColors.cardBorder)

            // Bill Amount Row + Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bill Amount ($currencyCode)",
                    style = MaterialTheme.typography.titleSmall
                )
                BasicTextField(
                    value = billText,
                    onValueChange = onBillChange,
                    modifier = Modifier
                        .width(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("bill_amount_input"),
                    textStyle = NumericBadgeStyle.copy(
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { (amt, label) ->
                    SleekPill(
                        text = label,
                        selected = billText == amt,
                        onClick = { onBillChange(amt) },
                        modifier = Modifier.testTag("bill_preset_$amt")
                    )
                }
            }

            // Split Count Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Split Bill", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${formatExactMoney(perPerson, currencyCode)} / person",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onSplitCountChange((splitCount - 1).coerceAtLeast(1)) },
                        modifier = Modifier.testTag("split_decrement_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease split")
                    }
                    Text(
                        text = "÷$splitCount",
                        style = NumericBadgeStyle.copy(fontSize = 16.sp)
                    )
                    IconButton(
                        onClick = { onSplitCountChange(splitCount + 1) },
                        modifier = Modifier.testTag("split_increment_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase split")
                    }
                }
            }

            // Order Type + Day
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrderType.entries.forEach { opt ->
                    SleekPill(
                        text = opt.displayName,
                        selected = opt == orderType,
                        onClick = { onOrderTypeChange(opt) },
                        modifier = Modifier.testTag("order_type_${opt.name.lowercase()}")
                    )
                }
                SleekPill(
                    text = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US),
                    selected = true,
                    onClick = {
                        val days = DayOfWeek.entries
                        onDayChange(days[(dayOfWeek.ordinal + 1) % days.size])
                    },
                    modifier = Modifier.testTag("day_cycle_pill")
                )
            }

            if (recommendation.betterUnownedOptions.isNotEmpty()) {
                val topOpt = recommendation.betterUnownedOptions.first()
                HorizontalDivider(color = bachatColors.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Higher deal: ${topOpt.recommendedCardTitle}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${topOpt.deal.discountPercent}% off • Saves ${DealNotificationHelper.formatMoney(topOpt.savedAmount, currencyCode)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            val net = topOpt.deal.eligibleNetworks.firstOrNull() ?: "Visa"
                            val typ = topOpt.deal.eligibleTypes.firstOrNull() ?: "Credit"
                            val tier = topOpt.deal.eligibleTiers.firstOrNull() ?: "Platinum"
                            onQuickAddCard(topOpt.deal.bank, net, typ, tier)
                        }
                    ) {
                        Text("+ Add Card")
                    }
                }
            }

            if (bestMatch != null && bestMatch.savedAmount > 0) {
                SapphireGradientButton(
                    text = "Log ${DealNotificationHelper.formatMoney(bestMatch.savedAmount, currencyCode)} Saved",
                    onClick = onLogSavings,
                    modifier = Modifier
                        .padding(bottom = 18.dp)
                        .testTag("log_savings_button")
                )
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OnlineFxEditorSection(
    uiState: BachatUiState,
    onBackToInStore: () -> Unit,
    onSelectOnlineBrand: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onLogFxSavings: () -> Unit,
    onManageCards: () -> Unit,
    onQuickAddCard: (bank: String, network: String, type: String, tier: String) -> Unit,
    onOpenStatementChecker: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val controls = uiState.nearMeControls
    val fxResult = uiState.fxComparisonResult
    val selectedBrand = globalOnlineMerchants.firstOrNull { it.brandId == controls.selectedOnlineBrandId }
        ?: globalOnlineMerchants.first()
    val rate = uiState.settings.rateToPkr(controls.onlineCurrencyCode)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("online_fx_verdict_card"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onBackToInStore)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to In-Store Radar",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Back to In-Store Radar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Online & FX Calculator",
                style = EditorialSerifHeroStyle,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${selectedBrand.brandName} • 1 ${controls.onlineCurrencyCode} ≈ PKR $rate • ${uiState.settings.withholdingTaxPercent}% WHT",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "FX Feed: ${uiState.settings.lastFxSyncStatus}",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.settings.lastFxSyncStatus.startsWith("Live")) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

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
                    modifier = Modifier.testTag("online_merchant_${preset.brandId}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Spend Amount", style = MaterialTheme.typography.titleSmall)
                if (fxResult != null && !controls.onlineCurrencyCode.equals("PKR", true)) {
                    Text(
                        text = "Base ≈ PKR ${DealNotificationHelper.formatPkr(fxResult.basePkr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = controls.onlineCurrencyCode,
                    style = NumericBadgeStyle,
                    color = MaterialTheme.colorScheme.primary
                )
                BasicTextField(
                    value = controls.onlineAmountText,
                    onValueChange = onAmountChange,
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("online_fx_amount_input"),
                    textStyle = NumericBadgeStyle.copy(
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val dynamicCurrencies = remember(uiState.settings.activeCountry, controls.onlineCurrencyCode) {
                buildList {
                    add(uiState.settings.activeCountry.currencyCode.uppercase())
                    add(controls.onlineCurrencyCode.uppercase())
                    addAll(onlineCurrencies)
                    add("EUR")
                }.filter { it.isNotBlank() }.distinct()
            }
            dynamicCurrencies.forEach { curr ->
                SleekPill(
                    text = curr,
                    selected = controls.onlineCurrencyCode == curr,
                    onClick = { onCurrencyChange(curr) },
                    modifier = Modifier.testTag("online_curr_${curr.lowercase()}")
                )
            }
        }

        if (fxResult != null && fxResult.bestCard != null) {
            val best = fxResult.bestCard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onManageCards),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Use ${best.card.bank} ${best.card.network}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Total Cost PKR ${DealNotificationHelper.formatPkr(best.netEffectiveCostPkr)}" +
                            if (fxResult.savingsVsWorstCardPkr > 0) " • Saves PKR ${DealNotificationHelper.formatPkr(fxResult.savingsVsWorstCardPkr)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                CardMiniThumbnail(card = best.card)
            }

            SapphireGradientButton(
                text = "Log FX Spend",
                onClick = onLogFxSavings,
                modifier = Modifier.testTag("log_fx_savings_button")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .pressScaleClickable(scaleDown = 0.97f, onClick = onOpenStatementChecker)
                .padding(vertical = 8.dp)
                .testTag("open_statement_checker_button"),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Check Bank Statement Spread →",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (fxResult != null && fxResult.rankedCards.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Wallet Ranking",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                fxResult.rankedCards.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${item.card.shortTitle}",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = buildString {
                                    append("${item.card.fxMarkupPercent}% FX (+PKR ${item.fxFeePkr})")
                                    if (item.whtPkr > 0) append(" • WHT +${item.whtPkr}")
                                    if (item.dealOrRewardSavingsPkr > 0) append(" • Back -${item.dealOrRewardSavingsPkr}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "PKR ${DealNotificationHelper.formatPkr(item.netEffectiveCostPkr)}",
                            style = NumericBadgeStyle,
                            color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (idx < fxResult.rankedCards.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                    }
                }
            }
        }

        fxResult?.betterUnownedOption?.let { opt ->
            HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lower FX option: ${opt.recommendedCardTitle}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = opt.deal.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        val net = opt.deal.eligibleNetworks.firstOrNull() ?: "Visa"
                        val typ = opt.deal.eligibleTypes.firstOrNull() ?: "Debit"
                        val tier = opt.deal.eligibleTiers.firstOrNull() ?: "Classic"
                        onQuickAddCard(opt.deal.bank, net, typ, tier)
                    }
                ) {
                    Text("+ Have It")
                }
            }
        }
    }
}

private fun formatExactMoney(amount: Double, currencyCode: String): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        val isWhole = kotlin.math.abs(amount - amount.roundToInt()) < 0.005
        minimumFractionDigits = if (isWhole) 0 else 2
        maximumFractionDigits = 2
    }
    val formatted = formatter.format(amount)
    return when (currencyCode.uppercase()) {
        "USD" -> "$$formatted"
        "GBP" -> "£$formatted"
        "MYR" -> "RM $formatted"
        "SGD" -> "S$$formatted"
        else -> "${currencyCode.uppercase()} $formatted"
    }
}
