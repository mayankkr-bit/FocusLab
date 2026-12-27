package com.mayank.focuslab.drills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.TactileButton
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.random.Random

/**
 * memo_1: Pattern Recall (supports AXIS_ROTATION_90 clockwise rotation twist).
 */
@Composable
fun PatternRecallDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val size = if (config.stage <= 4) 4 else 5
    val total = size * size
    val rounds = min(6, 3 + config.stage / 3)
    val litCount = min(total - 2, 3 + config.stage / 2)
    val rotate90 = config.twist?.id == "AXIS_ROTATION_90"

    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("show") }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val pattern = remember(round) { (0 until total).shuffled().take(litCount).toSet() }
    val targetSet = remember(pattern, rotate90) {
        if (!rotate90) pattern else pattern.map { idx ->
            val r = idx / size
            val c = idx % size
            c * size + (size - 1 - r)
        }.toSet()
    }
    val picked = remember { mutableStateListOf<Int>() }

    LaunchedEffect(round) {
        picked.clear()
        phase = "show"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Memorize")
        delay(1400L)
        phase = "recall"
        config.onHudUpdate("Round ${round + 1}/$rounds", if (rotate90) "Rotate 90°" else "Recall")
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner(
            if (phase == "show") "Memorize the highlighted cells"
            else if (rotate90) "Tap the pattern ROTATED 90° clockwise"
            else "Tap all $litCount cells (${picked.size}/$litCount)",
            accentHighlight = rotate90 && phase == "recall",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until size) {
                        val cell = r * size + c
                        val isShown = phase == "show" && cell in pattern
                        val isPicked = cell in picked
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isShown -> colors.accent
                                        isPicked && cell in targetSet -> colors.emerald
                                        isPicked -> colors.amber
                                        else -> colors.bgCard
                                    }
                                )
                                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                                .clickable(enabled = phase == "recall" && !isPicked) {
                                    picked.add(cell)
                                    if (cell in targetSet) { correct++; config.sound.tap(picked.size) }
                                    else { wrong++; config.sound.softMiss() }
                                    if (picked.size >= litCount) {
                                        if (round + 1 >= rounds) {
                                            config.onComplete(
                                                DrillRunMetrics(
                                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                    correctActions = correct, wrongActions = wrong, speedEfficiency = 0.78,
                                                    primaryResult = "$correct / ${rounds * litCount}", practiceMode = config.practiceMode,
                                                )
                                            )
                                        } else round++
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

/**
 * memo_2: Reverse Echo — replay flashing sequence in strict reverse order.
 */
@Composable
fun ReverseEchoDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(6, 3 + config.stage / 3)
    val len = min(7, 3 + config.stage / 2)
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("show") }
    var activeTile by remember { mutableIntStateOf(-1) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val seq = remember(round) { List(len) { Random.nextInt(9) } }
    val expected = remember(seq) { seq.reversed() }
    var inputIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        inputIdx = 0
        phase = "show"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Watch")
        delay(450)
        seq.forEach { t ->
            activeTile = t
            config.sound.tap(t)
            delay(460)
            activeTile = -1
            delay(180)
        }
        phase = "input"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Reverse!")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrillPromptBanner(if (phase == "show") "Watch the order carefully" else "Tap BACKWARD (${inputIdx}/$len)", accentHighlight = phase == "input")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..2) {
                        val cell = r * 3 + c
                        val lit = activeTile == cell
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (lit) colors.accent else colors.bgCard)
                                .border(1.5.dp, if (lit) colors.accent else colors.borderSoft, RoundedCornerShape(18.dp))
                                .clickable(enabled = phase == "input") {
                                    if (cell == expected[inputIdx]) {
                                        correct++; config.sound.tap(inputIdx)
                                    } else {
                                        wrong++; config.sound.softMiss()
                                    }
                                    inputIdx++
                                    if (inputIdx >= len) {
                                        if (round + 1 >= rounds) {
                                            config.onComplete(
                                                DrillRunMetrics(
                                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                    correctActions = correct, wrongActions = wrong, speedEfficiency = 0.78,
                                                    primaryResult = "$correct / ${rounds * len}", practiceMode = config.practiceMode,
                                                )
                                            )
                                        } else round++
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

/**
 * memo_3: Spatial N-Back
 */
@Composable
fun SpatialNBackDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val nBack = if (config.twist?.id == "N_BACK_DEPTH_UP" || config.stage >= 6) 3 else 2
    val totalTurns = 14 + nBack
    val seq = remember(config.stage, nBack) {
        val list = mutableListOf<Int>()
        for (i in 0 until totalTurns) {
            val isMatch = i >= nBack && Random.nextFloat() < 0.35f
            list += if (isMatch) list[i - nBack] else Random.nextInt(9)
        }
        list
    }
    var idx by remember { mutableIntStateOf(-1) }
    var pressedMatch by remember { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        for (i in 0 until totalTurns) {
            if (i > nBack) {
                val trueMatch = seq[i - 1] == seq[i - 1 - nBack]
                if (trueMatch && pressedMatch) hits++
                else if (!trueMatch && !pressedMatch) hits++
                else wrong++
            }
            pressedMatch = false
            idx = i
            config.onHudUpdate("Turn ${i + 1}/$totalTurns", "$nBack-Back")
            config.sound.tap(seq[i])
            delay(1500)
        }
        config.onComplete(
            DrillRunMetrics(
                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, speedEfficiency = 0.76,
                primaryResult = "$hits matches", practiceMode = config.practiceMode,
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrillPromptBanner("Tap MATCH when square matches $nBack turns ago", accentHighlight = true)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..2) {
                        val cell = r * 3 + c
                        val lit = idx >= 0 && seq[idx] == cell
                        Box(
                            modifier = Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (lit) colors.blue else colors.bgCard)
                                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(18.dp)),
                        )
                    }
                }
            }
        }
        TactileButton(
            onClick = { pressedMatch = true; config.sound.tap(3) },
            isPrimaryCta = pressedMatch,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(if (pressedMatch) "MATCH MARKED ✓" else "MATCH ($nBack-BACK)", fontFamily = PlusJakartaSans, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = if (pressedMatch) Color.White else colors.textMain, modifier = Modifier.align(Alignment.Center))
        }
    }
}

