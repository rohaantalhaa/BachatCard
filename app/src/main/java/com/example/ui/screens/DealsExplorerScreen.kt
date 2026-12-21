package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.model.AppCountry
import com.example.domain.model.BankDeal
import com.example.domain.model.CardTier
import com.example.domain.model.MerchantCategory
import com.example.domain.model.PakistaniBank
import com.example.domain.model.toShortDayCode
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.ExplorerFilters
import com.example.ui.NewOfferMatch
import com.example.ui.components.MerchantBrandMark
import com.example.ui.components.SapphireGradientButton
import com.example.ui.components.SleekPill
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.NumericHeroStyle
import java.time.DayOfWeek
import java.time.LocalDate

private val cityFilterOptions = listOf(
    "Attock",
    "Wah Cantt",
    "Islamabad",
    "Rawalpindi",
    "Lahore",
    "Karachi",
    "Peshawar",
    "Multan",
    "Faisalabad",
    "Dubai",
    "London",
    "Riyadh"
)

private fun compactCapLabel(amount: Int): String {
    if (amount <= 0) return "No cap"
    return if (amount >= 1000) {
        val k = amount / 1000.0
        val clean = if (k % 1.0 == 0.0) "${k.toInt()}k" else String.format("%.1fk", k)
        "Cap $clean"
    } else {
        "Cap $amount"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealsExplorerScreen(
    uiState: BachatUiState,
    onUpdateFilters: ((ExplorerFilters) -> ExplorerFilters) -> Unit,
    onTryMerchantOnNearMe: (String) -> Unit,
    onCheckNewOffers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val filters = uiState.explorerFilters
    val activeWalletCards = uiState.walletCards.filter { it.isEnabled }
    val activeCountry = uiState.settings.activeCountry

    var showSearchAndFilters by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedDealForDetail by remember { mutableStateOf<BankDeal?>(null) }
    var selectedDay by remember { mutableStateOf<DayOfWeek?>(null) }

    val activeFacetCount = listOfNotNull(
        filters.selectedBank,
        filters.selectedCity,
        filters.selectedTier
    ).size

    val today = remember { LocalDate.now().dayOfWeek }
    val highlightedDay = selectedDay ?: today

    val dayFilteredDeals = remember(uiState.filteredDeals, selectedDay) {
        val day = selectedDay ?: return@remember uiState.filteredDeals
        val code = day.toShortDayCode()
        uiState.filteredDeals.filter { deal ->
            deal.validDays.isEmpty() || deal.validDays.any { it.equals(code, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 28.dp)
    ) {
        // 1. Minimal Header: Serif "Today’s Offers" left + Crisp Search icon right
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today’s Offers",
                    style = EditorialSerifHeroStyle.copy(
                        fontSize = 33.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )

                IconButton(
                    onClick = { showSearchAndFilters = !showSearchAndFilters },
                    modifier = Modifier.testTag("toggle_deals_search_button")
                ) {
                    Icon(
                        imageVector = if (showSearchAndFilters) Icons.Filled.Close else Icons.Outlined.Search,
                        contentDescription = if (showSearchAndFilters) "Close search" else "Search and filter offers",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }

        // Collapsible Search & Filter Controls (keeps default viewport clean & mockup-faithful)
        item {
            AnimatedVisibility(
                visible = showSearchAndFilters || filters.searchQuery.isNotEmpty() || activeFacetCount > 0 || filters.onlyMyWallet || filters.selectedCategory != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bachatColors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search deals",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (filters.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search merchant, bank, or perk",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = filters.searchQuery,
                                    onValueChange = { q -> onUpdateFilters { it.copy(searchQuery = q) } },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("deals_search_input"),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    singleLine = true,
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                                )
                            }
                            if (filters.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onUpdateFilters { it.copy(searchQuery = "") } }) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SleekPill(
                            text = "My Wallet",
                            selected = filters.onlyMyWallet,
                            onClick = { onUpdateFilters { it.copy(onlyMyWallet = !it.onlyMyWallet) } },
                            modifier = Modifier.testTag("filter_my_wallet_pill")
                        )
                        if (activeCountry == AppCountry.PAKISTAN && filters.selectedCity == null) {
                            SleekPill(
                                text = if (filters.showAllCities) "All Cities" else uiState.effectiveCity,
                                selected = !filters.showAllCities,
                                onClick = { onUpdateFilters { it.copy(showAllCities = !it.showAllCities) } },
                                modifier = Modifier.testTag("city_scope_toggle_pill")
                            )
                        }
                        SleekPill(
                            text = if (activeFacetCount > 0) "Filter ($activeFacetCount)" else "Filter",
                            selected = activeFacetCount > 0,
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.testTag("open_deals_filters_button")
                        )
                        SleekPill(
                            text = "Notify",
                            selected = false,
                            onClick = onCheckNewOffers,
                            modifier = Modifier.testTag("check_new_offers_pill")
                        )
                        MerchantCategory.entries.forEach { cat ->
                            val selected = filters.selectedCategory.equals(cat.displayName, ignoreCase = true)
                            SleekPill(
                                text = cat.displayName,
                                selected = selected,
                                onClick = {
                                    onUpdateFilters {
                                        it.copy(selectedCategory = if (selected) null else cat.displayName)
                                    }
                                },
                                modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // 2. Borderless MON–SUN Strip with emerald dot under active day
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
                    val activeDayColor = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
                    val inactiveDayColor = if (isLight) androidx.compose.ui.graphics.Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
                    val dotEmerald = if (isLight) androidx.compose.ui.graphics.Color(0xFF047857) else MaterialTheme.colorScheme.primary

                    DayOfWeek.entries.forEach { day ->
                        val isActive = day == highlightedDay
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.90f) {
                                    selectedDay = if (selectedDay == day) null else day
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = day.toShortDayCode(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.5.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isActive) activeDayColor else inactiveDayColor
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) dotEmerald
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
            }
        }

        // 3. Open Horizontal "MATCHED TO YOUR WALLET" Spotlight (Zero Boxes)
        if (uiState.newOffersForYou.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "MATCHED TO YOUR WALLET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        items(uiState.newOffersForYou, key = { it.deal.id }) { match ->
                            MatchedWalletSpotlightItem(
                                match = match,
                                onClick = { selectedDealForDetail = match.deal }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
            }
        }

        // 4. Hairline-Divided Deals List (Zero Boxes)
        if (dayFilteredDeals.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = if (uiState.allDeals.isEmpty()) "No verified live offers synced yet" else "No matching deals",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = {
                        selectedDay = null
                        onUpdateFilters { ExplorerFilters(showAllCities = true) }
                    }) {
                        Text("Show all cities & clear filters")
                    }
                }
            }
        } else {
            val scopeCity = if (activeCountry == AppCountry.PAKISTAN && !filters.showAllCities) {
                filters.selectedCity ?: uiState.effectiveCity
            } else {
                ""
            }
            itemsIndexed(dayFilteredDeals, key = { _, deal -> deal.id }) { idx, deal ->
                EditorialOfferRow(
                    deal = deal,
                    effectiveCity = scopeCity,
                    onClick = { selectedDealForDetail = deal }
                )
                if (idx < dayFilteredDeals.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                }
            }
            item {
                Text(
                    text = uiState.settings.dealsVerifiedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 6.dp)
                        .testTag("deals_verified_footer")
                )
            }
        }
    }

    // Filter Bottom Sheet
    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Offers", style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = {
                            onUpdateFilters {
                                ExplorerFilters(
                                    searchQuery = it.searchQuery,
                                    selectedCategory = it.selectedCategory,
                                    onlyMyWallet = it.onlyMyWallet
                                )
                            }
                        },
                        modifier = Modifier.testTag("clear_deals_filters_button")
                    ) {
                        Text("Clear")
                    }
                }

                SheetFilterGroup(
                    label = "Bank / Wallet",
                    options = PakistaniBank.selectableBanks.map { it.displayName },
                    selected = filters.selectedBank,
                    tagPrefix = "filter_bank",
                    onSelect = { bank ->
                        onUpdateFilters { it.copy(selectedBank = if (it.selectedBank == bank) null else bank) }
                    }
                )

                SheetFilterGroup(
                    label = "City",
                    options = cityFilterOptions,
                    selected = filters.selectedCity,
                    tagPrefix = "filter_city",
                    onSelect = { city ->
                        onUpdateFilters { it.copy(selectedCity = if (it.selectedCity == city) null else city) }
                    }
                )

                SheetFilterGroup(
                    label = "Card Tier",
                    options = CardTier.entries.map { it.displayName },
                    selected = filters.selectedTier,
                    tagPrefix = "filter_tier",
                    onSelect = { tier ->
                        onUpdateFilters { it.copy(selectedTier = if (it.selectedTier == tier) null else tier) }
                    }
                )

                SapphireGradientButton(
                    text = "Show ${dayFilteredDeals.size} Offers",
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.padding(bottom = 20.dp)
                )
            }
        }
    }

    // Deal Detail Bottom Sheet
    selectedDealForDetail?.let { deal ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val presets = if (deal.currencyCode.equals("PKR", true)) listOf(1500, 3000, 5000, 10000) else listOf(20, 50, 100, 250)
        var previewBill by remember(deal.id) { mutableStateOf(presets[1]) }
        val previewSaved = CardRecommenderEngine.calculateExactSavingsAmount(previewBill, deal)
        val inWallet = activeWalletCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }

        ModalBottomSheet(
            onDismissRequest = { selectedDealForDetail = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(deal.merchantName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${deal.bank} • ${deal.category} • ${deal.currencyCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${deal.discountPercent}% OFF",
                        style = EditorialSerifHeroStyle.copy(fontSize = 22.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(deal.notes, style = MaterialTheme.typography.bodyMedium)

                HorizontalDivider(color = bachatColors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Preview on bill", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { amt ->
                            val label = if (amt >= 1000) "${amt / 1000.0}".removeSuffix(".0") + "k" else "$amt"
                            SleekPill(
                                text = label,
                                selected = previewBill == amt,
                                onClick = { previewBill = amt }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${compactCapLabel(deal.maxCapAmount)} • Min ${DealNotificationHelper.formatMoney(deal.minSpendAmount, deal.currencyCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Save ${DealNotificationHelper.formatMoney(previewSaved, deal.currencyCode)}",
                        style = NumericHeroStyle.copy(fontSize = 20.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider(color = bachatColors.cardBorder)

                Text(
                    text = "Eligible: ${deal.eligibleTiers.joinToString(", ")} (${deal.eligibleNetworks.joinToString("/")})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Days: ${deal.validDays.joinToString(", ")} • Cities: ${deal.cities.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val validityText = buildString {
                    when {
                        !deal.validUntil.isNullOrBlank() -> append("Valid until ${deal.validUntil.take(10)}")
                        deal.endsInDays != null -> append("Ends in ${deal.endsInDays}d")
                        else -> append("Ongoing bank offer")
                    }
                    append(" • ")
                    append(uiState.settings.dealsVerifiedLabel)
                }
                Text(
                    text = validityText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (inWallet) "✓ Eligible card active in Wallet" else "Not yet in Wallet",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (inWallet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                SapphireGradientButton(
                    text = "Check on Radar",
                    onClick = {
                        val brandId = deal.merchantId
                        selectedDealForDetail = null
                        onTryMerchantOnNearMe(brandId)
                    },
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                        .testTag("try_deal_near_me_button")
                )
            }
        }
    }
}

@Composable
private fun MatchedWalletSpotlightItem(
    match: NewOfferMatch,
    onClick: () -> Unit
) {
    val deal = match.deal
    val capText = compactCapLabel(deal.maxCapAmount)
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val primaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val mutedInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
    val emerald = if (isLight) androidx.compose.ui.graphics.Color(0xFF047857) else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .pressScaleClickable(scaleDown = 0.95f, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("new_offer_card_${deal.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            MerchantBrandMark(
                brandId = deal.merchantId,
                brandName = deal.merchantName,
                category = deal.category,
                size = 32.dp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "${deal.discountPercent}% OFF",
                style = NumericBadgeStyle.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = emerald
            )
            Text(
                text = deal.merchantName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${match.matchingCard.bank} • $capText",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorialOfferRow(
    deal: BankDeal,
    effectiveCity: String,
    onClick: () -> Unit
) {
    val isCashback = deal.category.equals("Fuel", ignoreCase = true) ||
        deal.notes.contains("cashback", ignoreCase = true)
    val valueLabel = if (isCashback) "${deal.discountPercent}% Cash" else "${deal.discountPercent}%"
    val capLabel = compactCapLabel(deal.maxCapAmount)
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val primaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val mutedInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
    val emerald = if (isLight) androidx.compose.ui.graphics.Color(0xFF047857) else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .pressScaleClickable(scaleDown = 0.98f, onClick = onClick)
            .padding(vertical = 15.dp, horizontal = 2.dp)
            .testTag("deal_card_${deal.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            MerchantBrandMark(
                brandId = deal.merchantId,
                brandName = deal.merchantName,
                category = deal.category,
                size = 32.dp
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = deal.merchantName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitleMeta = buildString {
                append("${deal.bank} • ${deal.category}")
                CardRecommenderEngine.offerScopeBadge(deal, effectiveCity)?.let { badge ->
                    append(" • $badge")
                }
                if (deal.endsInDays != null && deal.endsInDays in 0..7) {
                    append(" • Ends ${deal.endsInDays}d")
                } else if (!deal.validUntil.isNullOrBlank()) {
                    append(" • Till ${deal.validUntil.take(10)}")
                }
            }
            Text(
                text = subtitleMeta,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = valueLabel,
                style = NumericBadgeStyle.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = emerald
            )
            Text(
                text = capLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = mutedInk
            )
        }
    }
}

@Composable
private fun SheetFilterGroup(
    label: String,
    options: List<String>,
    selected: String?,
    tagPrefix: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { item ->
                val isSelected = selected.equals(item, ignoreCase = true)
                SleekPill(
                    text = item,
                    selected = isSelected,
                    onClick = { onSelect(item) },
                    modifier = Modifier.testTag("${tagPrefix}_${item.lowercase().replace(" ", "_")}")
                )
            }
        }
    }
}
