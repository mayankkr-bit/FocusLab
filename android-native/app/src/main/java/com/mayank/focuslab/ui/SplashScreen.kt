package com.mayank.focuslab.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlin.math.min

private val SPLASH_MESSAGES = listOf(
    "Initializing cognitive modules...",
    "Calibrating focus sensors...",
    "Preparing brain trainer drills...",
    "Loading audio frequencies...",
    "Syncing lab metrics...",
    "FocusLab Ready!",
)

/**
 * Animated FocusLab splash screen matching `fl-splash` (www/index.html L1542-1577):
 * radial light background, animated beaker vector with ripples & pulsing spark,
 * progress bar, rotating status messages, ~1.8s first launch / ~0.7s repeat, tap-to-skip.
 */
@Composable
fun SplashScreen(
    isFirstLaunch: Boolean,
    onFinished: () -> Unit,
) {
    var progress by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    val finishNow = {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    LaunchedEffect(isFirstLaunch) {
        val stepDelayMs = if (isFirstLaunch) 18L else 7L
        while (progress < 100 && !finished) {
            delay(stepDelayMs)
            progress += 1
        }
        if (!finished) {
            delay(120L)
            finishNow()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
    val sparkScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "spark",
    )
    val ripple by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple",
    )

    val msgIndex = min(SPLASH_MESSAGES.lastIndex, ((progress / 100f) * SPLASH_MESSAGES.size).toInt())
    val statusText = if (progress < 100) "${SPLASH_MESSAGES[msgIndex]} $progress%" else SPLASH_MESSAGES.last()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFF1F5F9)),
                    radius = 1200f,
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = finishNow,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                // Expanding concentric ripple rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension * 0.49f
                    for (i in 0..1) {
                        val p = (ripple + i * 0.5f) % 1f
                        drawCircle(
                            color = Color(0xFFDC2626).copy(alpha = (1f - p) * 0.22f),
                            radius = maxR * (0.42f + p * 0.58f),
                            center = c,
                            style = Stroke(width = 2.5f),
                        )
                    }
                }
                // Animated beaker + spark logo matching HTML SVG verbatim
                FocusLabFlaskLogo(
                    modifier = Modifier.size(88.dp),
                    sparkScale = sparkScale,
                    accentColor = Color(0xFFDC2626),
                    strokeColor = Color(0xFF0F172A),
                    fillColor = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFF0F172A), fontWeight = FontWeight.ExtraBold)) {
                        append("Focus")
                    }
                    withStyle(SpanStyle(color = Color(0xFFDC2626), fontWeight = FontWeight.ExtraBold)) {
                        append("Lab")
                    }
                },
                fontFamily = PlusJakartaSans,
                fontSize = 32.sp,
                letterSpacing = (-0.9).sp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Focus & Brain Trainer",
                fontFamily = PlusJakartaSans,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B),
                letterSpacing = 0.8.sp,
            )

            Spacer(modifier = Modifier.height(34.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFFE2E8F0)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((progress / 100f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFDC2626), Color(0xFFF97316))
                            )
                        ),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = statusText,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF475569),
            )
        }
    }
}

@Composable
fun FocusLabFlaskLogo(
    modifier: Modifier = Modifier,
    sparkScale: Float = 1f,
    accentColor: Color = Color(0xFFDC2626),
    strokeColor: Color = Color(0xFF0F172A),
    fillColor: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 100f

        // Spark above flask
        val cx = 50f * sx
        val cy = 15.2f * sy
        val spark = Path().apply {
            moveTo(cx, cy - 11.2f * sparkScale * sy)
            lineTo(cx + 3.2f * sparkScale * sx, cy - 3.2f * sparkScale * sy)
            lineTo(cx + 11f * sparkScale * sx, cy)
            lineTo(cx + 3.2f * sparkScale * sx, cy + 3.2f * sparkScale * sy)
            lineTo(cx, cy + 11.2f * sparkScale * sy)
            lineTo(cx - 3.2f * sparkScale * sx, cy + 3.2f * sparkScale * sy)
            lineTo(cx - 11f * sparkScale * sx, cy)
            lineTo(cx - 3.2f * sparkScale * sx, cy - 3.2f * sparkScale * sy)
            close()
        }
        drawPath(spark, color = accentColor)

        // Flask body outline
        val flask = Path().apply {
            moveTo(38f * sx, 30f * sy)
            lineTo(62f * sx, 30f * sy)
            moveTo(41f * sx, 30f * sy)
            lineTo(41f * sx, 42f * sy)
            lineTo(20f * sx, 84f * sy)
            cubicTo(19f * sx, 88f * sy, 21.5f * sx, 92f * sy, 25.4f * sx, 92f * sy)
            lineTo(74.6f * sx, 92f * sy)
            cubicTo(78.5f * sx, 92f * sy, 81f * sx, 88f * sy, 80f * sx, 84f * sy)
            lineTo(59f * sx, 42f * sy)
            lineTo(59f * sx, 30f * sy)
        }
        drawPath(flask, color = fillColor)
        drawPath(
            flask,
            color = strokeColor,
            style = Stroke(width = 5f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Liquid wave inside flask
        val liquid = Path().apply {
            moveTo(29.5f * sx, 64f * sy)
            cubicTo(38f * sx, 59f * sy, 44f * sx, 65f * sy, 52f * sx, 63f * sy)
            cubicTo(60f * sx, 61f * sy, 66f * sx, 65f * sy, 70.5f * sx, 64f * sy)
            lineTo(77f * sx, 83.5f * sy)
            cubicTo(77.5f * sx, 86f * sy, 76f * sx, 88f * sy, 74.2f * sx, 88f * sy)
            lineTo(25.8f * sx, 88f * sy)
            cubicTo(24f * sx, 88f * sy, 22.5f * sx, 86f * sy, 23f * sx, 83.5f * sy)
            close()
        }
        drawPath(liquid, color = accentColor)

        // Target reticle inside liquid
        drawCircle(
            color = Color.White,
            radius = 9.5f * sx,
            center = Offset(50f * sx, 74f * sy),
            style = Stroke(width = 2.6f * sx),
        )
        drawCircle(
            color = Color.White,
            radius = 3.4f * sx,
            center = Offset(50f * sx, 74f * sy),
        )
    }
}