/**
 * memo_4: Delta Spotter — spot the single cell that changed after the blink.
 */
@Composable
fun DeltaSpotterDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val palette = listOf(Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF059669), Color(0xFFD97706), Color(0xFF7C3AED))
    val rounds = min(8, 4 + config.stage / 2)
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("before") }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val before = remember(round) { List(9) { palette.random() } }
    val changedIdx = remember(round) { Random.nextInt(9) }
    val after = remember(before, changedIdx) {
        before.mapIndexed { i, col -> if (i == changedIdx) (palette - col).random() else col }
    }

    LaunchedEffect(round) {
        phase = "before"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Snapshot")
        delay(1400)
        phase = "blink"
        delay(360)
        phase = "after"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Spot change")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrillPromptBanner(if (phase == "after") "Tap the ONE cell that changed color" else "Remember all 9 cell colors")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..2) {
                        val cell = r * 3 + c
                        val col = when (phase) {
                            "before" -> before[cell]
                            "after" -> after[cell]
                            else -> colors.bgSubtle
                        }
                        Box(
                            modifier = Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(18.dp))
                                .background(col)
                                .clickable(enabled = phase == "after") {
                                    if (cell == changedIdx) { correct++; config.sound.tap(round) }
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
                        )
                    }
                }
            }
        }
    }
}

/**
 * memo_5: Mind Path — follow arrow steps mentally and tap final landing coordinate.
 */
@Composable
fun MindPathDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(6, 3 + config.stage / 3)
    var round by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("show") }
    val size = 4
    val stepsCount = min(6, 3 + config.stage / 3)

    val puzzle = remember(round) {
        var r = Random.nextInt(size)
        var c = Random.nextInt(size)
        val start = r to c
        val arrows = mutableListOf<String>()
        repeat(stepsCount) {
            val moves = buildList {
                if (r > 0) add("↑" to (-1 to 0))
                if (r < size - 1) add("↓" to (1 to 0))
                if (c > 0) add("←" to (0 to -1))
                if (c < size - 1) add("→" to (0 to 1))
            }
            val pick = moves.random()
            arrows += pick.first
            r += pick.second.first
            c += pick.second.second
        }
        Triple(start, arrows, r to c)
    }

    LaunchedEffect(round) {
        phase = "show"
        config.onHudUpdate("Path ${round + 1}/$rounds", "Trace")
        delay(2200)
        phase = "pick"
        config.onHudUpdate("Path ${round + 1}/$rounds", "Tap end")
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner(if (phase == "show") "Path: ${puzzle.second.joinToString("  ")}" else "Tap the FINAL landing cell")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until size) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until size) {
                        val isStart = puzzle.first == (r to c)
                        Box(
                            modifier = Modifier.weight(1f).height(68.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (isStart) colors.accentSoft else colors.bgCard)
                                .border(1.5.dp, if (isStart) colors.accent else colors.borderSoft, RoundedCornerShape(14.dp))
                                .clickable(enabled = phase == "pick") {
                                    if (puzzle.third == (r to c)) { correct++; config.sound.tap(round) }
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
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isStart) Text("START", fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        }
                    }
                }
            }
        }
    }
}

