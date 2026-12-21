package com.example.ui.screens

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCardOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.zIndex
import androidx.compose.animation.AnimatedVisibility
import com.example.domain.model.BankCategory
import com.example.domain.model.CardCatalog
import com.example.domain.model.CardNetwork
import com.example.domain.model.CardTier
import com.example.domain.model.CardType
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.components.RealisticWalletCardFace
import com.example.ui.components.SapphireGradientButton
import com.example.ui.components.SleekPill
import com.example.ui.components.SleekSwitch
import com.example.ui.components.SmsSpendHelperSheet
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCardsScreen(
    uiState: BachatUiState,
    onSaveCard: (WalletCard) -> Unit,
    onDeleteCard: (Long) -> Unit,
    onToggleCardEnabled: (Long, Boolean) -> Unit,
    onOpenDealsForBank: (String) -> Unit,
    onUpdateLoungeVisits: (Long, Int) -> Unit = { _, _ -> },
    onLogSmsSpend: (String, Int, Int, Int, WalletCard?) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val cards = uiState.walletCards
    val activeCards = cards.filter { it.isEnabled }

    var selectedCardId by remember { mutableStateOf<Long?>(null) }
    var editingCard by remember { mutableStateOf<WalletCard?>(null) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var cardForSpendSheet by remember { mutableStateOf<WalletCard?>(null) }
    var cardPendingDelete by remember { mutableStateOf<WalletCard?>(null) }
    var showLoungeStepper by remember { mutableStateOf(false) }
    var showSmsHelperSheet by remember { mutableStateOf(false) }

    val activeCard = remember(cards, selectedCardId) {
        cards.firstOrNull { it.id == selectedCardId }
            ?: cards.firstOrNull { it.isEnabled }
            ?: cards.firstOrNull()
    }

    val backDeckCards = remember(cards, activeCard?.id) {
        if (activeCard == null) emptyList()
        else cards.filter { it.id != activeCard.id }.take(3)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Editorial Header: Serif "Your Wallet" + muted subtitle left, emerald "+ Add" right
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Your Wallet",
                        style = EditorialSerifHeroStyle.copy(
                            fontSize = 33.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${activeCards.size} active cards • ${uiState.settings.activeCountry.currencyCode}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.92f) {
                            editingCard = null
                            showAddEditSheet = true
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("add_card_fab")
                )
            }
        }

        if (activeCard == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreditCardOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Your wallet is empty",
                        style = EditorialSerifHeroStyle.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Add your debit, credit, or digital cards to match local discounts and compare FX fees.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    SapphireGradientButton(
                        text = "+ Add Your First Card",
                        onClick = {
                            editingCard = null
                            showAddEditSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .testTag("empty_wallet_add_card_button")
                    )
                }
            }
        } else {
            // Softly Layered Floating Card Deck (10dp peek, clean clipped top edges)
            item {
                val peekCount = backDeckCards.size
                val peekStepDp = 10.dp
                val totalHeight = 212.dp + peekStepDp * peekCount

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeight)
                    ) {
                        // Background cards peeking cleanly from top (no sliced text behind front card)
                        backDeckCards.reversed().forEachIndexed { revIdx, peekCard ->
                            val depthFromBack = revIdx
                            val topY = peekStepDp * depthFromBack
                            val horizInset = (peekCount - depthFromBack) * 7

                            PeekingWalletCardStrip(
                                card = peekCard,
                                onClick = { selectedCardId = peekCard.id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizInset.dp)
                                    .offset(y = topY)
                                    .zIndex(depthFromBack.toFloat())
                                    .testTag("wallet_card_${peekCard.id}")
                            )
                        }

                        // Front active realistic card
                        RealisticWalletCardFace(
                            card = activeCard,
                            onClick = {
                                if (cards.size > 1) {
                                    val curIdx = cards.indexOfFirst { it.id == activeCard.id }.coerceAtLeast(0)
                                    val nextCard = cards[(curIdx + 1) % cards.size]
                                    selectedCardId = nextCard.id
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = peekStepDp * peekCount)
                                .zIndex((peekCount + 1).toFloat())
                        )
                    }

                    // Active Card Indicator Caption
                    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                    val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                    val mutedInk = if (isLight) Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .pressScaleClickable(
                                enabled = cards.size > 1,
                                scaleDown = 0.97f
                            ) {
                                val curIdx = cards.indexOfFirst { it.id == activeCard.id }.coerceAtLeast(0)
                                selectedCardId = cards[(curIdx + 1) % cards.size].id
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (activeCard.isEnabled) MaterialTheme.colorScheme.primary
                                    else mutedInk.copy(alpha = 0.45f)
                                )
                        )
                        Spacer(Modifier.width(7.dp))
                        val captionText = buildAnnotatedString {
                            withStyle(SpanStyle(color = primaryInk, fontWeight = FontWeight.Bold)) {
                                append("${activeCard.bank} ${activeCard.tier} ${activeCard.network}")
                            }
                            withStyle(SpanStyle(color = mutedInk, fontWeight = FontWeight.Medium)) {
                                append(if (activeCard.isEnabled) " • Primary" else " • Paused")
                            }
                        }
                        Text(
                            text = captionText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (cards.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            cards.forEach { card ->
                                val isCurrent = card.id == activeCard.id
                                Box(
                                    modifier = Modifier
                                        .size(width = if (isCurrent) 16.dp else 5.dp, height = 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) MaterialTheme.colorScheme.primary
                                            else bachatColors.cardBorder
                                        )
                                        .clickable { selectedCardId = card.id }
                                )
                            }
                        }
                    }
                }
            }

            // Open-Canvas Annual Fee Waiver — crisp clearly visible 4dp rounded bar
            item {
                val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                val trackColor = if (isLight) Color(0xFFE5E7EB) else MaterialTheme.colorScheme.surfaceVariant
                val fillEmerald = if (isLight) Color(0xFF047857) else MaterialTheme.colorScheme.primary

                val feeRightLabel = when {
                    activeCard.feeWaived -> "Waived ✓"
                    activeCard.hasFeeWaiverTracker -> "PKR ${DealNotificationHelper.formatPkr(activeCard.remainingFeeSpendPkr)} left"
                    else -> "Set target"
                }
                val progressFraction = if (activeCard.hasFeeWaiverTracker) {
                    activeCard.feeWaiverProgress.coerceIn(0f, 1f)
                } else {
                    0f
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.98f) { cardForSpendSheet = activeCard }
                        .padding(top = 8.dp, bottom = 6.dp)
                        .testTag("fee_waiver_bar_${activeCard.id}"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Annual Fee Waiver",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = feeRightLabel,
                            style = NumericBadgeStyle.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = fillEmerald
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(trackColor)
                    ) {
                        if (progressFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = progressFraction.coerceAtLeast(0.05f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(fillEmerald)
                            )
                        }
                    }
                }
            }

            // 3 Borderless Inline Metrics separated by 1dp vertical hairlines + expandable Lounge Visit Counter
            item {
                val loungeValue = remember(activeCard.loungeAccess, activeCard.loungeVisitsTotal, activeCard.loungeVisitsUsed) {
                    if (activeCard.hasLoungeCounter) {
                        "${activeCard.loungeVisitsRemaining} / ${activeCard.loungeVisitsTotal}"
                    } else {
                        val raw = activeCard.loungeAccess.trim()
                        val ratioMatch = Regex("""\d+\s*/\s*\d+""").find(raw)
                        when {
                            ratioMatch != null -> ratioMatch.value
                            raw.isBlank() -> "—"
                            raw.length <= 10 -> raw
                            raw.contains("unlimited", true) -> "Unlimited"
                            else -> raw.split(" ").take(2).joinToString(" ")
                        }
                    }
                }
                val fxValue = if (activeCard.fxMarkupPercent <= 0.0) {
                    "0%"
                } else {
                    "${activeCard.fxMarkupPercent}%"
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WalletInlineMetric(
                            value = fxValue,
                            label = "FX Markup",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            thickness = 1.dp,
                            color = bachatColors.cardBorder
                        )
                        WalletInlineMetric(
                            value = loungeValue,
                            label = if (activeCard.hasLoungeCounter) "Lounges Left ▾" else "Lounges Left",
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.94f) {
                                    if (activeCard.hasLoungeCounter) {
                                        showLoungeStepper = !showLoungeStepper
                                    } else {
                                        editingCard = activeCard
                                        showAddEditSheet = true
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .testTag("lounge_metric_${activeCard.id}")
                        )
                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            thickness = 1.dp,
                            color = bachatColors.cardBorder
                        )
                        WalletInlineMetric(
                            value = activeCard.renewalMonth.ifBlank { "—" },
                            label = "Renewal",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(visible = showLoungeStepper && activeCard.hasLoungeCounter) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .pressScaleClickable(
                                        enabled = activeCard.loungeVisitsRemaining > 0,
                                        scaleDown = 0.9f
                                    ) {
                                        onUpdateLoungeVisits(
                                            activeCard.id,
                                            (activeCard.loungeVisitsUsed + 1).coerceAtMost(activeCard.loungeVisitsTotal)
                                        )
                                    }
                                    .size(40.dp)
                                    .testTag("lounge_use_minus_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${activeCard.loungeVisitsRemaining} / ${activeCard.loungeVisitsTotal} left",
                                    style = NumericBadgeStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Tap − after a lounge visit",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .pressScaleClickable(
                                        enabled = activeCard.loungeVisitsUsed > 0,
                                        scaleDown = 0.9f
                                    ) {
                                        onUpdateLoungeVisits(
                                            activeCard.id,
                                            (activeCard.loungeVisitsUsed - 1).coerceAtLeast(0)
                                        )
                                    }
                                    .size(40.dp)
                                    .testTag("lounge_restore_plus_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Hairline Divider + Borderless Text Actions ("Update Spend" | "Edit" | "Remove")
            item {
                val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                val removeInk = if (isLight) Color(0xFFB91C1C) else MaterialTheme.colorScheme.error

                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.95f) { cardForSpendSheet = activeCard }
                                .padding(vertical = 15.dp)
                                .testTag("update_spend_${activeCard.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Update Spend",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(22.dp),
                            thickness = 1.dp,
                            color = bachatColors.cardBorder
                        )

                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.95f) {
                                    editingCard = activeCard
                                    showAddEditSheet = true
                                }
                                .padding(vertical = 15.dp)
                                .testTag("edit_card_${activeCard.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = primaryInk,
                                maxLines = 1
                            )
                        }

                        VerticalDivider(
                            modifier = Modifier.height(22.dp),
                            thickness = 1.dp,
                            color = bachatColors.cardBorder
                        )

                        Box(
                            modifier = Modifier
                                .weight(0.95f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.95f) { cardPendingDelete = activeCard }
                                .padding(vertical = 15.dp)
                                .testTag("remove_card_action_${activeCard.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Remove",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = removeInk,
                                maxLines = 1
                            )
                        }
                    }

                    // Whisper-subtle Bank Offers link when active card has matching deals
                    val topDeals = uiState.cardTopDealsById[activeCard.id].orEmpty()
                    if (topDeals.isNotEmpty()) {
                        HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.98f) { onOpenDealsForBank(activeCard.bank) }
                                .padding(vertical = 14.dp, horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${topDeals.size} offers matched for ${activeCard.bank}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (isLight) Color(0xFF5A626E) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Card Full Sheet
    if (showAddEditSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddEditSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            com.example.ui.components.AddEditCardSheetContent(
                initialCard = editingCard,
                onDismiss = { showAddEditSheet = false },
                onSave = { saved ->
                    onSaveCard(saved)
                    showAddEditSheet = false
                }
            )
        }
    }

    // Update Spend / Active Toggle / Remove Sheet
    cardForSpendSheet?.let { targetCard ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var spendText by remember(targetCard.id) {
            mutableStateOf(targetCard.currentYearSpendPkr.takeIf { it > 0 }?.toString() ?: "")
        }
        var targetText by remember(targetCard.id) {
            mutableStateOf(targetCard.feeWaiverTargetPkr.takeIf { it > 0 }?.toString() ?: "")
        }

        ModalBottomSheet(
            onDismissRequest = { cardForSpendSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${targetCard.bank} ${targetCard.network}",
                    style = MaterialTheme.typography.titleLarge
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (targetCard.isEnabled) "Active in Radar & Offers" else "Paused",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Toggle off to temporarily skip in matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SleekSwitch(
                        checked = targetCard.isEnabled,
                        onCheckedChange = { enabled ->
                            onToggleCardEnabled(targetCard.id, enabled)
                            cardForSpendSheet = targetCard.copy(isEnabled = enabled)
                        },
                        modifier = Modifier.testTag("toggle_card_${targetCard.id}")
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = spendText,
                        onValueChange = { raw -> spendText = raw.filter { it.isDigit() }.take(8) },
                        modifier = Modifier.weight(1f),
                        label = { Text("YTD Spend (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { raw -> targetText = raw.filter { it.isDigit() }.take(8) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Waiver Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            cardForSpendSheet = null
                            showSmsHelperSheet = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_sms_helper_from_wallet")
                    ) {
                        Text("Paste Bank SMS", color = MaterialTheme.colorScheme.primary)
                    }
                }

                SapphireGradientButton(
                    text = "Save Spend",
                    onClick = {
                        onSaveCard(
                            targetCard.copy(
                                currentYearSpendPkr = spendText.toIntOrNull() ?: 0,
                                feeWaiverTargetPkr = targetText.toIntOrNull() ?: 0
                            )
                        )
                        cardForSpendSheet = null
                    },
                    modifier = Modifier.testTag("save_spend_button")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = {
                            cardPendingDelete = targetCard
                            cardForSpendSheet = null
                        },
                        modifier = Modifier.testTag("delete_card_${targetCard.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove card",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Remove Card",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    if (showSmsHelperSheet) {
        SmsSpendHelperSheet(
            walletCards = cards,
            settings = uiState.settings,
            onDismiss = { showSmsHelperSheet = false },
            onLogParsed = onLogSmsSpend
        )
    }

    cardPendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { cardPendingDelete = null },
            title = { Text("Remove ${card.shortTitle}?") },
            text = { Text("It will no longer be matched against nearby or FX deals.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCard(card.id)
                        cardPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_card_button")
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { cardPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PeekingWalletCardStrip(
    card: WalletCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bankInfo = PakistaniBank.fromName(card.bank)
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 14.dp, bottomEnd = 14.dp),
        shadowElevation = 4.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = if (card.isEnabled) {
                            listOf(bankInfo.primaryColor, bankInfo.secondaryColor)
                        } else {
                            listOf(Color(0xFF6B7280), Color(0xFF4B5563))
                        }
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    }
}

@Composable
private fun WalletInlineMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val labelInk = if (isLight) Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            style = NumericBadgeStyle.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            ),
            color = primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = labelInk,
            maxLines = 1
        )
    }
}
