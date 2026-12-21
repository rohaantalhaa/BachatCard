package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppCountry
import com.example.domain.model.PakistaniBank
import com.example.domain.model.WalletCard
import com.example.ui.theme.CatCinema
import com.example.ui.theme.CatDining
import com.example.ui.theme.CatFuel
import com.example.ui.theme.CatGrocery
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatOnline
import com.example.ui.theme.CatTravel
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.LocalBachatColors
import com.example.ui.theme.NumericBadgeStyle
import com.example.ui.theme.TelemetryLabelStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Minimal, tactile press animation with subtle spring scale, soft alpha dip,
 * Material ripple, and light haptic tap feedback.
 */
fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.968f,
    enableHaptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "press_alpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            onClick = {
                if (enableHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

fun categoryIcon(category: String): ImageVector = when (category.lowercase()) {
    "dining" -> Icons.Filled.Restaurant
    "grocery" -> Icons.Filled.ShoppingCart
    "fuel" -> Icons.Filled.DirectionsCar
    "cinema" -> Icons.Filled.Movie
    "health" -> Icons.Filled.LocalHospital
    "online", "streaming", "tech", "shopping" -> Icons.Filled.Language
    "travel", "transport" -> Icons.Filled.Flight
    "coffee", "cafe" -> Icons.Filled.LocalCafe
    else -> Icons.Filled.LocationOn
}

fun categoryColor(category: String): Color = when (category.lowercase()) {
    "dining" -> CatDining
    "grocery" -> CatGrocery
    "fuel" -> CatFuel
    "cinema" -> CatCinema
    "health" -> CatHealth
    "online", "streaming", "tech", "shopping" -> CatOnline
    "travel", "transport" -> CatTravel
    else -> CobaltPrimary
}

/**
 * Minimalist line-art Disca bot icon with subtle emerald status indicator.
 */
@Composable
fun DiscaLineArtIcon(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    inkColor: Color = MaterialTheme.colorScheme.onBackground,
    statusDotColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = 1.65.dp.toPx()
        val w = this.size.width
        val h = this.size.height

        // Antenna stem & tip
        drawLine(
            color = inkColor,
            start = Offset(w * 0.5f, h * 0.24f),
            end = Offset(w * 0.5f, h * 0.11f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = inkColor,
            radius = 1.7.dp.toPx(),
            center = Offset(w * 0.5f, h * 0.09f)
        )

        // Side ear nubs
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(w * 0.05f, h * 0.44f),
            size = Size(w * 0.11f, h * 0.22f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(w * 0.84f, h * 0.44f),
            size = Size(w * 0.11f, h * 0.22f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Rounded head outline
        drawRoundRect(
            color = inkColor,
            topLeft = Offset(w * 0.16f, h * 0.24f),
            size = Size(w * 0.68f, h * 0.58f),
            cornerRadius = CornerRadius(6.5.dp.toPx(), 6.5.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Eyes
        drawCircle(
            color = inkColor,
            radius = 1.6.dp.toPx(),
            center = Offset(w * 0.38f, h * 0.49f)
        )
        drawCircle(
            color = inkColor,
            radius = 1.6.dp.toPx(),
            center = Offset(w * 0.62f, h * 0.49f)
        )

        // Friendly smile
        drawArc(
            color = inkColor,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.36f, h * 0.54f),
            size = Size(w * 0.28f, h * 0.17f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Active emerald status dot on bottom-right corner
        drawCircle(
            color = Color.White,
            radius = 4.2.dp.toPx(),
            center = Offset(w * 0.82f, h * 0.80f)
        )
        drawCircle(
            color = statusDotColor,
            radius = 2.9.dp.toPx(),
            center = Offset(w * 0.82f, h * 0.80f)
        )
    }
}

/**
 * Ultra-Clean Editorial Top Bar (No large title banner):
 * Left = Line-art Disca mascot, Center = Country • Currency Pill, Right = Clean Bell Icon.
 */
@Composable
fun EditorialTopBar(
    capsuleTitle: String,
    locationLabel: String,
    isLiveGps: Boolean,
    activeCountry: AppCountry,
    travelModeEnabled: Boolean,
    hasUnreadOffers: Boolean,
    onAvatarClick: () -> Unit,
    onCapsuleClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val shadowTint = Color(0xFF0B3B2E)
    val ceramicBg = if (isLight) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.surfaceVariant
    val ceramicBorder = if (isLight) Color(0xFFE0DDD4) else bachatColors.cardBorder

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .pressScaleClickable(scaleDown = 0.90f, onClick = onAvatarClick)
                .testTag("disca_avatar_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = if (isLight) 6.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = shadowTint.copy(alpha = 0.12f),
                        spotColor = shadowTint.copy(alpha = 0.18f)
                    ),
                shape = CircleShape,
                color = ceramicBg,
                border = BorderStroke(1.dp, ceramicBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DiscaLineArtIcon(
                        size = 24.dp,
                        inkColor = MaterialTheme.colorScheme.onBackground,
                        statusDotColor = if (isLiveGps) bachatColors.savingsAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = 8.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .pressScaleClickable(scaleDown = 0.95f, onClick = onCapsuleClick)
                .testTag("country_travel_pill"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.shadow(
                    elevation = if (isLight) 7.dp else 0.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = shadowTint.copy(alpha = 0.12f),
                    spotColor = shadowTint.copy(alpha = 0.18f)
                ),
                shape = RoundedCornerShape(50),
                color = ceramicBg,
                border = BorderStroke(1.dp, ceramicBorder),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val displayCity = locationLabel
                        .substringBefore(",")
                        .substringBefore("•")
                        .trim()
                        .ifBlank { activeCountry.sampleCity }
                    Text(
                        text = if (travelModeEnabled) {
                            "✈ $displayCity ${activeCountry.flagEmoji} - ${activeCountry.currencyCode}"
                        } else {
                            "$displayCity ${activeCountry.flagEmoji} - ${activeCountry.currencyCode}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Switch country or travel mode",
                        tint = if (isLight) Color(0xFF4B5563) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .pressScaleClickable(scaleDown = 0.90f, onClick = onNotificationsClick)
                .testTag("top_notifications_button"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(
                        elevation = if (isLight) 6.dp else 0.dp,
                        shape = CircleShape,
                        ambientColor = shadowTint.copy(alpha = 0.12f),
                        spotColor = shadowTint.copy(alpha = 0.18f)
                    ),
                shape = CircleShape,
                color = ceramicBg,
                border = BorderStroke(1.dp, ceramicBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications and alerts",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                    if (hasUnreadOffers) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 8.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(bachatColors.savingsAccent)
                        )
                    }
                }
            }
        }
    }
}

private fun bankCardPalette(card: WalletCard): Triple<List<Color>, Color, Boolean> {
    val bankLower = card.bank.lowercase()
    val tierLower = card.tier.lowercase()
    val bankInfo = PakistaniBank.fromName(card.bank)
    return when {
        bankLower.contains("nayapay") -> Triple(
            listOf(Color(0xFFFF7A30), Color(0xFFEA4C16), Color(0xFF9A2A0A)),
            Color(0xFFFFE4D1),
            false
        )
        bankLower.contains("sadapay") -> Triple(
            listOf(Color(0xFF1F2937), Color(0xFF111827), Color(0xFF0A0F14)),
            Color(0xFF5EEAD4),
            true
        )
        bankLower.contains("meezan") -> Triple(
            listOf(Color(0xFF282E35), Color(0xFF14181D), Color(0xFF0B1F19)),
            Color(0xFF6EE7B7),
            true
        )
        bankLower.contains("hbl") -> Triple(
            listOf(Color(0xFF0B5E54), Color(0xFF063E38), Color(0xFF042623)),
            Color(0xFFA7F3D0),
            true
        )
        bankLower.contains("alfalah") -> Triple(
            listOf(Color(0xFF8B1E24), Color(0xFF4A1014), Color(0xFF1F090B)),
            Color(0xFFFCA5A5),
            true
        )
        bankLower.contains("ubl") -> Triple(
            listOf(Color(0xFF1B4B7A), Color(0xFF0F2D4D), Color(0xFF091B30)),
            Color(0xFFBAE6FD),
            true
        )
        bankLower.contains("standard") || bankLower.contains("scb") -> Triple(
            listOf(Color(0xFF0F4C5C), Color(0xFF0B2F3B), Color(0xFF071D26)),
            Color(0xFF99F6E4),
            true
        )
        tierLower.contains("platinum") || tierLower.contains("signature") ||
            tierLower.contains("world") || tierLower.contains("black") -> Triple(
            listOf(Color(0xFF2D333B), Color(0xFF1A1E24), Color(0xFF0D1117)),
            Color(0xFFE5C97B),
            true
        )
        else -> Triple(
            listOf(bankInfo.primaryColor, bankInfo.secondaryColor, bankInfo.secondaryColor.copy(alpha = 0.88f)),
            Color.White.copy(alpha = 0.90f),
            false
        )
    }
}

/**
 * Crisp horizontal mini visual card thumbnail used alongside hero verdict.
 */
@Composable
fun CardMiniThumbnail(
    card: WalletCard,
    modifier: Modifier = Modifier
) {
    val networkLower = card.network.lowercase()
    val (gradientColors, _, isDarkMetal) = bankCardPalette(card)

    Surface(
        modifier = modifier.size(width = 66.dp, height = 42.dp),
        shape = RoundedCornerShape(7.dp),
        shadowElevation = 3.dp,
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.30f)),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = gradientColors,
                        start = Offset(0f, 0f),
                        end = Offset(200f, 130f)
                    )
                )
        ) {
            // Metallic sheen + subtle guilloche security arc
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.20f, size.height * 0.14f),
                        radius = size.width * 0.68f
                    ),
                    center = Offset(size.width * 0.20f, size.height * 0.14f),
                    radius = size.width * 0.68f
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.92f,
                    center = Offset(size.width * 0.96f, size.height * 0.95f),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.13f),
                    start = Offset(size.width * 0.12f, size.height),
                    end = Offset(size.width * 0.72f, 0f),
                    strokeWidth = 8.dp.toPx()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.5.dp)
            ) {
                Text(
                    text = card.bank.split(" ").firstOrNull()?.take(8) ?: card.bank,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 6.8.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.15.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.35f),
                            offset = Offset(0f, 1f),
                            blurRadius = 2f
                        )
                    ),
                    color = Color.White.copy(alpha = 0.97f),
                    maxLines = 1
                )

                // Beveled EMV chip + tiny contactless indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(top = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Canvas(modifier = Modifier.size(width = 11.dp, height = 8.dp)) {
                        val chipColors = if (isDarkMetal) {
                            listOf(Color(0xFFF3D999), Color(0xFFBFA054), Color(0xFFE7CA83))
                        } else {
                            listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFFE5E7EB))
                        }
                        drawRoundRect(
                            brush = Brush.linearGradient(chipColors),
                            cornerRadius = CornerRadius(1.6.dp.toPx(), 1.6.dp.toPx()),
                            size = size
                        )
                        drawLine(
                            color = Color(0xFF374151).copy(alpha = 0.55f),
                            start = Offset(size.width * 0.36f, 0f),
                            end = Offset(size.width * 0.36f, size.height),
                            strokeWidth = 0.5.dp.toPx()
                        )
                        drawLine(
                            color = Color(0xFF374151).copy(alpha = 0.55f),
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Contactless,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(7.5.dp)
                    )
                }

                if (networkLower.contains("master")) {
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(width = 18.dp, height = 11.dp)
                    ) {
                        val r = size.height * 0.45f
                        drawCircle(
                            color = Color(0xFFEB001B),
                            radius = r,
                            center = Offset(size.width * 0.34f, size.height * 0.5f)
                        )
                        drawCircle(
                            color = Color(0xFFF79E1B).copy(alpha = 0.90f),
                            radius = r,
                            center = Offset(size.width * 0.66f, size.height * 0.5f)
                        )
                    }
                } else {
                    Text(
                        text = card.network.take(4).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.4.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.3.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.35f),
                                offset = Offset(0f, 1f),
                                blurRadius = 2f
                            )
                        ),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }
            }
        }
    }
}

