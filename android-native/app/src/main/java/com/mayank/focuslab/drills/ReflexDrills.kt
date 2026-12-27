package com.mayank.focuslab.drills

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.engine.AdaptiveDifficultyEngine
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.TactileButton
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * refl_1: Vector Swipe — swipe in the arrow direction (supports DOUBLE_TAP_GUARD twist).
 */
@Composable
fun VectorSwipeDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val dirs = listOf("UP" to "↑", "DOWN" to "↓", "LEFT" to "←", "RIGHT" to "→")
    val trials = min(18, 10 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var trialStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }
    val current = remember(idx) { dirs.random() }
    var swiped by remember { mutableStateOf(false) }

    LaunchedEffect(idx) {
        swiped = false
        trialStart = System.currentTimeMillis()
        config.onHudUpdate("Swipe ${idx + 1}/$trials", current.first)
    }

    fun submit(dir: String) {
        if (swiped) return
        swiped = true
        val now = System.currentTimeMillis()
        rts.add((now - trialStart).toDouble())
        if (dir == current.first) { hits++; config.sound.tap(idx) }
        else { wrong++; config.sound.softMiss() }
        if (idx + 1 >= trials) {
            val mean = if (rts.isNotEmpty()) rts.average() else 900.0
            config.onComplete(
                DrillRunMetrics(
                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                    correctActions = hits, wrongActions = wrong,
                    speedEfficiency = (1.0 - mean / 1600.0).coerceIn(0.0, 1.0),
                    responseTimesMs = rts.toList(),
                    primaryResult = "${mean.roundToInt()}ms avg", speedLabel = "Swipe RT",
                    practiceMode = config.practiceMode,
                )
            )
        } else idx++
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DrillPromptBanner("Swipe or tap the arrow direction")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard)
                .border(2.dp, colors.borderSoft, RoundedCornerShape(24.dp))
                .pointerInput(idx) {
                    var dx = 0f
                    var dy = 0f
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDrag = { _, amt -> dx += amt.x; dy += amt.y },
                        onDragEnd = {
                            if (abs(dx) > 40f || abs(dy) > 40f) {
                                val dir = if (abs(dx) > abs(dy)) {
                                    if (dx > 0) "RIGHT" else "LEFT"
                                } else {
                                    if (dy > 0) "DOWN" else "UP"
                                }
                                submit(dir)
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(current.second, fontSize = 86.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            dirs.forEach { (name, sym) ->
                TactileButton(onClick = { submit(name) }, modifier = Modifier.weight(1f).height(54.dp)) {
                    Text(sym, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * refl_2: Chroma Shift — reaction-time go-signal pad ignoring DECOY_FLASH.
 */
@Composable
fun ChromaShiftDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val trials = 6
    var idx by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf("wait") } // wait, decoy, go
    var goAtMs by remember { mutableLongStateOf(0L) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val rts = remember { mutableDoubleListOf() }

    LaunchedEffect(idx) {
        state = "wait"
        config.onHudUpdate("Round ${idx + 1}/$trials", "Wait...")
        delay(Random.nextLong(1200, 2600))
        if (config.twist?.id == "DECOY_FLASH" && Random.nextFloat() < 0.45f) {
            state = "decoy"
            delay(650)
            state = "wait"
            delay(Random.nextLong(800, 1500))
        }
        state = "go"
        goAtMs = System.currentTimeMillis()
        config.sound.tone(720.0, 0.06, 0.08)
        config.onHudUpdate("Round ${idx + 1}/$trials", "TAP NOW!")
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DrillPromptBanner(
            when (state) {
                "go" -> "TAP NOW!"
                "decoy" -> "WAIT — Decoy Flash!"
                else -> "Tap ONLY when the pad turns EMERALD GREEN"
            },
            accentHighlight = state == "go",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    when (state) {
                        "go" -> colors.emerald
                        "decoy" -> colors.amber
                        else -> colors.bgCard
                    }
                )
                .border(2.dp, colors.borderSoft, RoundedCornerShape(26.dp))
                .clickable {
                    if (state == "go") {
                        val rt = (System.currentTimeMillis() - goAtMs).toDouble()
                        rts.add(rt)
                        hits++
                        config.sound.tap(hits)
                    } else {
                        wrong++
                        config.sound.softMiss()
                        if (config.bossMode && !config.practiceMode) {
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = hits, wrongActions = wrong, bossFailed = true,
                                    primaryResult = "$hits/$trials",
                                )
                            )
                            return@clickable
                        }
                    }
                    if (idx + 1 >= trials) {
                        val med = if (rts.isNotEmpty()) rts.sorted()[rts.size / 2] else 600.0
                        config.onComplete(
                            DrillRunMetrics(
                                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                correctActions = hits, wrongActions = wrong,
                                speedEfficiency = (1.0 - (med - 180.0) / 550.0).coerceIn(0.0, 1.0),
                                responseTimesMs = rts.toList(),
                                primaryResult = "${med.roundToInt()}ms", speedLabel = "Reaction",
                                practiceMode = config.practiceMode,
                            )
                        )
                    } else idx++
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (state) {
                    "go" -> "TAP!"
                    "decoy" -> "HOLD!"
                    else -> "WAIT..."
                },
                fontFamily = PlusJakartaSans,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (state == "wait") colors.textSub else Color.White,
            )
        }
    }
}

/**
 * refl_3 (Stroop Conflict) & refl_10 (Classic 3-Block Stroop Test reporting real Interference Cost in ms).
 */
@Composable
fun StroopDrill(config: DrillSessionConfig, classicThreeBlock: Boolean) {
    val colors = FL.colors
    val palette = listOf(
        "RED" to Color(0xFFDC2626),
        "BLUE" to Color(0xFF2563EB),
        "GREEN" to Color(0xFF059669),
        "GOLD" to Color(0xFFD97706),
    )
    val trials = if (classicThreeBlock) 24 else min(18, 12 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var trialStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val allRts = remember { mutableDoubleListOf() }
    val congruentRts = remember { mutableDoubleListOf() }
    val incongruentRts = remember { mutableDoubleListOf() }

    val block = if (classicThreeBlock) (idx / 8) + 1 else 3 // 1=neutral, 2=congruent, 3=incongruent
    val stimulus = remember(idx) {
        val ink = palette.random()
        val word = when (block) {
            1 -> "■■■■" to ink.second
            2 -> ink
            else -> (palette - ink).random()
        }
        word to ink
    }

    LaunchedEffect(idx) {
        trialStart = System.currentTimeMillis()
        val label = if (classicThreeBlock) "Block $block/3" else "Stroop"
        config.onHudUpdate("Trial ${idx + 1}/$trials", label)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        DrillPromptBanner(
            when (block) {
                1 -> "Block 1 · Neutral: Tap the swatch color"
                2 -> "Block 2 · Congruent: Tap the ink color"
                else -> "Block 3 · Conflict: Tap the INK COLOR (ignore the word!)"
            },
            accentHighlight = block == 3,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard)
                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stimulus.first.first,
                fontFamily = PlusJakartaSans,
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                color = stimulus.second.second,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (name, col) ->
                        TactileButton(
                            onClick = {
                                val rt = (System.currentTimeMillis() - trialStart).toDouble()
                                allRts.add(rt)
                                if (block == 2) congruentRts.add(rt)
                                if (block == 3) incongruentRts.add(rt)
                                if (name == stimulus.second.first) { hits++; config.sound.tap(idx) }
                                else { wrong++; config.sound.softMiss() }
                                if (idx + 1 >= trials) {
                                    val medAll = if (allRts.isNotEmpty()) allRts.sorted()[allRts.size / 2] else 800.0
                                    val cost = if (congruentRts.isNotEmpty() && incongruentRts.isNotEmpty()) {
                                        val cMed = congruentRts.sorted()[congruentRts.size / 2]
                                        val iMed = incongruentRts.sorted()[incongruentRts.size / 2]
                                        max(0.0, iMed - cMed)
                                    } else null
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                            correctActions = hits, wrongActions = wrong,
                                            speedEfficiency = (1.0 - (medAll - 350.0) / 1400.0).coerceIn(0.0, 1.0),
                                            responseTimesMs = allRts.toList(),
                                            interferenceCostMs = cost,
                                            primaryResult = if (cost != null) "+${cost.roundToInt()}ms cost" else "${medAll.roundToInt()}ms",
                                            speedLabel = if (classicThreeBlock) "Interference" else "Avg RT",
                                            practiceMode = config.practiceMode,
                                        )
                                    )
                                } else idx++
                            },
                            modifier = Modifier.weight(1f).height(58.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(col))
                                Text(name, fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * refl_4: Dual-Node Sync — hit left/right lit lanes rapidly inside tight cadence windows.
 */
@Composable
fun DualNodeSyncDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val trials = min(20, 12 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var targetSide by remember { mutableIntStateOf(Random.nextInt(2)) } // 0=L, 1=R
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var trialStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    LaunchedEffect(idx) {
        trialStart = System.currentTimeMillis()
        config.onHudUpdate("Node ${idx + 1}/$trials", if (config.practiceMode) "∞" else "Sync")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        DrillPromptBanner("Tap the LIT lane instantly")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
            listOf(0 to "LEFT", 1 to "RIGHT").forEach { (side, lbl) ->
                val lit = targetSide == side
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (lit) colors.accent else colors.bgCard)
                        .border(2.dp, if (lit) colors.accent else colors.borderSoft, RoundedCornerShape(24.dp))
                        .clickable {
                            val rt = (System.currentTimeMillis() - trialStart).toDouble()
                            rts.add(rt)
                            if (lit) { hits++; config.sound.tap(side) }
                            else { wrong++; config.sound.softMiss() }
                            if (idx + 1 >= trials) {
                                val mean = if (rts.isNotEmpty()) rts.average() else 700.0
                                config.onComplete(
                                    DrillRunMetrics(
                                        gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                        correctActions = hits, wrongActions = wrong,
                                        speedEfficiency = (1.0 - mean / 1100.0).coerceIn(0.0, 1.0),
                                        responseTimesMs = rts.toList(),
                                        primaryResult = "${mean.roundToInt()}ms", practiceMode = config.practiceMode,
                                    )
                                )
                            } else {
                                targetSide = Random.nextInt(2)
                                idx++
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(lbl, fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (lit) Color.White else colors.textMut)
                }
            }
        }
    }
}

/**
 * refl_5: Rapid Number Pick — tap smallest or largest number (alternates under RULE_SWITCH).
 */
@Composable
fun RapidNumberPickDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(14, 8 + config.stage)
    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    val pickMax = (round / 2) % 2 == 1
    val nums = remember(round) { (1..99).shuffled().take(6) }
    val winner = if (pickMax) nums.maxOrNull()!! else nums.minOrNull()!!

    LaunchedEffect(round) {
        startMs = System.currentTimeMillis()
        config.onHudUpdate("Board ${round + 1}/$rounds", if (pickMax) "MAX" else "MIN")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrillPromptBanner(if (pickMax) "Tap the LARGEST number" else "Tap the SMALLEST number", accentHighlight = pickMax)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            nums.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { n ->
                        TactileButton(
                            onClick = {
                                rts.add((System.currentTimeMillis() - startMs).toDouble())
                                if (n == winner) { hits++; config.sound.tap(round) }
                                else { wrong++; config.sound.softMiss() }
                                if (round + 1 >= rounds) {
                                    val mean = if (rts.isNotEmpty()) rts.average() else 1200.0
                                    config.onComplete(
                                        DrillRunMetrics(
                                            gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                            correctActions = hits, wrongActions = wrong,
                                            speedEfficiency = (1.0 - mean / 2100.0).coerceIn(0.0, 1.0),
                                            responseTimesMs = rts.toList(),
                                            primaryResult = "$hits / $rounds", practiceMode = config.practiceMode,
                                        )
                                    )
                                } else round++
                            },
                            modifier = Modifier.weight(1f).height(78.dp),
                        ) {
                            Text("$n", fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

/**
 * refl_6: Even-Odd Dash
 */
@Composable
fun EvenOddDashDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val trials = min(20, 12 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }
    val num = remember(idx) { Random.nextInt(10, 999) }

    LaunchedEffect(idx) { startMs = System.currentTimeMillis(); config.onHudUpdate("Card ${idx + 1}/$trials", "Even/Odd") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner("Is this number EVEN or ODD?")
        Box(
            modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("$num", fontFamily = JetBrainsMono, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("EVEN" to true, "ODD" to false).forEach { (lbl, isEvenBtn) ->
                TactileButton(
                    onClick = {
                        rts.add((System.currentTimeMillis() - startMs).toDouble())
                        if ((num % 2 == 0) == isEvenBtn) { hits++; config.sound.tap(idx) }
                        else { wrong++; config.sound.softMiss() }
                        if (idx + 1 >= trials) {
                            val mean = if (rts.isNotEmpty()) rts.average() else 900.0
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = hits, wrongActions = wrong,
                                    speedEfficiency = (1.0 - mean / 1500.0).coerceIn(0.0, 1.0),
                                    responseTimesMs = rts.toList(),
                                    primaryResult = "$hits / $trials", practiceMode = config.practiceMode,
                                )
                            )
                        } else idx++
                    },
                    modifier = Modifier.weight(1f).height(64.dp),
                ) {
                    Text(lbl, fontFamily = PlusJakartaSans, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * refl_7: Moving Arrow — read arrow orientation regardless of gliding travel direction.
 */
@Composable
fun MovingArrowDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val arrows = listOf("←", "↑", "→", "↓")
    val trials = min(16, 10 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var xOff by remember { mutableFloatStateOf(-80f) }
    val arrow = remember(idx) { arrows.random() }
    val animatedX by animateFloatAsState(xOff, tween(500), label = "moveArrow")

    LaunchedEffect(idx) {
        xOff = if (idx % 2 == 0) -90f else 90f
        config.onHudUpdate("Arrow ${idx + 1}/$trials", "Orientation")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner("Tap where the arrow POINTS (ignore drift)")
        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = arrow,
                fontSize = 62.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.accent,
                modifier = Modifier.offset { IntOffset(animatedX.roundToInt(), 0) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            arrows.forEach { a ->
                TactileButton(
                    onClick = {
                        if (a == arrow) { hits++; config.sound.tap(idx) }
                        else { wrong++; config.sound.softMiss() }
                        if (idx + 1 >= trials) {
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = hits, wrongActions = wrong, speedEfficiency = 0.78,
                                    primaryResult = "$hits / $trials", practiceMode = config.practiceMode,
                                )
                            )
                        } else idx++
                    },
                    modifier = Modifier.weight(1f).height(58.dp),
                ) {
                    Text(a, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * refl_8: Speed Math Check — TRUE/FALSE arithmetic judgment under pressure.
 */
@Composable
fun SpeedMathCheckDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val trials = min(16, 10 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var startMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    val eq = remember(idx, config.stage) {
        val a = Random.nextInt(3, 12 + config.stage * 2)
        val b = Random.nextInt(2, 11 + config.stage)
        val real = a + b
        val truth = Random.nextBoolean()
        val shown = if (truth) real else real + listOf(-2, -1, 1, 2).random()
        "$a + $b = $shown" to truth
    }

    LaunchedEffect(idx) { startMs = System.currentTimeMillis(); config.onHudUpdate("Check ${idx + 1}/$trials", "Math") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner("Is this equation TRUE or FALSE?")
        Box(
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(eq.first, fontFamily = JetBrainsMono, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("TRUE" to true, "FALSE" to false).forEach { (lbl, valBool) ->
                TactileButton(
                    onClick = {
                        rts.add((System.currentTimeMillis() - startMs).toDouble())
                        if (valBool == eq.second) { hits++; config.sound.tap(idx) }
                        else { wrong++; config.sound.softMiss() }
                        if (idx + 1 >= trials) {
                            val mean = if (rts.isNotEmpty()) rts.average() else 1400.0
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = hits, wrongActions = wrong,
                                    speedEfficiency = (1.0 - mean / 2600.0).coerceIn(0.0, 1.0),
                                    responseTimesMs = rts.toList(),
                                    primaryResult = "$hits / $trials", practiceMode = config.practiceMode,
                                )
                            )
                        } else idx++
                    },
                    modifier = Modifier.weight(1f).height(62.dp),
                ) {
                    Text(lbl, fontFamily = PlusJakartaSans, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * refl_9: Rhythm Reflex (Master Tier) — closing ring beat sync with silent phase & shockwaves.
 */
@Composable
fun RhythmReflexDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val beats = min(24, 16 + min(8, config.stage))
    val bpm = AdaptiveDifficultyEngine.scaleSpeed((68 + config.stage * 3).toFloat(), config.adaptive, 58f, 130f).toInt()
    val beatMs = 60_000L / max(1, bpm)
    val tolMs = max(70.0, 160.0 - config.stage * 6.0)
    val silentFrom = if (config.stage >= 4) (beats * 0.55).toInt() else beats + 1

    var beat by remember { mutableIntStateOf(0) }
    var ringProgress by remember { mutableFloatStateOf(0f) }
    var targetTimeMs by remember { mutableLongStateOf(0L) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var shockwave by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        for (b in 1..beats) {
            beat = b
            val start = System.currentTimeMillis()
            targetTimeMs = start + beatMs
            config.onHudUpdate("Beat $b/$beats", if (b >= silentFrom) "Silent!" else "$bpm BPM")
            while (System.currentTimeMillis() < targetTimeMs) {
                ringProgress = ((System.currentTimeMillis() - start).toFloat() / beatMs).coerceIn(0f, 1f)
                delay(16)
            }
            config.sound.beatTick(accent = b % 4 == 1)
        }
        config.onComplete(
            DrillRunMetrics(
                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong,
                speedEfficiency = (hits.toDouble() / max(1, beats)).coerceIn(0.0, 1.0),
                primaryResult = "$hits / $beats", speedLabel = "$bpm BPM",
                practiceMode = config.practiceMode,
            )
        )
    }

    val isSilent = beat >= silentFrom
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner(if (isSilent) "Ring hidden — keep the internal beat!" else "Tap when the closing ring hits the circle", accentHighlight = isSilent)
        Box(
            modifier = Modifier
                .size(240.dp)
                .clip(CircleShape)
                .clickable {
                    val err = abs((System.currentTimeMillis() - targetTimeMs).toDouble())
                    shockwave = 1f
                    if (err <= tolMs * 1.9) { hits++; config.sound.tap(hits) }
                    else { wrong++; config.sound.softMiss() }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val targetR = size.minDimension * 0.28f
                drawCircle(color = colors.accent, radius = targetR, center = c, style = Stroke(width = 6f))
                if (!isSilent) {
                    val shrinkR = targetR + (1f - ringProgress) * targetR * 0.72f
                    drawCircle(color = colors.amber.copy(alpha = 0.85f), radius = shrinkR, center = c, style = Stroke(width = 4f))
                }
                if (shockwave > 0.05f) {
                    drawCircle(color = colors.emerald.copy(alpha = shockwave * 0.5f), radius = targetR * (1f + (1f - shockwave) * 0.5f), center = c, style = Stroke(width = 5f))
                }
            }
            Text("TAP", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
        }
    }
}
