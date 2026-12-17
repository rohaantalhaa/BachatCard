package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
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
import com.example.domain.model.BankDeal
import com.example.domain.model.CardTier
import com.example.domain.model.MerchantCategory
import com.example.domain.model.PakistaniBank
import com.example.domain.model.toShortDayCode
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.ExplorerFilters
import com.example.ui.NewOfferMatch
import com.example.ui.components.SleekPill
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.NumericHeroStyle
import java.time.DayOfWeek
import java.time.LocalDate

private val cityFilterOptions = listOf("Lahore", "Karachi", "Islamabad", "Rawalpindi", "Multan", "Faisalabad", "Dubai", "London", "Riyadh")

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
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedDealForDetail by remember { mutableStateOf<BankDeal?>(null) }
    var selectedDay by remember { mutableStateOf<DayOfWeek?>(null) }

    val activeFacetCount = listOfNotNull(
        filters.selectedBank,
        filters.selectedCity,
        filters.selectedTier
    ).size

    val dayFilteredDeals = remember(uiState.filteredDeals, selectedDay) {
        val day = selectedDay ?: return@remember uiState.filteredDeals
        val code = day.toShortDayCode()
        uiState.filteredDeals.filter { deal ->
            deal.validDays.isEmpty() || deal.validDays.any { it.equals(code, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Sub-header + Filter Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${activeCountry.flagEmoji} ${activeCountry.displayName} • ${dayFilteredDeals.size} offers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(28.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (activeFacetCount > 0) bachatColors.inkCapsuleBg
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            0.8.dp,
                            if (activeFacetCount > 0) bachatColors.inkCapsuleBg else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { showFilterSheet = true }
                        .padding(horizontal = 10.dp)
                        .testTag("open_deals_filters_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Filter deals",
                            tint = if (activeFacetCount > 0) bachatColors.inkCapsuleFg
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (activeFacetCount > 0) "Filters ($activeFacetCount)" else "Filter",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (activeFacetCount > 0) bachatColors.inkCapsuleFg
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Screen 4 Inspired Compact Day-of-Week Strip
        item {
            val today = LocalDate.now().dayOfWeek
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                DayOfWeek.entries.forEach { day ->
                    val isSelected = selectedDay == day
                    val isToday = day == today && selectedDay == null
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) bachatColors.inkCapsuleBg
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                width = if (isSelected || isToday) 1.dp else 0.7.dp,
                                color = if (isSelected || isToday) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedDay = if (selectedDay == day) null else day
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.toShortDayCode(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) bachatColors.inkCapsuleFg else MaterialTheme.colorScheme.onSurface
                            )
                            if (day == today) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) bachatColors.inkCapsuleFg else bachatColors.savingsAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // "New For You" Horizontal Carousel
        if (uiState.newOffersForYou.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "New For You",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onCheckNewOffers)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("check_new_offers_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Notify new offers",
                                tint = bachatColors.savingsAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Notify Me",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.savingsAccent
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.newOffersForYou, key = { it.deal.id }) { match ->
                            NewOfferCarouselCard(
                                match = match,
                                onClick = { selectedDealForDetail = match.deal }
                            )
                        }
                    }
                }
            }
        }

        // Sleek Search Pill
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search deals",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (filters.searchQuery.isEmpty()) {
                            Text(
                                text = "Search merchant, bank, or FX offer",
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
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground)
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
        }

        // Category + My Wallet Quick Toggle Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SleekPill(
                    text = "My Wallet",
                    selected = filters.onlyMyWallet,
                    onClick = { onUpdateFilters { it.copy(onlyMyWallet = !it.onlyMyWallet) } },
                    modifier = Modifier.testTag("filter_my_wallet_pill"),
                    selectedBg = bachatColors.inkCapsuleBg,
                    selectedFg = bachatColors.inkCapsuleFg
                )
                SleekPill(
                    text = "All",
                    selected = filters.selectedCategory == null && !filters.onlyMyWallet,
                    onClick = { onUpdateFilters { it.copy(selectedCategory = null, onlyMyWallet = false) } },
                    selectedBg = bachatColors.inkCapsuleBg,
                    selectedFg = bachatColors.inkCapsuleFg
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
                        modifier = Modifier.testTag("filter_cat_${cat.name.lowercase()}"),
                        selectedBg = bachatColors.inkCapsuleBg,
                        selectedFg = bachatColors.inkCapsuleFg
                    )
                }
            }
        }

        if (dayFilteredDeals.isEmpty()) {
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
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                        Text("No matching deals", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = {
                            selectedDay = null
                            onUpdateFilters { ExplorerFilters() }
                        }) {
                            Text("Reset filters")
                        }
                    }
                }
            }
        } else {
            items(dayFilteredDeals, key = { it.id }) { deal ->
                val isInWallet = activeWalletCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }
                CleanDealCapsuleRow(
                    deal = deal,
                    isInWallet = isInWallet,
                    onClick = { selectedDealForDetail = deal }
                )
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState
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
                    options = PakistaniBank.entries.map { it.displayName },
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bachatColors.inkCapsuleBg)
                        .clickable { showFilterSheet = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Show ${dayFilteredDeals.size} Offers",
                        style = MaterialTheme.typography.labelLarge,
                        color = bachatColors.inkCapsuleFg
                    )
                }
            }
        }
    }

    selectedDealForDetail?.let { deal ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val presets = if (deal.currencyCode.equals("PKR", true)) listOf(1500, 3000, 5000, 10000) else listOf(20, 50, 100, 250)
        var previewBill by remember(deal.id) { mutableStateOf(presets[1]) }
        val previewSaved = CardRecommenderEngine.calculateExactSavingsAmount(previewBill, deal)
        val inWallet = activeWalletCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }

        ModalBottomSheet(
            onDismissRequest = { selectedDealForDetail = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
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
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "${deal.discountPercent}% OFF",
                            style = NumericBadgeStyle,
                            color = bachatColors.inkCapsuleFg
                        )
                    }
                }

                Text(deal.notes, style = MaterialTheme.typography.bodyMedium)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preview on bill", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                presets.forEach { amt ->
                                    val label = if (amt >= 1000) "${amt / 1000.0}".removeSuffix(".0") + "k" else "$amt"
                                    SleekPill(
                                        text = label,
                                        selected = previewBill == amt,
                                        onClick = { previewBill = amt },
                                        selectedBg = bachatColors.inkCapsuleBg,
                                        selectedFg = bachatColors.inkCapsuleFg
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cap ${DealNotificationHelper.formatMoney(deal.maxCapAmount, deal.currencyCode)} • Min ${DealNotificationHelper.formatMoney(deal.minSpendAmount, deal.currencyCode)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Save ${DealNotificationHelper.formatMoney(previewSaved, deal.currencyCode)}",
                                style = NumericHeroStyle,
                                color = bachatColors.savingsAccent
                            )
                        }
                    }
                }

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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (inWallet) "✓ Eligible card in your Wallet" else "Not yet in your Wallet",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (inWallet) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(bachatColors.inkCapsuleBg)
                            .clickable {
                                val brandId = deal.merchantId
                                selectedDealForDetail = null
                                onTryMerchantOnNearMe(brandId)
                            }
                            .padding(horizontal = 15.dp)
                            .testTag("try_deal_near_me_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Check on Radar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = bachatColors.inkCapsuleFg
                            )
                            Icon(
                                Icons.Filled.ArrowForward,
                                contentDescription = null,
                                tint = bachatColors.inkCapsuleFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewOfferCarouselCard(
    match: NewOfferMatch,
    onClick: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(198.dp)
            .testTag("new_offer_card_${match.deal.id}"),
        shape = RoundedCornerShape(14.dp),
        color = bachatColors.inkCapsuleBg
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(bachatColors.inkCapsuleFg.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "NEW",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = bachatColors.inkCapsuleFg
                    )
                }

                match.deal.endsInDays?.let { days ->
                    Text(
                        text = "Ends ${days}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = bachatColors.inkCapsuleFg.copy(alpha = 0.78f)
                    )
                }
            }

            Column {
                Text(
                    text = match.deal.merchantName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = bachatColors.inkCapsuleFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = match.matchingCard.shortTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = bachatColors.inkCapsuleFg.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.deal.discountPercent}% OFF",
                    style = NumericBadgeStyle,
                    color = bachatColors.savingsAccent
                )
                Text(
                    text = "Cap ${DealNotificationHelper.formatMoney(match.deal.maxCapAmount, match.deal.currencyCode)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = bachatColors.inkCapsuleFg.copy(alpha = 0.78f)
                )
            }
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
    val bachatColors = LocalBachatColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    modifier = Modifier.testTag("${tagPrefix}_${item.lowercase().replace(" ", "_")}"),
                    selectedBg = bachatColors.inkCapsuleBg,
                    selectedFg = bachatColors.inkCapsuleFg
                )
            }
        }
    }
}

