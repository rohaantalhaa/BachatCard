package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppThemeMode
import com.example.domain.model.AppCountry
import com.example.domain.model.MerchantCategory
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.BachatUiState
import com.example.ui.components.MinimalWeeklyBarChart
import com.example.ui.components.SapphireGradientButton
import com.example.ui.components.SleekPill
import com.example.ui.components.SleekSwitch
import com.example.ui.components.categoryIcon
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.SmsSpendHelperSheet
import com.example.ui.components.StatementCheckerSheet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val pakistanCities = listOf(
    "Attock",
    "Wah Cantt",
    "Islamabad",
    "Rawalpindi",
    "Lahore",
    "Karachi",
    "Peshawar",
    "Multan",
    "Faisalabad"
)
private val dwellOptions = listOf(1, 2, 3, 5)
private val weekSingleLetters = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsAlertsScreen(
    uiState: BachatUiState,
    onOpenCountryTravelSheet: () -> Unit,
    onToggleTravelMode: (Boolean) -> Unit,
    onSyncCdnNow: () -> Unit,
    onUpdateCdnBaseUrl: (String) -> Unit,
    onLogTripExpense: (merchantName: String, category: String, foreignAmount: Double, foreignCurrencyCode: String, tripLabel: String, card: WalletCard?) -> Unit,
    onCheckNewOffers: () -> Unit,
    onSendTestNotification: () -> Unit,
    onSimulateBrand: (String) -> Unit,
    onRequestForegroundLocation: () -> Unit,
    onRequestBackgroundLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onEnableLiveGpsCity: () -> Unit,
    onSyncGeofences: () -> Unit,
    onClearCooldowns: () -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onDwellMinutesChange: (Int) -> Unit,
    onToggleCategory: (String) -> Unit,
    onQuietHoursToggle: (Boolean) -> Unit,
    onCityChange: (String) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onDeleteSavingsRecord: (Long) -> Unit,
    onLogSmsSpend: (String, Int, Int, Int, WalletCard?) -> Unit = { _, _, _, _, _ -> },
    onRenewalRemindersToggle: (Boolean) -> Unit = {},
    onWeekendDigestToggle: (Boolean) -> Unit = {},
    onPreviewRenewalReminder: () -> Unit = {},
    onPreviewWeekendDigest: () -> Unit = {},
    onExportBackupJson: suspend () -> String = { "" },
    onRestoreBackupJson: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val settings = uiState.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showLogTripSheet by remember { mutableStateOf(false) }
    var showCdnDialog by remember { mutableStateOf(false) }
    var showCityPickerDialog by remember { mutableStateOf(false) }
    var showSmsHelperSheet by remember { mutableStateOf(false) }
    var showStatementCheckerSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onExportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                onRestoreBackupJson(content)
            }
        }
    }

    val weeklyValues = remember(uiState.savingsHistory) {
        if (uiState.savingsHistory.size >= 3) {
            val base = uiState.savingsHistory.take(7).map { it.savedAmountPkr.toFloat().coerceAtLeast(10f) }.reversed()
            List(7) { idx -> base.getOrElse(idx) { (base.lastOrNull() ?: 40f) * (0.45f + (idx % 3) * 0.2f) } }
        } else {
            listOf(34f, 62f, 44f, 74f, 49f, 92f, 22f)
        }
    }
    val peakBarIndex = remember(weeklyValues) {
        weeklyValues.indices.maxByOrNull { weeklyValues[it] } ?: 5
    }

    val fxCode = if (settings.activeCountry == AppCountry.PAKISTAN) "AED" else settings.activeCountry.currencyCode
    val fxRate = settings.rateToPkr(fxCode)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 28.dp)
    ) {
        // 1. Hero Metric Block (matches Progress mockup)
        item {
            val isLight = MaterialTheme.colorScheme.background.red > 0.5f
            val primaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
            val mutedInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
            val emerald = if (isLight) androidx.compose.ui.graphics.Color(0xFF047857) else MaterialTheme.colorScheme.primary

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp)
                    .testTag("total_savings_hero"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SAVED THIS MONTH",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = mutedInk
                )
                Text(
                    text = "PKR ${DealNotificationHelper.formatPkr(uiState.totalSavedPkr)}",
                    style = EditorialSerifHeroStyle.copy(
                        fontSize = 42.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = primaryInk
                )

                val deltaLabel = if (uiState.totalSavedPkr > 0) {
                    "↑ PKR ${DealNotificationHelper.formatPkr(uiState.totalSavedPkr)} saved across ${uiState.savingsHistory.size} checkouts"
                } else {
                    "↑ Log a checkout on Radar to start tracking"
                }
                Text(
                    text = deltaLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = emerald,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .pressScaleClickable(scaleDown = 0.96f) {
                            val summary = buildString {
                                append("I've saved PKR ${DealNotificationHelper.formatPkr(uiState.totalSavedPkr)} ")
                                append("across ${uiState.savingsHistory.size} purchases using BachatCard!")
                                uiState.topSavingCardTitle?.let { append(" Top card: $it.") }
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Savings"))
                        }
                        .padding(vertical = 2.dp)
                        .testTag("share_savings_button")
                )
            }
        }

        // 2. Minimal 7-Bar Weekly Savings Chart (Zero Boxes, Zero Grid Lines)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "WEEKLY SAVINGS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                MinimalWeeklyBarChart(
                    values = weeklyValues,
                    labels = weekSingleLetters,
                    highlightIndex = peakBarIndex
                )
            }
            HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
        }

        // 3. Travel Mode Toggle Row + Hairline Trip Expense Row(s)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .pressScaleClickable(scaleDown = 0.98f, onClick = onOpenCountryTravelSheet)
                            .padding(end = 12.dp, top = 2.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Travel Mode",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$fxCode 1 = PKR ${DealNotificationHelper.formatPkr(fxRate.roundToInt())} • FX Saved: PKR ${DealNotificationHelper.formatPkr(uiState.totalTripFxSavedPkr)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SleekSwitch(
                        checked = settings.travelModeEnabled,
                        onCheckedChange = onToggleTravelMode,
                        modifier = Modifier.testTag("travel_mode_toggle")
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                if (uiState.tripExpenses.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .pressScaleClickable(scaleDown = 0.98f) { showLogTripSheet = true }
                            .padding(vertical = 16.dp, horizontal = 2.dp)
                            .testTag("open_log_trip_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Log a trip expense",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+ Log",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    uiState.tripExpenses.take(2).forEachIndexed { idx, trip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .pressScaleClickable(scaleDown = 0.98f) { showLogTripSheet = true }
                                .padding(vertical = 16.dp, horizontal = 2.dp)
                                .testTag(if (idx == 0) "open_log_trip_button" else "trip_expense_row_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${trip.merchantName} • ${trip.foreignCurrencyCode} ${trip.foreignAmount.roundToInt()}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "PKR ${DealNotificationHelper.formatPkr(trip.billAmountPkr)}",
                                style = NumericBadgeStyle.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (idx < uiState.tripExpenses.take(2).lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
            }
        }

        // 4. Deals Database + Emerald "Sync Now" Row
        item {
            val isLight = MaterialTheme.colorScheme.background.red > 0.5f
            val primaryInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
            val mutedInk = if (isLight) androidx.compose.ui.graphics.Color(0xFF5A626E) else MaterialTheme.colorScheme.onSurfaceVariant
            val emerald = if (isLight) androidx.compose.ui.graphics.Color(0xFF047857) else MaterialTheme.colorScheme.primary

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .pressScaleClickable(scaleDown = 0.98f) { showCdnDialog = true }
                            .padding(end = 12.dp, top = 2.dp, bottom = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Deals Database",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = "${settings.lastDealsSyncStatus.ifBlank { "Offline dataset" }} • ${settings.dealsVerifiedLabel}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = mutedInk
                        )
                    }

                    Text(
                        text = if (uiState.isSyncingDeals) "Syncing…" else "Sync Now",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = emerald,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .pressScaleClickable(
                                enabled = !uiState.isSyncingDeals,
                                scaleDown = 0.93f,
                                onClick = onSyncCdnNow
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("sync_cdn_deals_button")
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Smart Tools inline hairline rows
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.98f) { showSmsHelperSheet = true }
                        .padding(vertical = 16.dp, horizontal = 2.dp)
                        .testTag("open_sms_helper_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SMS Spend Helper",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = "Paste a bank SMS to log spend & savings",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = mutedInk
                        )
                    }
                    Text(
                        text = "Paste",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = emerald
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.98f) { showStatementCheckerSheet = true }
                        .padding(vertical = 16.dp, horizontal = 2.dp)
                        .testTag("open_statement_checker_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Statement / FX Checker",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = "Check charged PKR vs expected FX + WHT",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = mutedInk
                        )
                    }
                    Text(
                        text = "Check",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = emerald
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.98f) { showBackupSheet = true }
                        .padding(vertical = 16.dp, horizontal = 2.dp)
                        .testTag("open_backup_restore_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Backup & Restore",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk
                        )
                        Text(
                            text = "Export or restore wallet, spend & history file",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = mutedInk
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open backup and restore",
                        tint = mutedInk,
                        modifier = Modifier.size(17.dp)
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Ultra-compact subtle entry to full GPS, Alerts, Theme & Savings History controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.98f) { showSettingsSheet = true }
                        .padding(vertical = 15.dp, horizontal = 2.dp)
                        .testTag("open_settings_history_sheet"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Location, Alerts & History",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = mutedInk
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Open location, alerts, and history",
                        tint = mutedInk,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }

    if (showSmsHelperSheet) {
        SmsSpendHelperSheet(
            walletCards = uiState.walletCards,
            settings = settings,
            onDismiss = { showSmsHelperSheet = false },
            onLogParsed = onLogSmsSpend
        )
    }

    if (showStatementCheckerSheet) {
        StatementCheckerSheet(
            walletCards = uiState.walletCards,
            settings = settings,
            onDismiss = { showStatementCheckerSheet = false }
        )
    }

    if (showBackupSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBackupSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Backup & Restore",
                    style = EditorialSerifHeroStyle.copy(
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Save a local JSON backup of your wallet cards, YTD fee-waiver spend, lounge visits, and savings history to transfer when switching phones. (Cloud Google Sign-In sync requires Firebase setup, which was declined.)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SapphireGradientButton(
                    text = "Export Backup (.json)",
                    onClick = {
                        exportBackupLauncher.launch("bachatcard_backup.json")
                        showBackupSheet = false
                    },
                    modifier = Modifier.testTag("export_backup_button")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            showBackupSheet = false
                        },
                        modifier = Modifier.testTag("import_backup_button")
                    ) {
                        Text(
                            text = "Restore From Backup File",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Full Settings & History Modal Bottom Sheet (preserves 100% of app functionality & testTags)
    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Location, Alerts & History",
                    style = EditorialSerifHeroStyle.copy(fontSize = 24.sp),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Live GPS
                EditorialSettingActionRow(
                    icon = Icons.Filled.MyLocation,
                    title = when {
                        !uiState.hasAnyLocation -> "Enable GPS Location"
                        settings.useLiveGpsCity -> "Live GPS (${uiState.effectiveLocationLabel})"
                        else -> "Switch Back to Live GPS"
                    },
                    subtitle = if (uiState.hasAnyLocation) "Auto-updates deals when moving between cities" else "Grant location access to detect your real city",
                    trailingValue = when {
                        !uiState.hasAnyLocation -> "Allow"
                        settings.useLiveGpsCity -> "Active"
                        else -> "Use GPS"
                    },
                    highlightTrailing = uiState.hasAnyLocation && settings.useLiveGpsCity,
                    testTag = "settings_enable_gps_row",
                    onClick = {
                        if (!uiState.hasAnyLocation) onRequestForegroundLocation() else onEnableLiveGpsCity()
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Background Geofencing
                EditorialSettingRow(
                    icon = Icons.Filled.Radar,
                    title = "Background Arrival Alerts",
                    value = when {
                        !uiState.hasAnyLocation -> "Needs GPS"
                        uiState.hasBackgroundLocation -> "${settings.registeredGeofenceCount} spots live"
                        else -> "Allow Always"
                    },
                    testTag = "settings_background_gps_row",
                    onClick = {
                        when {
                            !uiState.hasAnyLocation -> onRequestForegroundLocation()
                            !uiState.hasBackgroundLocation -> onRequestBackgroundLocation()
                            else -> onSyncGeofences()
                        }
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Active City
                EditorialSettingRow(
                    icon = Icons.Filled.LocationCity,
                    title = "Active City",
                    value = if (settings.useLiveGpsCity && uiState.hasAnyLocation) "${uiState.effectiveCity} (GPS)" else "${settings.selectedCity} (Manual)",
                    testTag = "settings_city_cycle",
                    onClick = { showCityPickerDialog = true }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Country & Travel Mode
                EditorialSettingRow(
                    icon = Icons.Filled.FlightTakeoff,
                    title = "Country & Travel Mode",
                    value = if (settings.travelModeEnabled) "✈ ${settings.activeCountry.displayName}" else "${settings.homeCountry.flagEmoji} ${settings.homeCountry.displayName}",
                    testTag = "settings_country_travel_row",
                    onClick = {
                        showSettingsSheet = false
                        onOpenCountryTravelSheet()
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Notifications Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("Smart Arrival Alerts", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (uiState.hasNotificationPermission) "6h anti-spam cooldown per merchant" else "Tap to grant notification permission",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SleekSwitch(
                        checked = settings.notificationsEnabled && uiState.hasNotificationPermission,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !uiState.hasNotificationPermission) {
                                onRequestNotifications()
                            }
                            onNotificationsToggle(wantEnable)
                        },
                        modifier = Modifier.testTag("notifications_enabled_switch")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Quiet Hours Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NightlightRound,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text("Quiet Hours (${settings.quietStartHour}:00–0${settings.quietEndHour}:00)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Silence overnight alerts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SleekSwitch(
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = onQuietHoursToggle,
                        modifier = Modifier.testTag("quiet_hours_switch")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Annual Fee Renewal Reminders (30d & 7d)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onPreviewRenewalReminder)
                            .padding(end = 10.dp)
                    ) {
                        Text("Renewal Reminders (30d & 7d)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Alert before fee renewal month • Tap to preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SleekSwitch(
                        checked = settings.renewalRemindersEnabled,
                        onCheckedChange = onRenewalRemindersToggle,
                        modifier = Modifier.testTag("renewal_reminders_switch")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Friday Weekend Digest Alert
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onPreviewWeekendDigest)
                            .padding(end = 10.dp)
                    ) {
                        Text("Weekend Digest (Fri 5 PM)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Top dining, cinema & expiring deals • Tap to preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SleekSwitch(
                        checked = settings.weekendDigestEnabled,
                        onCheckedChange = onWeekendDigestToggle,
                        modifier = Modifier.testTag("weekend_digest_switch")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Dwell Time
                EditorialSettingRow(
                    icon = Icons.Filled.Timer,
                    title = "Dwell Time",
                    value = "${settings.dwellMinutes} min",
                    testTag = "dwell_${settings.dwellMinutes}_chip",
                    onClick = {
                        val nextIdx = (dwellOptions.indexOf(settings.dwellMinutes) + 1) % dwellOptions.size
                        onDwellMinutesChange(dwellOptions[nextIdx])
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Appearance
                EditorialSettingRow(
                    icon = Icons.Filled.DarkMode,
                    title = "Appearance",
                    value = settings.themeMode.label,
                    testTag = "theme_mode_cycle",
                    onClick = {
                        val next = AppThemeMode.entries[(settings.themeMode.ordinal + 1) % AppThemeMode.entries.size]
                        onThemeModeChange(next)
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Alert Categories
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Alert Categories",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MerchantCategory.entries.forEach { category ->
                            val enabled = category.displayName in settings.enabledCategories
                            SleekPill(
                                text = category.displayName,
                                selected = enabled,
                                onClick = { onToggleCategory(category.displayName) },
                                modifier = Modifier.testTag("alert_cat_${category.name.lowercase()}")
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Edit CDN URL
                EditorialSettingRow(
                    icon = Icons.Filled.CloudSync,
                    title = "Deals CDN Manifest",
                    value = "v${settings.versionForCountry(settings.activeCountry.code)} • Edit",
                    testTag = "edit_cdn_url_button",
                    onClick = { showCdnDialog = true }
                )
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Check New Offers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCheckNewOffers)
                        .padding(vertical = 13.dp)
                        .testTag("check_new_offers_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Check New Offers (Test Notification)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                // Simulate Checkout Arrival
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSendTestNotification)
                            .testTag("test_notification_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Simulate Checkout Arrival", style = MaterialTheme.typography.titleSmall)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val primarySimBrand = if (settings.activeCountry == AppCountry.UAE) "dubai_mall" else "kfc"
                        val primarySimLabel = if (settings.activeCountry == AppCountry.UAE) "Dubai Mall" else "KFC Arrival"
                        SleekPill(
                            text = primarySimLabel,
                            selected = false,
                            onClick = { onSimulateBrand(primarySimBrand) },
                            modifier = Modifier.testTag("simulate_kfc_button")
                        )
                        if (settings.activeCountry == AppCountry.PAKISTAN) {
                            SleekPill(
                                text = "Cheezious",
                                selected = false,
                                onClick = { onSimulateBrand("cheezious") },
                                modifier = Modifier.testTag("simulate_cheezious_button")
                            )
                            SleekPill(
                                text = "Mall / Al-Fatah",
                                selected = false,
                                onClick = { onSimulateBrand("alfatah") },
                                modifier = Modifier.testTag("simulate_mall_button")
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Row(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onSyncGeofences)
                            .padding(vertical = 13.dp)
                            .testTag("sync_geofences_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Spots", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onClearCooldowns)
                            .padding(vertical = 13.dp)
                            .testTag("reset_cooldowns_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Cooldown", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Savings History
                if (uiState.savingsHistory.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                    )
                    uiState.savingsHistory.forEachIndexed { idx, record ->
                        val dateLabel = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
                            .format(Date(record.timestamp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .testTag("savings_history_item_${record.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(record.category),
                                contentDescription = record.category,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${record.merchantName} • ${record.cardSummary}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "$dateLabel • PKR ${DealNotificationHelper.formatPkr(record.billAmountPkr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${DealNotificationHelper.formatPkr(record.savedAmountPkr)}",
                                style = NumericBadgeStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { onDeleteSavingsRecord(record.id) },
                                modifier = Modifier.testTag("delete_history_${record.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete history item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < uiState.savingsHistory.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
            }
        }
    }

    if (showCityPickerDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCityPickerDialog = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Select City or Live GPS", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Only shows deals valid in your active city (plus nationwide deals).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    onClick = {
                        if (!uiState.hasAnyLocation) {
                            onRequestForegroundLocation()
                        } else {
                            onEnableLiveGpsCity()
                        }
                        showCityPickerDialog = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_picker_live_gps"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (settings.useLiveGpsCity && uiState.hasAnyLocation) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Use Live GPS Location", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (uiState.hasAnyLocation) "Detected: ${uiState.effectiveLocationLabel}" else "Tap to enable GPS",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (settings.useLiveGpsCity && uiState.hasAnyLocation) {
                            Text("Active", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                HorizontalDivider(color = bachatColors.cardBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pakistanCities.forEach { city ->
                        val selected = !settings.useLiveGpsCity && settings.selectedCity.equals(city, ignoreCase = true)
                        SleekPill(
                            text = city,
                            selected = selected,
                            onClick = {
                                onCityChange(city)
                                showCityPickerDialog = false
                            },
                            modifier = Modifier.testTag("city_option_${city.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }
    }

    if (showLogTripSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var merchantInput by remember { mutableStateOf("") }
        var amountInput by remember { mutableStateOf("") }
        var selectedCurrency by remember { mutableStateOf(settings.activeCountry.currencyCode.let { if (it == "PKR") "AED" else it }) }
        var tripLabelInput by remember { mutableStateOf(settings.activeCountry.displayName) }
        var selectedCard by remember { mutableStateOf(uiState.walletCards.firstOrNull { it.isEnabled }) }
        val tripCurrencies = listOf("AED", "SAR", "GBP", "USD", "SGD", "MYR", "TRY")

        ModalBottomSheet(
            onDismissRequest = { showLogTripSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Log Trip Expense", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = merchantInput,
                    onValueChange = { merchantInput = it.take(36) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Merchant / Place (e.g. Dubai Mall)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw -> amountInput = raw.filter { it.isDigit() || it == '.' }.take(8) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Amount ($selectedCurrency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = tripLabelInput,
                        onValueChange = { tripLabelInput = it.take(24) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Trip Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tripCurrencies.forEach { curr ->
                        SleekPill(
                            text = curr,
                            selected = selectedCurrency == curr,
                            onClick = { selectedCurrency = curr }
                        )
                    }
                }
                if (uiState.walletCards.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.walletCards.forEach { card ->
                            SleekPill(
                                text = "${card.bank} (${card.fxMarkupPercent}% FX)",
                                selected = selectedCard?.id == card.id,
                                onClick = { selectedCard = card }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showLogTripSheet = false }) { Text("Cancel") }
                    SapphireGradientButton(
                        text = "Save Expense",
                        onClick = {
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            if (merchantInput.isNotBlank() && amt > 0.0) {
                                onLogTripExpense(
                                    merchantInput,
                                    "Travel",
                                    amt,
                                    selectedCurrency,
                                    tripLabelInput,
                                    selectedCard
                                )
                                showLogTripSheet = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_log_trip_button")
                    )
                }
            }
        }
    }

    if (showCdnDialog) {
        var urlText by remember { mutableStateOf(settings.cdnBaseUrl) }
        AlertDialog(
            onDismissRequest = { showCdnDialog = false },
            title = { Text("GitHub / Cloudflare CDN URL") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Base URL ending with /data/") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateCdnBaseUrl(urlText)
                        showCdnDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCdnDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditorialSettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingValue: String,
    highlightTrailing: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlightTrailing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = trailingValue,
            style = MaterialTheme.typography.labelLarge,
            color = if (highlightTrailing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditorialSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Change $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
