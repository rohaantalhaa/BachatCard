package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.domain.model.AppCountry
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryTravelSheet(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSelectHomeCountry: (String) -> Unit,
    onToggleTravelMode: (Boolean) -> Unit,
    onSelectTravelCountry: (String) -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onSimulateGpsArrival: (String) -> Unit,
    onUpdateFxRate: (currencyCode: String, rateToPkr: Double) -> Unit,
    onResetFxRates: () -> Unit,
    isSyncingFx: Boolean = false,
    onSyncLiveFxRates: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bachatColors = LocalBachatColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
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
                Column {
                    Text("Country & Travel Mode", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Dual-currency deals & offline FX comparison",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            }

            // Travel Mode Toggle Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = bachatColors.cardElevated
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FlightTakeoff,
                                contentDescription = null,
                                tint = bachatColors.savingsAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Travel Mode", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (settings.travelModeEnabled) {
                                        "Active in ${settings.activeCountry.displayName} (${settings.activeCountry.currencyCode})"
                                    } else {
                                        "Using home country (${settings.homeCountry.displayName})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SleekSwitch(
                            checked = settings.travelModeEnabled,
                            onCheckedChange = onToggleTravelMode,
                            modifier = Modifier.testTag("travel_mode_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Auto-Detect Country", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Prompt currency switch on GPS arrival",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        SleekSwitch(
                            checked = settings.autoDetectLocation,
                            onCheckedChange = onToggleAutoDetect,
                            modifier = Modifier.testTag("auto_detect_country_switch")
                        )
                    }
                }
            }

            // Home Country Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Home Country (Primary Wallet)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppCountry.entries.forEach { country ->
                        val selected = settings.homeCountryCode.equals(country.code, ignoreCase = true)
                        SleekPill(
                            text = country.labelWithCurrency,
                            selected = selected,
                            onClick = { onSelectHomeCountry(country.code) },
                            modifier = Modifier.testTag("home_country_${country.code.lowercase()}"),
                            selectedBg = bachatColors.savingsAccent,
                            selectedFg = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Current Location / Destination Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Current Location",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppCountry.entries.forEach { country ->
                        val selected = settings.activeCountry.code == country.code
                        SleekPill(
                            text = country.labelWithCurrency,
                            selected = selected,
                            onClick = { onSelectTravelCountry(country.code) },
                            modifier = Modifier.testTag("travel_country_${country.code.lowercase()}"),
                            selectedBg = MaterialTheme.colorScheme.primary,
                            selectedFg = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Simulated GPS Auto-Detect Arrival Test
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Test GPS Country Detection",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        AppCountry.UAE to "Simulate Dubai",
                        AppCountry.UK to "Simulate London",
                        AppCountry.SAUDI_ARABIA to "Simulate Riyadh",
                        AppCountry.SINGAPORE to "Simulate Singapore"
                    ).forEach { (country, label) ->
                        SleekPill(
                            text = label,
                            selected = false,
                            onClick = {
                                onSimulateGpsArrival(country.code)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("simulate_gps_${country.code.lowercase()}")
                        )
                    }
                }
            }

            // Offline Editable Cached FX Rates
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(14.dp),
                color = bachatColors.cardElevated
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FX Rates (to PKR)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${settings.lastFxSyncStatus} • ${settings.withholdingTaxPercent}% WHT",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isSyncingFx, onClick = onSyncLiveFxRates)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("refresh_live_fx_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Fetch live rates",
                                    tint = bachatColors.savingsAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isSyncingFx) "Syncing…" else "Live",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = bachatColors.savingsAccent
                                )
                            }
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onResetFxRates)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    AppCountry.entries.filter { it.currencyCode != "PKR" }.forEach { country ->
                        val currentRate = settings.rateToPkr(country.currencyCode)
                        var rateInput by remember(currentRate) { mutableStateOf(currentRate.toString()) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${country.flagEmoji} 1 ${country.currencyCode}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "PKR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    BasicTextField(
                                        value = rateInput,
                                        onValueChange = { raw ->
                                            val clean = raw.filter { it.isDigit() || it == '.' }.take(6)
                                            rateInput = clean
                                            clean.toDoubleOrNull()?.let { parsed ->
                                                if (parsed > 0.0) onUpdateFxRate(country.currencyCode, parsed)
                                            }
                                        },
                                        textStyle = NumericBadgeStyle.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        cursorBrush = SolidColor(bachatColors.savingsAccent)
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