/**
 * memo_6: Block Rotation — identify the 90° clockwise rotated shape.
 */
@Composable
fun BlockRotationDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val shapes = listOf("┏", "┗", "┓", "┛", "┣", "┳")
    val rounds = min(8, 5 + config.stage / 3)
    var round by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val targetIdx = remember(round) { Random.nextInt(4) }
    val mapRot = mapOf("┏" to "┓", "┓" to "┛", "┛" to "┗", "┗" to "┏", "┣" to "┳", "┳" to "┫")
    val base = remember(round) { shapes.random() }
    val answer = mapRot[base] ?: "┓"
    val opts = remember(answer, round) { (listOf(answer) + listOf("┏", "┓", "┛", "┗", "┳", "┫").filter { it != answer }.shuffled().take(3)).shuffled() }

    LaunchedEffect(round) { config.onHudUpdate("Round ${round + 1}/$rounds", "Rotate 90°") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner("Pick this block rotated 90° CLOCKWISE")
        Box(
            modifier = Modifier.size(140.dp).clip(RoundedCornerShape(24.dp)).background(colors.bgCard).border(2.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(base, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            opts.forEach { o ->
                TactileButton(
                    onClick = {
                        if (o == answer) { correct++; config.sound.tap(round) }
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
                    modifier = Modifier.weight(1f).height(70.dp),
                ) {
                    Text(o, fontSize = 36.sp, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

/**
 * memo_7: Echo Tones — audio-visual Simon tone pad sequence recall.
 */
@Composable
fun EchoTonesDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val padColors = listOf(Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF059669), Color(0xFFD97706))
    val freqs = listOf(392.0, 493.88, 587.33, 783.99)
    val rounds = min(6, 3 + config.stage / 3)
    var round by remember { mutableIntStateOf(0) }
    var activePad by remember { mutableIntStateOf(-1) }
    var phase by remember { mutableStateOf("listen") }
    var inputIdx by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val seqLen = 3 + round
    val seq = remember(round) { List(seqLen) { Random.nextInt(4) } }

    LaunchedEffect(round) {
        inputIdx = 0
        phase = "listen"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Listen")
        delay(450)
        seq.forEach { p ->
            activePad = p
            config.sound.tone(freqs[p], 0.22, 0.14)
            delay(360)
            activePad = -1
            delay(160)
        }
        phase = "repeat"
        config.onHudUpdate("Round ${round + 1}/$rounds", "Repeat")
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DrillPromptBanner(if (phase == "listen") "Listen & watch the tone sequence" else "Replay the sequence ($inputIdx/$seqLen)")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(listOf(0, 1), listOf(2, 3)).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { p ->
                        val lit = activePad == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(130.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (lit) padColors[p] else padColors[p].copy(alpha = 0.28f))
                                .border(2.dp, padColors[p], RoundedCornerShape(22.dp))
                                .clickable(enabled = phase == "repeat") {
                                    config.sound.tone(freqs[p], 0.18, 0.14)
                                    if (p == seq[inputIdx]) correct++
                                    else wrong++
                                    inputIdx++
                                    if (inputIdx >= seqLen) {
                                        if (round + 1 >= rounds) {
                                            config.onComplete(
                                                DrillRunMetrics(
                                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                    correctActions = correct, wrongActions = wrong, speedEfficiency = 0.78,
                                                    primaryResult = "$correct tones", practiceMode = config.practiceMode,
                                                )
                                            )
                                        } else round++
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}