/**
 * Authentic physical bank card copy for Wallet Deck:
 * brushed metal micro-lines, intersecting guilloche security curves,
 * specular inner rim highlight, beveled gold/silver EMV chip, contactless NFC icon,
 * subtly embossed masked digits, and crisp italic VISA / Mastercard branding.
 * Privacy-first: zero real card numbers or CVVs are stored.
 */
@Composable
fun RealisticWalletCardFace(
    card: WalletCard,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val networkLower = card.network.lowercase()
    val isNayaPay = card.bank.contains("nayapay", true)
    val isSadaPay = card.bank.contains("sadapay", true)
    val (palette, tierAccentRaw, isDarkMetal) = bankCardPalette(card)
    val bgBrush = if (!card.isEnabled) {
        Brush.linearGradient(listOf(Color(0xFF4B5563), Color(0xFF374151), Color(0xFF1F2937)))
    } else {
        Brush.linearGradient(
            colors = palette,
            start = Offset(0f, 0f),
            end = Offset(980f, 620f)
        )
    }

    val tierAccent = if (card.isEnabled) tierAccentRaw else Color.White.copy(alpha = 0.72f)
    val bankShortMonogram = remember(card.bank) {
        card.bank.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "BC" }
    }
    val embossShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.42f),
            offset = Offset(0f, 1.8f),
            blurRadius = 3f
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(212.dp)
            .testTag("wallet_card_${card.id}")
            .then(
                if (onClick != null) Modifier.pressScaleClickable(scaleDown = 0.975f, onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = if (card.isEnabled) 10.dp else 2.dp,
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = if (card.isEnabled) 0.26f else 0.10f)),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .alpha(if (card.isEnabled) 1f else 0.72f)
        ) {
            // Physical surface texture: brushed metal micro-lines, guilloche arcs, specular sweep
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Top-left key light sheen
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.06f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.14f, h * 0.06f),
                    radius = w * 0.72f
                )

                // Diagonal glossy light beam
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.09f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.18f, h),
                    end = Offset(w * 0.78f, 0f),
                    strokeWidth = w * 0.22f
                )

                // Fine brushed horizontal grain
                var y = 0f
                val step = 3.5.dp.toPx()
                while (y < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.025f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.5.dp.toPx()
                    )
                    y += step
                }

                // Authentic guilloche security contour rings on the right edge
                val arcCenter = Offset(w * 0.96f, h * 0.58f)
                for (i in 1..6) {
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 2 == 0) 0.075f else 0.045f),
                        radius = h * (0.28f + i * 0.12f),
                        center = arcCenter,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }

                // Signature iridescent/geometric wave accent for fintech cards
                if (isNayaPay) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFB067).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.18f),
                            radius = w * 0.52f
                        ),
                        center = Offset(w * 0.85f, h * 0.18f),
                        radius = w * 0.52f
                    )
                } else if (isSadaPay) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF14B8A6).copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(w * 0.82f, h * 0.22f),
                            radius = w * 0.45f
                        ),
                        center = Offset(w * 0.82f, h * 0.22f),
                        radius = w * 0.45f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFB7185).copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(w * 0.92f, h * 0.84f),
                            radius = w * 0.38f
                        ),
                        center = Offset(w * 0.92f, h * 0.84f),
                        radius = w * 0.38f
                    )
                }

                // Crisp top inner bevel rim line
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.05f),
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    start = Offset(18.dp.toPx(), 1.dp.toPx()),
                    end = Offset(w - 18.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Crisp Issuer Wordmark + Tier Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = RoundedCornerShape(9.dp),
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.32f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = bankShortMonogram,
                                    style = NumericBadgeStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.2.sp,
                                        shadow = embossShadow
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Column {
                            Text(
                                text = card.bank,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.25).sp,
                                    shadow = embossShadow
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = card.nickname.ifBlank { "${card.type} • ${card.network}" },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.3.sp
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = if (card.isEnabled) card.tier.uppercase() else "PAUSED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            shadow = embossShadow
                        ),
                        color = tierAccent
                    )
                }

                // Middle Row: Beveled Gold/Silver EMV Chip + Contactless NFC Waves
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(modifier = Modifier.size(width = 40.dp, height = 29.dp)) {
                        val corner = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx())
                        // Subtle recessed drop shadow behind physical chip
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.30f),
                            topLeft = Offset(0.5.dp.toPx(), 1.5.dp.toPx()),
                            size = size,
                            cornerRadius = corner
                        )
                        val chipGrad = if (isDarkMetal && card.isEnabled) {
                            listOf(
                                Color(0xFFF6DF9E),
                                Color(0xFFC9A44D),
                                Color(0xFFF0D488),
                                Color(0xFF9F7E34)
                            )
                        } else {
                            listOf(
                                Color(0xFFF9FAFB),
                                Color(0xFFCBD5E1),
                                Color(0xFFE2E8F0),
                                Color(0xFF94A3B8)
                            )
                        }
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = chipGrad,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            ),
                            cornerRadius = corner,
                            size = size
                        )
                        val grooveColor = if (isDarkMetal) Color(0xFF5C4716).copy(alpha = 0.55f) else Color(0xFF475569).copy(alpha = 0.50f)
                        drawRoundRect(
                            color = grooveColor,
                            cornerRadius = corner,
                            size = size,
                            style = Stroke(width = 0.85.dp.toPx())
                        )
                        // Authentic EMV contact pad geometry
                        drawLine(
                            color = grooveColor,
                            start = Offset(size.width * 0.33f, 0f),
                            end = Offset(size.width * 0.33f, size.height),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawLine(
                            color = grooveColor,
                            start = Offset(size.width * 0.67f, 0f),
                            end = Offset(size.width * 0.67f, size.height),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawLine(
                            color = grooveColor,
                            start = Offset(0f, size.height * 0.34f),
                            end = Offset(size.width * 0.33f, size.height * 0.34f),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawLine(
                            color = grooveColor,
                            start = Offset(0f, size.height * 0.66f),
                            end = Offset(size.width * 0.33f, size.height * 0.66f),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawLine(
                            color = grooveColor,
                            start = Offset(size.width * 0.67f, size.height * 0.34f),
                            end = Offset(size.width, size.height * 0.34f),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawLine(
                            color = grooveColor,
                            start = Offset(size.width * 0.67f, size.height * 0.66f),
                            end = Offset(size.width, size.height * 0.66f),
                            strokeWidth = 0.85.dp.toPx()
                        )
                        drawRoundRect(
                            color = grooveColor,
                            topLeft = Offset(size.width * 0.33f, size.height * 0.27f),
                            size = Size(size.width * 0.34f, size.height * 0.46f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.Contactless,
                        contentDescription = "Contactless tap to pay",
                        tint = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Embossed Masked Number Placeholder (Privacy-First: zero digits stored)
                Text(
                    text = "••••   ••••   ••••   ••••",
                    style = NumericBadgeStyle.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp,
                        shadow = embossShadow
                    ),
                    color = Color.White.copy(alpha = 0.92f)
                )

                // Bottom Row: Embossed Cardholder + Valid/Renewal Left, Authentic Network Logo Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "CARDHOLDER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = Color.White.copy(alpha = 0.62f)
                            )
                            Text(
                                text = "YOUR NAME",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.3.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = embossShadow
                                ),
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (card.renewalMonth.isNotBlank()) "RENEWS" else "VALID THRU",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = Color.White.copy(alpha = 0.62f)
                            )
                            Text(
                                text = if (card.renewalMonth.isNotBlank()) card.renewalMonth.uppercase().take(6) else "•• / ••",
                                style = NumericBadgeStyle.copy(
                                    fontSize = 11.5.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = embossShadow
                                ),
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }
                    }

                    if (networkLower.contains("master")) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Canvas(modifier = Modifier.size(width = 44.dp, height = 26.dp)) {
                                val r = size.height * 0.46f
                                drawCircle(
                                    color = Color(0xFFEB001B),
                                    radius = r,
                                    center = Offset(size.width * 0.34f, size.height * 0.5f)
                                )
                                drawCircle(
                                    color = Color(0xFFF79E1B).copy(alpha = 0.92f),
                                    radius = r,
                                    center = Offset(size.width * 0.66f, size.height * 0.5f)
                                )
                            }
                            Text(
                                text = "mastercard",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    letterSpacing = 0.2.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    } else {
                        Text(
                            text = card.network.uppercase(),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 1.2.sp,
                                shadow = embossShadow
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean Borderless High-DPI Vector Brand Marks matching editorial reference mockups.
 */
@Composable
fun MerchantBrandMark(
    brandId: String,
    brandName: String,
    category: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val key = "${brandId}_${brandName}".lowercase()
    when {
        key.contains("kfc") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.80f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Crisp white backing with thin subtle top/bottom stripes
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.08f, h * 0.04f),
                        size = Size(w * 0.84f, h * 0.92f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    // KFC red stripes
                    for (xFrac in listOf(0.10f, 0.34f, 0.58f, 0.78f)) {
                        drawRect(
                            color = Color(0xFFD01B22),
                            topLeft = Offset(w * xFrac, h * 0.06f),
                            size = Size(w * 0.12f, h * 0.58f)
                        )
                    }
                    // Inner crisp white badge panel for Colonel emblem
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.24f, h * 0.12f),
                        size = Size(w * 0.52f, h * 0.52f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    // Stylized Colonel silhouette
                    drawCircle(
                        color = Color(0xFF1F2937),
                        radius = w * 0.14f,
                        center = Offset(w * 0.50f, h * 0.33f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.095f,
                        center = Offset(w * 0.50f, h * 0.36f)
                    )
                    // Tie / beard
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(w * 0.50f, h * 0.45f),
                        end = Offset(w * 0.50f, h * 0.58f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                    // Subtle dark edge for white emblem definition
                    drawRoundRect(
                        color = Color(0xFFE5E7EB),
                        topLeft = Offset(w * 0.08f, h * 0.04f),
                        size = Size(w * 0.84f, h * 0.92f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                }
                Text(
                    text = "KFC",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.19f).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color(0xFF111827),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = size * 0.12f)
                )
            }
        }
        key.contains("mcdonald") || brandId.equals("mcd", true) -> {
            Canvas(modifier = modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = (size.toPx() * 0.105f).coerceAtLeast(3.dp.toPx())
                val archColor = Color(0xFFFBBF24)
                val path = Path().apply {
                    moveTo(w * 0.15f, h * 0.80f)
                    cubicTo(w * 0.16f, h * 0.12f, w * 0.46f, h * 0.12f, w * 0.50f, h * 0.62f)
                    cubicTo(w * 0.54f, h * 0.12f, w * 0.84f, h * 0.12f, w * 0.85f, h * 0.80f)
                }
                drawPath(
                    path = path,
                    color = archColor,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        key.contains("optp") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(width = size * 0.90f, height = size * 0.56f)) {
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFCD34D), Color(0xFFF59E0B))
                        ),
                        topLeft = Offset.Zero,
                        size = this.size
                    )
                }
                Text(
                    text = "optp",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = (size.value * 0.30f).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color(0xFF92400E)
                )
            }
        }
        key.contains("shell") -> {
            Canvas(modifier = modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val shellPath = Path().apply {
                    moveTo(w * 0.34f, h * 0.84f)
                    lineTo(w * 0.66f, h * 0.84f)
                    lineTo(w * 0.88f, h * 0.56f)
                    cubicTo(w * 0.92f, h * 0.18f, w * 0.08f, h * 0.18f, w * 0.12f, h * 0.56f)
                    close()
                }
                drawPath(path = shellPath, color = Color(0xFFFACC15))
                drawPath(
                    path = shellPath,
                    color = Color(0xFFDC2626),
                    style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round)
                )
                for (frac in listOf(0.26f, 0.42f, 0.58f, 0.74f)) {
                    drawLine(
                        color = Color(0xFFDC2626),
                        start = Offset(w * 0.50f, h * 0.82f),
                        end = Offset(w * frac, h * 0.32f),
                        strokeWidth = 1.25.dp.toPx()
                    )
                }
            }
        }
        key.contains("carrefour") -> {
            Canvas(modifier = modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val leftShape = Path().apply {
                    moveTo(w * 0.12f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.18f)
                    lineTo(w * 0.44f, h * 0.36f)
                    lineTo(w * 0.28f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.64f)
                    lineTo(w * 0.44f, h * 0.82f)
                    close()
                }
                val rightDome = Path().apply {
                    moveTo(w * 0.52f, h * 0.18f)
                    cubicTo(w * 0.92f, h * 0.18f, w * 0.92f, h * 0.82f, w * 0.52f, h * 0.82f)
                    lineTo(w * 0.52f, h * 0.64f)
                    cubicTo(w * 0.72f, h * 0.64f, w * 0.72f, h * 0.36f, w * 0.52f, h * 0.36f)
                    close()
                }
                drawPath(leftShape, color = Color(0xFFDC2626))
                drawPath(rightDome, color = Color(0xFF1D4ED8))
            }
        }
        key.contains("cheezious") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_cheezious),
                    contentDescription = "Cheezious",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        key.contains("alfatah") || key.contains("al-fatah") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_alfatah),
                    contentDescription = "Al-Fatah",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        key.contains("subway") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "S",
                    style = NumericBadgeStyle.copy(
                        fontSize = (size.value * 0.56f).sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF15803D)
                )
            }
        }
        key.contains("pso") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.86f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val petalGreen = Color(0xFF047857)
                    val petalGold = Color(0xFFEAB308)
                    val center = Offset(w * 0.5f, h * 0.40f)
                    // Clean open-canvas PSO geometric starburst petals (no harsh solid circle)
                    val topPetal = Path().apply {
                        moveTo(center.x, center.y - h * 0.30f)
                        lineTo(center.x + w * 0.11f, center.y)
                        lineTo(center.x, center.y + h * 0.08f)
                        lineTo(center.x - w * 0.11f, center.y)
                        close()
                    }
                    val leftPetal = Path().apply {
                        moveTo(center.x - w * 0.30f, center.y - h * 0.02f)
                        lineTo(center.x - w * 0.02f, center.y - h * 0.10f)
                        lineTo(center.x, center.y + h * 0.08f)
                        lineTo(center.x - w * 0.14f, center.y + h * 0.16f)
                        close()
                    }
                    val rightPetal = Path().apply {
                        moveTo(center.x + w * 0.30f, center.y - h * 0.02f)
                        lineTo(center.x + w * 0.02f, center.y - h * 0.10f)
                        lineTo(center.x, center.y + h * 0.08f)
                        lineTo(center.x + w * 0.14f, center.y + h * 0.16f)
                        close()
                    }
                    drawPath(topPetal, color = petalGreen)
                    drawPath(leftPetal, color = petalGold)
                    drawPath(rightPetal, color = petalGreen)
                }
                Text(
                    text = "PSO",
                    style = NumericBadgeStyle.copy(
                        fontSize = (size.value * 0.25f).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp
                    ),
                    color = Color(0xFF065F46),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                )
            }
        }
        key.contains("chughtai") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.80f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val arm = w * 0.26f
                    val teal = Color(0xFF0D9488)
                    val coral = Color(0xFF0284C7)
                    // Clean medical cross + diagnostic accent dot on open canvas
                    drawRoundRect(
                        color = teal,
                        topLeft = Offset((w - arm) / 2f, h * 0.10f),
                        size = Size(arm, h * 0.80f),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawRoundRect(
                        color = teal,
                        topLeft = Offset(w * 0.10f, (h - arm) / 2f),
                        size = Size(w * 0.80f, arm),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.11f,
                        center = Offset(w * 0.5f, h * 0.5f)
                    )
                    drawCircle(
                        color = coral,
                        radius = w * 0.055f,
                        center = Offset(w * 0.5f, h * 0.5f)
                    )
                }
            }
        }
        key.contains("gloria") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.80f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Clean open-canvas coffee cup & rising steam mark
                    drawRoundRect(
                        color = Color(0xFF78350F),
                        topLeft = Offset(w * 0.20f, h * 0.36f),
                        size = Size(w * 0.52f, h * 0.44f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 6.dp.toPx())
                    )
                    drawArc(
                        color = Color(0xFF78350F),
                        startAngle = -75f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.62f, h * 0.44f),
                        size = Size(w * 0.22f, h * 0.24f),
                        style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = Color(0xFFB45309),
                        start = Offset(w * 0.36f, h * 0.26f),
                        end = Offset(w * 0.36f, h * 0.14f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFB45309),
                        start = Offset(w * 0.54f, h * 0.26f),
                        end = Offset(w * 0.54f, h * 0.12f),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        key.contains("cinepax") || key.contains("cinema") -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.80f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Clean film-ticket & play mark directly on open canvas
                    drawRoundRect(
                        color = Color(0xFF1F2937),
                        topLeft = Offset(w * 0.10f, h * 0.22f),
                        size = Size(w * 0.80f, h * 0.56f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    val play = Path().apply {
                        moveTo(w * 0.43f, h * 0.36f)
                        lineTo(w * 0.65f, h * 0.50f)
                        lineTo(w * 0.43f, h * 0.64f)
                        close()
                    }
                    drawPath(play, color = Color(0xFFDC2626))
                }
            }
        }
        key.contains("imtiaz") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_imtiaz),
                    contentDescription = "Imtiaz",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.38f
                            scaleY = 1.38f
                        }
                )
            }
        }
        else -> {
            val tint = categoryColor(category)
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = brandName,
                    tint = tint,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
        }
    }
}

