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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * memo_8: Chimp Sequence — tap 1 to mask all remaining squares, complete ascending chain.
 */
@Composable
fun ChimpSequenceDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val count = min(9, 4 + config.stage / 2)
    val cells = remember(config.stage) { (0..15).shuffled().take(count) }
    val posToNum = remember(cells) { cells.mapIndexed { idx, cell -> cell to (idx + 1) }.toMap() }
    var next by remember { mutableIntStateOf(1) }
    var masked by remember { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }

    LaunchedEffect(next) { config.onHudUpdate("Tap $next / $count", if (masked) "Masked" else "Memorize") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner("Tap 1 to mask the numbers, then finish 2 → $count")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..3) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..3) {
                        val cell = r * 4 + c
                        val num = posToNum[cell]
                        val cleared = num != null && num < next
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        num == null || cleared -> Color.Transparent
                                        masked -> colors.accent
                                        else -> colors.bgCard
                                    }
                                )
                                .border(
                                    if (num == null || cleared) 0.dp else 1.5.dp,
                                    if (num == null || cleared) Color.Transparent else colors.borderSoft,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable(enabled = num != null && !cleared) {
                                    if (num == next) {
                                        if (next == 1) masked = true
                                        hits++; config.sound.tap(next)
                                        if (next >= count) {
                                            config.onComplete(
                                                DrillRunMetrics(
                                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                    correctActions = hits, wrongActions = wrong, speedEfficiency = 0.80,
                                                    primaryResult = "$count chain", practiceMode = config.practiceMode,
                                                )
                                            )
                                        } else next++
                                    } else {
                                        wrong++; config.sound.softMiss()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (num != null && !cleared && !masked) {
                                Text("$num", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * memo_9: Running Sum — track rolling cumulative sum of signed flashes.
 */
@Composable
fun RunningSumDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val steps = min(8, 4 + config.stage / 2)
    val nums = remember(config.stage) { List(steps) { Random.nextInt(-5, 10).let { if (it == 0) 2 else it } } }
    val total = remember(nums) { nums.sum() }
    var idx by remember { mutableIntStateOf(-1) }
    var phase by remember { mutableStateOf("flash") }
    var typed by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        delay(400)
        for (i in 0 until steps) {
            idx = i
            config.onHudUpdate("Step ${i + 1}/$steps", "Add")
            config.sound.tap(i)
            delay(1100)
        }
        phase = "answer"
        config.onHudUpdate("Total?", "Submit")
    }

    val opts = remember(total) {
        val set = mutableSetOf(total)
        while (set.size < 4) set += total + Random.nextInt(-5, 6)
        set.shuffled()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        DrillPromptBanner(if (phase == "flash") "Keep the running sum in your head" else "What was the final TOTAL?")
        Box(
            modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(24.dp))
                .background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (phase == "flash" && idx >= 0) {
                    val v = nums[idx]; if (v > 0) "+$v" else "$v"
                } else "?",
                fontFamily = JetBrainsMono, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent,
            )
        }
        if (phase == "answer") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                opts.forEach { o ->
                    TactileButton(
                        onClick = {
                            val ok = o == total
                            if (ok) config.sound.celebrate(false) else config.sound.softMiss()
                            config.onComplete(
                                DrillRunMetrics(
                                    gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                    correctActions = if (ok) 1 else 0, wrongActions = if (ok) 0 else 1,
                                    accuracyOverridePct = if (ok) 100.0 else 0.0,
                                    speedEfficiency = if (ok) 0.85 else 0.25,
                                    primaryResult = if (ok) "Exact ($total)" else "Got $o (was $total)",
                                    practiceMode = config.practiceMode,
                                )
                            )
                        },
                        modifier = Modifier.weight(1f).height(60.dp),
                    ) {
                        Text("$o", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

/**
 * memo_10: Dual N-Back (Master Tier) — simultaneous position & letter N-Back matching.
 */
@Composable
fun DualNBackDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val n = when {
        config.stage <= 5 -> 2
        config.stage <= 10 -> 3
        else -> 4
    }
    val trials = 16 + min(8, config.stage)
    val total = trials + n
    val alphabet = "CHKLQRTW".take(min(8, 5 + n / 2))
    val posSeq = remember(config.stage) {
        val list = mutableListOf<Int>()
        for (i in 0 until total) list += if (i >= n && Random.nextFloat() < 0.30f) list[i - n] else Random.nextInt(9)
        list
    }
    val letSeq = remember(config.stage) {
        val list = mutableListOf<Char>()
        for (i in 0 until total) list += if (i >= n && Random.nextFloat() < 0.30f) list[i - n] else alphabet.random()
        list
    }
    var idx by remember { mutableIntStateOf(-1) }
    var pPick by remember { mutableStateOf(false) }
    var lPick by remember { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    var bad by remember { mutableIntStateOf(0) }
    val msPerTurn = AdaptiveDifficultyEngine.scaleTimeMs(max(1500L, 2800L - config.stage * 80L), config.adaptive, 1100L, 3200L)

    LaunchedEffect(Unit) {
        for (i in 0 until total) {
            if (i > n) {
                val tp = posSeq[i - 1] == posSeq[i - 1 - n]
                val tl = letSeq[i - 1] == letSeq[i - 1 - n]
                if (tp && pPick) hits++ else if (tp != pPick) bad++
                if (tl && lPick) hits++ else if (tl != lPick) bad++
            }
            pPick = false; lPick = false
            idx = i
            config.onHudUpdate("Turn ${i + 1}/$total", "$n-Back")
            config.sound.tap(i)
            delay(msPerTurn)
        }
        config.onComplete(
            DrillRunMetrics(
                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = bad, speedEfficiency = 0.72,
                primaryResult = "$hits matches", speedLabel = "Dual $n-Back",
                practiceMode = config.practiceMode,
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner("$n-Back: tap POSITION and/or LETTER if matching $n turns ago", accentHighlight = true)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..2) {
                        val cell = r * 3 + c
                        val lit = idx >= 0 && posSeq[idx] == cell
                        Box(
                            modifier = Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (lit) colors.accentSoft else colors.bgCard)
                                .border(1.5.dp, if (lit) colors.accent else colors.borderSoft, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (lit) Text("${letSeq[idx]}", fontFamily = JetBrainsMono, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            TactileButton(onClick = { pPick = true; config.sound.tap(1) }, isPrimaryCta = pPick, modifier = Modifier.weight(1f).height(54.dp)) {
                Text("POSITION", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (pPick) Color.White else colors.textMain, modifier = Modifier.align(Alignment.Center))
            }
            TactileButton(onClick = { lPick = true; config.sound.tap(2) }, isPrimaryCta = lPick, modifier = Modifier.weight(1f).height(54.dp)) {
                Text("LETTER", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = if (lPick) Color.White else colors.textMain, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

/**
 * memo_11: Laser Mirror — guarantees >=1 mirror hit on the beam path!
 */
@Composable
fun LaserMirrorDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val rounds = min(6, 3 + config.stage / 3)
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("show") }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }

    // 4x4 grid entering left row r0 heading RIGHT, guaranteed 1 mirror in row r0
    val puzzle = remember(round) {
        val entryRow = Random.nextInt(4)
        val mirrorCol = Random.nextInt(1, 3)
        val slash = Random.nextBoolean() // true='/' (goes UP), false='\' (goes DOWN)
        val exitLabel = if (slash) "TOP ${mirrorCol + 1}" else "BOT ${mirrorCol + 1}"
        Triple(entryRow, mirrorCol to slash, exitLabel)
    }
    val opts = listOf("TOP 2", "TOP 3", "BOT 2", "BOT 3")

    LaunchedEffect(round) {
        phase = "show"
        config.onHudUpdate("Beam ${round + 1}/$rounds", "Memorize")
        delay(1700)
        phase = "pick"
        config.onHudUpdate("Beam ${round + 1}/$rounds", "Exit port?")
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner(if (phase == "show") "Memorize the mirror angle!" else "Where does the laser exit?")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0..3) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..3) {
                        val hasMirror = phase == "show" && r == puzzle.first && c == puzzle.second.first
                        val isEntry = r == puzzle.first && c == 0
                        Box(
                            modifier = Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (isEntry) colors.accentSoft else colors.bgCard)
                                .border(1.dp, if (isEntry) colors.accent else colors.borderSoft, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                hasMirror -> Text(if (puzzle.second.second) "/" else "\\", fontFamily = JetBrainsMono, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = colors.blue)
                                isEntry -> Text("→", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            }
                        }
                    }
                }
            }
        }
        if (phase == "pick") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                opts.forEach { o ->
                    TactileButton(
                        onClick = {
                            if (o == puzzle.third) { hits++; config.sound.tap(round) }
                            else { wrong++; config.sound.softMiss() }
                            if (round + 1 >= rounds) {
                                config.onComplete(
                                    DrillRunMetrics(
                                        gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                        correctActions = hits, wrongActions = wrong, speedEfficiency = 0.78,
                                        primaryResult = "$hits / $rounds", practiceMode = config.practiceMode,
                                    )
                                )
                            } else round++
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Text(o, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

/**
 * memo_12: Number Memory — shrinking cue bar + 0-9 keypad + final-round miss end fix.
 */
@Composable
fun NumberMemoryDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    var digitsLen by remember { mutableIntStateOf(3 + (config.stage / 3)) }
    var maxReached by remember { mutableIntStateOf(digitsLen) }
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("show") }
    var target by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf("") }
    var barFraction by remember { mutableStateOf(1f) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    val maxMisses = if (config.bossMode && !config.practiceMode) 1 else 2

    LaunchedEffect(round) {
        target = buildString {
            append(Random.nextInt(1, 10))
            repeat(digitsLen - 1) { append(Random.nextInt(0, 10)) }
        }
        typed = ""
        phase = "show"
        barFraction = 1f
        config.onHudUpdate("Length $digitsLen", "Memorize")
        val showMs = max(1200L, 900L + digitsLen * 500L)
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < showMs) {
            barFraction = (1f - (System.currentTimeMillis() - start).toFloat() / showMs).coerceIn(0f, 1f)
            delay(25)
        }
        phase = "input"
        config.onHudUpdate("Length $digitsLen", "Recall")
    }

    val barAnim by animateFloatAsState(barFraction, tween(40, easing = LinearEasing), label = "cueBar")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DrillPromptBanner(if (phase == "show") "Memorize all $digitsLen digits" else "Type the exact number")
        Box(
            modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (phase == "show") target else typed.ifEmpty { "—" },
                fontFamily = JetBrainsMono, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold,
                color = if (phase == "show") colors.accent else colors.textMain,
                letterSpacing = 3.sp,
            )
        }
        if (phase == "show") {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)).background(colors.bgSubtle)) {
                Box(Modifier.fillMaxWidth(barAnim).height(6.dp).background(colors.accent))
            }
        } else {
            val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK"))
            keys.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { k ->
                        TactileButton(
                            onClick = {
                                when (k) {
                                    "⌫" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
                                    "OK" -> {
                                        if (typed == target) {
                                            hits++; maxReached = max(maxReached, digitsLen); digitsLen++
                                            config.sound.tap(hits)
                                            round++
                                        } else {
                                            wrong++
                                            config.sound.softMiss()
                                            if (wrong >= maxMisses || hits >= 8) {
                                                config.onComplete(
                                                    DrillRunMetrics(
                                                        gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                                                        correctActions = hits, wrongActions = wrong,
                                                        speedEfficiency = (maxReached / 12.0).coerceIn(0.2, 1.0),
                                                        bossFailed = config.bossMode && !config.practiceMode && wrong > 0,
                                                        primaryResult = "$maxReached digits", speedLabel = "Max Span",
                                                        practiceMode = config.practiceMode,
                                                    )
                                                )
                                            } else {
                                                round++
                                            }
                                        }
                                    }
                                    else -> {
                                        if (typed.length < 16) typed += k
                                        config.sound.tap(0)
                                    }
                                }
                            },
                            isPrimaryCta = k == "OK",
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Text(k, fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = if (k == "OK") Color.White else colors.textMain, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

/**
 * memo_13: Letter N-Back Test (1/2/3-Back) with balanced accuracy override.
 */
@Composable
fun LetterNBackTestDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val n = when {
        config.stage <= 2 -> 1
        config.stage <= 6 -> 2
        else -> 3
    }
    val trials = 16
    val total = trials + n
    val alphabet = "ABCDEFGHJKLMNPQRT"
    val seq = remember(config.stage, n) {
        val list = mutableListOf<Char>()
        for (i in 0 until total) list += if (i >= n && Random.nextFloat() < 0.36f) list[i - n] else alphabet.random()
        list
    }
    var idx by remember { mutableIntStateOf(-1) }
    var tapped by remember { mutableStateOf(false) }
    var hitTargets by remember { mutableIntStateOf(0) }
    var targetTotal by remember { mutableIntStateOf(0) }
    var correctRejects by remember { mutableIntStateOf(0) }
    var nonTargetTotal by remember { mutableIntStateOf(0) }
    var falseAlarms by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        for (i in 0 until total) {
            if (i > n) {
                val isMatch = seq[i - 1] == seq[i - 1 - n]
                if (isMatch) {
                    targetTotal++
                    if (tapped) hitTargets++
                } else {
                    nonTargetTotal++
                    if (!tapped) correctRejects++ else falseAlarms++
                }
            }
            tapped = false
            idx = i
            config.onHudUpdate("Letter ${i + 1}/$total", "$n-Back")
            config.sound.tap(i % 4)
            delay(1500)
        }
        val hitRate = if (targetTotal > 0) hitTargets.toDouble() / targetTotal else 1.0
        val crRate = if (nonTargetTotal > 0) correctRejects.toDouble() / nonTargetTotal else 1.0
        val balancedAcc = ((hitRate + crRate) * 50.0).coerceIn(0.0, 100.0)
        config.onComplete(
            DrillRunMetrics(
                gameId = config.gameId, stage = config.stage, subLevel = config.subLevel,
                correctActions = hitTargets + correctRejects,
                wrongActions = falseAlarms + (targetTotal - hitTargets),
                accuracyOverridePct = balancedAcc,
                speedEfficiency = (balancedAcc / 100.0).coerceIn(0.0, 1.0),
                primaryResult = "${balancedAcc.toInt()}% bal.", speedLabel = "$n-Back Test",
                practiceMode = config.practiceMode,
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        DrillPromptBanner("Tap MATCH when letter equals the letter $n step${if (n > 1) "s" else ""} ago", accentHighlight = true)
        Box(
            modifier = Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(26.dp))
                .background(colors.bgCard).border(2.dp, colors.borderSoft, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (idx >= 0) "${seq[idx]}" else "—",
                fontFamily = JetBrainsMono, fontSize = 84.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
            )
        }
        TactileButton(
            onClick = { tapped = true; config.sound.tap(2) },
            isPrimaryCta = tapped,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            Text(if (tapped) "MATCH ✓" else "MATCH ($n-BACK)", fontFamily = PlusJakartaSans, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (tapped) Color.White else colors.textMain, modifier = Modifier.align(Alignment.Center))
        }
    }
}
