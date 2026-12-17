package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCardOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.BankCategory
import com.example.domain.model.CardNetwork
import com.example.domain.model.CardTier
import com.example.domain.model.CardType
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.components.SleekPill
import com.example.ui.components.SleekSwitch
import com.example.ui.components.WalletCardPass
import com.example.ui.theme.LocalBachatColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyCardsScreen(
    uiState: BachatUiState,
    onSaveCard: (WalletCard) -> Unit,
    onDeleteCard: (Long) -> Unit,
    onToggleCardEnabled: (Long, Boolean) -> Unit,
    onOpenDealsForBank: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    var selectedCardId by remember { mutableStateOf<Long?>(null) }
    var editingCard by remember { mutableStateOf<WalletCard?>(null) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var cardPendingDelete by remember { mutableStateOf<WalletCard?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.walletCards.count { it.isEnabled }} active • Tap card for FX & perks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .clickable {
                                editingCard = null
                                showAddEditSheet = true
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("add_card_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add card",
                                tint = bachatColors.inkCapsuleFg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Add new",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.inkCapsuleFg
                            )
                        }
                    }
                }
            }

            if (uiState.walletCards.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CreditCardOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                            Text("No cards in Wallet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap Add new above — banks, fintech & global cards supported.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(uiState.walletCards, key = { _, card -> card.id }) { index, card ->
                    val isExpanded = selectedCardId == card.id || (selectedCardId == null && index == 0)
                    val topDeals = uiState.cardTopDealsById[card.id].orEmpty()
                    val cardSavedPkr = uiState.cardSavingsByTitle[card.shortTitle] ?: 0

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        WalletCardPass(
                            card = card,
                            onClick = {
                                selectedCardId = if (selectedCardId == card.id) -1L else card.id
                            }
                        )

                        if (card.hasFeeWaiverTracker) {
                            FeeWaiverProgressStrip(card = card)
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            SleekSwitch(
                                                checked = card.isEnabled,
                                                onCheckedChange = { onToggleCardEnabled(card.id, it) },
                                                modifier = Modifier.testTag("toggle_card_${card.id}")
                                            )
                                            Column {
                                                Text(
                                                    text = if (card.isEnabled) "Active • ${card.fxMarkupPercent}% FX • ${card.rewardRatePercent}% Back" else "Paused",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                if (cardSavedPkr > 0) {
                                                    Text(
                                                        text = "Saved PKR ${DealNotificationHelper.formatPkr(cardSavedPkr)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = bachatColors.savingsAccent
                                                    )
                                                }
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    editingCard = card
                                                    showAddEditSheet = true
                                                },
                                                modifier = Modifier.testTag("edit_card_${card.id}")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = "Edit ${card.shortTitle}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = { cardPendingDelete = card },
                                                modifier = Modifier.testTag("delete_card_${card.id}")
                                            ) {
                                                Icon(
                                                    Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete ${card.shortTitle}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (card.travelPerks.isNotEmpty() || card.loungeAccess.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (card.loungeAccess.isNotBlank()) {
                                                PerkBadge(text = card.loungeAccess)
                                            }
                                            card.travelPerks.take(3).forEach { perk ->
                                                PerkBadge(text = perk)
                                            }
                                        }
                                    }

                                    if (topDeals.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            topDeals.forEach { deal ->
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .height(25.dp)
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(bachatColors.inkCapsuleBg)
                                                        .clickable { onOpenDealsForBank(card.bank) }
                                                        .padding(horizontal = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${deal.merchantName} ${deal.discountPercent}%",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = bachatColors.inkCapsuleFg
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

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Zero card numbers or CVVs stored • 100% on-device",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showAddEditSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddEditSheet = false },
            sheetState = sheetState
        ) {
            AddEditCardSheetContent(
                initialCard = editingCard,
                onDismiss = { showAddEditSheet = false },
                onSave = { saved ->
                    onSaveCard(saved)
                    showAddEditSheet = false
                }
            )
        }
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
private fun FeeWaiverProgressStrip(card: WalletCard) {
    val bachatColors = LocalBachatColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("fee_waiver_bar_${card.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (card.feeWaived) {
                    "Annual fee waived ✓"
                } else {
                    "PKR ${DealNotificationHelper.formatPkr(card.remainingFeeSpendPkr)} left to waive fee"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (card.feeWaived) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = buildString {
                    if (card.annualFeePkr > 0) append("Fee PKR ${DealNotificationHelper.formatPkr(card.annualFeePkr)}")
                    if (card.renewalMonth.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("Ren ${card.renewalMonth}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = card.feeWaiverProgress.coerceAtLeast(0.03f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (card.feeWaived) bachatColors.savingsAccent
                        else MaterialTheme.colorScheme.onBackground
                    )
            )
        }
    }
}

@Composable
private fun PerkBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AddEditCardSheetContent(
    initialCard: WalletCard?,
    onDismiss: () -> Unit,
    onSave: (WalletCard) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val initialBankInfo = PakistaniBank.fromName(initialCard?.bank ?: PakistaniBank.HBL.displayName)
    var selectedBankCategory by remember { mutableStateOf<BankCategory?>(initialBankInfo.bankCategory) }
    var selectedBank by remember { mutableStateOf(initialCard?.bank ?: PakistaniBank.HBL.displayName) }
    var selectedNetwork by remember { mutableStateOf(initialCard?.network ?: CardNetwork.VISA.displayName) }
    var selectedType by remember { mutableStateOf(initialCard?.type ?: CardType.DEBIT.displayName) }
    var selectedTier by remember { mutableStateOf(initialCard?.tier ?: CardTier.PLATINUM.displayName) }
    var fxMarkupText by remember { mutableStateOf((initialCard?.fxMarkupPercent ?: initialBankInfo.defaultFxMarkupPercent).toString()) }
    var rewardRateText by remember { mutableStateOf((initialCard?.rewardRatePercent ?: initialBankInfo.defaultRewardRatePercent).toString()) }
    var loungeAccess by remember { mutableStateOf(initialCard?.loungeAccess ?: "") }
    var nickname by remember { mutableStateOf(initialCard?.nickname ?: "") }
    var annualFeeText by remember { mutableStateOf(initialCard?.annualFeePkr?.takeIf { it > 0 }?.toString() ?: "") }
    var feeWaiverTargetText by remember { mutableStateOf(initialCard?.feeWaiverTargetPkr?.takeIf { it > 0 }?.toString() ?: "") }
    var currentYearSpendText by remember { mutableStateOf(initialCard?.currentYearSpendPkr?.takeIf { it > 0 }?.toString() ?: "") }
    var renewalMonth by remember { mutableStateOf(initialCard?.renewalMonth ?: "") }

    val filteredBanks = remember(selectedBankCategory) {
        if (selectedBankCategory == null) PakistaniBank.entries
        else PakistaniBank.entries.filter { it.bankCategory == selectedBankCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (initialCard == null) "Add to Wallet" else "Edit Card",
            style = MaterialTheme.typography.titleLarge
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Issuer Type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SleekPill(
                    text = "All",
                    selected = selectedBankCategory == null,
                    onClick = { selectedBankCategory = null }
                )
                BankCategory.entries.forEach { cat ->
                    SleekPill(
                        text = cat.label,
                        selected = selectedBankCategory == cat,
                        onClick = { selectedBankCategory = cat },
                        selectedBg = bachatColors.inkCapsuleBg,
                        selectedFg = bachatColors.inkCapsuleFg
                    )
                }
            }
        }

        SelectorSection(
            label = "Bank / Wallet",
            options = filteredBanks.map { it.displayName },
            selected = selectedBank,
            tagPrefix = "select_bank",
            onSelect = { bankName ->
                selectedBank = bankName
                val info = PakistaniBank.fromName(bankName)
                selectedNetwork = info.defaultNetwork
                selectedType = info.defaultType
                fxMarkupText = info.defaultFxMarkupPercent.toString()
                rewardRateText = info.defaultRewardRatePercent.toString()
            }
        )
        SelectorSection(
            label = "Network",
            options = CardNetwork.entries.map { it.displayName },
            selected = selectedNetwork,
            tagPrefix = "select_network",
            onSelect = { selectedNetwork = it }
        )
        SelectorSection(
            label = "Type",
            options = CardType.entries.map { it.displayName },
            selected = selectedType,
            tagPrefix = "select_type",
            onSelect = { selectedType = it }
        )
        SelectorSection(
            label = "Tier",
            options = CardTier.entries.map { it.displayName },
            selected = selectedTier,
            tagPrefix = "select_tier",
            onSelect = { selectedTier = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = fxMarkupText,
                onValueChange = { raw -> fxMarkupText = raw.filter { it.isDigit() || it == '.' }.take(5) },
                modifier = Modifier.weight(1f),
                label = { Text("FX Fee %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = rewardRateText,
                onValueChange = { raw -> rewardRateText = raw.filter { it.isDigit() || it == '.' }.take(5) },
                modifier = Modifier.weight(1f),
                label = { Text("Cashback %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        OutlinedTextField(
            value = loungeAccess,
            onValueChange = { loungeAccess = it.take(30) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Airport Lounge / Travel Perk (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it.take(28) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_nickname_input"),
            label = { Text("Label (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Text(
            text = "Annual Fee Waiver Tracker (Optional)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = annualFeeText,
                onValueChange = { raw -> annualFeeText = raw.filter { it.isDigit() }.take(6) },
                modifier = Modifier.weight(1f),
                label = { Text("Annual Fee") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = feeWaiverTargetText,
                onValueChange = { raw -> feeWaiverTargetText = raw.filter { it.isDigit() }.take(8) },
                modifier = Modifier.weight(1f),
                label = { Text("Waiver Target") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = currentYearSpendText,
                onValueChange = { raw -> currentYearSpendText = raw.filter { it.isDigit() }.take(8) },
                modifier = Modifier.weight(1f),
                label = { Text("YTD Spend (PKR)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = renewalMonth,
                onValueChange = { renewalMonth = it.take(10) },
                modifier = Modifier.weight(1f),
                label = { Text("Renewal Month") },
                placeholder = { Text("e.g. Dec") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(bachatColors.inkCapsuleBg)
                    .clickable {
                        val bankInfo = PakistaniBank.fromName(selectedBank)
                        val fx = fxMarkupText.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: bankInfo.defaultFxMarkupPercent
                        val reward = rewardRateText.toDoubleOrNull()?.coerceIn(0.0, 15.0) ?: bankInfo.defaultRewardRatePercent
                        val perks = PakistaniBank.defaultTravelPerks(bankInfo, selectedTier, fx)
                        onSave(
                            WalletCard(
                                id = initialCard?.id ?: 0L,
                                bank = selectedBank,
                                network = selectedNetwork,
                                type = selectedType,
                                tier = selectedTier,
                                nickname = nickname.trim(),
                                isEnabled = initialCard?.isEnabled ?: true,
                                fxMarkupPercent = fx,
                                rewardRatePercent = reward,
                                loungeAccess = loungeAccess.trim(),
                                travelPerks = perks,
                                annualFeePkr = annualFeeText.toIntOrNull() ?: 0,
                                feeWaiverTargetPkr = feeWaiverTargetText.toIntOrNull() ?: 0,
                                currentYearSpendPkr = currentYearSpendText.toIntOrNull() ?: 0,
                                renewalMonth = renewalMonth.trim(),
                                createdAt = initialCard?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                    .padding(horizontal = 20.dp)
                    .testTag("save_card_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (initialCard == null) "Add Card" else "Save",
                    style = MaterialTheme.typography.labelLarge,
                    color = bachatColors.inkCapsuleFg
                )
            }
        }
    }
}

@Composable
private fun SelectorSection(
    label: String,
    options: List<String>,
    selected: String,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                val isSelected = option.equals(selected, ignoreCase = true)
                SleekPill(
                    text = option,
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.testTag("${tagPrefix}_${option.lowercase().replace(" ", "_")}"),
                    selectedBg = bachatColors.inkCapsuleBg,
                    selectedFg = bachatColors.inkCapsuleFg
                )
            }
        }
    }
}