/**
 * Clean 7-Bar Minimal Weekly Chart matching Progress mockup (no grid lines, no boxes).
 * Peak/active bar in Forest Emerald (#047857), remaining bars in deep charcoal (#374151).
 */
@Composable
fun MinimalWeeklyBarChart(
    values: List<Float>,
    labels: List<String>,
    highlightIndex: Int,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val activeColor = if (isLight) Color(0xFF047857) else MaterialTheme.colorScheme.primary
    val inactiveBarColor = if (isLight) Color(0xFF374151) else Color(0xFF4B5563)
    val inactiveLabelColor = if (isLight) Color(0xFF6B7280) else MaterialTheme.colorScheme.onSurfaceVariant
    val activeLabelColor = if (isLight) Color(0xFF111827) else MaterialTheme.colorScheme.onBackground
    val maxVal = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEachIndexed { idx, value ->
                val targetFraction = (value / maxVal).coerceIn(0.18f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                    label = "weekly_bar_$idx"
                )
                val isHighlight = idx == highlightIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(11.dp)
                            .fillMaxHeight(animatedFraction)
                            .clip(RoundedCornerShape(50))
                            .background(if (isHighlight) activeColor else inactiveBarColor)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (idx == highlightIndex) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (idx == highlightIndex) activeLabelColor else inactiveLabelColor
                    )
                }
            }
        }
    }
}

