package com.mayank.focuslab.drills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.data.StageAiTwist
import com.mayank.focuslab.engine.AdaptiveMod
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.PlusJakartaSans
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Shared runtime configuration passed to every native Compose drill.
 */
data class DrillSessionConfig(
    val gameId: String,
    val stage: Int,
    val subLevel: Int,
    val bossMode: Boolean,
    val practiceMode: Boolean,
    val twist: StageAiTwist?,
    val adaptive: AdaptiveMod,
    val sound: SoundHapticsEngine,
    val onHudUpdate: (stepText: String, timerText: String) -> Unit,
    val onComplete: (DrillRunMetrics) -> Unit,
)

@Composable
fun DrillPromptBanner(
    text: String,
    accentHighlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = FL.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (accentHighlight) colors.accentSoft else colors.bgSubtle)
            .border(
                1.dp,
                if (accentHighlight) colors.borderAccent else colors.borderSoft,
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = PlusJakartaSans,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (accentHighlight) colors.accent else colors.textMain,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Sub-stepped 2D elastic rigid-body orb model shared by `conc_4` (Orbital Lock)
 * and `conc_10` (Shadow Tracker) with speed regulation, angular spin swap, trails,
 * spark rings, and specular radial shading.
 */
class ElasticOrb(
    val id: Int,
    val isTarget: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    var angle: Float = 0f,
    var spin: Float = 0f,
    val trail: ArrayDeque<Offset> = ArrayDeque(),
)

class SparkRing(
    val x: Float,
    val y: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.36f,
    val color: Color = Color(0xFFF59E0B),
)

class OcclusionWall(
    val xFrac: Float,
    val yFrac: Float,
    val wFrac: Float,
    val hFrac: Float,
)

object OrbPhysics {
    const val MAX_DT = 0.05f
    private const val SUB_STEPS = 4

    fun createOrbs(
        count: Int,
        targetCount: Int,
        width: Float,
        height: Float,
        radius: Float,
        speed: Float,
        rng: Random = Random.Default,
    ): MutableList<ElasticOrb> {
        val list = mutableListOf<ElasticOrb>()
        var attempts = 0
        while (list.size < count && attempts < 600) {
            attempts++
            val x = radius + 8f + rng.nextFloat() * max(1f, width - (radius + 8f) * 2f)
            val y = radius + 8f + rng.nextFloat() * max(1f, height - (radius + 8f) * 2f)
            if (list.any { hypot(it.x - x, it.y - y) < radius * 2.35f }) continue
            val ang = rng.nextFloat() * (Math.PI * 2.0).toFloat()
            list += ElasticOrb(
                id = list.size,
                isTarget = list.size < targetCount,
                x = x,
                y = y,
                vx = kotlin.math.cos(ang) * speed,
                vy = kotlin.math.sin(ang) * speed,
                radius = radius,
                spin = (rng.nextFloat() - 0.5f) * 2.6f,
            )
        }
        return list
    }

    fun step(
        orbs: List<ElasticOrb>,
        sparks: MutableList<SparkRing>,
        dtRaw: Float,
        width: Float,
        height: Float,
        targetSpeed: Float,
    ) {
        val dt = dtRaw.coerceIn(0f, MAX_DT)
        val subDt = dt / SUB_STEPS
        repeat(SUB_STEPS) {
            // Move & wall bounce
            for (o in orbs) {
                o.x += o.vx * subDt
                o.y += o.vy * subDt
                o.angle += o.spin * subDt
                if (o.x - o.radius < 0f) {
                    o.x = o.radius
                    o.vx = kotlin.math.abs(o.vx)
                } else if (o.x + o.radius > width) {
                    o.x = width - o.radius
                    o.vx = -kotlin.math.abs(o.vx)
                }
                if (o.y - o.radius < 0f) {
                    o.y = o.radius
                    o.vy = kotlin.math.abs(o.vy)
                } else if (o.y + o.radius > height) {
                    o.y = height - o.radius
                    o.vy = -kotlin.math.abs(o.vy)
                }
            }
            // Pairwise elastic collisions with positional correction & spin swap
            for (i in 0 until orbs.size) {
                for (j in i + 1 until orbs.size) {
                    val a = orbs[i]
                    val b = orbs[j]
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = a.radius + b.radius
                    if (dist < minDist && dist > 0.0001f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.5f
                        a.x -= nx * overlap
                        a.y -= ny * overlap
                        b.x += nx * overlap
                        b.y += ny * overlap
                        val dvx = a.vx - b.vx
                        val dvy = a.vy - b.vy
                        val relVel = dvx * nx + dvy * ny
                        if (relVel > 0f) {
                            a.vx -= relVel * nx
                            a.vy -= relVel * ny
                            b.vx += relVel * nx
                            b.vy += relVel * ny
                            // Angular spin swap on impact
                            val tmp = a.spin
                            a.spin = b.spin * 0.96f
                            b.spin = tmp * 0.96f
                            if (sparks.size < 18) {
                                sparks += SparkRing(
                                    x = (a.x + b.x) * 0.5f,
                                    y = (a.y + b.y) * 0.5f,
                                )
                            }
                        }
                    }
                }
            }
            // Speed regulation so orbs never stall or explode
            for (o in orbs) {
                val spd = hypot(o.vx, o.vy)
                if (spd > 0.001f) {
                    val blended = spd + (targetSpeed - spd) * 0.08f
                    val scale = blended / spd
                    o.vx *= scale
                    o.vy *= scale
                }
            }
        }
        // Record trails
        for (o in orbs) {
            o.trail.addLast(Offset(o.x, o.y))
            while (o.trail.size > 8) o.trail.removeFirst()
        }
        // Update spark rings
        val it = sparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.age += dt
            if (s.age >= s.maxAge) it.remove()
        }
    }

    fun DrawScope.drawOrb(
        orb: ElasticOrb,
        highlightColor: Color,
        neutralColor: Color,
        showAsTarget: Boolean,
        selected: Boolean = false,
        alpha: Float = 1f,
    ) {
        val baseColor = if (showAsTarget || selected) highlightColor else neutralColor
        // Motion trail
        if (orb.trail.size >= 2) {
            orb.trail.forEachIndexed { idx, pt ->
                val frac = (idx + 1f) / orb.trail.size
                drawCircle(
                    color = baseColor.copy(alpha = frac * 0.16f * alpha),
                    radius = orb.radius * (0.45f + frac * 0.4f),
                    center = pt,
                )
            }
        }
        // 3D specular radial shading
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f * alpha),
                    baseColor.copy(alpha = alpha),
                    Color.Black.copy(alpha = 0.35f * alpha),
                ),
                center = Offset(orb.x - orb.radius * 0.32f, orb.y - orb.radius * 0.32f),
                radius = orb.radius * 1.45f,
            ),
            radius = orb.radius,
            center = Offset(orb.x, orb.y),
        )
        if (selected || showAsTarget) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * alpha),
                radius = orb.radius + 4f,
                center = Offset(orb.x, orb.y),
                style = Stroke(width = 3f),
            )
        }
    }

    fun DrawScope.drawSparkRings(sparks: List<SparkRing>) {
        for (s in sparks) {
            val p = (s.age / s.maxAge).coerceIn(0f, 1f)
            drawCircle(
                color = s.color.copy(alpha = (1f - p) * 0.55f),
                radius = 6f + p * 26f,
                center = Offset(s.x, s.y),
                style = Stroke(width = 2.5f * (1f - p * 0.6f)),
            )
        }
    }
}
