package com.mayank.focuslab.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalFocusLabColors = staticCompositionLocalOf { FocusLabPalettes.Crimson }
val LocalButtonGradient = staticCompositionLocalOf { BTN_GRAD_PRESETS.first() }
val LocalInArena = staticCompositionLocalOf { false }

private val FocusLabTypography = Typography(
    displaySmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = (-0.03).sp),
    headlineMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.025).sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = (-0.02).sp),
    titleMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 10.sp),
)

@Composable
fun FocusLabTheme(
    themeId: String = "crimson",
    gradientConfig: ButtonGradientConfig? = null,
    langCode: String = "en",
    inArena: Boolean = false,
    content: @Composable () -> Unit,
) {
    val base = remember(themeId) { FocusLabPalettes.byId(themeId) }
    val effectiveGrad = remember(gradientConfig, base.id) {
        gradientConfig ?: if (base.isAurora) {
            ButtonGradientConfig("aurora", "Aurora", "#8B5CF6", "#14B8A6", 135f)
        } else {
            BTN_GRAD_PRESETS.first()
        }
    }
    val colors = remember(base, effectiveGrad) {
        if (gradientConfig != null) {
            val c1 = parseHexColor(effectiveGrad.c1, base.accent)
            base.copy(
                accent = c1,
                accentHover = parseHexColor(effectiveGrad.c2, base.accentHover),
                accentSoft = c1.copy(alpha = if (base.isDark) 0.16f else 0.10f),
                borderAccent = c1.copy(alpha = 0.34f),
            )
        } else base
    }
    val colorScheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent,
            background = colors.bgPage,
            surface = colors.bgCard,
            surfaceVariant = colors.bgSubtle,
            onPrimary = Color.White,
            onBackground = colors.textMain,
            onSurface = colors.textMain,
            onSurfaceVariant = colors.textSub,
            outline = colors.borderSoft,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            background = colors.bgPage,
            surface = colors.bgCard,
            surfaceVariant = colors.bgSubtle,
            onPrimary = Color.White,
            onBackground = colors.textMain,
            onSurface = colors.textMain,
            onSurfaceVariant = colors.textSub,
            outline = colors.borderSoft,
        )
    }

    val dir = if (langCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalFocusLabColors provides colors,
        LocalButtonGradient provides effectiveGrad,
        LocalInArena provides inArena,
        LocalLayoutDirection provides dir,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FocusLabTypography,
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.bgPage)
                ) {
                    if (colors.isAurora && !inArena) {
                        AuroraAnimatedBackground()
                    }
                    content()
                }
            },
        )
    }
}

object FL {
    val colors: FocusLabColors
        @Composable get() = LocalFocusLabColors.current
    val gradient: ButtonGradientConfig
        @Composable get() = LocalButtonGradient.current
}

/**
 * Animated Aurora drifting background orbs (auto-paused inside active Game Arena for locked 60fps).
 */
@Composable
fun AuroraAnimatedBackground() {
    val transition = rememberInfiniteTransition(label = "auroraDrift")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraOffset",
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF1B1650), Color(0xFF0B0A1F)),
                center = Offset(size.width * 0.5f, 0f),
                radius = size.maxDimension * 0.9f,
            )
        )
        val r = size.maxDimension * 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x808B5CF6), Color.Transparent),
                center = Offset(size.width * (0.15f + 0.28f * drift), size.height * (0.18f + 0.14f * drift)),
                radius = r,
            ),
            radius = r,
            center = Offset(size.width * (0.15f + 0.28f * drift), size.height * (0.18f + 0.14f * drift)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x7314B8A6), Color.Transparent),
                center = Offset(size.width * (0.85f - 0.24f * drift), size.height * (0.68f - 0.18f * drift)),
                radius = r,
            ),
            radius = r,
            center = Offset(size.width * (0.85f - 0.24f * drift), size.height * (0.68f - 0.18f * drift)),
        )
    }
}

/**
 * Computes linear gradient brush at exact degree angle for Button Gradient Studio.
 */
fun angledGradientBrush(cfg: ButtonGradientConfig, size: Size = Size(400f, 120f), shift: Float = 0f): Brush {
    val c1 = parseHexColor(cfg.c1)
    val c2 = parseHexColor(cfg.c2)
    val rad = (cfg.angle.toDouble() * PI / 180.0)
    val dx = sin(rad).toFloat()
    val dy = -cos(rad).toFloat()
    val halfW = size.width / 2f
    val halfH = size.height / 2f
    val span = (size.width + size.height) * 0.5f
    val offset = (shift - 0.5f) * size.width * 0.35f
    return Brush.linearGradient(
        colors = listOf(c1, c2, c1),
        start = Offset(halfW - dx * span + offset, halfH - dy * span),
        end = Offset(halfW + dx * span + offset, halfH + dy * span),
    )
}

/**
 * Tactile FocusLab surface card with top-rim highlight and 22dp corner radius.
 */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = FocusLabRadiusCard.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = FL.colors
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (onClick != null && pressed) 0.982f else 1f
    val rimColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(backgroundColor ?: colors.bgCard)
            .border(1.dp, borderColor ?: colors.borderSoft, shape)
            .drawBehind {
                drawLine(
                    color = rimColor,
                    start = Offset(cornerRadius.toPx(), 1f),
                    end = Offset(size.width - cornerRadius.toPx(), 1f),
                    strokeWidth = 1.5f,
                )
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else Modifier
            ),
        content = content,
    )
}

/**
 * Tactile 3D bottom-lip button matching HTML `.tactile-btn`.
 */
@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = FocusLabRadiusButton.dp,
    isPrimaryCta: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = FL.colors
    val grad = FL.gradient
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(cornerRadius)
    val lipHeight = if (pressed) 1.dp else 3.dp
    val offsetY = if (pressed) 2.dp else 0.dp
    val inArena = LocalInArena.current

    val shift = if (isPrimaryCta && !inArena) {
        val tr = rememberInfiniteTransition(label = "btnGrad")
        tr.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Reverse),
            label = "shift",
        ).value
    } else 0f

    val lipColor = if (isPrimaryCta) colors.ctaLip else colors.tactileLip

    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.52f }
            .drawBehind {
                drawRoundRect(
                    color = lipColor,
                    topLeft = Offset(0f, lipHeight.toPx() + offsetY.toPx()),
                    size = Size(size.width, size.height - lipHeight.toPx()),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                )
            }
            .padding(bottom = 3.dp)
            .graphicsLayer { translationY = offsetY.toPx() }
            .clip(shape)
            .then(
                if (isPrimaryCta) {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(parseHexColor(grad.c1), parseHexColor(grad.c2)),
                            start = Offset(shift * 140f, 0f),
                            end = Offset(420f - shift * 140f, 120f),
                        )
                    )
                } else {
                    Modifier
                        .background(colors.bgCard)
                        .border(1.dp, colors.borderSoft, shape)
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        content = content,
    )
}

/**
 * Diagonal gloss sweep shine (`flBadgeGloss`) — auto-paused inside Game Arena for locked 60fps.
 */
@Composable
fun Modifier.badgeGlossShine(enabled: Boolean = true): Modifier {
    if (!enabled || LocalInArena.current) return this
    val transition = rememberInfiniteTransition(label = "badgeGloss")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glossPos",
    )
    return this.drawWithContent {
        drawContent()
        if (progress in -0.2f..1.2f) {
            val w = size.width * 0.35f
            val x = size.width * progress
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                    start = Offset(x - w, 0f),
                    end = Offset(x + w, size.height),
                )
            )
        }
    }
}