/**
 * Clean Editorial Primary Action Button (Forest Emerald).
 */
@Composable
fun SapphireGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .pressScaleClickable(scaleDown = 0.97f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = (-0.1).sp
                    ),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * Minimal Editorial Segmented Switcher.
 */
@Composable
fun CleanSegmentedControl(
    tabs: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            tabs.forEach { (key, label) ->
                val selected = key == selectedKey
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    animationSpec = spring(),
                    label = "seg_bg"
                )
                Surface(
                    onClick = { onSelect(key) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag("radar_mode_${key.lowercase()}"),
                    shape = RoundedCornerShape(8.dp),
                    color = bg,
                    border = if (selected) BorderStroke(0.5.dp, bachatColors.cardBorder) else null
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MinimalMetricTile(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = NumericBadgeStyle.copy(fontSize = 17.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EditorialSegmentedBar(
    label: String,
    filledSegments: Int,
    totalSegments: Int = 7,
    trailingText: String? = null,
    barColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val targetFraction = (filledSegments.toFloat() / totalSegments.coerceAtLeast(1).toFloat()).coerceIn(0.06f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "seg_bar"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = NumericBadgeStyle.copy(fontSize = 12.sp),
                    color = barColor
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

/**
 * Editorial Minimal Line Chart directly on open canvas.
 */
@Composable
fun EditorialLineChart(
    currentValues: List<Float>,
    previousValues: List<Float>,
    labels: List<String>,
    lineColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val primaryLineColor = lineColor ?: bachatColors.wavePrimary
    val secondaryLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val gridColor = bachatColors.cardBorder
    val canvasBg = MaterialTheme.colorScheme.background
    val dotAccent = bachatColors.peakDot
    val maxVal = (currentValues + previousValues).maxOrNull()?.coerceAtLeast(1f) ?: 1f

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.15f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        label = "wave_reveal"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
        ) {
            val count = maxOf(currentValues.size, previousValues.size).coerceAtLeast(2)
            val horizontalPad = 8.dp.toPx()
            val usableWidth = (size.width - horizontalPad * 2).coerceAtLeast(1f)
            val stepX = usableWidth / (count - 1).toFloat()
            val verticalPad = 10.dp.toPx()
            val usableHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)

            drawLine(
                color = gridColor,
                start = Offset(0f, size.height - verticalPad),
                end = Offset(size.width, size.height - verticalPad),
                strokeWidth = 0.8.dp.toPx()
            )

            fun toOffsets(values: List<Float>): List<Offset> = values.mapIndexed { idx, v ->
                val x = horizontalPad + idx * stepX
                val normY = ((v / maxVal) * sweepProgress).coerceIn(0f, 1f)
                val y = size.height - verticalPad - (normY * usableHeight)
                Offset(x, y)
            }

            fun buildSmoothPath(points: List<Offset>): Path {
                val path = Path()
                if (points.isEmpty()) return path
                path.moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
                return path
            }

            if (previousValues.size >= 2) {
                val prevPoints = toOffsets(previousValues)
                drawPath(
                    path = buildSmoothPath(prevPoints),
                    color = secondaryLineColor,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                    )
                )
            }

            if (currentValues.size >= 2) {
                val currPoints = toOffsets(currentValues)
                val smoothLine = buildSmoothPath(currPoints)
                val fillPath = Path().apply {
                    addPath(smoothLine)
                    lineTo(currPoints.last().x, size.height - verticalPad)
                    lineTo(currPoints.first().x, size.height - verticalPad)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primaryLineColor.copy(alpha = 0.14f),
                            primaryLineColor.copy(alpha = 0.0f)
                        )
                    )
                )
                drawPath(
                    path = smoothLine,
                    color = primaryLineColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val peakIdx = currentValues.indices.maxByOrNull { currentValues[it] } ?: currPoints.lastIndex
                currPoints.forEachIndexed { idx, pt ->
                    if (idx == peakIdx) {
                        drawCircle(color = canvasBg, radius = 4.5.dp.toPx(), center = pt)
                        drawCircle(color = dotAccent, radius = 2.8.dp.toPx(), center = pt)
                    }
                }
            }
        }

        if (labels.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun OceanRadialDialWidget(
    title: String,
    centerValue: String,
    subtitle: String,
    progressFraction: Float,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val tickColor = bachatColors.cardBorder
    val targetFraction = progressFraction.coerceIn(0.05f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "dial_sweep"
    )

    Column(
        modifier = modifier.padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Box(
            modifier = Modifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 4.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                for (deg in 0 until 360 step 30) {
                    val rad = deg * (PI / 180.0)
                    val inner = radius - 3.dp.toPx()
                    drawLine(
                        color = tickColor,
                        start = Offset(
                            center.x + (inner * cos(rad)).toFloat(),
                            center.y + (inner * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (radius * cos(rad)).toFloat(),
                            center.y + (radius * sin(rad)).toFloat()
                        ),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }
                drawArc(
                    color = accentColor.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = NumericBadgeStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = accentColor
                )
            }
        }
    }
}

@Composable
fun EditorialDonutChart(
    centerValue: String,
    centerLabel: String,
    segments: List<Triple<String, Int, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second }.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 7.5.dp.toPx()
                var startAngle = -90f
                val gap = if (segments.size > 1) 6f else 0f
                segments.forEach { (_, count, color) ->
                    val sweep = (count.toFloat() / total.toFloat()) * 360f
                    if (sweep > gap) {
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep - gap,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = NumericBadgeStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            segments.forEach { (name, count, color) ->
                val pct = ((count.toFloat() / total.toFloat()) * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$pct%",
                        style = NumericBadgeStyle.copy(fontSize = 12.sp),
                        color = color
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialBarChart(
    bars: List<Triple<String, Int, Color>>,
    modifier: Modifier = Modifier
) {
    val maxVal = bars.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { (label, value, color) ->
            val targetFraction = (value.toFloat() / maxVal.toFloat()).coerceIn(0.14f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                label = "bar_$label"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = value.toString(),
                    style = NumericBadgeStyle.copy(fontSize = 9.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .fillMaxHeight(animatedFraction * 0.65f)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(color.copy(alpha = 0.85f))
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Calm Editorial Pill — light paper surface with subtle hairline when inactive, soft wash when selected.
 */
@Composable
fun SleekPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedFg: Color = MaterialTheme.colorScheme.primary
) {
    val bachatColors = LocalBachatColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) selectedBg else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = spring(),
        label = "pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(),
        label = "pill_fg"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp),
        shape = CircleShape,
        color = bg,
        border = if (selected) BorderStroke(1.dp, selectedFg.copy(alpha = 0.35f)) else BorderStroke(0.75.dp, bachatColors.cardBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp),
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
}

@Composable
fun CountryTravelPill(
    activeCountry: AppCountry,
    travelModeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, bachatColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = if (travelModeEnabled) "✈ ${activeCountry.code}" else activeCountry.pillLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Switch country or travel mode",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun SleekSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFDAD7D0),
            uncheckedBorderColor = Color.Transparent
        )
    )
}

/**
 * Clean Editorial Card Pass for Wallet.
 */
@Composable
fun WalletCardPass(
    card: WalletCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bankInfo = PakistaniBank.fromName(card.bank)
    val contentAlpha = if (card.isEnabled) 1f else 0.55f
    val gradient = if (card.isEnabled) {
        Brush.linearGradient(
            colors = listOf(bankInfo.primaryColor, bankInfo.secondaryColor),
            start = Offset(0f, 0f),
            end = Offset(920f, 540f)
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
            .height(148.dp)
            .testTag("wallet_card_${card.id}"),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = if (card.isEnabled) 2.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .alpha(contentAlpha)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.18f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = size.width * 0.30f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 15.dp),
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
                                color = ink.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (card.fxMarkupPercent <= 0.0) "0% FX" else "${card.fxMarkupPercent}% FX",
                                style = NumericBadgeStyle.copy(fontSize = 11.sp),
                                color = ink
                            )
                        }
                        if (!card.isEnabled) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("Paused", style = MaterialTheme.typography.labelSmall, color = ink)
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Contactless,
                            contentDescription = "Contactless card",
                            tint = ink.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EmvChipMinimal(tint = if (card.isEnabled) bankInfo.accentColor else ink)
                        Column {
                            Text(text = card.tier, style = MaterialTheme.typography.labelLarge, color = ink)
                            Text(
                                text = buildString {
                                    append(card.type)
                                    if (card.loungeAccess.isNotBlank()) append(" • Lounge")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Text(
                        text = card.network.uppercase(),
                        style = TelemetryLabelStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = ink.copy(alpha = 0.95f)
                    )
                }
            }
        }
    }
}

@Composable
fun WalletCardCompactTile(
    card: WalletCard,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            CardMiniThumbnail(card = card)
            Column {
                Text(
                    text = card.shortTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${card.network} • ${card.type} • ${card.fxMarkupPercent}% FX",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = badgeText,
            style = NumericBadgeStyle,
            color = bachatColors.savingsAccent
        )
    }
}

/**
 * Crisp Minimal 4-Tab Bottom Navigation Bar with 1dp Hairline Top Divider.
 */
@Composable
fun EditorialBottomNav(
    items: List<EditorialNavTab>,
    selectedRoute: String?,
    onSelectTab: (EditorialNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val bachatColors = LocalBachatColors.current
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val shadowTint = Color(0xFF0B3B2E)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isLight) 16.dp else 0.dp,
                ambientColor = shadowTint.copy(alpha = 0.14f),
                spotColor = shadowTint.copy(alpha = 0.18f)
            ),
        color = if (isLight) Color(0xFFFCFBF8) else MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = if (isLight) Color(0xFFE1DED6) else bachatColors.cardBorder
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val inactiveTint = if (isLight) Color(0xFF56606B) else MaterialTheme.colorScheme.onSurfaceVariant
                items.forEach { tab ->
                    val selected = selectedRoute == tab.route
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else inactiveTint,
                        animationSpec = spring(),
                        label = "nav_tint"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) bachatColors.navIndicatorBg else Color.Transparent,
                        animationSpec = spring(),
                        label = "nav_pill_bg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .pressScaleClickable(scaleDown = 0.90f) { onSelectTab(tab) }
                            .padding(vertical = 4.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillBg)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
    Canvas(modifier = Modifier.size(width = 28.dp, height = 19.dp)) {
        val stroke = Stroke(width = 1.dp.toPx())
        drawRoundRect(
            color = tint.copy(alpha = 0.28f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            size = size
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.9f),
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
