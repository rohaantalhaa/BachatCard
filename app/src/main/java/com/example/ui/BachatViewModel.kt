package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppThemeMode
import com.example.data.local.UserSettings
import com.example.data.repository.BachatRepository
import com.example.data.sync.DealsSyncManager
import com.example.data.sync.DealsSyncOutcome
import com.example.data.sync.FxSyncOutcome
import com.example.data.sync.LiveFxRateManager
import com.example.domain.engine.CardRecommenderEngine
import com.example.domain.engine.FxRecommendationResult
import com.example.domain.engine.RecommendationResult
import com.example.domain.engine.TravelChecklistSummary
import com.example.domain.model.AppCountry
import com.example.domain.model.BankDeal
import com.example.domain.model.MerchantLocation
import com.example.domain.model.OrderType
import com.example.domain.model.PakistaniBank
import com.example.domain.model.SavingsRecord
import com.example.domain.model.WalletCard
import com.example.domain.model.globalOnlineMerchants
import com.example.geofence.DealNotificationHelper
import com.example.geofence.GeoUtils
import com.example.geofence.GeofenceManager
import com.example.widget.BachatVerdictWidget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

enum class RadarMode(val label: String) {
    IN_STORE("In-Store"),
    ONLINE_FX("Online & FX")
}

data class NewOfferMatch(
    val deal: BankDeal,
    val matchingCard: WalletCard
)

data class NearbyMerchantPreview(
    val merchant: MerchantLocation,
    val distanceLabel: String,
    val bestWalletDiscountPercent: Int,
    val bestWalletCardTitle: String?,
    val bestMarketDiscountPercent: Int = 0
)

data class ExplorerFilters(
    val searchQuery: String = "",
    val onlyMyWallet: Boolean = false,
    val showAllCities: Boolean = false,
    val selectedBank: String? = null,
    val selectedCategory: String? = null,
    val selectedCity: String? = null,
    val selectedTier: String? = null
)

data class NearMeControls(
    val radarMode: RadarMode = RadarMode.IN_STORE,
    val activeMerchantId: String? = null,
    val billAmountText: String = "3000",
    val splitCount: Int = 1,
    val orderType: OrderType = OrderType.DINE_IN,
    val dayOfWeek: DayOfWeek = LocalDate.now().dayOfWeek,
    val userCoordinates: Pair<Double, Double>? = null,
    val userCoordinatesCountryCode: String? = null,
    val detectedCity: String? = null,
    val detectedAreaLabel: String? = null,
    val selectedOnlineBrandId: String = "netflix",
    val onlineAmountText: String = "15",
    val onlineCurrencyCode: String = "USD"
)

data class BachatUiState(
    val isLoading: Boolean = true,
    val walletCards: List<WalletCard> = emptyList(),
    val allMerchants: List<MerchantLocation> = emptyList(),
    val allDeals: List<BankDeal> = emptyList(),
    val savingsHistory: List<SavingsRecord> = emptyList(),
    val totalSavedPkr: Int = 0,
    val tripExpenses: List<SavingsRecord> = emptyList(),
    val totalTripSpendPkr: Int = 0,
    val totalTripFxSavedPkr: Int = 0,
    val categorySavingsBreakdown: List<Pair<String, Int>> = emptyList(),
    val topSavingCardTitle: String? = null,
    val cardSavingsByTitle: Map<String, Int> = emptyMap(),
    val cardTopDealsById: Map<Long, List<BankDeal>> = emptyMap(),
    val settings: UserSettings = UserSettings(),
    val nearMeControls: NearMeControls = NearMeControls(),
    val effectiveCity: String = "Lahore",
    val effectiveLocationLabel: String = "Lahore",
    val activeMerchant: MerchantLocation? = null,
    val activeDistanceLabel: String = "Nearby",
    val nearbyMerchants: List<NearbyMerchantPreview> = emptyList(),
    val allMerchantPreviews: List<NearbyMerchantPreview> = emptyList(),
    val recommendation: RecommendationResult? = null,
    val fxComparisonResult: FxRecommendationResult? = null,
    val travelInStoreFxResult: FxRecommendationResult? = null,
    val newOffersForYou: List<NewOfferMatch> = emptyList(),
    val travelChecklist: TravelChecklistSummary = TravelChecklistSummary(null, emptyList(), null),
    val explorerFilters: ExplorerFilters = ExplorerFilters(),
    val filteredDeals: List<BankDeal> = emptyList(),
    val isSyncingDeals: Boolean = false,
    val isSyncingFx: Boolean = false,
    val hasFineLocation: Boolean = false,
    val hasAnyLocation: Boolean = false,
    val hasBackgroundLocation: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isDeviceLocationEnabled: Boolean = true,
    val isDetectingLocation: Boolean = false,
    val hasGpsCityLock: Boolean = false,
    val isUnbundledCountry: Boolean = false
)

private data class PermSnapshot(
    val fine: Boolean = false,
    val anyLoc: Boolean = false,
    val background: Boolean = false,
    val notifications: Boolean = false,
    val deviceLocationOn: Boolean = true,
    val detecting: Boolean = false
)

