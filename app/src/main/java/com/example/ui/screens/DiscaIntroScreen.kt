package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialCanvasBottom
import com.example.ui.theme.EditorialCanvasMid
import com.example.ui.theme.EditorialCanvasTop
import com.example.ui.theme.EditorialCharcoal
import com.example.ui.theme.EditorialPaperBg
import com.example.ui.theme.EditorialShadowTint
import com.example.ui.theme.EditorialSlateMuted
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianHairline
import com.example.ui.theme.ObsidianInk
import com.example.ui.theme.ObsidianMuted
import kotlinx.coroutines.delay

enum class AppLaunchDestination {
    LOADING_SPLASH,
    ONBOARDING_PERMISSIONS,
    BRAND_SPLASH,
    HOME
}

/**
 * Pure launch router ensuring the permission onboarding step is shown strictly on first launch
 * until [onboardingCompleted] is persisted as true. Every subsequent launch shows only the brief
 * brand splash and opens straight into Home.
 */
fun resolveLaunchDestination(
    isLoading: Boolean,
    onboardingCompleted: Boolean,
    brandSplashFinished: Boolean
): AppLaunchDestination = when {
    isLoading -> AppLaunchDestination.LOADING_SPLASH
    !onboardingCompleted -> AppLaunchDestination.ONBOARDING_PERMISSIONS
    !brandSplashFinished -> AppLaunchDestination.BRAND_SPLASH
    else -> AppLaunchDestination.HOME
}

private val BrandForestEmerald = Color(0xFF0B3B2E)
private val BrandChampagneAccent = Color(0xFFD8C292)
private val EditorialRuleLight = Color(0xFFE3DFD6)
private val BrandWordmarkSerif = FontFamily(Font(R.font.playfair_display))

@Composable
private fun SystemBarAppearanceForCanvas(darkTheme: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, darkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: true
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: true
        val useLightIcons = darkTheme
        controller?.isAppearanceLightStatusBars = !useLightIcons
        controller?.isAppearanceLightNavigationBars = !useLightIcons
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }
}

/**
 * Minimal, editorial brand splash shown briefly (~500ms) on returning launches before entering Home.
 * Contains only the geometric card monogram emblem and the DisCA wordmark.
 */
