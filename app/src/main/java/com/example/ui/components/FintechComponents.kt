package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppCountry
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle

fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "dining" -> Icons.Filled.Restaurant
    "grocery" -> Icons.Filled.ShoppingCart
    "fuel" -> Icons.Filled.DirectionsCar
    "cinema" -> Icons.Filled.Movie
    "health" -> Icons.Filled.LocalHospital
    "online", "streaming", "tech", "shopping" -> Icons.Filled.Language
    "travel", "transport" -> Icons.Filled.Flight
    else -> Icons.Filled.LocationOn
}

/**
 * Editorial Top Bar matching reference Screens 2-4:
 * [Disca Avatar] --- [Ink-Black Capsule Title] --- [Country/Travel + Theme Icon]
 */
@Composable
fun EditorialTopBar(
    capsuleTitle: String,
    activeCountry: AppCountry,
    travelModeEnabled: Boolean,
    isDarkTheme: Boolean,
    onAvatarClick: () -> Unit,
    onCapsuleClick: () -> Unit,
    onCountryClick: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Crisp circular Disca avatar
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                .clickable(onClick = onAvatarClick)
                .testTag("disca_avatar_button"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_disca_bot),
                contentDescription = "Meet Disca",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }

        // Center: Sharp ink-black capsule title
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(28.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(bachatColors.inkCapsuleBg)
                .clickable(onClick = onCapsuleClick)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = capsuleTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                ),
                color = bachatColors.inkCapsuleFg,
                maxLines = 1
            )
        }

        // Right: Sleek Country/Travel Pill + Theme Toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CountryTravelPill(
                activeCountry = activeCountry,
                travelModeEnabled = travelModeEnabled,
                onClick = onCountryClick
            )
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("quick_theme_toggle")
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = "Toggle theme",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

/**
 * Compact segmented progress bar matching Screen 2 ("This week" 7-cell bar).
 */
@Composable
fun EditorialSegmentedBar(
    label: String,
    filledSegments: Int,
    totalSegments: Int = 7,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.onBackground
    val borderColor = MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(74.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .border(0.8.dp, activeColor.copy(alpha = 0.55f), RoundedCornerShape(999.dp)),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            for (i in 0 until totalSegments) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(
                            if (i < filledSegments) activeColor
                            else borderColor.copy(alpha = 0.25f)
                        )
                )
            }
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Clean Dual-Line Chart matching Screen 3 ("Statistics" thin monochrome lines).
 */
