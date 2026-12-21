package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserSettings
import com.example.domain.engine.BankSmsParser
import com.example.domain.engine.SpreadVerdict
import com.example.domain.engine.StatementCheckerEngine
import com.example.domain.model.WalletCard
import com.example.geofence.DealNotificationHelper
import com.example.ui.theme.EditorialSerifHeroStyle
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import kotlin.math.abs
import kotlin.math.roundToInt

private val statementCurrencies = listOf("USD", "AED", "GBP", "SAR", "EUR")
private val whtQuickOptions = listOf(0.0 to "0%", 5.0 to "5% Filer", 10.0 to "10% Non-Filer")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsSpendHelperSheet(
    walletCards: List<WalletCard>,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onLogParsed: (merchantName: String, amountPkr: Int, savedPkr: Int, discountPercent: Int, card: WalletCard?) -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var smsText by remember { mutableStateOf("") }
    var discountPercentText by remember { mutableStateOf("0") }
    var selectedCardId by remember { mutableStateOf<Long?>(null) }

    val parsed = remember(smsText, walletCards) {
        BankSmsParser.parse(smsText, walletCards)
    }

    val effectiveCard = remember(parsed, selectedCardId, walletCards) {
        walletCards.firstOrNull { it.id == selectedCardId }
            ?: parsed?.matchedCard
            ?: walletCards.firstOrNull { it.isEnabled }
    }

    val amountPkr = remember(parsed, settings) {
        if (parsed == null) 0
        else if (parsed.currencyCode.equals("PKR", true)) parsed.amountInt
        else (parsed.amount * settings.rateToPkr(parsed.currencyCode)).roundToInt()
    }
    val discountPct = discountPercentText.toIntOrNull()?.coerceIn(0, 80) ?: 0
    val estimatedSaving = if (discountPct > 0) (amountPkr * discountPct) / 100 else 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMS Spend Helper",
                        style = EditorialSerifHeroStyle.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Paste a bank SMS — no SMS permissions used",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Paste",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .pressScaleClickable(scaleDown = 0.94f) {
                            clipboard.getText()?.text?.let { smsText = it }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("sms_paste_button")
                )
            }

            OutlinedTextField(
                value = smsText,
                onValueChange = { smsText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sms_input_field"),
                label = { Text("Transaction SMS") },
                placeholder = { Text("e.g. PKR 3,500 spent at KFC using your Meezan Card...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(10.dp)
            )

            if (parsed != null) {
                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ParsedInfoRow("Merchant", parsed.merchantName)
                    ParsedInfoRow(
                        "Detected Amount",
                        "${parsed.currencyCode} ${DealNotificationHelper.formatPkr(parsed.amountInt)}" +
                            if (!parsed.currencyCode.equals("PKR", true)) " (≈ PKR ${DealNotificationHelper.formatPkr(amountPkr)})" else ""
                    )
                    ParsedInfoRow(
                        "Matched Card",
                        effectiveCard?.shortTitle ?: parsed.detectedBank ?: "Select below"
                    )
                }

                if (walletCards.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        walletCards.forEach { card ->
                            SleekPill(
                                text = card.shortTitle,
                                selected = card.id == effectiveCard?.id,
                                onClick = { selectedCardId = card.id }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = discountPercentText,
                        onValueChange = { raw -> discountPercentText = raw.filter { it.isDigit() }.take(2) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Discount % (if any)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "EST. SAVING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "PKR ${DealNotificationHelper.formatPkr(estimatedSaving)}",
                            style = NumericBadgeStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                SapphireGradientButton(
                    text = if (parsed != null) "Log Spend & Save" else "Paste SMS First",
                    onClick = {
                        if (parsed != null) {
                            onLogParsed(
                                parsed.merchantName,
                                amountPkr,
                                estimatedSaving,
                                discountPct,
                                effectiveCard
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sms_log_spend_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementCheckerSheet(
    walletCards: List<WalletCard>,
    settings: UserSettings,
    onDismiss: () -> Unit
) {
    val bachatColors = LocalBachatColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCurrency by remember { mutableStateOf("USD") }
    var foreignAmountText by remember { mutableStateOf("100") }
    var actualChargedText by remember { mutableStateOf("") }
    var selectedCardId by remember { mutableStateOf(walletCards.firstOrNull { it.isEnabled }?.id) }
    var fxMarkupText by remember {
        mutableStateOf((walletCards.firstOrNull { it.isEnabled }?.fxMarkupPercent ?: 1.5).toString())
    }
    var whtPercent by remember { mutableStateOf(settings.withholdingTaxPercent) }

    val baseRate = settings.rateToPkr(selectedCurrency)
    val foreignAmount = foreignAmountText.toDoubleOrNull() ?: 0.0
    val actualCharged = actualChargedText.toIntOrNull() ?: 0
    val fxMarkup = fxMarkupText.toDoubleOrNull() ?: 0.0

    val result = remember(foreignAmount, selectedCurrency, baseRate, fxMarkup, whtPercent, actualCharged) {
        StatementCheckerEngine.check(
            foreignAmount = foreignAmount,
            currencyCode = selectedCurrency,
            baseRateToPkr = baseRate,
            cardFxMarkupPercent = fxMarkup,
            whtPercent = whtPercent,
            actualChargedPkr = actualCharged
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Statement / FX Checker",
                    style = EditorialSerifHeroStyle.copy(
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Spot hidden bank spreads by comparing what was charged",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statementCurrencies.forEach { curr ->
                    SleekPill(
                        text = curr,
                        selected = selectedCurrency == curr,
                        onClick = { selectedCurrency = curr }
                    )
                }
            }

            if (walletCards.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    walletCards.forEach { card ->
                        SleekPill(
                            text = "${card.bank} (${card.fxMarkupPercent}%)",
                            selected = card.id == selectedCardId,
                            onClick = {
                                selectedCardId = card.id
                                fxMarkupText = card.fxMarkupPercent.toString()
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = foreignAmountText,
                    onValueChange = { raw -> foreignAmountText = raw.filter { it.isDigit() || it == '.' }.take(8) },
                    modifier = Modifier.weight(1f),
                    label = { Text("$selectedCurrency Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedTextField(
                    value = fxMarkupText,
                    onValueChange = { raw -> fxMarkupText = raw.filter { it.isDigit() || it == '.' }.take(5) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Card FX %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
            }

            OutlinedTextField(
                value = actualChargedText,
                onValueChange = { raw -> actualChargedText = raw.filter { it.isDigit() }.take(9) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("statement_actual_charged_input"),
                label = { Text("Actual Charged on Statement (PKR)") },
                placeholder = { Text("e.g. ${((foreignAmount * baseRate) * 1.07).roundToInt()}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                whtQuickOptions.forEach { (pct, label) ->
                    SleekPill(
                        text = label,
                        selected = abs(whtPercent - pct) < 0.01,
                        onClick = { whtPercent = pct }
                    )
                }
            }

            if (result != null) {
                val verdictColor = when (result.verdict) {
                    SpreadVerdict.FAIR -> Color(0xFF047857)
                    SpreadVerdict.SLIGHT -> Color(0xFFB45309)
                    SpreadVerdict.HIGH -> Color(0xFFB91C1C)
                }

                HorizontalDivider(thickness = 1.dp, color = bachatColors.cardBorder)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(verdictColor.copy(alpha = 0.09f))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = result.verdict.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = verdictColor
                        )
                        val sign = if (result.differencePkr >= 0) "+" else "−"
                        Text(
                            text = "$sign PKR ${DealNotificationHelper.formatPkr(abs(result.differencePkr))} vs expected (${String.format("%.1f", result.hiddenSpreadPercent)}% spread)",
                            style = NumericBadgeStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = verdictColor
                        )
                    }
                }

                ParsedInfoRow("Base Rate ($selectedCurrency 1)", "PKR ${String.format("%.1f", result.baseRateToPkr)}")
                ParsedInfoRow("Your Effective Rate", "PKR ${String.format("%.1f", result.effectiveRatePerUnit)}")
                ParsedInfoRow("Expected Base", "PKR ${DealNotificationHelper.formatPkr(result.expectedBasePkr)}")
                ParsedInfoRow("Expected FX Fee + WHT", "PKR ${DealNotificationHelper.formatPkr(result.expectedFxFeePkr + result.expectedWhtPkr)}")
                ParsedInfoRow("Expected Total", "PKR ${DealNotificationHelper.formatPkr(result.expectedTotalPkr)}")
                ParsedInfoRow("Statement Charged", "PKR ${DealNotificationHelper.formatPkr(result.actualChargedPkr)}")
            }

            Spacer(Modifier.height(10.dp))
            SapphireGradientButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier.padding(bottom = 18.dp)
            )
        }
    }
}

@Composable
private fun ParsedInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = NumericBadgeStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