class BachatViewModel(
    private val appContext: Context,
    private val repository: BachatRepository,
    private val geofenceManager: GeofenceManager,
    private val dealsSyncManager: DealsSyncManager? = null,
    private val liveFxRateManager: LiveFxRateManager? = null
) : ViewModel() {

    private val merchantsFlow = MutableStateFlow<List<MerchantLocation>>(emptyList())
    private val dealsFlow = MutableStateFlow<List<BankDeal>>(emptyList())
    private val nearMeControlsFlow = MutableStateFlow(NearMeControls())
    private val explorerFiltersFlow = MutableStateFlow(ExplorerFilters())
    private val permissionsFlow = MutableStateFlow(PermSnapshot())
    private val isSyncingDealsFlow = MutableStateFlow(false)
    private val isSyncingFxFlow = MutableStateFlow(false)
    private var locationUpdatesJob: kotlinx.coroutines.Job? = null
    private var lastSyncedCoords: Pair<Double, Double>? = null
    private var hasWarnedLocationOff: Boolean = false
    private var lastCountryMismatchKey: String? = null
    private var lastLogSignature: String? = null
    private var lastLogTimestampMillis: Long = 0L

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val uiState: StateFlow<BachatUiState> = combine(
        repository.walletCardsFlow,
        repository.savingsHistoryFlow,
        repository.totalSavedPkrFlow,
        repository.settingsFlow,
        merchantsFlow,
        dealsFlow,
        nearMeControlsFlow,
        explorerFiltersFlow,
        permissionsFlow,
        isSyncingDealsFlow,
        isSyncingFxFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val walletCards = values[0] as List<WalletCard>
        @Suppress("UNCHECKED_CAST")
        val savingsHistory = values[1] as List<SavingsRecord>
        val totalSavedPkr = values[2] as Int
        val settings = values[3] as UserSettings
        @Suppress("UNCHECKED_CAST")
        val allMerchants = values[4] as List<MerchantLocation>
        @Suppress("UNCHECKED_CAST")
        val allDeals = values[5] as List<BankDeal>
        val controls = values[6] as NearMeControls
        val filters = values[7] as ExplorerFilters
        val perms = values[8] as PermSnapshot
        val isSyncingDeals = values[9] as Boolean
        val isSyncingFx = values[10] as Boolean

        val activeCountry = settings.activeCountry
        val effectiveCity = when {
            activeCountry != AppCountry.PAKISTAN -> settings.selectedCity
            settings.useLiveGpsCity && !controls.detectedCity.isNullOrBlank() -> controls.detectedCity
            else -> settings.selectedCity
        }
        val effectiveLocationLabel = when {
            activeCountry != AppCountry.PAKISTAN -> activeCountry.displayName
            settings.useLiveGpsCity && !controls.detectedAreaLabel.isNullOrBlank() -> controls.detectedAreaLabel
            else -> effectiveCity
        }

        val countryMerchants = allMerchants.filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true)
        }

        val countryDeals = allDeals.filter {
            it.countryCode.equals(activeCountry.code, ignoreCase = true) ||
                it.countryCode.equals("GLOBAL", ignoreCase = true)
        }

        val recommendationCityScope = if (activeCountry == AppCountry.PAKISTAN) effectiveCity else "All"
        val radarCityDeals = if (activeCountry == AppCountry.PAKISTAN) {
            val exactCityDeals = countryDeals.filter { CardRecommenderEngine.isDealValidInCity(it, effectiveCity) }
            exactCityDeals
                .ifEmpty { countryDeals.filter { CardRecommenderEngine.isNationwideOrOnlineDeal(it) } }
                .ifEmpty { countryDeals }
        } else {
            countryDeals
        }
        val cityDeals = if (activeCountry == AppCountry.PAKISTAN && !filters.showAllCities) {
            radarCityDeals
        } else {
            countryDeals
        }

        val savedCoords = controls.userCoordinates
        val coords = if (savedCoords != null && controls.userCoordinatesCountryCode.equals(activeCountry.code, ignoreCase = true)) {
            savedCoords
        } else {
            GeoUtils.cityFallbackCoordinates(effectiveCity)
        }
        val sortedWithDist = countryMerchants.map { merchant ->
            val dist = GeoUtils.distanceMeters(
                coords.first,
                coords.second,
                merchant.latitude,
                merchant.longitude
            )
            merchant to dist
        }.sortedWith(
            compareByDescending<Pair<MerchantLocation, Double>> { (m, _) ->
                activeCountry != AppCountry.PAKISTAN || m.city.equals(effectiveCity, ignoreCase = true)
            }.thenBy { it.second }
        )

        val distByMerchantId = sortedWithDist.associate { (m, d) -> m.id to d }

        val explicitChoice = controls.activeMerchantId?.let { id ->
            sortedWithDist.firstOrNull { it.first.id == id }
        }
        val savedChoiceIfNearby = if (explicitChoice == null && settings.lastDetectedMerchantId.isNotBlank()) {
            sortedWithDist.firstOrNull { (m, dist) ->
                m.id == settings.lastDetectedMerchantId &&
                    (m.city.equals(effectiveCity, ignoreCase = true) || dist <= 25_000.0)
            }
        } else null

        val activePair = explicitChoice ?: savedChoiceIfNearby ?: sortedWithDist.firstOrNull()
        val activeMerchant = activePair?.first
        val activeDistLabel = activePair?.let { (m, d) ->
            // Only display numeric distance for verified outlet coordinates; blank when >100km or unverified
            if (m.isVerifiedOutlet) GeoUtils.formatDistance(d, fallbackCity = "") else ""
        } ?: ""

        val billInput = controls.billAmountText.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val recommendation = activeMerchant?.let { merchant ->
            CardRecommenderEngine.recommend(
                merchantBrandId = merchant.brandId,
                ownedCards = walletCards,
                allDeals = radarCityDeals,
                billAmountPkr = billInput,
                dayOfWeek = controls.dayOfWeek,
                orderType = controls.orderType,
                city = recommendationCityScope,
                countryCode = activeCountry.code
            )
        }

        val activeCards = walletCards.filter { it.isEnabled }
        val activeDayCode = controls.dayOfWeek.name.take(3)
        val previews = sortedWithDist.map { (merchant, dist) ->
            val merchantDeals = radarCityDeals.filter { d ->
                d.merchantId.equals(merchant.brandId, ignoreCase = true) &&
                    CardRecommenderEngine.isDealValidInCity(d, recommendationCityScope) &&
                    (d.validDays.isEmpty() || d.validDays.any { it.equals(activeDayCode, ignoreCase = true) }) &&
                    (d.orderTypes.isEmpty() || d.orderTypes.any { it.equals(controls.orderType.displayName, ignoreCase = true) })
            }
            val effectiveBill = billInput.takeIf { it > 0 } ?: 3000
            val bestDealForMerchant = merchantDeals
                .filter { d -> activeCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, d) } }
                .maxWithOrNull(
                    compareBy<BankDeal> {
                        CardRecommenderEngine.calculateExactSavingsAmount(effectiveBill, it)
                    }.thenBy { it.discountPercent }
                )
            val bestMarketDeal = merchantDeals.maxWithOrNull(
                compareBy<BankDeal> {
                    CardRecommenderEngine.calculateExactSavingsAmount(effectiveBill, it)
                }.thenBy { it.discountPercent }
            )

            val matchingCard = bestDealForMerchant?.let { d ->
                activeCards.firstOrNull { CardRecommenderEngine.isCardEligibleForDeal(it, d) }
            }

            NearbyMerchantPreview(
                merchant = merchant,
                distanceLabel = if (merchant.isVerifiedOutlet) {
                    GeoUtils.formatDistance(dist, fallbackCity = merchant.city)
                } else {
                    merchant.city
                },
                bestWalletDiscountPercent = bestDealForMerchant?.discountPercent ?: 0,
                bestWalletCardTitle = matchingCard?.shortTitle,
                bestMarketDiscountPercent = bestMarketDeal?.discountPercent ?: 0
            )
        }

        // Travel Mode dual-currency comparison for the active in-store merchant when abroad
        val travelInStoreFx = if (settings.travelModeEnabled && !activeCountry.currencyCode.equals("PKR", true)) {
            val foreignAmt = controls.billAmountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 100.0
            CardRecommenderEngine.recommendForForeignOrOnline(
                ownedCards = walletCards,
                allDeals = countryDeals,
                merchantBrandId = activeMerchant?.brandId,
                foreignAmount = foreignAmt,
                currencyCode = activeCountry.currencyCode,
                rateToPkr = settings.rateToPkr(activeCountry.currencyCode),
                whtPercent = settings.withholdingTaxPercent,
                dayOfWeek = controls.dayOfWeek,
                city = "All",
                fxRatesToPkr = settings.fxRatesToPkr
            )
        } else {
            null
        }

        // Online & FX Checker calculation
        val onlineAmount = controls.onlineAmountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val onlineCurrency = controls.onlineCurrencyCode
        val fxComparison = CardRecommenderEngine.recommendForForeignOrOnline(
            ownedCards = walletCards,
            allDeals = allDeals,
            merchantBrandId = controls.selectedOnlineBrandId,
            foreignAmount = onlineAmount,
            currencyCode = onlineCurrency,
            rateToPkr = settings.rateToPkr(onlineCurrency),
            whtPercent = settings.withholdingTaxPercent,
            dayOfWeek = controls.dayOfWeek,
            city = recommendationCityScope,
            fxRatesToPkr = settings.fxRatesToPkr
        )

        // New Offers For You (matching user's wallet cards AND valid in current city)
        val newOffersForYou = cityDeals
            .filter { it.isNew }
            .mapNotNull { deal ->
                val matchCard = activeCards.firstOrNull { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }
                    ?: walletCards.firstOrNull { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }
                matchCard?.let { NewOfferMatch(deal = deal, matchingCard = it) }
            }
            .sortedWith(
                compareByDescending<NewOfferMatch> {
                    !it.deal.cities.any { c -> c.equals("All", true) }
                }.thenByDescending { it.deal.discountPercent }
            )

        val travelChecklist = CardRecommenderEngine.buildTravelChecklist(walletCards)

        val cardTopDeals = walletCards.associate { card ->
            val topDeals = cityDeals
                .filter { CardRecommenderEngine.isCardEligibleForDeal(card, it) }
                .sortedByDescending { it.discountPercent }
                .take(3)
            card.id to topDeals
        }

        val cardSavingsMap = savingsHistory
            .groupBy { it.cardSummary }
            .mapValues { (_, list) -> list.sumOf { it.savedAmountPkr } }

        val categoryBreakdown = savingsHistory
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.savedAmountPkr } }
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val topCardName = cardSavingsMap.maxByOrNull { it.value }?.key

        val filteredDeals = filterDeals(countryDeals, filters, activeCards, effectiveCity, activeCountry, billInput)
        val tripExpenses = savingsHistory.filter { it.isTripExpense }
        val totalTripSpendPkr = tripExpenses.sumOf { it.billAmountPkr }
        val totalTripFxSavedPkr = tripExpenses.sumOf { it.fxSavingsPkr }

        BachatUiState(
            isLoading = allMerchants.isEmpty() && allDeals.isEmpty(),
            walletCards = walletCards,
            allMerchants = allMerchants,
            allDeals = countryDeals,
            savingsHistory = savingsHistory,
            totalSavedPkr = totalSavedPkr,
            tripExpenses = tripExpenses,
            totalTripSpendPkr = totalTripSpendPkr,
            totalTripFxSavedPkr = totalTripFxSavedPkr,
            categorySavingsBreakdown = categoryBreakdown,
            topSavingCardTitle = topCardName,
            cardSavingsByTitle = cardSavingsMap,
            cardTopDealsById = cardTopDeals,
            settings = settings,
            nearMeControls = controls,
            effectiveCity = effectiveCity,
            effectiveLocationLabel = effectiveLocationLabel,
            activeMerchant = activeMerchant,
            activeDistanceLabel = activeDistLabel,
            nearbyMerchants = previews
                .filter { preview ->
                    val dist = distByMerchantId[preview.merchant.id] ?: Double.MAX_VALUE
                    preview.merchant.city.equals(effectiveCity, ignoreCase = true) ||
                        dist <= GeoUtils.MAX_NEARBY_DISTANCE_METERS
                }
                .ifEmpty {
                    previews.filter { it.merchant.city.equals(effectiveCity, ignoreCase = true) }
                }
                .distinctBy { it.merchant.brandId.lowercase() }
                .take(12),
            allMerchantPreviews = previews,
            recommendation = recommendation,
            fxComparisonResult = fxComparison,
            travelInStoreFxResult = travelInStoreFx,
            newOffersForYou = newOffersForYou,
            travelChecklist = travelChecklist,
            explorerFilters = filters,
            filteredDeals = filteredDeals,
            isSyncingDeals = isSyncingDeals,
            isSyncingFx = isSyncingFx,
            hasFineLocation = perms.fine,
            hasAnyLocation = perms.anyLoc,
            hasBackgroundLocation = perms.background,
            hasNotificationPermission = perms.notifications,
            isDeviceLocationEnabled = perms.deviceLocationOn,
            isDetectingLocation = perms.detecting,
            hasGpsCityLock = !controls.detectedCity.isNullOrBlank(),
            isUnbundledCountry = countryMerchants.isEmpty() && allMerchants.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BachatUiState()
    )

    init {
        viewModelScope.launch {
            val merchants = repository.getMerchants()
            val cleanedOnUpgrade = repository.preferences.performUpgradeCleanupIfNeeded(
                currentVersionCode = BuildConfig.VERSION_CODE,
                validMerchantIds = merchants.map { it.id }.toSet(),
                clearDealsCache = { repository.clearSyncedDealsCache() }
            )
            if (cleanedOnUpgrade) {
                repository.clearAllCooldowns()
            }
            repository.ensureStarterWalletSeeded()
            repository.resetDueCardCycles()
            BachatVerdictWidget.refreshAll(appContext)
            merchantsFlow.value = merchants
            dealsFlow.value = repository.getDeals(forceReload = cleanedOnUpgrade)
            refreshPermissionsAndCoordinates()
            launch {
                val outcome = dealsSyncManager?.syncRelevantCountries(force = cleanedOnUpgrade)
                if (outcome is DealsSyncOutcome.Updated) {
                    dealsFlow.value = repository.getDeals(forceReload = true)
                    BachatVerdictWidget.refreshAll(appContext)
                }
            }
            launch {
                liveFxRateManager?.syncLiveRates(force = false)
            }
        }
    }

    fun refreshPermissionsAndCoordinates(explicitRequest: Boolean = false) {
        val fine = geofenceManager.hasFineLocationPermission()
        val anyLoc = geofenceManager.hasAnyLocationPermission()
        val bg = geofenceManager.hasBackgroundLocationPermission()
        val notif = DealNotificationHelper.hasNotificationPermission(appContext)
        val deviceLocOn = geofenceManager.isDeviceLocationEnabled()
        val willDetect = anyLoc && deviceLocOn && nearMeControlsFlow.value.detectedCity.isNullOrBlank()
        permissionsFlow.value = PermSnapshot(
            fine = fine,
            anyLoc = anyLoc,
            background = bg,
            notifications = notif,
            deviceLocationOn = deviceLocOn,
            detecting = willDetect
        )

        viewModelScope.launch {
            val settings = repository.preferences.getSettingsSnapshot()
            if (anyLoc && !deviceLocOn && settings.useLiveGpsCity && !hasWarnedLocationOff) {
                hasWarnedLocationOff = true
                _events.emit("Turn on phone Location (GPS) to detect your real city")
            } else if (deviceLocOn) {
                hasWarnedLocationOff = false
            }
            val freshCoords = geofenceManager.getFreshCoordinatesOrNull()
            if (freshCoords != null) {
                applyResolvedCoordinates(
                    lat = freshCoords.first,
                    lon = freshCoords.second,
                    forceSyncGeofence = fine,
                    explicitRequest = explicitRequest
                )
            } else if (nearMeControlsFlow.value.userCoordinates == null) {
                val fallbackCoords = GeoUtils.cityFallbackCoordinates(settings.selectedCity)
                nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                    userCoordinates = fallbackCoords,
                    userCoordinatesCountryCode = settings.activeCountry.code
                )
            }
            permissionsFlow.value = permissionsFlow.value.copy(detecting = false)
            if (anyLoc && (locationUpdatesJob == null || locationUpdatesJob?.isActive != true)) {
                val minDist = if (nearMeControlsFlow.value.detectedCity.isNullOrBlank()) 25f else 250f
                startLiveLocationObserver(minDist)
            }
        }
    }

    private fun startLiveLocationObserver(minDistanceMeters: Float = 50f) {
        locationUpdatesJob?.cancel()
        locationUpdatesJob = viewModelScope.launch {
            geofenceManager.observeLocationUpdates(minDistanceMeters = minDistanceMeters).collect { loc ->
                applyResolvedCoordinates(loc.latitude, loc.longitude, forceSyncGeofence = false)
            }
        }
    }

    internal suspend fun handleResolvedCityWithCountryGuard(
        lat: Double,
        lon: Double,
        resolved: com.example.geofence.ResolvedCityInfo?,
        explicitRequest: Boolean = false
    ): Boolean {
        val settings = repository.preferences.getSettingsSnapshot()
        val activeCountryCode = settings.activeCountry.code
        val resolvedCountry = resolved?.countryCode?.trim()?.uppercase()

        if (GeoUtils.isOutsideActiveCountry(resolvedCountry, activeCountryCode)) {
            if (settings.autoDetectLocation &&
                AppCountry.entries.any { it.code.equals(resolvedCountry, ignoreCase = true) }
            ) {
                repository.preferences.setSimulatedGpsPromptCountry(resolvedCountry)
            }

            // Ensure UI coordinates remain anchored to the active country instead of foreign coords
            val fallbackCoords = GeoUtils.cityFallbackCoordinates(settings.selectedCity)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                userCoordinates = fallbackCoords,
                userCoordinatesCountryCode = activeCountryCode
            )

            val mismatchKey = "${resolved?.city}_${resolvedCountry}_${activeCountryCode}"
            if (explicitRequest || lastCountryMismatchKey != mismatchKey) {
                lastCountryMismatchKey = mismatchKey
                val place = resolved?.city?.ifBlank { resolvedCountry } ?: resolvedCountry
                _events.emit(
                    "GPS detected in $place, $resolvedCountry — keeping ${settings.selectedCity} ($activeCountryCode). Switch country to use Travel Mode."
                )
            }
            return false
        }

        lastCountryMismatchKey = null
        val newCity = resolved?.city
        val newArea = resolved?.areaLabel

        val prevCity = nearMeControlsFlow.value.detectedCity ?: settings.selectedCity
        val cityChanged = !newCity.isNullOrBlank() && !newCity.equals(prevCity, ignoreCase = true)

        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
            userCoordinates = lat to lon,
            userCoordinatesCountryCode = activeCountryCode,
            detectedCity = newCity ?: nearMeControlsFlow.value.detectedCity,
            detectedAreaLabel = newArea ?: nearMeControlsFlow.value.detectedAreaLabel,
            activeMerchantId = if (cityChanged) null else nearMeControlsFlow.value.activeMerchantId
        )

        if (!newCity.isNullOrBlank() && settings.useLiveGpsCity && settings.activeCountry == AppCountry.PAKISTAN) {
            if (!settings.selectedCity.equals(newCity, ignoreCase = true)) {
                repository.preferences.setSelectedCity(newCity, manualOverride = false)
                BachatVerdictWidget.refreshAll(appContext)
            }
        }
        return true
    }

    private suspend fun applyResolvedCoordinates(
        lat: Double,
        lon: Double,
        forceSyncGeofence: Boolean,
        explicitRequest: Boolean = false
    ) {
        val resolved = geofenceManager.resolveCityFromCoordinates(lat, lon)
        val prevCity = nearMeControlsFlow.value.detectedCity
        val accepted = handleResolvedCityWithCountryGuard(lat, lon, resolved, explicitRequest)
        if (!accepted) return

        val cityChanged = resolved != null && resolved.city.isNotBlank() && !resolved.city.equals(prevCity, ignoreCase = true)
        val movedFar = lastSyncedCoords?.let { (pLat, pLon) ->
            GeoUtils.distanceMeters(pLat, pLon, lat, lon) >= 1_000.0
        } ?: true

        if (geofenceManager.hasFineLocationPermission() && (forceSyncGeofence || movedFar || cityChanged)) {
            lastSyncedCoords = lat to lon
            geofenceManager.syncRollingWindowGeofences()
        }
    }

    fun enableLiveGpsCity() {
        hasWarnedLocationOff = false
        lastCountryMismatchKey = null
        viewModelScope.launch {
            repository.preferences.setUseLiveGpsCity(true)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(activeMerchantId = null)
            refreshPermissionsAndCoordinates(explicitRequest = true)
        }
    }

    fun completeDiscaIntro() {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(true)
        }
    }

    fun reopenDiscaIntro() {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(false)
        }
    }

    fun setRadarMode(mode: RadarMode) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(radarMode = mode)
    }

    fun selectOnlineMerchant(brandId: String) {
        val preset = globalOnlineMerchants.firstOrNull { it.brandId == brandId }
        val activeCountry = uiState.value.settings.activeCountry
        val currency = if (preset != null) {
            if (preset.defaultCurrency == "PKR" && !activeCountry.currencyCode.equals("PKR", true)) {
                activeCountry.currencyCode
            } else {
                preset.defaultCurrency
            }
        } else {
            "USD"
        }
        val defaultAmt = preset?.defaultAmount?.toString() ?: "15"
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
            selectedOnlineBrandId = brandId,
            onlineCurrencyCode = currency,
            onlineAmountText = defaultAmt
        )
    }

    fun updateOnlineAmount(rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() || it == '.' }.take(8)
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(onlineAmountText = digitsOnly)
    }

    fun setOnlineCurrency(currencyCode: String) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(onlineCurrencyCode = currencyCode)
    }

    fun selectMerchantById(merchantId: String) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
            radarMode = RadarMode.IN_STORE,
            activeMerchantId = merchantId
        )
        viewModelScope.launch {
            repository.preferences.setLastDetectedMerchantId(merchantId)
            BachatVerdictWidget.refreshAll(appContext)
        }
    }

    fun applyScannedReceipt(brandId: String?, amountText: String) {
        viewModelScope.launch {
            val cleanedAmt = amountText.filter { it.isDigit() }.take(7)
            if (cleanedAmt.isNotBlank()) {
                nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                    radarMode = RadarMode.IN_STORE,
                    billAmountText = cleanedAmt
                )
            }
            if (!brandId.isNullOrBlank()) {
                val merchants = merchantsFlow.value
                val activeCode = uiState.value.settings.activeCountry.code
                val target = merchants.firstOrNull {
                    it.brandId.equals(brandId, ignoreCase = true) &&
                        it.countryCode.equals(activeCode, ignoreCase = true)
                } ?: merchants.firstOrNull {
                    it.brandId.equals(brandId, ignoreCase = true) ||
                        it.brandName.contains(brandId.replace("_", " "), ignoreCase = true)
                }
                if (target != null) {
                    nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                        radarMode = RadarMode.IN_STORE,
                        activeMerchantId = target.id
                    )
                    repository.preferences.setLastDetectedMerchantId(target.id)
                    BachatVerdictWidget.refreshAll(appContext)
                    _events.emit("Scanned ${target.brandName} • Bill PKR $cleanedAmt applied")
                    return@launch
                }
            }
            _events.emit("Scanned bill amount PKR $cleanedAmt applied")
        }
    }

    fun setSplitCount(count: Int) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(splitCount = count.coerceIn(1, 20))
    }

    fun syncDealsFromCdnNow() {
        val manager = dealsSyncManager ?: return
        viewModelScope.launch {
            isSyncingDealsFlow.value = true
            val outcome = manager.syncRelevantCountries(force = true)
            dealsFlow.value = repository.getDeals(forceReload = true)
            isSyncingDealsFlow.value = false
            when (outcome) {
                is DealsSyncOutcome.Updated -> {
                    BachatVerdictWidget.refreshAll(appContext)
                    _events.emit(outcome.message)
                }
                is DealsSyncOutcome.UpToDate -> _events.emit(outcome.message)
                is DealsSyncOutcome.OfflineFallback -> _events.emit(outcome.reason)
            }
        }
    }

    fun updateCdnBaseUrl(url: String) {
        viewModelScope.launch {
            val saved = repository.preferences.setCdnBaseUrl(url)
            _events.emit(if (saved) "CDN endpoint updated" else "Enter a valid https:// CDN URL")
        }
    }

    fun openMerchantByBrand(brandId: String) {
        simulateArrivalAtBrand(brandId, triggerNotification = false)
    }

    fun simulateArrivalAtBrand(brandId: String, triggerNotification: Boolean = true) {
        viewModelScope.launch {
            val merchants = merchantsFlow.value
            val state = uiState.value
            val settings = repository.preferences.getSettingsSnapshot()
            val activeCountry = settings.activeCountry
            val cityScope = state.effectiveCity
            val targetMerchant = merchants.firstOrNull {
                it.brandId.equals(brandId, ignoreCase = true) &&
                    it.countryCode.equals(activeCountry.code, ignoreCase = true) &&
                    it.city.equals(cityScope, ignoreCase = true)
            } ?: merchants.firstOrNull {
                it.brandId.equals(brandId, ignoreCase = true) &&
                    it.countryCode.equals(activeCountry.code, ignoreCase = true)
            } ?: merchants.firstOrNull {
                it.brandId.equals(brandId, ignoreCase = true)
            } ?: return@launch

            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                radarMode = RadarMode.IN_STORE,
                activeMerchantId = targetMerchant.id
            )
            repository.preferences.setLastDetectedMerchantId(targetMerchant.id)

            if (triggerNotification) {
                val billAmt = nearMeControlsFlow.value.billAmountText.toIntOrNull()?.coerceAtLeast(0) ?: 3000
                val rec = CardRecommenderEngine.recommend(
                    merchantBrandId = targetMerchant.brandId,
                    ownedCards = repository.getWalletCardsOnce(),
                    allDeals = dealsFlow.value,
                    billAmountPkr = billAmt,
                    dayOfWeek = nearMeControlsFlow.value.dayOfWeek,
                    orderType = nearMeControlsFlow.value.orderType,
                    city = if (targetMerchant.countryCode == "PK") cityScope else "All",
                    countryCode = targetMerchant.countryCode
                )
                val posted = DealNotificationHelper.showMerchantDealNotification(
                    context = appContext,
                    merchant = targetMerchant,
                    result = rec
                )
                val best = rec.bestWalletMatch
                val summary = if (best != null && best.savedAmount > 0) {
                    "${targetMerchant.brandName}: Use ${best.card.shortTitle} (save ${DealNotificationHelper.formatMoney(best.savedAmount, rec.currencyCode)})"
                } else {
                    "${targetMerchant.brandName} simulated — check card deals below"
                }
                _events.emit(if (posted) "Notification sent • $summary" else "$summary (Enable alerts for push notifications)")
            }
        }
    }

    fun sendTestNotification() {
        val state = uiState.value
        val activeCountry = state.settings.activeCountry
        val sampleBrand = state.activeMerchant?.brandId ?: when (activeCountry) {
            AppCountry.UAE -> "dubai_mall"
            AppCountry.SAUDI_ARABIA -> "al_baik"
            AppCountry.UK -> "tesco_uk"
            AppCountry.USA -> "whole_foods"
            AppCountry.MALAYSIA -> "pavilion_kl"
            AppCountry.SINGAPORE -> "changi_duty_free"
            else -> "kfc"
        }
        simulateArrivalAtBrand(sampleBrand, triggerNotification = true)
    }

    fun checkAndNotifyNewOffers() {
        viewModelScope.launch {
            val state = uiState.value
            val match = state.newOffersForYou.firstOrNull()
                ?: run {
                    val cards = state.walletCards
                    val fallbackDeal = dealsFlow.value.firstOrNull { it.isNew }
                    val fallbackCard = cards.firstOrNull()
                    if (fallbackDeal != null && fallbackCard != null) {
                        NewOfferMatch(fallbackDeal, fallbackCard)
                    } else null
                }

            if (match == null) {
                _events.emit("Add a card in Wallet to match new targeted offers")
                return@launch
            }

            val posted = DealNotificationHelper.showNewOfferNotification(
                context = appContext,
                card = match.matchingCard,
                deal = match.deal
            )
            val msg = "New Offer for ${match.matchingCard.bank} ${match.matchingCard.network}: ${match.deal.discountPercent}% off on ${match.deal.merchantName}!"
            _events.emit(if (posted) "Alert sent • $msg" else msg)
        }
    }

    fun updateBillAmount(rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() }.take(7)
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(billAmountText = digitsOnly)
    }

    fun setOrderType(orderType: OrderType) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(orderType = orderType)
    }

    fun setDayOfWeek(dayOfWeek: DayOfWeek) {
        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(dayOfWeek = dayOfWeek)
    }

    fun logBestSavings() {
        val state = uiState.value
        val merchant = state.activeMerchant ?: return
        val rec = state.recommendation ?: return
        val best = rec.bestWalletMatch ?: return
        if (best.savedAmount <= 0) return

        val rateToPkr = state.settings.rateToPkr(rec.currencyCode)
        val rawBill = state.nearMeControls.billAmountText.toIntOrNull() ?: 0
        val billPkr = (rawBill * rateToPkr).roundToInt()
        val savedPkr = (best.savedAmount * rateToPkr).roundToInt()
        val netPkr = (best.netPayableAmount * rateToPkr).roundToInt()
        val isAbroad = !rec.currencyCode.equals("PKR", true)

        val logSig = "best_${merchant.brandId}_${best.card.id}_${rawBill}_${best.savedAmount}_${rec.currencyCode}"
        if (!shouldAllowLogEvent(logSig)) return

        viewModelScope.launch {
            repository.logSavings(
                SavingsRecord(
                    merchantId = merchant.brandId,
                    merchantName = merchant.brandName,
                    category = merchant.category,
                    bank = best.card.bank,
                    cardSummary = best.card.shortTitle,
                    billAmountPkr = billPkr,
                    savedAmountPkr = savedPkr,
                    discountPercent = best.deal.discountPercent,
                    orderType = state.nearMeControls.orderType.displayName,
                    currencyCode = rec.currencyCode,
                    foreignAmount = if (isAbroad) rawBill.toDouble() else 0.0,
                    foreignCurrencyCode = if (isAbroad) rec.currencyCode else "",
                    fxSavingsPkr = if (isAbroad) state.travelInStoreFxResult?.savingsVsWorstCardPkr ?: 0 else 0,
                    isTripExpense = state.settings.travelModeEnabled,
                    tripLabel = if (state.settings.travelModeEnabled) state.settings.activeCountry.displayName else ""
                )
            )
            repository.incrementCardSpend(best.card.id, netPkr)
            _events.emit("Saved ${DealNotificationHelper.formatMoney(best.savedAmount, rec.currencyCode)} logged!")
        }
    }

    fun logFxCardSavings() {
        val state = uiState.value
        val fx = state.fxComparisonResult ?: return
        val best = fx.bestCard ?: return
        val preset = globalOnlineMerchants.firstOrNull { it.brandId == state.nearMeControls.selectedOnlineBrandId }
        val savedPkr = maxOf(fx.savingsVsWorstCardPkr, best.dealOrRewardSavingsPkr)
        if (savedPkr <= 0 && fx.basePkr <= 0) return

        val logSig = "fx_${preset?.brandId ?: "online_fx"}_${best.card.id}_${fx.basePkr}_${savedPkr}_${fx.currencyCode}"
        if (!shouldAllowLogEvent(logSig)) return

        viewModelScope.launch {
            repository.logSavings(
                SavingsRecord(
                    merchantId = preset?.brandId ?: "online_fx",
                    merchantName = preset?.brandName ?: "Online FX",
                    category = preset?.category ?: "Online",
                    bank = best.card.bank,
                    cardSummary = best.card.shortTitle,
                    billAmountPkr = fx.basePkr,
                    savedAmountPkr = savedPkr,
                    discountPercent = best.matchedDeal?.discountPercent ?: best.card.rewardRatePercent.roundToInt(),
                    orderType = "Online FX",
                    currencyCode = fx.currencyCode,
                    foreignAmount = fx.foreignAmount,
                    foreignCurrencyCode = fx.currencyCode,
                    fxSavingsPkr = fx.savingsVsWorstCardPkr,
                    isTripExpense = state.settings.travelModeEnabled || !fx.currencyCode.equals("PKR", true),
                    tripLabel = if (state.settings.travelModeEnabled) state.settings.activeCountry.displayName else "Online FX"
                )
            )
            repository.incrementCardSpend(best.card.id, best.netEffectiveCostPkr)
            _events.emit("Logged PKR ${DealNotificationHelper.formatPkr(savedPkr)} saved on ${preset?.brandName ?: "FX"}!")
        }
    }

    fun logTripExpense(
        merchantName: String,
        category: String,
        foreignAmount: Double,
        foreignCurrencyCode: String,
        tripLabel: String,
        card: WalletCard?
    ) {
        if (foreignAmount <= 0.0 || merchantName.isBlank()) return
        val state = uiState.value
        val rate = state.settings.rateToPkr(foreignCurrencyCode)
        val pkrTotal = (foreignAmount * rate).roundToInt()
        val chosenCard = card ?: state.walletCards.firstOrNull { it.isEnabled }
        val worstMarkup = state.walletCards.filter { it.isEnabled }.maxOfOrNull { it.fxMarkupPercent } ?: 4.5
        val chosenMarkup = chosenCard?.fxMarkupPercent ?: 3.5
        val fxSavedPkr = ((worstMarkup - chosenMarkup).coerceAtLeast(0.0) / 100.0 * pkrTotal).roundToInt()

        val logSig = "trip_${merchantName.trim().lowercase()}_${chosenCard?.id ?: 0L}_${pkrTotal}_${foreignCurrencyCode}"
        if (!shouldAllowLogEvent(logSig)) return

        viewModelScope.launch {
            repository.logSavings(
                SavingsRecord(
                    merchantId = merchantName.lowercase().replace(" ", "_"),
                    merchantName = merchantName.trim(),
                    category = category,
                    bank = chosenCard?.bank ?: "Cash / Card",
                    cardSummary = chosenCard?.shortTitle ?: "Manual",
                    billAmountPkr = pkrTotal,
                    savedAmountPkr = fxSavedPkr,
                    discountPercent = chosenCard?.rewardRatePercent?.roundToInt() ?: 0,
                    orderType = "Trip Spend",
                    currencyCode = foreignCurrencyCode,
                    foreignAmount = foreignAmount,
                    foreignCurrencyCode = foreignCurrencyCode,
                    fxSavingsPkr = fxSavedPkr,
                    isTripExpense = true,
                    tripLabel = tripLabel.ifBlank { state.settings.activeCountry.displayName }
                )
            )
            if (chosenCard != null) {
                repository.incrementCardSpend(chosenCard.id, pkrTotal)
            }
            _events.emit("Logged ${DealNotificationHelper.formatMoney(foreignAmount.roundToInt(), foreignCurrencyCode)} (PKR ${DealNotificationHelper.formatPkr(pkrTotal)})")
        }
    }

    fun quickAddSuggestedCard(bank: String, network: String, type: String, tier: String) {
        val bankInfo = PakistaniBank.fromName(bank)
        val card = WalletCard(
            bank = bank,
            network = network,
            type = type,
            tier = tier,
            nickname = "Added from Deal",
            isEnabled = true,
            fxMarkupPercent = bankInfo.defaultFxMarkupPercent,
            rewardRatePercent = bankInfo.defaultRewardRatePercent,
            loungeAccess = if (tier.contains("Platinum", true) || tier.contains("Signature", true) || tier.contains("World", true)) "Airport Lounge" else "",
            travelPerks = PakistaniBank.defaultTravelPerks(bankInfo, tier, bankInfo.defaultFxMarkupPercent)
        )
        saveWalletCard(card)
    }

    fun saveWalletCard(card: WalletCard) {
        viewModelScope.launch {
            repository.saveCard(card)
            BachatVerdictWidget.refreshAll(appContext)
            _events.emit(if (card.id == 0L) "Added ${card.shortTitle} to Wallet" else "Updated ${card.shortTitle}")
        }
    }

    fun deleteWalletCard(cardId: Long) {
        viewModelScope.launch {
            repository.deleteCard(cardId)
            BachatVerdictWidget.refreshAll(appContext)
            _events.emit("Card removed from Wallet")
        }
    }

    fun toggleWalletCardEnabled(cardId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setCardEnabled(cardId, enabled)
            BachatVerdictWidget.refreshAll(appContext)
        }
    }

    fun deleteSavingsRecord(recordId: Long) {
        viewModelScope.launch {
            repository.deleteSavingsRecord(recordId)
        }
    }

    fun updateExplorerFilters(transform: (ExplorerFilters) -> ExplorerFilters) {
        explorerFiltersFlow.value = transform(explorerFiltersFlow.value)
    }

    fun setHomeCountry(countryCode: String) {
        viewModelScope.launch {
            repository.preferences.setHomeCountry(countryCode)
            val country = AppCountry.fromCode(countryCode)
            selectDefaultMerchantForCountry(country)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                onlineCurrencyCode = country.currencyCode
            )
            _events.emit("Home country set to ${country.displayName}")
        }
    }

    fun setTravelModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setTravelModeEnabled(enabled)
            val snapshot = repository.preferences.getSettingsSnapshot()
            val country = snapshot.activeCountry
            selectDefaultMerchantForCountry(country)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                billAmountText = if (enabled) "100" else "3000",
                onlineCurrencyCode = country.currencyCode
            )
            _events.emit(
                if (enabled) "Travel Mode ON • ${country.flagEmoji} ${country.displayName} (${country.currencyCode})"
                else "Returned to Home (${country.displayName})"
            )
        }
    }

    fun setCurrentTravelCountry(countryCode: String) {
        viewModelScope.launch {
            val homeCode = repository.preferences.getSettingsSnapshot().homeCountryCode
            val isAbroad = !countryCode.equals(homeCode, ignoreCase = true)
            repository.preferences.setCurrentTravelCountry(countryCode, enableTravelMode = isAbroad)
            val country = AppCountry.fromCode(countryCode)
            selectDefaultMerchantForCountry(country)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                billAmountText = if (country.currencyCode == "PKR") "3000" else "100",
                onlineCurrencyCode = country.currencyCode
            )
            _events.emit("Location set to ${country.flagEmoji} ${country.displayName} (${country.currencyCode})")
        }
    }

    fun setAutoDetectLocation(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setAutoDetectLocation(enabled)
        }
    }

    fun simulateGpsCountryPrompt(countryCode: String) {
        viewModelScope.launch {
            repository.preferences.setSimulatedGpsPromptCountry(countryCode)
        }
    }

    fun acceptSimulatedGpsPrompt() {
        val code = uiState.value.settings.simulatedGpsPromptCountryCode ?: return
        setCurrentTravelCountry(code)
    }

    fun dismissSimulatedGpsPrompt() {
        viewModelScope.launch {
            repository.preferences.setSimulatedGpsPromptCountry(null)
        }
    }

    fun updateFxRate(currencyCode: String, rateToPkr: Double) {
        viewModelScope.launch {
            repository.preferences.updateFxRate(currencyCode, rateToPkr)
            _events.emit("Updated $currencyCode rate to PKR $rateToPkr")
        }
    }

    fun resetFxRates() {
        viewModelScope.launch {
            repository.preferences.resetDefaultFxRates()
            _events.emit("FX rates reset to offline defaults")
        }
    }

    fun syncLiveFxRatesNow() {
        val manager = liveFxRateManager ?: return
        viewModelScope.launch {
            isSyncingFxFlow.value = true
            val outcome = manager.syncLiveRates(force = true)
            isSyncingFxFlow.value = false
            when (outcome) {
                is FxSyncOutcome.Updated -> _events.emit(outcome.message)
                is FxSyncOutcome.OfflineFallback -> _events.emit(outcome.reason)
            }
        }
    }

    fun setSelectedCity(city: String, manualOverride: Boolean = true) {
        viewModelScope.launch {
            val settings = repository.preferences.getSettingsSnapshot()
            repository.preferences.setSelectedCity(city, manualOverride = manualOverride)
            val fallbackCoords = GeoUtils.cityFallbackCoordinates(city)
            nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
                activeMerchantId = null,
                userCoordinates = if (manualOverride) fallbackCoords else nearMeControlsFlow.value.userCoordinates,
                userCoordinatesCountryCode = if (manualOverride) settings.activeCountry.code else nearMeControlsFlow.value.userCoordinatesCountryCode
            )
            if (!manualOverride) {
                refreshPermissionsAndCoordinates()
            } else {
                BachatVerdictWidget.refreshAll(appContext)
            }
        }
    }

    fun setDwellMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.preferences.setDwellMinutes(minutes)
            if (geofenceManager.hasFineLocationPermission()) {
                geofenceManager.syncRollingWindowGeofences()
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setNotificationsEnabled(enabled)
        }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setQuietHoursEnabled(enabled)
        }
    }

    fun toggleAlertCategory(category: String) {
        viewModelScope.launch {
            repository.preferences.toggleCategory(category)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.preferences.setThemeMode(mode)
        }
    }

    fun toggleQuickTheme(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }

    fun syncGeofencesNow() {
        viewModelScope.launch {
            val result = geofenceManager.syncRollingWindowGeofences()
            result.onSuccess { count ->
                _events.emit("Synced nearest $count merchant geofences")
            }.onFailure {
                _events.emit("Enable GPS permission to sync background geofences")
            }
        }
    }

    fun clearCooldowns() {
        viewModelScope.launch {
            repository.clearAllCooldowns()
            _events.emit("6-hour merchant cooldowns reset")
        }
    }

    fun updateLoungeVisits(cardId: Long, newUsedCount: Int) {
        viewModelScope.launch {
            repository.updateLoungeVisitsUsed(cardId, newUsedCount.coerceAtLeast(0))
        }
    }

    fun logSmsSpendAndSavings(
        merchantName: String,
        amountPkr: Int,
        savedPkr: Int,
        discountPercent: Int,
        card: WalletCard?
    ) {
        viewModelScope.launch {
            if (card != null && amountPkr > 0) {
                repository.incrementCardSpend(card.id, amountPkr)
            }
            repository.logSavings(
                SavingsRecord(
                    merchantId = merchantName.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").take(24),
                    merchantName = merchantName,
                    category = "Online",
                    bank = card?.bank ?: "Card",
                    cardSummary = card?.shortTitle ?: "Manual SMS",
                    billAmountPkr = amountPkr,
                    savedAmountPkr = savedPkr.coerceAtLeast(0),
                    discountPercent = discountPercent.coerceAtLeast(0),
                    orderType = "SMS Log"
                )
            )
            _events.emit("Logged PKR ${DealNotificationHelper.formatPkr(amountPkr)} spend${if (savedPkr > 0) " • Saved ${DealNotificationHelper.formatPkr(savedPkr)}" else ""}")
        }
    }

    fun setRenewalRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setRenewalRemindersEnabled(enabled)
        }
    }

    fun setWeekendDigestEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setWeekendDigestEnabled(enabled)
        }
    }

    fun previewRenewalReminder() {
        viewModelScope.launch {
            val count = com.example.geofence.RenewalReminderWorker.checkAndNotify(appContext, forcePreview = true)
            _events.emit(
                if (count > 0) "Renewal reminder notification sent!"
                else "Add a card with a renewal month & waiver target first (and allow notifications)."
            )
        }
    }

    fun previewWeekendDigest() {
        viewModelScope.launch {
            val sent = com.example.geofence.WeekendDigestWorker.sendDigestIfDue(appContext, forcePreview = true)
            _events.emit(
                if (sent) "Weekend deals digest sent!"
                else "Add an active card matching dining/cinema deals first (and allow notifications)."
            )
        }
    }

    suspend fun exportBackupJson(): String {
        val cards = repository.getWalletCardsOnce()
        val history = repository.getSavingsHistoryOnce()
        return com.example.data.backup.BackupRestoreManager.exportToJson(cards, history)
    }

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            val parsed = com.example.data.backup.BackupRestoreManager.parseFromJson(json)
            parsed.onSuccess { (cards, history) ->
                repository.replaceFromBackup(cards, history)
                BachatVerdictWidget.refreshAll(appContext)
                _events.emit("Restored ${cards.size} cards & ${history.size} savings entries")
            }.onFailure {
                _events.emit("Could not read backup file. Select a valid BachatCard JSON backup.")
            }
        }
    }

    internal fun shouldAllowLogEvent(
        signature: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prevSig = lastLogSignature
        val elapsed = nowMillis - lastLogTimestampMillis
        if (prevSig == signature && elapsed in 0L until LOG_DEBOUNCE_MILLIS) {
            return false
        }
        lastLogSignature = signature
        lastLogTimestampMillis = nowMillis
        return true
    }

    private suspend fun selectDefaultMerchantForCountry(country: AppCountry) {
        val match = merchantsFlow.value.firstOrNull {
            it.countryCode.equals(country.code, ignoreCase = true)
        }
        val currentBrand = nearMeControlsFlow.value.selectedOnlineBrandId
        val isGlobalOnlineBrand = currentBrand in GLOBAL_ONLINE_DEAL_BRANDS
        val nextOnlineBrand = if (match == null && !isGlobalOnlineBrand) "netflix" else currentBrand

        nearMeControlsFlow.value = nearMeControlsFlow.value.copy(
            activeMerchantId = match?.id,
            selectedOnlineBrandId = nextOnlineBrand,
            onlineCurrencyCode = country.currencyCode
        )
        if (match != null) {
            repository.preferences.setLastDetectedMerchantId(match.id)
        }
        refreshPermissionsAndCoordinates()
        BachatVerdictWidget.refreshAll(appContext)
    }

    internal fun filterDeals(
        deals: List<BankDeal>,
        filters: ExplorerFilters,
        activeWalletCards: List<WalletCard>,
        effectiveCity: String,
        activeCountry: AppCountry,
        billAmountPkr: Int = 3000
    ): List<BankDeal> = filterDealsWithFallback(
        deals = deals,
        filters = filters,
        activeWalletCards = activeWalletCards,
        effectiveCity = effectiveCity,
        activeCountry = activeCountry,
        billAmountPkr = billAmountPkr
    )

    companion object {
        const val LOG_DEBOUNCE_MILLIS = 3_000L
        private val GLOBAL_ONLINE_DEAL_BRANDS = setOf("netflix", "spotify", "apple", "amazon", "aliexpress")

        internal fun filterDealsWithFallback(
            deals: List<BankDeal>,
            filters: ExplorerFilters,
            activeWalletCards: List<WalletCard>,
            effectiveCity: String,
            activeCountry: AppCountry,
            billAmountPkr: Int = 3000
        ): List<BankDeal> {
            val effectiveBill = billAmountPkr.takeIf { it > 0 } ?: 3000
            val query = filters.searchQuery.trim().lowercase()
            val cityFilter = filters.selectedCity ?: if (activeCountry == AppCountry.PAKISTAN && !filters.showAllCities) {
                effectiveCity
            } else {
                "All"
            }

            val nonCityFiltered = deals.filter { deal ->
                val matchesWallet = !filters.onlyMyWallet ||
                    activeWalletCards.any { CardRecommenderEngine.isCardEligibleForDeal(it, deal) }

                val matchesQuery = query.isEmpty() ||
                    deal.merchantName.lowercase().contains(query) ||
                    deal.bank.lowercase().contains(query) ||
                    deal.category.lowercase().contains(query) ||
                    deal.notes.lowercase().contains(query)

                val matchesBank = filters.selectedBank == null ||
                    deal.bank.equals(filters.selectedBank, ignoreCase = true)

                val matchesCategory = filters.selectedCategory == null ||
                    deal.category.equals(filters.selectedCategory, ignoreCase = true)

                val matchesTier = filters.selectedTier == null ||
                    deal.eligibleTiers.isEmpty() ||
                    deal.eligibleTiers.any { it.equals(filters.selectedTier, ignoreCase = true) }

                matchesWallet && matchesQuery && matchesBank && matchesCategory && matchesTier
            }

            val candidates = if (cityFilter.equals("All", ignoreCase = true)) {
                nonCityFiltered
            } else {
                val exactMatches = nonCityFiltered.filter {
                    CardRecommenderEngine.isDealValidInCity(it, cityFilter)
                }
                if (exactMatches.isNotEmpty() || filters.selectedCity != null) {
                    exactMatches
                } else {
                    // Smaller PK city fallback: surface nationwide/online offers first,
                    // then broader major-city PK deals instead of an empty Offers tab.
                    nonCityFiltered
                        .filter { CardRecommenderEngine.isNationwideOrOnlineDeal(it) }
                        .ifEmpty { nonCityFiltered }
                }
            }

            return candidates.sortedWith(
                compareByDescending<BankDeal> {
                    !cityFilter.equals("All", ignoreCase = true) &&
                        it.cities.any { c -> c.equals(cityFilter, ignoreCase = true) }
                }.thenByDescending {
                    CardRecommenderEngine.isNationwideOrOnlineDeal(it)
                }.thenByDescending {
                    !cityFilter.equals("All", ignoreCase = true) &&
                        it.cities.any { c -> c.equals("Islamabad", ignoreCase = true) }
                }.thenByDescending {
                    CardRecommenderEngine.calculateExactSavingsAmount(effectiveBill, it)
                }.thenByDescending { it.discountPercent }
            )
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: BachatRepository,
        private val geofenceManager: GeofenceManager,
        private val dealsSyncManager: DealsSyncManager? = null,
        private val liveFxRateManager: LiveFxRateManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BachatViewModel(appContext, repository, geofenceManager, dealsSyncManager, liveFxRateManager) as T
        }
    }
}
