package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.ui.components.DiscaLineArtIcon
import com.example.ui.components.pressScaleClickable
import com.example.ui.theme.EditorialSerifHeroStyle
import kotlinx.coroutines.delay

private val ForestTop = Color(0xFF0A5C46)
private val ForestMid = Color(0xFF084D3A)
private val ForestDeep = Color(0xFF042D22)
private val MintAccent = Color(0xFF6EE7B7)
private val MintGlow = Color(0xFF34D399)
private val WarmWhite = Color(0xFFFAF9F6)

@Composable
fun DiscaIntroScreen(
    hasLocationPermission: Boolean,
    hasNotificationPermission: Boolean,
    detectedCity: String,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep system status/nav bar icons crisp white on the deep green splash
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: true
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: true
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
        }
    }

    // Staggered launch reveal choreography
    var showHero by remember { mutableStateOf(false) }
    var showCopy by remember { mutableStateOf(false) }
    var showRows by remember { mutableStateOf(false) }
    var showCta by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showHero = true
        delay(100)
        showCopy = true
        delay(130)
        showRows = true
        delay(130)
        showCta = true
    }

    val heroScale by animateFloatAsState(
        targetValue = if (showHero) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "intro_hero_scale"
    )
    val heroAlpha by animateFloatAsState(
        targetValue = if (showHero) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_hero_alpha"
    )

    val copyAlpha by animateFloatAsState(
        targetValue = if (showCopy) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_copy_alpha"
    )
    val copyOffset by animateFloatAsState(
        targetValue = if (showCopy) 0f else 24f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "intro_copy_offset"
    )

    val rowsAlpha by animateFloatAsState(
        targetValue = if (showRows) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_rows_alpha"
    )
    val rowsOffset by animateFloatAsState(
        targetValue = if (showRows) 0f else 28f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "intro_rows_offset"
    )

    val ctaAlpha by animateFloatAsState(
        targetValue = if (showCta) 1f else 0f,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "intro_cta_alpha"
    )
    val ctaOffset by animateFloatAsState(
        targetValue = if (showCta) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "intro_cta_offset"
    )

    // Ambient radar pulse behind the Disca mark
    val infiniteTransition = rememberInfiniteTransition(label = "radar_ambient")
    val ring1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_ring_1"
    )
    val ring2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(1400)
        ),
        label = "radar_ring_2"
    )
    val bobY by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_bob"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ForestTop, ForestMid, ForestDeep)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient emerald glow behind hero
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MintGlow.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.35f),
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width / 2f, size.height * 0.35f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Centered Logo + DisCA + Best Card - Today
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(182.dp)
                        .graphicsLayer {
                            scaleX = heroScale
                            scaleY = heroScale
                            alpha = heroAlpha
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val minR = 46.dp.toPx()
                        val maxR = size.minDimension / 2f

                        val r1 = minR + (maxR - minR) * ring1
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - ring1) * 0.28f),
                            radius = r1,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )

                        val r2 = minR + (maxR - minR) * ring2
                        drawCircle(
                            color = MintAccent.copy(alpha = (1f - ring2) * 0.32f),
                            radius = r2,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(96.dp)
                            .graphicsLayer { translationY = bobY },
                        shape = RoundedCornerShape(28.dp),
                        color = WarmWhite,
                        shadowElevation = 14.dp,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.6f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            DiscaLineArtIcon(
                                size = 54.dp,
                                inkColor = ForestMid,
                                statusDotColor = Color(0xFF047857)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = copyAlpha
                            translationY = copyOffset
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DisCA",
                        style = EditorialSerifHeroStyle.copy(
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp
                        ),
                        textAlign = TextAlign.Center,
                        color = WarmWhite
                    )

                    Text(
                        text = "Best Card - Today",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp
                        ),
                        textAlign = TextAlign.Center,
                        color = MintAccent
                    )
                }
            }

            // Bottom Frosted Permission Rows + High-Contrast "Home" Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = rowsAlpha
                            translationY = rowsOffset
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPermissionRow(
                        icon = Icons.Filled.MyLocation,
                        title = "City & Nearby GPS",
                        isGranted = hasLocationPermission,
                        actionLabel = when {
                            hasLocationPermission -> detectedCity
                            detectedCity == "GPS Off" -> "GPS Off"
                            detectedCity == "Detecting…" -> "Finding…"
                            else -> "Allow"
                        },
                        pulsePhase = ring1,
                        testTag = "onboarding_gps_button",
                        onClick = onRequestLocation
                    )

                    GlassPermissionRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = "Checkout Arrival Alerts",
                        isGranted = hasNotificationPermission,
                        actionLabel = if (hasNotificationPermission) "Enabled" else "Allow",
                        pulsePhase = ring2,
                        testTag = "onboarding_notifications_button",
                        onClick = onRequestNotifications
                    )
                }

                // High-contrast crisp warm-white Home CTA
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .graphicsLayer {
                            alpha = ctaAlpha
                            translationY = ctaOffset
                        }
                        .clip(RoundedCornerShape(50))
                        .pressScaleClickable(scaleDown = 0.97f, onClick = onContinue)
                        .testTag("disca_continue_button"),
                    shape = RoundedCornerShape(50),
                    color = WarmWhite,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Home",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp
                            ),
                            color = ForestMid
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ForestMid,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassPermissionRow(
    icon: ImageVector,
    title: String,
    isGranted: Boolean,
    actionLabel: String,
    pulsePhase: Float,
    testTag: String,
    onClick: () -> Unit
) {
    val rowBg by animateColorAsState(
        targetValue = if (isGranted) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.09f),
        animationSpec = tween(220),
        label = "glass_row_bg"
    )
    val rowBorder by animateColorAsState(
        targetValue = if (isGranted) MintAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
        animationSpec = tween(220),
        label = "glass_row_border"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isGranted) MintGlow else Color.White.copy(alpha = 0.16f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "perm_badge_bg"
    )
    val badgeTint by animateColorAsState(
        targetValue = if (isGranted) ForestDeep else WarmWhite,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "perm_badge_tint"
    )
    val pillBg by animateColorAsState(
        targetValue = if (isGranted) MintGlow.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.92f),
        animationSpec = tween(220),
        label = "perm_pill_bg"
    )
    val pillFg by animateColorAsState(
        targetValue = if (isGranted) MintAccent else ForestMid,
        animationSpec = tween(220),
        label = "perm_pill_fg"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressScaleClickable(scaleDown = 0.975f, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!isGranted) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseR = 18.dp.toPx()
                        val extraR = 4.dp.toPx() * pulsePhase
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - pulsePhase) * 0.26f),
                            radius = baseR + extraR,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = badgeBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isGranted,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.6f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )).togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.7f))
                            },
                            label = "perm_icon_morph"
                        ) { granted ->
                            Icon(
                                imageVector = if (granted) Icons.Filled.Check else icon,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = WarmWhite,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = pillBg
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = pillFg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