/**
 * Screen 4 inspired sharp capsule row: wallet-matched offers highlighted with crisp ink style + check.
 */
@Composable
private fun CleanDealCapsuleRow(
    deal: BankDeal,
    isInWallet: Boolean,
    onClick: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deal_card_${deal.id}"),
        shape = RoundedCornerShape(999.dp),
        color = if (isInWallet) bachatColors.inkCapsuleBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            0.8.dp,
            if (isInWallet) bachatColors.inkCapsuleBg else MaterialTheme.colorScheme.outline
        )
    ) {
        val fg = if (isInWallet) bachatColors.inkCapsuleFg else MaterialTheme.colorScheme.onSurface
        val muted = if (isInWallet) bachatColors.inkCapsuleFg.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = deal.merchantName,
                        style = MaterialTheme.typography.titleSmall,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "• ${deal.bank}",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (deal.isNew) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isInWallet) bachatColors.inkCapsuleFg.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "NEW",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = fg
                            )
                        }
                    }
                }
                Text(
                    text = "${deal.eligibleTiers.take(2).joinToString(", ")} • Up to ${DealNotificationHelper.formatMoney(deal.maxCapAmount, deal.currencyCode)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${deal.discountPercent}%",
                    style = NumericBadgeStyle,
                    color = if (isInWallet) bachatColors.savingsAccent else fg
                )
                if (isInWallet) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "In your wallet",
                        tint = bachatColors.inkCapsuleFg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