@Composable
fun EditorialLineChart(
    currentValues: List<Float>,
    previousValues: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    val primaryLineColor = MaterialTheme.colorScheme.onBackground
    val secondaryLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, gridColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                val count = maxOf(currentValues.size, previousValues.size).coerceAtLeast(2)
                val maxVal = (currentValues + previousValues).maxOrNull()?.coerceAtLeast(1f) ?: 1f
                val stepX = size.width / (count - 1).toFloat()

                // Baseline & mid grid lines
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, size.height - 1.dp.toPx()),
                    end = Offset(size.width, size.height - 1.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx()
                )

                fun buildPath(values: List<Float>): Path {
                    val path = Path()
                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val normY = (v / maxVal).coerceIn(0f, 1f)
                        val y = size.height - (normY * (size.height - 12.dp.toPx())) - 4.dp.toPx()
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    return path
                }

                if (previousValues.size >= 2) {
                    drawPath(
                        path = buildPath(previousValues),
                        color = secondaryLineColor,
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                if (currentValues.size >= 2) {
                    drawPath(
                        path = buildPath(currentValues),
                        color = primaryLineColor,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Crisp Circular Progress Ring matching Screen 3 ("6/7", "5/7", "3/7").
 */
@Composable
fun EditorialGoalRing(
    title: String,
    valueText: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.onBackground
    val trackColor = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier.size(62.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 3.2.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth)
                )
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction.coerceIn(0.05f, 1f),
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Sleek compact pill selector (~28dp visual height, 48dp accessible touch target).
 */
@Composable
fun SleekPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = MaterialTheme.colorScheme.onBackground,
    selectedFg: Color = MaterialTheme.colorScheme.background
) {
    val bg = if (selected) selectedBg else MaterialTheme.colorScheme.surface
    val fg = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) selectedBg else MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(28.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(width = 0.8.dp, color = borderColor, shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Compact Country / Travel Mode Pill (e.g. 🇵🇰 PK or ✈️ AE).
 */
@Composable
fun CountryTravelPill(
    activeCountry: AppCountry,
    travelModeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val bg = if (travelModeEnabled) bachatColors.inkCapsuleBg else MaterialTheme.colorScheme.surface
    val border = if (travelModeEnabled) bachatColors.inkCapsuleBg else MaterialTheme.colorScheme.outline
    val fg = if (travelModeEnabled) bachatColors.inkCapsuleFg else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(28.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(width = 0.8.dp, color = border, shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp)
            .testTag("country_travel_pill"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = if (travelModeEnabled) "✈️ ${activeCountry.code}" else activeCountry.pillLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Switch country or travel mode",
                tint = fg.copy(alpha = 0.8f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

/**
 * Compact Apple-style scaled Switch inside a safe touch area.
 */
@Composable
fun SleekSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.scale(0.76f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = bachatColors.savingsAccent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = MaterialTheme.colorScheme.outline
        )
    )
}

/**
 * Sharp compact virtual card pass (~128dp height).
 */
@Composable
fun WalletCardPass(
    card: WalletCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bankInfo = PakistaniBank.fromName(card.bank)
    val contentAlpha = if (card.isEnabled) 1f else 0.52f
    val gradient = if (card.isEnabled) {
        Brush.linearGradient(
            colors = listOf(bankInfo.primaryColor, bankInfo.secondaryColor),
            start = Offset(0f, 0f),
            end = Offset(820f, 520f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
    val ink = if (card.isEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp)
            .testTag("wallet_card_${card.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (card.isEnabled) 0.14f else 0.04f)),
        shadowElevation = if (card.isEnabled) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .alpha(contentAlpha)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.width * 0.34f,
                    center = Offset(size.width * 0.92f, size.height * 0.16f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.bank,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.nickname.isNotBlank()) {
                            Text(
                                text = card.nickname,
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (card.fxMarkupPercent <= 0.0) "0% FX" else "${card.fxMarkupPercent}% FX",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ink
                            )
                        }
                        if (!card.isEnabled) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Paused",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Contactless,
                            contentDescription = "Contactless card",
                            tint = ink.copy(alpha = 0.78f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        EmvChipMinimal(tint = if (card.isEnabled) bankInfo.accentColor else ink)
                        Column {
                            Text(
                                text = card.tier,
                                style = MaterialTheme.typography.labelLarge,
                                color = ink
                            )
                            Text(
                                text = buildString {
                                    append(card.type)
                                    if (card.loungeAccess.isNotBlank()) append(" • Lounge")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.74f)
                            )
                        }
                    }

                    Text(
                        text = card.network.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = ink.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

/**
 * Compact 56dp horizontal card banner for Radar verdict pass.
 */
@Composable
fun WalletCardCompactTile(
    card: WalletCard,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bankInfo = PakistaniBank.fromName(card.bank)
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(bankInfo.primaryColor, bankInfo.secondaryColor)
                    )
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f)
            ) {
                EmvChipMinimal(tint = bankInfo.accentColor)
                Column {
                    Text(
                        text = card.shortTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${card.network} • ${card.type} • ${card.fxMarkupPercent}% FX",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = NumericBadgeStyle,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Floating Rounded Tile Bottom Navigation matching reference Screens 2, 3, 4.
 */
@Composable
fun EditorialBottomNav(
    items: List<EditorialNavTab>,
    selectedRoute: String?,
    onSelectTab: (EditorialNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { tab ->
                val selected = selectedRoute == tab.route
                val tileBg = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                val border = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline
                val contentTint = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tileBg)
                        .border(
                            width = if (selected) 1.2.dp else 0.7.dp,
                            color = border,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = contentTint,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.5.sp
                            ),
                            color = contentTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

data class EditorialNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun EmvChipMinimal(tint: Color) {
    Canvas(modifier = Modifier.size(width = 26.dp, height = 18.dp)) {
        val stroke = Stroke(width = 1.1.dp.toPx())
        drawRoundRect(
            color = tint.copy(alpha = 0.25f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            size = size
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            size = size,
            style = stroke
        )
        drawLine(
            color = tint.copy(alpha = 0.7f),
            start = Offset(size.width * 0.36f, 0f),
            end = Offset(size.width * 0.36f, size.height),
            strokeWidth = 0.85.dp.toPx()
        )
        drawLine(
            color = tint.copy(alpha = 0.7f),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = 0.85.dp.toPx()
        )
    }
}
