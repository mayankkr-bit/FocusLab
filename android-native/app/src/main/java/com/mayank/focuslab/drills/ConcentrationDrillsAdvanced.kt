package com.mayank.focuslab.drills

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleListOf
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
import androidx.compose.ui.text.font.FontWeight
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
import kotlin.random.Random

/**
 * conc_7: Visual Intersect — count exact crossing points of overlapping colored curves.
 */
@Composable
fun VisualIntersectDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(8, 5 + config.stage / 3)
    var round by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }

    val crossings = remember(round, config.stage) { Random.nextInt(1, min(6, 3 + config.stage / 2)) }
    val options = remember(crossings, round) {
        val set = mutableSetOf(crossings)
        while (set.size < 4) set += Random.nextInt(1, 7)
        set.shuffled()
    }

    LaunchedEffect(round) { config.onHudUpdate("Round ${round + 1}/$rounds", "Count") }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DrillPromptBanner("Count exact crossing points between the two lines")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgCard)
                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(20.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                val segs = crossings + 1
                val w = size.width
                val h = size.height
                for (i in 0 until segs) {
                    val x0 = w * (i.toFloat() / segs)
                    val x1 = w * ((i + 1f) / segs)
                    val high = i % 2 == 0
                    val yA0 = if (high) h * 0.22f else h * 0.78f
                    val yA1 = if (high) h * 0.78f else h * 0.22f
                    val yB0 = if (high) h * 0.78f else h * 0.22f
                    val yB1 = if (high) h * 0.22f else h * 0.78f
                    drawLine(colors.accent, Offset(x0, yA0), Offset(x1, yA1), strokeWidth = 6f)
                    drawLine(colors.blue, Offset(x0, yB0), Offset(x1, yB1), strokeWidth = 6f)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            options.forEach { opt ->
                TactileButton(
                    onClick = {
                        if (opt == crossings) { correct++; config.sound.tap(round) }
                        else { wrong++; config.sound.softMiss() }
                        if (round + 1 >= rounds) {
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = correct, wrongActions = wrong, speedEfficiency = 0.78,
                                    primaryResult = "$correct / $rounds", practiceMode = config.practiceMode,
                                )
                            )
                        } else round++
                    },
                    modifier = Modifier.weight(1f).height(58.dp),
                ) {
                    Text("$opt", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * conc_8: Dominant Arrow — ignore edge distractors and tap majority direction.
 */
@Composable
fun DominantArrowDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val arrows = listOf("←", "↑", "→", "↓")
    val trials = min(16, 10 + config.stage)
    var idx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var trialStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    val cluster = remember(idx) {
        val dominant = arrows.random()
        val distractor = (arrows - dominant).random()
        val domCount = 5
        val list = List(domCount) { dominant } + List(4) { distractor }
        dominant to list.shuffled()
    }

    LaunchedEffect(idx) { config.onHudUpdate("Trial ${idx + 1}/$trials", "Majority") }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        DrillPromptBanner("Tap the MAJORITY arrow direction")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgCard)
                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                cluster.second.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { a ->
                            Text(a, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            arrows.forEach { a ->
                TactileButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        rts.add((now - trialStart).toDouble())
                        trialStart = now
                        if (a == cluster.first) { correct++; config.sound.tap(idx) }
                        else { wrong++; config.sound.softMiss() }
                        if (idx + 1 >= trials) {
                            val mean = if (rts.isNotEmpty()) rts.average() else 1200.0
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = correct, wrongActions = wrong,
                                    speedEfficiency = (1.0 - mean / 2200.0).coerceIn(0.0, 1.0),
                                    responseTimesMs = rts.toList(),
                                    primaryResult = "$correct / $trials", practiceMode = config.practiceMode,
                                )
                            )
                        } else idx++
                    },
                    modifier = Modifier.weight(1f).height(60.dp),
                ) {
                    Text(a, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * conc_9: Digit Hunter — sweep changing grids and tap all instances of the target digit.
 */
@Composable
fun DigitHunterDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val targetDigit = remember(config.stage) { Random.nextInt(1, 10) }
    val grid = remember(config.stage) {
        val base = MutableList(16) { Random.nextInt(1, 10) }
        val guaranteed = 4
        val idxs = (0..15).shuffled().take(guaranteed)
        idxs.forEach { base[it] = targetDigit }
        base
    }
    val found = remember { mutableListOf<Int>() }
    var foundCount by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val totalTargets = remember(grid) { grid.count { it == targetDigit } }
    val startedAt = remember { System.currentTimeMillis() }

    LaunchedEffect(foundCount) { config.onHudUpdate("Found $foundCount / $totalTargets", "Digit $targetDigit") }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DrillPromptBanner("Hunt & tap EVERY '$targetDigit'", accentHighlight = true)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            grid.chunked(4).forEachIndexed { rIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEachIndexed { cIdx, d ->
                        val cell = rIdx * 4 + cIdx
                        val cleared = found.contains(cell)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (cleared) colors.emeraldSoft else colors.bgCard)
                                .border(1.5.dp, if (cleared) colors.emerald else colors.borderSoft, RoundedCornerShape(14.dp))
                                .clickable(enabled = !cleared) {
                                    if (d == targetDigit) {
                                        found.add(cell)
                                        foundCount++
                                        config.sound.tap(foundCount)
                                        if (foundCount >= totalTargets) {
                                            val dur = max(0.5, (System.currentTimeMillis() - startedAt) / 1000.0)
                                            config.onComplete(
                                                DrillRunMetrics(
                                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                    correctActions = foundCount, wrongActions = wrong,
                                                    durationSec = dur,
                                                    speedEfficiency = (1.0 - dur / 16.0).coerceIn(0.0, 1.0),
                                                    primaryResult = String.format("%.2fs", dur),
                                                    practiceMode = config.practiceMode,
                                                )
                                            )
                                        }
                                    } else {
                                        wrong++
                                        config.sound.softMiss()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$d", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = if (cleared) colors.emerald else colors.textMain)
                        }
                    }
                }
            }
        }
    }
}

