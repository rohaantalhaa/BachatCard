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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.DealsExplorerScreen
import com.example.ui.screens.DiscaIntroScreen
import com.example.ui.screens.MyCardsScreen
import com.example.ui.screens.NearMeScreen
import com.example.ui.screens.SavingsAlertsScreen
import com.example.ui.theme.BachatCardTheme
import kotlinx.coroutines.flow.MutableStateFlow

enum class BachatTab(
    val route: String,
    val label: String,
    val capsuleTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    NEAR_ME("near_me", "Radar", "RADAR", Icons.Filled.NearMe, Icons.Outlined.NearMe, "tab_near_me"),
    MY_CARDS("my_cards", "Wallet", "MY WALLET", Icons.Filled.CreditCard, Icons.Outlined.CreditCard, "tab_my_cards"),
    DEALS("deals_explorer", "Offers", "OFFERS", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer, "tab_deals"),
    SAVINGS("savings_alerts", "Progress", "PROGRESS", Icons.Filled.Insights, Icons.Outlined.Insights, "tab_savings")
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
            dealsSyncManager = container.dealsSyncManager
        )

        setContent {
            val viewModel: BachatViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingMerchantId by deepLinkMerchantId.collectAsStateWithLifecycle()

            LaunchedEffect(pendingMerchantId) {
                pendingMerchantId?.let { id ->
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

            BachatCardTheme(darkTheme = darkTheme) {
                Crossfade(
                    targetState = uiState.settings.hasSeenDiscaIntro,
                    label = "intro_to_app"
                ) { seenIntro ->
                    if (!seenIntro && !uiState.isLoading) {
                        DiscaIntroScreen(
                            onContinue = viewModel::completeDiscaIntro
                        )
                    } else {
                        BachatRootShell(
                            viewModel = viewModel,
                            isDarkTheme = darkTheme
                        )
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
        viewModel.refreshPermissionsAndCoordinates()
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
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
                            activeCountry = uiState.settings.activeCountry,
                            travelModeEnabled = uiState.settings.travelModeEnabled,
                            isDarkTheme = isDarkTheme,
                            onAvatarClick = viewModel::reopenDiscaIntro,
                            onCapsuleClick = { showCountryTravelSheet = true },
                            onCountryClick = { showCountryTravelSheet = true },
                            onToggleTheme = { viewModel.toggleQuickTheme(isDarkTheme) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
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
                                    onSimulateBrand = { brandId ->
                                        viewModel.simulateArrivalAtBrand(brandId)
                                    },
                                    onSelectMerchant = viewModel::selectMerchantById,
                                    onBillAmountChange = viewModel::updateBillAmount,
                                    onSplitCountChange = viewModel::setSplitCount,
                                    onApplyScannedReceipt = viewModel::applyScannedReceipt,
                                    onOrderTypeChange = viewModel::setOrderType,
                                    onDayOfWeekChange = viewModel::setDayOfWeek,
                                    onLogSavings = viewModel::logBestSavings,
                                    onQuickAddCard = viewModel::quickAddSuggestedCard,
                                    onNavigateToCards = { navigateToTab(BachatTab.MY_CARDS) },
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
                                    onSyncGeofences = viewModel::syncGeofencesNow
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
                                    }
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
                                    onSyncCdnNow = viewModel::syncDealsFromCdnNow,
                                    onUpdateCdnBaseUrl = viewModel::updateCdnBaseUrl,
                                    onLogTripExpense = viewModel::logTripExpense,
                                    onCheckNewOffers = viewModel::checkAndNotifyNewOffers,
                                    onSendTestNotification = viewModel::sendTestNotification,
                                    onSyncGeofences = viewModel::syncGeofencesNow,
                                    onClearCooldowns = viewModel::clearCooldowns,
                                    onNotificationsToggle = viewModel::setNotificationsEnabled,
                                    onDwellMinutesChange = viewModel::setDwellMinutes,
                                    onToggleCategory = viewModel::toggleAlertCategory,
                                    onQuietHoursToggle = viewModel::setQuietHoursEnabled,
                                    onCityChange = viewModel::setSelectedCity,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onDeleteSavingsRecord = viewModel::deleteSavingsRecord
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
            onResetFxRates = viewModel::resetFxRates
        )
    }
}
