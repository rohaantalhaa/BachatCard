package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppThemeMode
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatViewModel
import com.example.ui.components.CountryTravelSheet
import com.example.ui.components.EditorialBottomNav
import com.example.ui.components.EditorialNavTab
import com.example.ui.components.EditorialTopBar
import com.example.ui.screens.AppLaunchDestination
import com.example.ui.screens.DealsExplorerScreen
import com.example.ui.screens.DiscaBrandSplash
import com.example.ui.screens.DiscaIntroScreen
import com.example.ui.screens.MyCardsScreen
import com.example.ui.screens.NearMeScreen
import com.example.ui.screens.SavingsAlertsScreen
import com.example.ui.screens.resolveLaunchDestination
import com.example.ui.theme.BachatCardTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

enum class BachatTab(
    val route: String,
    val label: String,
    val capsuleTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    NEAR_ME("near_me", "Radar", "RADAR", Icons.Filled.Radar, Icons.Outlined.Radar, "tab_near_me"),
    MY_CARDS("my_cards", "Wallet", "WALLET", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "tab_my_cards"),
    DEALS("deals_explorer", "Offers", "OFFERS", Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard, "tab_deals"),
    SAVINGS("savings_alerts", "Progress", "PROGRESS", Icons.Filled.BarChart, Icons.Outlined.BarChart, "tab_savings")
}

class MainActivity : ComponentActivity() {

    private val deepLinkMerchantId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        val container = (application as BachatCardApplication).container
        val factory = BachatViewModel.Factory(
            appContext = applicationContext,
            repository = container.repository,
            geofenceManager = container.geofenceManager,
            dealsSyncManager = container.dealsSyncManager,
            liveFxRateManager = container.liveFxRateManager
        )