/**
 * conc_11: Switch Storm (Master Tier) — EVEN/ODD, COLOUR, or OPPOSITE rule flips.
 */
@Composable
fun SwitchStormDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val trials = min(30, 20 + min(10, config.stage))
    val flipEvery = max(2, 5 - config.stage / 4)
    val useOpposite = config.stage >= 3

    var idx by remember { mutableIntStateOf(0) }
    var rule by remember { mutableStateOf("EVEN/ODD") }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var trialStart by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val rts = remember { mutableDoubleListOf() }

    val card = remember(idx) {
        val num = Random.nextInt(1, 99)
        val isRed = Random.nextBoolean()
        num to isRed
    }
    LaunchedEffect(idx) {
        if (idx % flipEvery == 0 && idx > 0) {
            val rules = if (useOpposite) listOf("EVEN/ODD", "COLOUR", "OPPOSITE") else listOf("EVEN/ODD", "COLOUR")
            rule = rules.random()
        }
        config.onHudUpdate("Tap ${idx + 1}/$trials", rule)
    }

    val (leftLabel, rightLabel, isLeftCorrect) = when (rule) {
        "COLOUR" -> Triple("RED", "BLUE", card.second)
        "OPPOSITE" -> Triple("NOT EVEN", "NOT ODD", card.first % 2 != 0)
        else -> Triple("EVEN", "ODD", card.first % 2 == 0)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        DrillPromptBanner("Active Rule: $rule", accentHighlight = true)
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(if (card.second) colors.accentSoft else colors.blueSoft)
                .border(2.dp, if (card.second) colors.accent else colors.blue, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${card.first}",
                fontFamily = JetBrainsMono,
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (card.second) colors.accent else colors.blue,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(leftLabel to true, rightLabel to false).forEach { (lbl, isLeft) ->
                TactileButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        rts.add((now - trialStart).toDouble())
                        trialStart = now
                        val ok = isLeft == isLeftCorrect
                        if (ok) { correct++; config.sound.tap(idx) }
                        else { wrong++; config.sound.softMiss() }
                        if (idx + 1 >= trials) {
                            val mean = if (rts.isNotEmpty()) rts.average() else 1400.0
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = correct, wrongActions = wrong,
                                    speedEfficiency = (1.0 - mean / 2400.0).coerceIn(0.0, 1.0),
                                    responseTimesMs = rts.toList(),
                                    primaryResult = "$correct / $trials", practiceMode = config.practiceMode,
                                )
                            )
                        } else idx++
                    },
                    modifier = Modifier.weight(1f).height(64.dp),
                ) {
                    Text(lbl, fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * conc_12: Rhythm-Distraction — exact parity with www/index.html L18193-18227.
 * Penalizes `extraTaps` off-beat spam AND `baitTaps` on decoy flashes + true timing error.
 */
@Composable
fun RhythmDistractionDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val bpm = AdaptiveDifficultyEngine.scaleSpeed((72 + config.stage * 5).toFloat(), config.adaptive, 60f, 130f).toInt()
    val beats = min(20, 12 + config.stage)
    val beatMs = (60_000L / max(1, bpm))
    val tolMs = max(210.0, beatMs * 0.28)

    var beatCount by remember { mutableIntStateOf(0) }
    var lastBeatMs by remember { mutableLongStateOf(0L) }
    var tappedThisBeat by remember { mutableStateOf(false) }
    var pulseOn by remember { mutableStateOf(false) }
    var baitVisible by remember { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var extraTaps by remember { mutableIntStateOf(0) }
    var baitTaps by remember { mutableIntStateOf(0) }
    val errSamples = remember { mutableDoubleListOf() }

    LaunchedEffect(Unit) {
        delay(650)
        for (b in 1..beats) {
            if (b > 1 && !tappedThisBeat) {
                misses++
                if (config.bossMode && !config.practiceMode) {
                    config.onComplete(
                        DrillRunMetrics(
                            gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                            correctActions = hits, wrongActions = misses + baitTaps, bossFailed = true,
                            primaryResult = "$hits/$beats",
                        )
                    )
                    return@LaunchedEffect
                }
            }
            beatCount = b
            tappedThisBeat = false
            lastBeatMs = System.currentTimeMillis()
            config.onHudUpdate("Beat $beatCount/$beats", "$bpm BPM")
            config.sound.beatTick(accent = b % 4 == 1)
            pulseOn = true
            if (b % 3 == 0) baitVisible = true
            delay(180)
            pulseOn = false
            delay((beatMs - 180L).coerceAtLeast(120L))
            baitVisible = false
        }
        if (!tappedThisBeat) misses++
        val denom = max(1, beats + extraTaps + baitTaps)
        val acc = ((hits.toDouble() / denom) * 100.0).coerceIn(0.0, 100.0)
        val avgErr = if (errSamples.isNotEmpty()) errSamples.average() else tolMs
        val spdEff = if (hits == 0) 0.0 else (1.0 - avgErr / max(120.0, tolMs)).coerceIn(0.0, 1.0)
        config.onComplete(
            DrillRunMetrics(
                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = misses + baitTaps,
                accuracyOverridePct = acc, speedEfficiency = spdEff,
                primaryResult = "$hits/$beats", speedLabel = "$bpm BPM",
                practiceMode = config.practiceMode,
            )
        )
    }

    val ringScale by animateFloatAsState(if (pulseOn) 1.15f else 0.96f, tween(160), label = "beatPulse")

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        DrillPromptBanner("Tap ONLY on the beat pulse — ignore amber baits")

        Box(modifier = Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size((140 * ringScale).dp)
                    .clip(CircleShape)
                    .background(if (pulseOn) colors.accentSoft else colors.bgSubtle)
                    .border(4.dp, if (pulseOn) colors.accent else colors.borderSoft, CircleShape)
                    .clickable {
                        if (beatCount == 0) return@clickable
                        val err = abs((System.currentTimeMillis() - lastBeatMs).toDouble())
                        if (!tappedThisBeat && err <= tolMs * 1.4) {
                            tappedThisBeat = true
                            hits++
                            errSamples.add(err)
                            config.sound.tap(hits)
                        } else {
                            extraTaps++
                            config.sound.softMiss()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("TAP", fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
            }

            if (baitVisible) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.amber)
                        .clickable {
                            baitTaps++
                            baitVisible = false
                            config.sound.softMiss()
                            if (config.bossMode && !config.practiceMode) {
                                config.onComplete(
                                    DrillRunMetrics(
                                        gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                        correctActions = hits, wrongActions = misses + baitTaps, bossFailed = true,
                                        primaryResult = "$hits/$beats",
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("!", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}