@Composable
fun DiscaBrandSplash(
    isDarkTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    SystemBarAppearanceForCanvas(darkTheme = isDarkTheme)

    val canvasBg = if (isDarkTheme) ObsidianBg else EditorialPaperBg
    val emblemPrimary = if (isDarkTheme) Color(0xFF6EE7B7) else BrandForestEmerald
    val emblemInnerAccent = if (isDarkTheme) ObsidianBg else EditorialPaperBg
    val wordmarkInk = if (isDarkTheme) ObsidianInk else BrandForestEmerald
    val taglineInk = if (isDarkTheme) ObsidianMuted else EditorialSlateMuted

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "brand_splash_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "brand_splash_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDarkTheme) {
                    Brush.verticalGradient(listOf(ObsidianBg, Color(0xFF14181C), ObsidianBg))
                } else {
                    Brush.verticalGradient(
                        listOf(EditorialCanvasTop, EditorialCanvasMid, EditorialCanvasBottom)
                    )
                }
            )
            .testTag("disca_brand_splash"),
        contentAlignment = Alignment.Center
    ) {
        if (!isDarkTheme) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.45f),
                        radius = size.minDimension * 0.72f
                    ),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = size.minDimension * 0.72f
                )
            }
        }
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(104.dp)
                    .shadow(
                        elevation = if (isDarkTheme) 0.dp else 18.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = EditorialShadowTint.copy(alpha = 0.16f),
                        spotColor = EditorialShadowTint.copy(alpha = 0.20f)
                    ),
                shape = RoundedCornerShape(30.dp),
                color = if (isDarkTheme) Color(0xFF1A2024) else Color.White,
                border = BorderStroke(
                    1.2.dp,
                    if (isDarkTheme) Color.White.copy(alpha = 0.10f) else Color.White
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    DiscaCardMonogram(
                        size = 66.dp,
                        primaryColor = emblemPrimary,
                        canvasColor = if (isDarkTheme) Color(0xFF1A2024) else Color.White,
                        sparkColor = BrandChampagneAccent
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "DisCA",
                    fontFamily = BrandWordmarkSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    letterSpacing = (-1.1).sp,
                    color = wordmarkInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Best Card · Today",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.6.sp
                    ),
                    color = taglineInk,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Refined, one-time editorial permission screen displayed strictly on first launch.
 * Never shown again once onboardingCompleted is persisted in DataStore.
 */
@Composable
fun DiscaIntroScreen(
    hasLocationPermission: Boolean,
    hasNotificationPermission: Boolean,
    detectedCity: String,
    isDarkTheme: Boolean = false,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarAppearanceForCanvas(darkTheme = isDarkTheme)

    val canvasBg = if (isDarkTheme) ObsidianBg else EditorialPaperBg
    val primaryBrand = if (isDarkTheme) Color(0xFF6EE7B7) else BrandForestEmerald
    val emblemInnerAccent = if (isDarkTheme) ObsidianBg else EditorialPaperBg
    val headingInk = if (isDarkTheme) ObsidianInk else EditorialCharcoal
    val mutedInk = if (isDarkTheme) ObsidianMuted else EditorialSlateMuted
    val ruleColor = if (isDarkTheme) ObsidianHairline else EditorialRuleLight
    val ctaInk = if (isDarkTheme) ObsidianBg else EditorialPaperBg

    var showHero by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }
    var showCta by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHero = true
        delay(90)
        showPermissions = true
        delay(90)
        showCta = true
    }

    val heroAlpha by animateFloatAsState(
        targetValue = if (showHero) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "editorial_hero_alpha"
    )
    val heroOffset by animateFloatAsState(
        targetValue = if (showHero) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "editorial_hero_offset"
    )
    val rowsAlpha by animateFloatAsState(
        targetValue = if (showPermissions) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "editorial_rows_alpha"
    )
    val rowsOffset by animateFloatAsState(
        targetValue = if (showPermissions) 0f else 16f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "editorial_rows_offset"
    )
    val ctaAlpha by animateFloatAsState(
        targetValue = if (showCta) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "editorial_cta_alpha"
    )

    val anyPermissionGranted = hasLocationPermission || hasNotificationPermission
    val locationSubtitle = when {
        hasLocationPermission && detectedCity.isNotBlank() &&
            detectedCity != "Enable GPS" && detectedCity != "Detecting…" && detectedCity != "GPS Off" ->
            "$detectedCity · live local card deals"
        detectedCity == "GPS Off" -> "Device GPS is off · tap to retry"
        detectedCity == "Detecting…" -> "Finding your city…"
        else -> "Auto-match bank deals around you"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDarkTheme) {
                    Brush.verticalGradient(listOf(ObsidianBg, Color(0xFF14181C), ObsidianBg))
                } else {
                    Brush.verticalGradient(
                        listOf(EditorialCanvasTop, EditorialCanvasMid, EditorialCanvasBottom)
                    )
                }
            )
            .testTag("disca_onboarding_screen"),
        contentAlignment = Alignment.Center
    ) {
        if (!isDarkTheme) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.36f),
                        radius = size.minDimension * 0.75f
                    ),
                    center = Offset(size.width / 2f, size.height * 0.36f),
                    radius = size.minDimension * 0.75f
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Centered minimal monogram + editorial serif wordmark
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = heroAlpha
                        translationY = heroOffset
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(110.dp)
                        .shadow(
                            elevation = if (isDarkTheme) 0.dp else 18.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = EditorialShadowTint.copy(alpha = 0.16f),
                            spotColor = EditorialShadowTint.copy(alpha = 0.22f)
                        ),
                    shape = RoundedCornerShape(32.dp),
                    color = if (isDarkTheme) Color(0xFF1A2024) else Color.White,
                    border = BorderStroke(
                        1.2.dp,
                        if (isDarkTheme) Color.White.copy(alpha = 0.10f) else Color.White
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        DiscaCardMonogram(
                            size = 70.dp,
                            primaryColor = primaryBrand,
                            canvasColor = if (isDarkTheme) Color(0xFF1A2024) else Color.White,
                            sparkColor = BrandChampagneAccent
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DisCA",
                        fontFamily = BrandWordmarkSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        letterSpacing = (-1.2).sp,
                        color = primaryBrand,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Best Card · Today",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.6.sp
                        ),
                        color = mutedInk,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Crisp hairline permission list + single refined CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = rowsAlpha
                            translationY = rowsOffset
                        }
                ) {
                    HorizontalDivider(thickness = 0.8.dp, color = ruleColor)

                    EditorialPermissionRow(
                        icon = Icons.Outlined.MyLocation,
                        title = "City & Nearby GPS",
                        subtitle = locationSubtitle,
                        isGranted = hasLocationPermission,
                        primaryColor = primaryBrand,
                        headingInk = headingInk,
                        mutedInk = mutedInk,
                        ctaInk = ctaInk,
                        isDarkTheme = isDarkTheme,
                        testTag = "onboarding_gps_button",
                        onClick = onRequestLocation
                    )

                    HorizontalDivider(thickness = 0.8.dp, color = ruleColor)

                    EditorialPermissionRow(
                        icon = Icons.Outlined.NotificationsNone,
                        title = "Checkout Arrival Alerts",
                        subtitle = if (hasNotificationPermission) {
                            "Enabled for best-card reminders"
                        } else {
                            "Timely reminders when you arrive"
                        },
                        isGranted = hasNotificationPermission,
                        primaryColor = primaryBrand,
                        headingInk = headingInk,
                        mutedInk = mutedInk,
                        ctaInk = ctaInk,
                        isDarkTheme = isDarkTheme,
                        testTag = "onboarding_notifications_button",
                        onClick = onRequestNotifications
                    )

                    HorizontalDivider(thickness = 0.8.dp, color = ruleColor)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .graphicsLayer { alpha = ctaAlpha }
                        .clip(RoundedCornerShape(50))
                        .pressScaleClickable(scaleDown = 0.98f, onClick = onContinue)
                        .testTag("disca_continue_button"),
                    shape = RoundedCornerShape(50),
                    color = primaryBrand
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (anyPermissionGranted) "Continue" else "Skip for now",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp
                            ),
                            color = ctaInk
                        )
                        if (anyPermissionGranted) {
                            Spacer(modifier = Modifier.size(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ctaInk,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vector-drawn geometric overlapping credit-card monogram with hairline chip & four-point spark.
 */
@Composable
fun DiscaCardMonogram(
    size: Dp,
    primaryColor: Color = BrandForestEmerald,
    canvasColor: Color = EditorialPaperBg,
    sparkColor: Color = BrandChampagneAccent,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.size(size)
    ) {
        val w = this.size.width
        val h = this.size.height
        val cardW = w * 0.72f
        val cardH = h * 0.46f
        val corner = CornerRadius(w * 0.085f, w * 0.085f)
        val strokeThin = (w * 0.018f).coerceAtLeast(1.dp.toPx())

        // Back card: translucent emerald wash + delicate hairline stroke
        rotate(degrees = -10f, pivot = Offset(w * 0.44f, h * 0.44f)) {
            val backTopLeft = Offset(w * 0.09f, h * 0.19f)
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.11f),
                topLeft = backTopLeft,
                size = Size(cardW, cardH),
                cornerRadius = corner
            )
            drawRoundRect(
                color = primaryColor.copy(alpha = 0.34f),
                topLeft = backTopLeft,
                size = Size(cardW, cardH),
                cornerRadius = corner,
                style = Stroke(width = strokeThin)
            )
        }

        // Front card: deep forest emerald solid card
        rotate(degrees = 4f, pivot = Offset(w * 0.56f, h * 0.56f)) {
            val frontTopLeft = Offset(w * 0.20f, h * 0.34f)
            drawRoundRect(
                color = primaryColor,
                topLeft = frontTopLeft,
                size = Size(cardW, cardH),
                cornerRadius = corner
            )

            // Crisp hairline stripe across upper band
            val stripeY = frontTopLeft.y + cardH * 0.28f
            drawLine(
                color = canvasColor.copy(alpha = 0.24f),
                start = Offset(frontTopLeft.x + cardW * 0.08f, stripeY),
                end = Offset(frontTopLeft.x + cardW * 0.92f, stripeY),
                strokeWidth = strokeThin * 0.85f,
                cap = StrokeCap.Round
            )

            // Minimal geometric EMV chip outline
            val chipW = cardW * 0.20f
            val chipH = cardH * 0.26f
            val chipTopLeft = Offset(
                frontTopLeft.x + cardW * 0.12f,
                frontTopLeft.y + cardH * 0.50f
            )
            drawRoundRect(
                color = canvasColor.copy(alpha = 0.82f),
                topLeft = chipTopLeft,
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f),
                style = Stroke(width = strokeThin * 0.9f)
            )

            // Delicate lower card hairline accent
            val lineY = frontTopLeft.y + cardH * 0.67f
            drawLine(
                color = canvasColor.copy(alpha = 0.35f),
                start = Offset(frontTopLeft.x + cardW * 0.42f, lineY),
                end = Offset(frontTopLeft.x + cardW * 0.86f, lineY),
                strokeWidth = strokeThin * 0.85f,
                cap = StrokeCap.Round
            )

            // Crisp four-point spark accent in top-right corner
            val sx = frontTopLeft.x + cardW * 0.82f
            val sy = frontTopLeft.y + cardH * 0.46f
            val rOuter = w * 0.072f
            val rInner = rOuter * 0.28f
            val sparkPath = Path().apply {
                moveTo(sx, sy - rOuter)
                lineTo(sx + rInner, sy - rInner)
                lineTo(sx + rOuter, sy)
                lineTo(sx + rInner, sy + rInner)
                lineTo(sx, sy + rOuter)
                lineTo(sx - rInner, sy + rInner)
                lineTo(sx - rOuter, sy)
                lineTo(sx - rInner, sy - rInner)
                close()
            }
            drawPath(path = sparkPath, color = sparkColor)
        }
    }
}

@Composable
private fun EditorialPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    primaryColor: Color,
    headingInk: Color,
    mutedInk: Color,
    ctaInk: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (isGranted) {
            primaryColor.copy(alpha = if (isDarkTheme) 0.16f else 0.09f)
        } else {
            primaryColor
        },
        animationSpec = tween(durationMillis = 200),
        label = "editorial_pill_bg"
    )
    val pillFg by animateColorAsState(
        targetValue = if (isGranted) primaryColor else ctaInk,
        animationSpec = tween(durationMillis = 200),
        label = "editorial_pill_fg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isGranted) primaryColor.copy(alpha = 0.28f) else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "editorial_pill_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .pressScaleClickable(scaleDown = 0.99f, onClick = onClick)
            .padding(vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = primaryColor,
            modifier = Modifier.size(21.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp
                ),
                color = headingInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp
                ),
                color = mutedInk
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = pillBg,
            border = if (isGranted) BorderStroke(0.8.dp, pillBorder) else null
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isGranted) "Allowed" else "Allow",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.1.sp
                    ),
                    color = pillFg
                )
                if (isGranted) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = pillFg,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
