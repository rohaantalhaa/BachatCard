package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BankCategory
import com.example.domain.model.CardCatalog
import com.example.domain.model.CardCatalogEntry
import com.example.domain.model.CardNetwork
import com.example.domain.model.CardTier
import com.example.domain.model.CardType
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.LocalBachatColors

@Composable
fun AddEditCardSheetContent(
    initialCard: WalletCard?,
    onDismiss: () -> Unit,
    onSave: (WalletCard) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val primaryInk = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val mutedInk = if (isLight) Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
    val emerald = if (isLight) Color(0xFF047857) else MaterialTheme.colorScheme.primary
    val subtleSurface = if (isLight) Color(0xFFF5F4F0) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val hairline = if (isLight) Color(0xFFE8E6DF) else bachatColors.cardBorder

    val initialBankInfo = PakistaniBank.fromName(initialCard?.bank ?: PakistaniBank.HBL.displayName)
    var selectedBankCategory by remember {
        mutableStateOf<BankCategory?>(if (initialCard != null) initialBankInfo.bankCategory else null)
    }
    var bankSearchQuery by remember { mutableStateOf("") }
    var selectedBank by remember { mutableStateOf(initialCard?.bank ?: PakistaniBank.HBL.displayName) }
    var selectedNetwork by remember { mutableStateOf(initialCard?.network ?: CardNetwork.VISA.displayName) }
    var selectedType by remember { mutableStateOf(initialCard?.type ?: CardType.DEBIT.displayName) }
    var selectedTier by remember { mutableStateOf(initialCard?.tier ?: CardTier.PLATINUM.displayName) }
    var fxMarkupText by remember { mutableStateOf((initialCard?.fxMarkupPercent ?: initialBankInfo.defaultFxMarkupPercent).toString()) }
    var rewardRateText by remember { mutableStateOf((initialCard?.rewardRatePercent ?: initialBankInfo.defaultRewardRatePercent).toString()) }
    var loungeAccess by remember { mutableStateOf(initialCard?.loungeAccess ?: "") }
    var loungeTotalText by remember { mutableStateOf(initialCard?.loungeVisitsTotal?.takeIf { it > 0 }?.toString() ?: "") }
    var loungeUsedText by remember { mutableStateOf(initialCard?.loungeVisitsUsed?.takeIf { it > 0 }?.toString() ?: "") }
    var nickname by remember { mutableStateOf(initialCard?.nickname ?: "") }
    var annualFeeText by remember { mutableStateOf(initialCard?.annualFeePkr?.takeIf { it > 0 }?.toString() ?: "") }
    var feeWaiverTargetText by remember { mutableStateOf(initialCard?.feeWaiverTargetPkr?.takeIf { it > 0 }?.toString() ?: "") }
    var currentYearSpendText by remember { mutableStateOf(initialCard?.currentYearSpendPkr?.takeIf { it > 0 }?.toString() ?: "") }
    var renewalMonth by remember { mutableStateOf(initialCard?.renewalMonth ?: "") }
    var showAdvancedDetails by remember { mutableStateOf(initialCard != null) }

    val catalogForBank = remember(selectedBank) { CardCatalog.forBank(selectedBank) }
    val filteredBanks = remember(selectedBankCategory, bankSearchQuery) {
        val byCat = if (selectedBankCategory == null) PakistaniBank.selectableBanks
        else PakistaniBank.selectableBanks.filter { it.bankCategory == selectedBankCategory }
        val q = bankSearchQuery.trim()
        if (q.isEmpty()) byCat
        else byCat.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.shortCode.contains(q, ignoreCase = true)
        }
    }

    val previewBankInfo = remember(selectedBank) { PakistaniBank.fromName(selectedBank) }
    val previewCard = remember(
        selectedBank, selectedNetwork, selectedType, selectedTier, nickname,
        fxMarkupText, rewardRateText, loungeAccess, annualFeeText, feeWaiverTargetText,
        currentYearSpendText, renewalMonth, loungeUsedText, loungeTotalText
    ) {
        val fx = fxMarkupText.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: previewBankInfo.defaultFxMarkupPercent
        val reward = rewardRateText.toDoubleOrNull()?.coerceIn(0.0, 15.0) ?: previewBankInfo.defaultRewardRatePercent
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
            annualFeePkr = annualFeeText.toIntOrNull() ?: 0,
            feeWaiverTargetPkr = feeWaiverTargetText.toIntOrNull() ?: 0,
            currentYearSpendPkr = currentYearSpendText.toIntOrNull() ?: 0,
            renewalMonth = renewalMonth.trim(),
            loungeVisitsUsed = loungeUsedText.toIntOrNull() ?: 0,
            loungeVisitsTotal = loungeTotalText.toIntOrNull() ?: 0
        )
    }

    val perkSummary = remember(fxMarkupText, rewardRateText, loungeTotalText, feeWaiverTargetText, renewalMonth) {
        val parts = mutableListOf<String>()
        fxMarkupText.toDoubleOrNull()?.let { parts.add("${trimZero(it)}% FX") }
        rewardRateText.toDoubleOrNull()?.takeIf { it > 0.0 }?.let { parts.add("${trimZero(it)}% back") }
        loungeTotalText.toIntOrNull()?.takeIf { it > 0 }?.let { parts.add("$it lounges/yr") }
        feeWaiverTargetText.toIntOrNull()?.takeIf { it > 0 }?.let {
            parts.add("PKR ${compactNumber(it)} waiver")
        }
        if (renewalMonth.isNotBlank()) parts.add("${renewalMonth.trim()} renewal")
        parts.joinToString(" • ").ifBlank { "Customize FX fee, cashback & annual fee waiver" }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = emerald,
        unfocusedBorderColor = hairline,
        focusedLabelColor = emerald,
        cursorColor = emerald
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Scrollable editorial body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (initialCard == null) "Add to Wallet" else "Edit Card",
                        style = EditorialSerifHeroStyle.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryInk
                    )
                    Text(
                        text = "Pick your bank & card lineup — zero card numbers stored",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = mutedInk
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_add_card_sheet_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(subtleSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = primaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. Live Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                RealisticWalletCardFace(
                    card = previewCard,
                    modifier = Modifier.height(190.dp)
                )
            }

            // 3. Bank Search + Issuer Filter + Visual Bank Carousel
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BANK OR WALLET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = mutedInk
                    )
                    Text(
                        text = "${filteredBanks.size} issuers",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = mutedInk
                    )
                }

                // Sleek capsule search bar
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    color = subtleSurface,
                    border = BorderStroke(1.dp, hairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (bankSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search HBL, Meezan, Alfalah, SadaPay…",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = bankSearchQuery,
                                onValueChange = { bankSearchQuery = it.take(28) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bank_search_input"),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = primaryInk,
                                    fontSize = 13.5.sp
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(emerald)
                            )
                        }
                        if (bankSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { bankSearchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = mutedInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Compact issuer category pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SleekPill(
                        text = "All",
                        selected = selectedBankCategory == null,
                        onClick = { selectedBankCategory = null },
                        selectedBg = primaryInk,
                        selectedFg = if (isLight) Color.White else Color(0xFF111827)
                    )
                    BankCategory.entries.forEach { cat ->
                        val shortLabel = when (cat) {
                            BankCategory.TRADITIONAL -> "Banks"
                            BankCategory.DIGITAL_MICROFINANCE -> "Digital"
                            BankCategory.GLOBAL -> "Global"
                        }
                        SleekPill(
                            text = shortLabel,
                            selected = selectedBankCategory == cat,
                            onClick = { selectedBankCategory = cat },
                            selectedBg = primaryInk,
                            selectedFg = if (isLight) Color.White else Color(0xFF111827)
                        )
                    }
                }

                // Visual Bank Tiles with branded color monograms
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(filteredBanks, key = { it.name }) { bank ->
                        val isSelected = selectedBank.equals(bank.displayName, ignoreCase = true)
                        BankVisualPickerTile(
                            bank = bank,
                            selected = isSelected,
                            emerald = emerald,
                            primaryInk = primaryInk,
                            mutedInk = mutedInk,
                            hairline = hairline,
                            subtleSurface = subtleSurface,
                            onClick = {
                                selectedBank = bank.displayName
                                selectedNetwork = bank.defaultNetwork
                                selectedType = bank.defaultType
                                fxMarkupText = bank.defaultFxMarkupPercent.toString()
                                rewardRateText = bank.defaultRewardRatePercent.toString()
                                // Reset catalog-derived fields only if switching away from editing initial card
                                if (initialCard == null || !bank.displayName.equals(initialCard.bank, true)) {
                                    loungeTotalText = ""
                                    loungeAccess = ""
                                    annualFeeText = ""
                                    feeWaiverTargetText = ""
                                    nickname = ""
                                }
                            }
                        )
                    }
                }
            }

            // 4. Official Card Lineup Quick-Fill Showcase
            if (catalogForBank.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$selectedBank LINEUP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = emerald
                        )
                        Text(
                            text = "Tap to auto-fill",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = mutedInk
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(catalogForBank, key = { "${it.bank}_${it.cardName}" }) { preset ->
                            val isSelected = selectedNetwork.equals(preset.network, true) &&
                                selectedType.equals(preset.type, true) &&
                                selectedTier.equals(preset.tier, true)
                            CatalogLineupCard(
                                preset = preset,
                                selected = isSelected,
                                emerald = emerald,
                                primaryInk = primaryInk,
                                mutedInk = mutedInk,
                                hairline = hairline,
                                onClick = {
                                    selectedNetwork = preset.network
                                    selectedType = preset.type
                                    selectedTier = preset.tier
                                    fxMarkupText = preset.fxMarkupPercent.toString()
                                    rewardRateText = preset.rewardRatePercent.toString()
                                    annualFeeText = preset.annualFeePkr.takeIf { it > 0 }?.toString() ?: ""
                                    feeWaiverTargetText = preset.feeWaiverTargetPkr.takeIf { it > 0 }?.toString() ?: ""
                                    loungeTotalText = preset.loungeTotal.takeIf { it > 0 }?.toString() ?: ""
                                    loungeAccess = preset.loungeLabel
                                    if (preset.renewalMonthDefault.isNotBlank()) {
                                        renewalMonth = preset.renewalMonthDefault
                                    }
                                    nickname = preset.cardName
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = hairline)

            // 5. Network, Type & Tier Selectors
            AttributeSelectorRow(
                label = "NETWORK",
                options = CardNetwork.entries.map { it.displayName },
                selected = selectedNetwork,
                tagPrefix = "select_network",
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                emerald = emerald,
                hairline = hairline,
                onSelect = { selectedNetwork = it }
            )

            AttributeSelectorRow(
                label = "CARD TYPE",
                options = CardType.entries.map { it.displayName },
                selected = selectedType,
                tagPrefix = "select_type",
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                emerald = emerald,
                hairline = hairline,
                onSelect = { selectedType = it }
            )

            AttributeSelectorRow(
                label = "TIER",
                options = CardTier.entries.map { it.displayName },
                selected = selectedTier,
                tagPrefix = "select_tier",
                primaryInk = primaryInk,
                mutedInk = mutedInk,
                emerald = emerald,
                hairline = hairline,
                onSelect = { selectedTier = it }
            )

            // Label (always handy)
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.take(28) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_nickname_input"),
                label = { Text("Card nickname (optional)") },
                placeholder = { Text("e.g. Salary Card, Dining Card") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CreditCard,
                        contentDescription = null,
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            // 6. Collapsible Perks & Fee Waiver Details
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showAdvancedDetails = !showAdvancedDetails }
                    .testTag("toggle_advanced_card_details"),
                shape = RoundedCornerShape(14.dp),
                color = subtleSurface,
                border = BorderStroke(1.dp, hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Perks & Fee Waiver Tracker",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = perkSummary,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = mutedInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showAdvancedDetails) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (showAdvancedDetails) "Hide details" else "Show details",
                        tint = primaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showAdvancedDetails,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = fxMarkupText,
                            onValueChange = { raw -> fxMarkupText = raw.filter { it.isDigit() || it == '.' }.take(5) },
                            modifier = Modifier.weight(1f),
                            label = { Text("FX Fee %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = rewardRateText,
                            onValueChange = { raw -> rewardRateText = raw.filter { it.isDigit() || it == '.' }.take(5) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Cashback %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = loungeTotalText,
                            onValueChange = { raw -> loungeTotalText = raw.filter { it.isDigit() }.take(2) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Lounges / Year") },
                            placeholder = { Text("e.g. 6") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = loungeUsedText,
                            onValueChange = { raw -> loungeUsedText = raw.filter { it.isDigit() }.take(2) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Visits Used") },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                    }

                    OutlinedTextField(
                        value = loungeAccess,
                        onValueChange = { loungeAccess = it.take(30) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Lounge / Travel Perk") },
                        placeholder = { Text("e.g. CIP Lounge PK, LoungeKey") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors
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
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = feeWaiverTargetText,
                            onValueChange = { raw -> feeWaiverTargetText = raw.filter { it.isDigit() }.take(8) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Waiver Target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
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
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                        OutlinedTextField(
                            value = renewalMonth,
                            onValueChange = { renewalMonth = it.take(10) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Renewal Month") },
                            placeholder = { Text("e.g. Dec") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Pinned action bar
        HorizontalDivider(thickness = 1.dp, color = hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = "Cancel",
                    color = mutedInk,
                    fontWeight = FontWeight.SemiBold
                )
            }
            SapphireGradientButton(
                text = if (initialCard == null) "Add to Wallet" else "Save Changes",
                onClick = {
                    val bankInfo = PakistaniBank.fromName(selectedBank)
                    val fx = fxMarkupText.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: bankInfo.defaultFxMarkupPercent
                    val reward = rewardRateText.toDoubleOrNull()?.coerceIn(0.0, 15.0) ?: bankInfo.defaultRewardRatePercent
                    val perks = PakistaniBank.defaultTravelPerks(bankInfo, selectedTier, fx)
                    onSave(
                        previewCard.copy(
                            travelPerks = perks,
                            createdAt = initialCard?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_card_button")
            )
        }
    }
}

@Composable
private fun BankVisualPickerTile(
    bank: PakistaniBank,
    selected: Boolean,
    emerald: Color,
    primaryInk: Color,
    mutedInk: Color,
    hairline: Color,
    subtleSurface: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.97f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bank_tile_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) emerald else hairline,
        label = "bank_tile_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) emerald.copy(alpha = 0.08f) else subtleSurface,
        label = "bank_tile_bg"
    )
    val monogram = remember(bank.displayName) {
        bank.shortCode.take(3).uppercase()
    }
    val shortTitle = remember(bank.displayName) {
        bank.displayName
            .replace("Bank ", "")
            .replace(" Bank", "")
            .replace("Standard Chartered", "SCB")
            .replace("National (NBP)", "NBP")
            .replace("Dubai Islamic", "DIB")
    }

    Surface(
        modifier = Modifier
            .width(82.dp)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("select_bank_${bank.displayName.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bank.primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monogram.take(2),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        ),
                        color = Color.White
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(emerald)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }
            Text(
                text = shortTitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) primaryInk else mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CatalogLineupCard(
    preset: CardCatalogEntry,
    selected: Boolean,
    emerald: Color,
    primaryInk: Color,
    mutedInk: Color,
    hairline: Color,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) emerald else hairline,
        label = "catalog_card_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) emerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        label = "catalog_card_bg"
    )
    val feeLine = if (preset.annualFeePkr <= 0) {
        "Zero annual fee"
    } else if (preset.feeWaiverTargetPkr > 0) {
        "PKR ${compactNumber(preset.annualFeePkr)} • ${compactNumber(preset.feeWaiverTargetPkr)} waiver"
    } else {
        "PKR ${DealNotificationHelper.formatPkr(preset.annualFeePkr)}/yr"
    }
    val perkLine = buildString {
        append("${trimZero(preset.fxMarkupPercent)}% FX")
        if (preset.loungeTotal > 0) append(" • ${preset.loungeTotal} lounges")
        else if (preset.rewardRatePercent > 0.0) append(" • ${trimZero(preset.rewardRatePercent)}% back")
    }

    Surface(
        modifier = Modifier
            .width(196.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("catalog_${preset.cardName.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.cardName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = emerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = "${preset.network} • ${preset.type} • ${preset.tier}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = perkLine,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = emerald,
                maxLines = 1
            )
            Text(
                text = feeLine,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AttributeSelectorRow(
    label: String,
    options: List<String>,
    selected: String,
    tagPrefix: String,
    primaryInk: Color,
    mutedInk: Color,
    emerald: Color,
    hairline: Color,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 1.0.sp,
                fontWeight = FontWeight.Bold
            ),
            color = mutedInk
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEach { option ->
                val isSelected = option.equals(selected, ignoreCase = true)
                val bg by animateColorAsState(
                    targetValue = if (isSelected) emerald else Color.Transparent,
                    label = "attr_bg_$option"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) Color.White else primaryInk,
                    label = "attr_fg_$option"
                )
                val border by animateColorAsState(
                    targetValue = if (isSelected) emerald else hairline,
                    label = "attr_border_$option"
                )
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(option) }
                        .testTag("${tagPrefix}_${option.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(50),
                    color = bg,
                    border = BorderStroke(1.dp, border)
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

private fun trimZero(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

private fun compactNumber(value: Int): String = when {
    value >= 1_000_000 -> "${value / 1_000_000.0}".removeSuffix(".0") + "M"
    value >= 1_000 -> "${value / 1_000.0}".removeSuffix(".0") + "k"
    else -> value.toString()
}