        setContent {
            val viewModel: BachatViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingMerchantId by deepLinkMerchantId.collectAsStateWithLifecycle()

            var brandSplashFinished by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(pendingMerchantId) {
                pendingMerchantId?.let { id ->
                    brandSplashFinished = true
                    viewModel.completeDiscaIntro()
                    viewModel.selectMerchantById(id)
                    deepLinkMerchantId.value = null
                }
            }

            val darkTheme = when (uiState.settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            val foregroundLocationLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.enableLiveGpsCity()
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.refreshPermissionsAndCoordinates()
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshPermissionsAndCoordinates()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val introLocationLabel = when {
                !uiState.hasAnyLocation -> uiState.effectiveCity
                !uiState.isDeviceLocationEnabled -> "GPS Off"
                uiState.hasGpsCityLock -> uiState.effectiveCity
                uiState.isDetectingLocation -> "Detecting…"
                else -> "Enable GPS"
            }

            val launchDestination = resolveLaunchDestination(
                isLoading = uiState.isLoading,
                onboardingCompleted = uiState.settings.onboardingCompleted,
                brandSplashFinished = brandSplashFinished
            )

            LaunchedEffect(launchDestination) {
                if (launchDestination == AppLaunchDestination.BRAND_SPLASH) {
                    delay(500L)
                    brandSplashFinished = true
                }
            }

            BachatCardTheme(darkTheme = darkTheme) {
                Crossfade(
                    targetState = launchDestination,
                    animationSpec = tween(durationMillis = 320),
                    label = "launch_destination_crossfade"
                ) { destination ->
                    when (destination) {
                        AppLaunchDestination.LOADING_SPLASH,
                        AppLaunchDestination.BRAND_SPLASH -> {
                            DiscaBrandSplash(isDarkTheme = darkTheme)
                        }
                        AppLaunchDestination.ONBOARDING_PERMISSIONS -> {
                            DiscaIntroScreen(
                                hasLocationPermission = uiState.hasAnyLocation && uiState.hasGpsCityLock,
                                hasNotificationPermission = uiState.hasNotificationPermission,
                                detectedCity = introLocationLabel,
                                isDarkTheme = darkTheme,
                                onRequestLocation = {
                                    foregroundLocationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                onRequestNotifications = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        viewModel.setNotificationsEnabled(true)
                                    }
                                },
                                onContinue = {
                                    brandSplashFinished = true
                                    viewModel.refreshPermissionsAndCoordinates()
                                    viewModel.completeDiscaIntro()
                                }
                            )
                        }
                        AppLaunchDestination.HOME -> {
                            BachatRootShell(
                                viewModel = viewModel,
                                isDarkTheme = darkTheme
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val merchantId = intent?.getStringExtra(DealNotificationHelper.EXTRA_MERCHANT_ID)
        if (!merchantId.isNullOrBlank()) {
            deepLinkMerchantId.value = merchantId
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun BachatRootShell(
    viewModel: BachatViewModel,
    isDarkTheme: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    var showCountryTravelSheet by remember { mutableStateOf(false) }
    var showDiscaQuickSheet by remember { mutableStateOf(false) }

    val activeTab = BachatTab.entries.firstOrNull { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    } ?: BachatTab.NEAR_ME

    val navTabs = remember {
        BachatTab.entries.map {
            EditorialNavTab(
                route = it.route,
                label = it.label,
                selectedIcon = it.selectedIcon,
                unselectedIcon = it.unselectedIcon,
                testTag = it.testTag
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val foregroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.enableLiveGpsCity()
    }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionsAndCoordinates()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionsAndCoordinates()
    }

    val navigateToTab: (BachatTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val bachatColors = com.example.ui.theme.LocalBachatColors.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        bachatColors.canvasTop,
                        bachatColors.canvasMid,
                        bachatColors.canvasBottom
                    )
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    EditorialBottomNav(
                        items = navTabs,
                        selectedRoute = activeTab.route,
                        onSelectTab = { selected ->
                            BachatTab.entries.firstOrNull { it.route == selected.route }?.let(navigateToTab)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BachatTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        EditorialTopBar(
                            capsuleTitle = activeTab.capsuleTitle,
                            locationLabel = uiState.effectiveCity,
                            isLiveGps = uiState.hasAnyLocation && uiState.settings.useLiveGpsCity,
                            activeCountry = uiState.settings.activeCountry,
                            travelModeEnabled = uiState.settings.travelModeEnabled,
                            hasUnreadOffers = uiState.newOffersForYou.isNotEmpty(),
                            onAvatarClick = { showDiscaQuickSheet = true },
                            onCapsuleClick = { showCountryTravelSheet = true },
                            onNotificationsClick = {
                                viewModel.checkAndNotifyNewOffers()
                                navigateToTab(BachatTab.SAVINGS)
                            }
                        )

                        NavHost(
                            navController = navController,
                            startDestination = BachatTab.NEAR_ME.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(BachatTab.NEAR_ME.route) {
                                NearMeScreen(
                                    uiState = uiState,
                                    onAcceptGpsCountryPrompt = viewModel::acceptSimulatedGpsPrompt,
                                    onDismissGpsCountryPrompt = viewModel::dismissSimulatedGpsPrompt,
                                    onRadarModeChange = viewModel::setRadarMode,
                                    onSelectOnlineBrand = viewModel::selectOnlineMerchant,
                                    onOnlineAmountChange = viewModel::updateOnlineAmount,
                                    onOnlineCurrencyChange = viewModel::setOnlineCurrency,
                                    onLogFxSavings = viewModel::logFxCardSavings,
                                    onSelectMerchant = viewModel::selectMerchantById,
                                    onBillAmountChange = viewModel::updateBillAmount,
                                    onSplitCountChange = viewModel::setSplitCount,
                                    onApplyScannedReceipt = viewModel::applyScannedReceipt,
                                    onOrderTypeChange = viewModel::setOrderType,
                                    onDayOfWeekChange = viewModel::setDayOfWeek,
                                    onLogSavings = viewModel::logBestSavings,
                                    onQuickAddCard = viewModel::quickAddSuggestedCard,
                                    onNavigateToCards = { navigateToTab(BachatTab.MY_CARDS) }
                                )
                            }

                            composable(BachatTab.MY_CARDS.route) {
                                MyCardsScreen(
                                    uiState = uiState,
                                    onSaveCard = viewModel::saveWalletCard,
                                    onDeleteCard = viewModel::deleteWalletCard,
                                    onToggleCardEnabled = viewModel::toggleWalletCardEnabled,
                                    onOpenDealsForBank = { bank ->
                                        viewModel.updateExplorerFilters { it.copy(selectedBank = bank) }
                                        navigateToTab(BachatTab.DEALS)
                                    },
                                    onUpdateLoungeVisits = viewModel::updateLoungeVisits,
                                    onLogSmsSpend = viewModel::logSmsSpendAndSavings
                                )
                            }

                            composable(BachatTab.DEALS.route) {
                                DealsExplorerScreen(
                                    uiState = uiState,
                                    onUpdateFilters = viewModel::updateExplorerFilters,
                                    onTryMerchantOnNearMe = { brandId ->
                                        viewModel.openMerchantByBrand(brandId)
                                        navigateToTab(BachatTab.NEAR_ME)
                                    },
                                    onCheckNewOffers = viewModel::checkAndNotifyNewOffers
                                )
                            }

                            composable(BachatTab.SAVINGS.route) {
                                SavingsAlertsScreen(
                                    uiState = uiState,
                                    onOpenCountryTravelSheet = { showCountryTravelSheet = true },
                                    onToggleTravelMode = viewModel::setTravelModeEnabled,
                                    onSyncCdnNow = viewModel::syncDealsFromCdnNow,
                                    onUpdateCdnBaseUrl = viewModel::updateCdnBaseUrl,
                                    onLogTripExpense = viewModel::logTripExpense,
                                    onCheckNewOffers = viewModel::checkAndNotifyNewOffers,
                                    onSendTestNotification = viewModel::sendTestNotification,
                                    onSimulateBrand = { brandId ->
                                        viewModel.simulateArrivalAtBrand(brandId)
                                        navigateToTab(BachatTab.NEAR_ME)
                                    },
                                    onRequestForegroundLocation = {
                                        foregroundLocationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    onRequestBackgroundLocation = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            backgroundLocationLauncher.launch(
                                                Manifest.permission.ACCESS_BACKGROUND_LOCATION
                                            )
                                        }
                                    },
                                    onRequestNotifications = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        }
                                    },
                                    onEnableLiveGpsCity = viewModel::enableLiveGpsCity,
                                    onSyncGeofences = viewModel::syncGeofencesNow,
                                    onClearCooldowns = viewModel::clearCooldowns,
                                    onNotificationsToggle = viewModel::setNotificationsEnabled,
                                    onDwellMinutesChange = viewModel::setDwellMinutes,
                                    onToggleCategory = viewModel::toggleAlertCategory,
                                    onQuietHoursToggle = viewModel::setQuietHoursEnabled,
                                    onCityChange = { city -> viewModel.setSelectedCity(city, manualOverride = true) },
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onDeleteSavingsRecord = viewModel::deleteSavingsRecord,
                                    onLogSmsSpend = viewModel::logSmsSpendAndSavings,
                                    onRenewalRemindersToggle = viewModel::setRenewalRemindersEnabled,
                                    onWeekendDigestToggle = viewModel::setWeekendDigestEnabled,
                                    onPreviewRenewalReminder = viewModel::previewRenewalReminder,
                                    onPreviewWeekendDigest = viewModel::previewWeekendDigest,
                                    onExportBackupJson = viewModel::exportBackupJson,
                                    onRestoreBackupJson = viewModel::restoreBackupJson
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryTravelSheet) {
        CountryTravelSheet(
            settings = uiState.settings,
            onDismiss = { showCountryTravelSheet = false },
            onSelectHomeCountry = viewModel::setHomeCountry,
            onToggleTravelMode = viewModel::setTravelModeEnabled,
            onSelectTravelCountry = viewModel::setCurrentTravelCountry,
            onToggleAutoDetect = viewModel::setAutoDetectLocation,
            onSimulateGpsArrival = viewModel::simulateGpsCountryPrompt,
            onUpdateFxRate = viewModel::updateFxRate,
            onResetFxRates = viewModel::resetFxRates,
            isSyncingFx = uiState.isSyncingFx,
            onSyncLiveFxRates = viewModel::syncLiveFxRatesNow
        )
    }

    if (showDiscaQuickSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDiscaQuickSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Disca Companion",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val gpsStatusSuffix = when {
                    !uiState.hasAnyLocation -> "Manual (Tap to allow GPS)"
                    !uiState.isDeviceLocationEnabled -> "Phone GPS is Off"
                    uiState.hasGpsCityLock -> "Live GPS"
                    uiState.isDetectingLocation -> "Detecting GPS…"
                    else -> "Fallback • Waiting for GPS"
                }
                Text(
                    text = "Active City: ${uiState.effectiveLocationLabel} ($gpsStatusSuffix) • ${uiState.filteredDeals.size} local deals ready.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = bachatColors.cardBorder)
                TextButton(
                    onClick = {
                        showDiscaQuickSheet = false
                        if (!uiState.hasAnyLocation) {
                            foregroundLocationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            viewModel.enableLiveGpsCity()
                        }
                    }
                ) {
                    Text("Detect My City Now")
                }
                TextButton(
                    onClick = {
                        showDiscaQuickSheet = false
                        navigateToTab(BachatTab.DEALS)
                    }
                ) {
                    Text("Search All Bank Offers")
                }
                TextButton(
                    onClick = {
                        showDiscaQuickSheet = false
                        viewModel.setRadarMode(com.example.ui.RadarMode.ONLINE_FX)
                        navigateToTab(BachatTab.NEAR_ME)
                    }
                ) {
                    Text("Open Online & FX Card Calculator")
                }
                TextButton(
                    onClick = {
                        showDiscaQuickSheet = false
                        viewModel.reopenDiscaIntro()
                    }
                ) {
                    Text("Replay Disca Intro & GPS Setup")
                }
            }
        }
    }
}
