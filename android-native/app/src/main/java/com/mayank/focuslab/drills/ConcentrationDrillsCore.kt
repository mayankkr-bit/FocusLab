package com.mayank.focuslab.drills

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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.drills.OrbPhysics.drawOrb
import com.mayank.focuslab.drills.OrbPhysics.drawSparkRings
import com.mayank.focuslab.engine.AdaptiveDifficultyEngine
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.TactileButton
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * conc_1 (Schulte Grid) & conc_5 (Reverse Schulte)
 * Supports AI twists: MIRRORED_AXIS, COUNTER_ORBITAL, CAMOUFLAGE_DECAY.
 */
@Composable
fun SchulteGridDrill(config: DrillSessionConfig, reverse: Boolean) {
    val colors = FL.colors
    val size = remember(config.stage) {
        when {
            config.stage <= 2 -> 3
            config.stage <= 6 -> 4
            else -> 5
        }
    }
    val total = size * size
    val numbers = remember(config.gameId, config.stage) { (1..total).shuffled() }
    var nextTarget by remember { mutableIntStateOf(if (reverse) total else 1) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastTapAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }
    var flashBadIdx by remember { mutableIntStateOf(-1) }
    var completed by remember { mutableStateOf(false) }

    val hasMirror = config.twist?.id == "MIRRORED_AXIS"
    val hasOrbit = config.twist?.id == "COUNTER_ORBITAL"
    val hasCamo = config.twist?.id == "CAMOUFLAGE_DECAY"

    val anim = rememberInfiniteTransition(label = "schulteTwist")
    val orbitDeg by anim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(AdaptiveDifficultyEngine.scaleTimeMs(9000L, config.adaptive, 4000L, 14000L).toInt(), easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "orbit",
    )
    val camoAlpha by anim.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "camo",
    )

    LaunchedEffect(nextTarget, completed) {
        val elapsedSec = (System.currentTimeMillis() - startedAt) / 1000.0
        config.onHudUpdate(
            stepText = if (reverse) "Find $nextTarget → 1" else "Find $nextTarget / $total",
            timerText = if (config.practiceMode) "∞" else String.format("%.1fs", elapsedSec),
        )
    }

    LaunchedEffect(flashBadIdx) {
        if (flashBadIdx >= 0) {
            delay(260)
            flashBadIdx = -1
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DrillPromptBanner(
            text = if (reverse) "Tap descending: $nextTarget down to 1" else "Tap ascending: $nextTarget up to $total",
            accentHighlight = hasMirror || hasOrbit || hasCamo,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    if (hasMirror) scaleX = -1f
                    if (hasOrbit) rotationZ = orbitDeg * 0.08f
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until size) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val n = numbers[idx]
                            val cleared = if (reverse) n > nextTarget else n < nextTarget
                            val isBad = flashBadIdx == idx
                            val cellAlpha = when {
                                cleared -> 0.28f
                                hasCamo -> camoAlpha
                                else -> 1f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .alpha(cellAlpha)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isBad -> colors.accentSoft
                                            cleared -> colors.emeraldSoft
                                            else -> colors.bgCard
                                        }
                                    )
                                    .border(
                                        1.5.dp,
                                        when {
                                            isBad -> colors.accent
                                            cleared -> colors.emerald.copy(alpha = 0.4f)
                                            else -> colors.borderSoft
                                        },
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable(enabled = !cleared && !completed) {
                                        val now = System.currentTimeMillis()
                                        if (n == nextTarget) {
                                            rts.add((now - lastTapAt).toDouble())
                                            lastTapAt = now
                                            correct++
                                            config.sound.tap(correct)
                                            val done = if (reverse) nextTarget == 1 else nextTarget == total
                                            if (done) {
                                                completed = true
                                                val durSec = max(0.5, (now - startedAt) / 1000.0)
                                                val okSec = total * 1.45 * config.adaptive.paceMult
                                                val fastSec = total * 0.65 * config.adaptive.paceMult
                                                val spdEff = ((okSec - durSec) / max(1.0, okSec - fastSec)).coerceIn(0.0, 1.0)
                                                config.onComplete(
                                                    DrillRunMetrics(
                                                        gameId = config.gameId,
                                                        stage = config.stage,
                                                        subLevel = config.subLevel,
                                                        correctActions = correct,
                                                        wrongActions = wrong,
                                                        speedEfficiency = spdEff,
                                                        durationSec = durSec,
                                                        responseTimesMs = rts.toList(),
                                                        primaryResult = String.format("%.2fs", durSec),
                                                        speedLabel = "Grid Clear",
                                                        practiceMode = config.practiceMode,
                                                    )
                                                )
                                            } else {
                                                nextTarget += if (reverse) -1 else 1
                                            }
                                        } else {
                                            wrong++
                                            flashBadIdx = idx
                                            config.sound.softMiss()
                                            if (config.bossMode && !config.practiceMode) {
                                                completed = true
                                                config.onComplete(
                                                    DrillRunMetrics(
                                                        gameId = config.gameId, stage = config.stage,
                                                        subLevel = config.subLevel, correctActions = correct,
                                                        wrongActions = wrong, bossFailed = true,
                                                        primaryResult = "$correct / $total",
                                                    )
                                                )
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$n",
                                    fontFamily = JetBrainsMono,
                                    fontSize = if (size >= 5) 18.sp else 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (cleared) colors.emerald else colors.textMain,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * conc_2: Excess Filter — tap the unique duplicate/target symbol inside a noisy grid.
 */
@Composable
fun ExcessFilterDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = remember(config.stage) { min(10, 5 + config.stage) }
    val symbols = listOf("◆", "●", "▲", "■", "★", "✦", "⬟", "✚")
    var round by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var roundStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    val board = remember(round) {
        val dup = symbols.random()
        val others = (symbols - dup).shuffled()
        val items = mutableListOf(dup, dup)
        repeat(10) { items += others[it % others.size] }
        val shuffled = items.shuffled()
        dup to shuffled
    }

    LaunchedEffect(round) {
        config.onHudUpdate("Round ${round + 1} / $rounds", if (config.practiceMode) "∞" else "Filter")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DrillPromptBanner("Tap the symbol that appears TWICE")

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            board.second.chunked(3).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { sym ->
                        TactileButton(
                            onClick = {
                                val now = System.currentTimeMillis()
                                rts.add((now - roundStart).toDouble())
                                roundStart = now
                                if (sym == board.first) {
                                    correct++
                                    config.sound.tap(round)
                                    if (round + 1 >= rounds) {
                                        val mean = if (rts.isNotEmpty()) rts.average() else 2500.0
                                        config.onComplete(
                                            DrillRunMetrics(
                                                gameId = config.gameId, stage = config.stage,
                                                subLevel = config.subLevel, correctActions = correct,
                                                wrongActions = wrong,
                                                speedEfficiency = (1.0 - mean / 4500.0).coerceIn(0.0, 1.0),
                                                responseTimesMs = rts.toList(),
                                                primaryResult = "$correct / $rounds",
                                                practiceMode = config.practiceMode,
                                            )
                                        )
                                    } else round++
                                } else {
                                    wrong++
                                    config.sound.softMiss()
                                    if (config.bossMode && !config.practiceMode) {
                                        config.onComplete(
                                            DrillRunMetrics(
                                                gameId = config.gameId, stage = config.stage,
                                                subLevel = config.subLevel, correctActions = correct,
                                                wrongActions = wrong, bossFailed = true,
                                                primaryResult = "$correct / $rounds",
                                            )
                                        )
                                    } else if (round + 1 >= rounds) {
                                        val mean = if (rts.isNotEmpty()) rts.average() else 2500.0
                                        config.onComplete(
                                            DrillRunMetrics(
                                                gameId = config.gameId, stage = config.stage,
                                                subLevel = config.subLevel, correctActions = correct,
                                                wrongActions = wrong,
                                                speedEfficiency = (1.0 - mean / 4500.0).coerceIn(0.0, 1.0),
                                                responseTimesMs = rts.toList(),
                                                primaryResult = "$correct / $rounds",
                                                practiceMode = config.practiceMode,
                                            )
                                        )
                                    } else round++
                                }
                            },
                            modifier = Modifier.weight(1f).height(76.dp),
                        ) {
                            Text(
                                text = sym,
                                fontSize = 30.sp,
                                color = colors.textMain,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * conc_3: Chrono-10 — internal time estimation stopwatch drill.
 */
@Composable
fun Chrono10Drill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = 4
    val targetSec = remember(config.stage) { (4 + (config.stage % 7)).toDouble() }
    var round by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var startMs by remember { mutableLongStateOf(0L) }
    var elapsedDisplay by remember { mutableStateOf(0.0) }
    var lastErrorMs by remember { mutableStateOf<Double?>(null) }
    val errorsMs = remember { mutableDoubleListOf() }

    LaunchedEffect(running) {
        while (running) {
            elapsedDisplay = (System.currentTimeMillis() - startMs) / 1000.0
            delay(50)
        }
    }

    LaunchedEffect(round) {
        config.onHudUpdate("Round ${round + 1} / $rounds", "${targetSec.toInt()}s target")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        DrillPromptBanner("Stop the hidden clock at EXACTLY ${targetSec.toInt()}.0 seconds")

        Box(
            modifier = Modifier
                .size(190.dp)
                .clip(CircleShape)
                .background(if (running) colors.accentSoft else colors.bgSubtle)
                .border(3.dp, if (running) colors.accent else colors.borderSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when {
                    running && elapsedDisplay > 1.2 -> "??.??"
                    running -> String.format("%.2fs", elapsedDisplay)
                    lastErrorMs != null -> String.format("±%.0fms", lastErrorMs!!)
                    else -> "${targetSec.toInt()}.00s"
                },
                fontFamily = JetBrainsMono,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (running) colors.accent else colors.textMain,
            )
        }

        TactileButton(
            onClick = {
                if (!running) {
                    startMs = System.currentTimeMillis()
                    elapsedDisplay = 0.0
                    running = true
                    config.sound.tap(0)
                } else {
                    val actualMs = (System.currentTimeMillis() - startMs).toDouble()
                    val errMs = abs(actualMs - targetSec * 1000.0)
                    running = false
                    lastErrorMs = errMs
                    errorsMs.add(errMs)
                    if (errMs <= 650.0) config.sound.tap(3) else config.sound.softMiss()
                    if (round + 1 >= rounds) {
                        val avgErr = errorsMs.average()
                        val acc = (100.0 - (avgErr / (targetSec * 1000.0)) * 180.0).coerceIn(10.0, 100.0)
                        val goodHits = errorsMs.count { it <= 900.0 }
                        config.onComplete(
                            DrillRunMetrics(
                                gameId = config.gameId, stage = config.stage,
                                subLevel = config.subLevel,
                                correctActions = max(1, goodHits),
                                wrongActions = rounds - goodHits,
                                accuracyOverridePct = acc,
                                speedEfficiency = (1.0 - avgErr / 1500.0).coerceIn(0.0, 1.0),
                                primaryResult = "±${avgErr.toInt()}ms avg",
                                speedLabel = "Timing Error",
                                practiceMode = config.practiceMode,
                            )
                        )
                    } else round++
                }
            },
            isPrimaryCta = true,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(
                text = if (running) "STOP AT ${targetSec.toInt()}.0s" else "START TIMER",
                fontFamily = PlusJakartaSans,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/**
 * conc_4 (Orbital Lock) & conc_10 (Shadow Tracker)
 * Full sub-stepped 2D elastic rigid-body orb physics with specular radial shading,
 * trails, spark rings, spin swap, and foreground occlusion walls (`conc_10`).
 */
@Composable
fun ElasticOrbTrackingDrill(config: DrillSessionConfig, enableWalls: Boolean) {
    val colors = FL.colors
    val totalRounds = remember(config.stage, enableWalls) {
        if (enableWalls) min(6, 3 + config.stage / 5) else min(5, 3 + config.stage / 4)
    }
    val totalOrbs = if (enableWalls) 10 else min(9, 6 + config.stage / 3)
    val targetCount = if (enableWalls) (if (config.stage <= 7) 3 else 4) else min(4, 2 + config.stage / 4)
    val speedPx = AdaptiveDifficultyEngine.scaleSpeed((110 + config.stage * 14).toFloat(), config.adaptive, 85f, 320f)
    val moveDurationMs = if (enableWalls) 4200L + min(3000L, config.stage * 150L) else 3800L

    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("memorize") } // memorize, move, pick
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var canvasW by remember { mutableFloatStateOf(340f) }
    var canvasH by remember { mutableFloatStateOf(340f) }
    val selectedIds = remember { mutableStateListOf<Int>() }
    val sparks = remember { mutableStateListOf<SparkRing>() }
    var orbs by remember { mutableStateOf<List<ElasticOrb>>(emptyList()) }
    val orbRadius = with(LocalDensity.current) { if (enableWalls) 17.dp.toPx() else 20.dp.toPx() }
    val walls = remember(enableWalls, config.stage) {
        if (!enableWalls) emptyList()
        else if (config.stage >= 9) listOf(
            OcclusionWall(0.18f, 0.28f, 0.22f, 0.44f),
            OcclusionWall(0.60f, 0.28f, 0.22f, 0.44f),
        ) else if (config.stage >= 4) listOf(
            OcclusionWall(0.36f, 0.24f, 0.28f, 0.52f),
        ) else emptyList()
    }

    LaunchedEffect(round, canvasW, canvasH) {
        if (canvasW < 100f || canvasH < 100f) return@LaunchedEffect
        selectedIds.clear()
        sparks.clear()
        orbs = OrbPhysics.createOrbs(totalOrbs, targetCount, canvasW, canvasH, orbRadius, speedPx)
        phase = "memorize"
        config.onHudUpdate("Round ${round + 1}/$totalRounds", "Memorize $targetCount")
        delay(1700L)
        phase = "move"
        config.onHudUpdate("Round ${round + 1}/$totalRounds", "Track...")
        val start = System.currentTimeMillis()
        var lastNs = 0L
        while (System.currentTimeMillis() - start < moveDurationMs) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    OrbPhysics.step(orbs, sparks, dt, canvasW, canvasH, speedPx)
                }
                lastNs = ns
            }
        }
        phase = "pick"
        config.onHudUpdate("Round ${round + 1}/$totalRounds", "Pick $targetCount")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner(
            text = when (phase) {
                "memorize" -> "Memorize the $targetCount glowing red targets"
                "move" -> if (enableWalls) "Follow targets behind the walls" else "Keep tracking all $targetCount targets"
                else -> "Tap the $targetCount target orbs (${selectedIds.size}/$targetCount)"
            },
            accentHighlight = phase == "memorize",
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgCard)
                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(20.dp)),
        ) {
            val wPx = with(LocalDensity.current) { maxWidth.toPx() }
            val hPx = with(LocalDensity.current) { maxHeight.toPx() }
            LaunchedEffect(wPx, hPx) {
                canvasW = wPx
                canvasH = hPx
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(phase, orbs) {
                        if (phase != "pick") return@pointerInput
                        detectTapGestures { tap ->
                            val hit = orbs.firstOrNull { hypot(it.x - tap.x, it.y - tap.y) <= it.radius * 1.45f }
                                ?: return@detectTapGestures
                            if (selectedIds.contains(hit.id)) return@detectTapGestures
                            selectedIds.add(hit.id)
                            if (hit.isTarget) {
                                correct++
                                config.sound.tap(selectedIds.size)
                            } else {
                                wrong++
                                config.sound.softMiss()
                                if (config.bossMode && !config.practiceMode) {
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage,
                                            subLevel = config.subLevel, correctActions = correct,
                                            wrongActions = wrong, bossFailed = true,
                                            primaryResult = "$correct targets",
                                        )
                                    )
                                    return@detectTapGestures
                                }
                            }
                            if (selectedIds.size >= targetCount) {
                                if (round + 1 >= totalRounds) {
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage,
                                            subLevel = config.subLevel, correctActions = correct,
                                            wrongActions = wrong, speedEfficiency = 0.78,
                                            primaryResult = "$correct / ${totalRounds * targetCount}",
                                            practiceMode = config.practiceMode,
                                        )
                                    )
                                } else {
                                    round++
                                }
                            }
                        }
                    },
            ) {
                drawSparkRings(sparks)
                for (o in orbs) {
                    val showTarget = phase == "memorize" && o.isTarget
                    val isSelected = selectedIds.contains(o.id)
                    val color = if (isSelected && !o.isTarget) colors.amber else colors.accent
                    drawOrb(
                        orb = o,
                        highlightColor = color,
                        neutralColor = colors.textSub,
                        showAsTarget = showTarget,
                        selected = isSelected,
                    )
                }
                // Foreground occlusion walls (`conc_10` Shadow Tracker)
                if (enableWalls && phase == "move") {
                    for (w in walls) {
                        drawRoundRect(
                            color = colors.bgElevated.copy(alpha = 0.96f),
                            topLeft = Offset(size.width * w.xFrac, size.height * w.yFrac),
                            size = androidx.compose.ui.geometry.Size(size.width * w.wFrac, size.height * w.hFrac),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * conc_6: Peripheral Count — count outer-ring target flashes while maintaining center fixation.
 */
@Composable
fun PeripheralCountDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(8, 4 + config.stage / 2)
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("flash") }
    var targetCount by remember { mutableIntStateOf(0) }
    var activeSlot by remember { mutableIntStateOf(-1) }
    var isDecoy by remember { mutableStateOf(false) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        phase = "flash"
        val flashes = Random.nextInt(4, 9 + min(4, config.stage / 3))
        var trueCount = 0
        val useDecoys = config.twist?.id == "PHANTOM_DECOYS"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Watch edges")
        delay(500)
        repeat(flashes) {
            val decoy = useDecoys && Random.nextFloat() < 0.30f
            isDecoy = decoy
            if (!decoy) trueCount++
            activeSlot = Random.nextInt(8)
            delay(AdaptiveDifficultyEngine.scaleTimeMs(320L, config.adaptive, 180L, 520L))
            activeSlot = -1
            delay(210)
        }
        targetCount = trueCount
        phase = "answer"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Count?")
    }

    val options = remember(targetCount, phase) {
        val set = mutableSetOf(targetCount)
        while (set.size < 4) set += max(1, targetCount + Random.nextInt(-2, 3))
        set.shuffled()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DrillPromptBanner(if (phase == "flash") "Keep eyes on center · count RED flashes" else "How many RED flashes appeared?")

        Box(modifier = Modifier.size(230.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val ringR = size.minDimension * 0.40f
                drawCircle(color = colors.accent, radius = 10f, center = c)
                for (i in 0 until 8) {
                    val ang = i * (Math.PI * 2.0 / 8.0)
                    val pt = Offset(
                        c.x + (kotlin.math.cos(ang) * ringR).toFloat(),
                        c.y + (kotlin.math.sin(ang) * ringR).toFloat(),
                    )
                    val lit = i == activeSlot
                    drawCircle(
                        color = when {
                            lit && isDecoy -> colors.amber
                            lit -> colors.accent
                            else -> colors.bgSubtle
                        },
                        radius = if (lit) 22f else 13f,
                        center = pt,
                    )
                }
            }
        }

        if (phase == "answer") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                options.forEach { opt ->
                    TactileButton(
                        onClick = {
                            if (opt == targetCount) {
                                correct++
                                config.sound.tap(round)
                                if (round + 1 >= rounds) {
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage,
                                            subLevel = config.subLevel, correctActions = correct,
                                            wrongActions = wrong, speedEfficiency = 0.76,
                                            primaryResult = "$correct / $rounds",
                                            practiceMode = config.practiceMode,
                                        )
                                    )
                                } else round++
                            } else {
                                wrong++
                                config.sound.softMiss()
                                if (config.bossMode && !config.practiceMode) {
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage,
                                            subLevel = config.subLevel, correctActions = correct,
                                            wrongActions = wrong, bossFailed = true,
                                        )
                                    )
                                } else if (round + 1 >= rounds) {
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage,
                                            subLevel = config.subLevel, correctActions = correct,
                                            wrongActions = wrong, speedEfficiency = 0.76,
                                            primaryResult = "$correct / $rounds",
                                            practiceMode = config.practiceMode,
                                        )
                                    )
                                } else round++
                            }
                        },
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Text("$opt", fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}
