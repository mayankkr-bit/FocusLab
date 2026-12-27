package com.mayank.focuslab.drills

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.data.DailyBrainExamRecord
import com.mayank.focuslab.data.DailyBrainPart
import com.mayank.focuslab.data.DailySeededRecord
import com.mayank.focuslab.data.todayIsoDate
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Exact FNV-1a 32-bit string hash matching `dateSeed` / `hashStr` in www/index.html. */
fun fnv1aSeed(str: String): Int {
    var h = 2166136261u
    for (ch in str) {
        h = h xor ch.code.toUInt()
        h *= 16777619u
    }
    return h.toInt()
}

/** Exact Mulberry32 deterministic PRNG matching www/index.html L18232 / L20165. */
class Mulberry32(seed: Int) {
    private var a: Int = seed
    fun nextDouble(): Double {
        a += 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        val res = (t xor (t ushr 14)).toUInt().toDouble()
        return res / 4294967296.0
    }
    fun nextInt(bound: Int): Int = floor(nextDouble() * bound).toInt().coerceIn(0, max(0, bound - 1))
    fun nextBool(prob: Double = 0.5): Boolean = nextDouble() < prob
    fun <T> shuffled(items: List<T>): List<T> = items.sortedBy { nextDouble() }
}

private fun medianOf(list: List<Double>): Double {
    if (list.isEmpty()) return 0.0
    val s = list.sorted()
    val m = s.size / 2
    return if (s.size % 2 == 1) s[m] else (s[m - 1] + s[m]) / 2.0
}

private fun madOf(list: List<Double>): Double {
    if (list.size < 2) return 0.0
    val m = medianOf(list)
    return medianOf(list.map { abs(it - m) }) * 1.4826
}

// ============================================================================
// 1. COMBO GAUNTLET (3-Min Endless, 3 Hearts, x1..x5, switches pillar / 15s)
// ============================================================================
private fun gauntletMult(combo: Int): Int = when {
    combo >= 10 -> 5
    combo >= 5 -> 3
    combo >= 2 -> 2
    else -> 1
}

private val GAUNTLET_PHASES = listOf("CONCENTRATION", "REFLEX", "MEMORY", "IQ")

@Composable
fun ComboGauntletMode(
    bestScore: Int,
    sound: SoundHapticsEngine,
    onHudUpdate: (stepText: String, timerText: String) -> Unit,
    onFinish: (score: Int, earnedCoins: Int) -> Unit,
    onExit: () -> Unit,
) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val totalMs = 180_000L

    var hearts by remember { mutableIntStateOf(3) }
    var combo by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var phaseIdx by remember { mutableIntStateOf(0) }
    var roundTick by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var finishReason by remember { mutableStateOf("") }
    var earnedCoins by remember { mutableIntStateOf(0) }
    var bestAfter by remember { mutableIntStateOf(bestScore) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    var lastSwitchMs by remember { mutableDoubleStateOf(0.0) }

    // Memory mini reveal
    var memDigits by remember { mutableStateOf<List<Int>>(emptyList()) }
    var memAskPos by remember { mutableIntStateOf(0) }
    var memOptions by remember { mutableStateOf<List<Int>>(emptyList()) }
    var memReveal by remember { mutableStateOf(true) }

    // Concentration mini
    var oddBase by remember { mutableStateOf("O") }
    var oddChar by remember { mutableStateOf("0") }
    var oddIdx by remember { mutableIntStateOf(0) }

    // Reflex mini
    var refDir by remember { mutableIntStateOf(0) } // 0=UP,1=DOWN,2=LEFT,3=RIGHT
    var refInv by remember { mutableStateOf(false) }

    // IQ mini
    var iqA by remember { mutableIntStateOf(5) }
    var iqB by remember { mutableIntStateOf(4) }
    var iqOpts by remember { mutableStateOf<List<Int>>(emptyList()) }

    fun finishRun(reason: String) {
        if (finished) return
        finished = true
        finishReason = reason
        val earned = min(18, max(2, score / 180))
        earnedCoins = earned
        bestAfter = max(bestScore, score)
        sound.celebrate(false)
        onFinish(score, earned)
    }

    fun generateMini(phase: Int) {
        when (phase) {
            0 -> {
                val pairs = listOf("O" to "0", "E" to "F", "M" to "W", "B" to "8")
                val (b, o) = pairs.random()
                oddBase = b; oddChar = o
                oddIdx = (0..8).random()
            }
            1 -> {
                refDir = (0..3).random()
                refInv = kotlin.random.Random.nextFloat() < 0.45f
            }
            2 -> {
                val nums = List(4) { (1..9).random() }
                val pos = (0..3).random()
                val ans = nums[pos]
                val set = linkedSetOf(ans, (ans % 9) + 1, ((ans + 2) % 9) + 1, ((ans + 5) % 9) + 1)
                var extra = 1
                while (set.size < 4) set += ((extra++ % 9) + 1)
                memDigits = nums
                memAskPos = pos
                memOptions = set.take(4).shuffled()
                memReveal = true
            }
            else -> {
                val a = 4 + (0..13).random()
                val b = 3 + (0..11).random()
                val ans = a + b
                iqA = a; iqB = b
                iqOpts = listOf(ans, ans + 1, ans - 1, ans + 2).shuffled()
            }
        }
        roundTick++
    }

    LaunchedEffect(Unit) {
        startNs = System.nanoTime()
        lastSwitchMs = 0.0
        generateMini(0)
        onHudUpdate("0 PTS", "180s")
        while (!finished) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            val remMs = max(0.0, totalMs - elapsedMs)
            onHudUpdate("$score PTS", "${ceil(remMs / 1000.0).toInt()}s")
            if (elapsedMs - lastSwitchMs >= 15_000.0) {
                lastSwitchMs = elapsedMs
                phaseIdx = (phaseIdx + 1) % GAUNTLET_PHASES.size
                generateMini(phaseIdx)
            }
            if (remMs <= 0.0) {
                finishRun("Survived all 3 minutes!")
                break
            }
            withFrameNanos { }
        }
    }

    LaunchedEffect(phaseIdx, roundTick) {
        if (phaseIdx == 2 && memReveal && !finished) {
            delay(1100)
            memReveal = false
        }
    }

    fun onHit() {
        combo++
        score += 25 * gauntletMult(combo)
        sound.tap(combo)
        generateMini(phaseIdx)
    }

    fun onMiss() {
        hearts--
        combo = 0
        sound.softMiss()
        if (hearts <= 0) finishRun("Out of hearts")
        else generateMini(phaseIdx)
    }

    if (finished) {
        SurfaceCard(modifier = Modifier.fillMaxWidth().widthIn(max = 340.dp), cornerRadius = 24.dp) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(colors.accentSoft).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("COMBO GAUNTLET", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                }
                Text("$score PTS", fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text("$finishReason • Best: $bestAfter PTS", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, textAlign = TextAlign.Center)
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.emeraldSoft).padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+$earnedCoins Focus Coins Earned", fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.emerald)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onExit, modifier = Modifier.weight(1f).height(44.dp)) {
                        Text("Done", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(
                        onClick = {
                            hearts = 3; combo = 0; score = 0; phaseIdx = 0; finished = false
                            startNs = System.nanoTime(); lastSwitchMs = 0.0
                            generateMini(0)
                        },
                        isPrimaryCta = true,
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Text("Play Again", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 345.dp).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top strip: Hearts | Phase | Multiplier & Score
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("♥".repeat(hearts) + "♡".repeat(max(0, 3 - hearts)), fontSize = 15.sp, color = colors.accent)
                Text(GAUNTLET_PHASES[phaseIdx], fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(colors.amberSoft).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("x${gauntletMult(combo)} • $score", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber)
                }
            }
        }

        // Play box
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (phaseIdx) {
                    0 -> {
                        Text("TAP THE ODD GLYPH", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSub)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0..2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (c in 0..2) {
                                        val idx = r * 3 + c
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.bgSubtle)
                                                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                                                .clickable { if (idx == oddIdx) onHit() else onMiss() },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(if (idx == oddIdx) oddChar else oddBase, fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        val syms = listOf("↑", "↓", "←", "→")
                        val opp = listOf(1, 0, 3, 2)
                        val ans = if (refInv) opp[refDir] else refDir
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (refInv) Color.Transparent else colors.accent)
                                .then(
                                    if (refInv) Modifier.drawBehind {
                                        drawRoundRect(
                                            color = colors.accent,
                                            cornerRadius = CornerRadius(18.dp.toPx()),
                                            style = Stroke(width = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
                                        )
                                    } else Modifier
                                )
                                .padding(horizontal = 28.dp, vertical = 14.dp),
                        ) {
                            Text(syms[refDir], fontFamily = JetBrainsMono, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = if (refInv) colors.accent else Color.White)
                        }
                        Text(if (refInv) "HOLLOW = OPPOSITE" else "SOLID = MATCH", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSub)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            syms.forEachIndexed { idx, s ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.bgSubtle)
                                        .border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                                        .clickable { if (idx == ans) onHit() else onMiss() }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) { Text(s, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                            }
                        }
                    }
                    2 -> {
                        if (memReveal) {
                            Text("MEMORIZE", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSub)
                            Text(memDigits.joinToString("  "), fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        } else {
                            Text("What was digit #${memAskPos + 1}?", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSub)
                            val ans = memDigits.getOrElse(memAskPos) { 1 }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                memOptions.forEach { v ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.bgSubtle)
                                            .border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                                            .clickable { if (v == ans) onHit() else onMiss() }
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) { Text("$v", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                                }
                            }
                        }
                    }
                    else -> {
                        val ans = iqA + iqB
                        Text("SOLVE FAST", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textSub)
                        Text("$iqA + $iqB = ?", fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            iqOpts.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { v ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.bgSubtle)
                                                .border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                                                .clickable { if (v == ans) onHit() else onMiss() }
                                                .padding(vertical = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) { Text("$v", fontFamily = JetBrainsMono, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. DAILY SEEDED CHALLENGE (Mulberry32 date seed, 1 attempt / day)
// ============================================================================
private data class DailyQ(val expr: String, val ans: Int, val opts: List<Int>)

@Composable
fun DailySeededChallengeMode(
    dateStr: String = todayIsoDate(),
    existingRecord: DailySeededRecord?,
    sound: SoundHapticsEngine,
    onHudUpdate: (stepText: String, timerText: String) -> Unit,
    onComplete: (record: DailySeededRecord, rewardCoins: Int) -> Unit,
    onExit: () -> Unit,
) {
    val colors = FL.colors
    val questions = remember(dateStr) {
        val rng = Mulberry32(fnv1aSeed("FL_DAILY_$dateStr"))
        List(10) {
            val a = 3 + rng.nextInt(18)
            val b = 2 + rng.nextInt(15)
            val isSub = rng.nextBool(0.35)
            val ans = if (isSub) max(a, b) - min(a, b) else a + b
            val expr = if (isSub) "${max(a, b)} − ${min(a, b)}" else "$a + $b"
            val opts = rng.shuffled(listOf(ans, ans + 1, max(0, ans - 1), ans + 2))
            DailyQ(expr, ans, opts)
        }
    }

    var idx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var doneRecord by remember { mutableStateOf(existingRecord) }
    var rewardCoins by remember { mutableIntStateOf(0) }
    val startNs = remember(dateStr) { System.nanoTime() }

    LaunchedEffect(idx, doneRecord) {
        if (doneRecord == null) {
            onHudUpdate("${idx + 1}/10", "Seeded")
        } else {
            onHudUpdate("Done", "Seeded")
        }
    }

    val fin = doneRecord
    if (fin != null) {
        SurfaceCard(modifier = Modifier.fillMaxWidth().widthIn(max = 340.dp), cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(colors.amberSoft).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("DAILY SEEDED BOARD", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber)
                }
                Text("${fin.score} PTS", fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(
                    "${fin.hits}/10 Correct • ${"%.1f".format(fin.sec)}s" + if (rewardCoins > 0) " • +$rewardCoins Coins" else "",
                    fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub,
                )
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("#1 Apex Benchmark — 920 PTS", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                    Text("#2 Sharp Benchmark — 780 PTS", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
                    Text("★ You ($dateStr) — ${fin.score} PTS", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                }
                TactileButton(onClick = onExit, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(46.dp)) {
                    Text("Back to Today", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
        return
    }

    val q = questions[idx]
    SurfaceCard(modifier = Modifier.fillMaxWidth().widthIn(max = 340.dp), cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("GLOBAL SEED #${idx + 1} OF 10", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMut)
            Text("${q.expr} = ?", fontFamily = JetBrainsMono, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                q.opts.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { v ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.bgSubtle)
                                    .border(1.5.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                                    .clickable {
                                        val nextHits = if (v == q.ans) {
                                            sound.tap(hits + 1); hits + 1
                                        } else {
                                            sound.softMiss(); hits
                                        }
                                        hits = nextHits
                                        if (idx >= 9) {
                                            val sec = (System.nanoTime() - startNs) / 1_000_000_000.0
                                            val sc = min(1000, (nextHits * 85 + max(0.0, 150.0 - sec * 3.0)).roundToInt())
                                            val rec = DailySeededRecord(sc, nextHits, (sec * 10.0).roundToInt() / 10.0)
                                            val rew = max(5, (sc / 75.0).roundToInt())
                                            rewardCoins = rew
                                            doneRecord = rec
                                            sound.celebrate(false)
                                            onComplete(rec, rew)
                                        } else {
                                            idx++
                                        }
                                    }
                                    .padding(vertical = 15.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$v", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. DEDICATED DAILY TOUGH 6-TEST BRAIN AGE EXAM
// ============================================================================
private data class BrainTestGuide(
    val key: String,
    val label: String,
    val goal: String,
    val shortRule: String,
    val steps: List<String>,
)

private val BRAIN_EXAM_GUIDES = listOf(
    BrainTestGuide(
        "reflex", "1. Neural Reflex + Decoy Trap",
        "Tap as fast as possible ONLY when the box turns GREEN.",
        "Wait on dark · Ignore AMBER · Tap on GREEN",
        listOf(
            "Wait calmly while the box is dark.",
            "If it flashes AMBER (decoy), DO NOT TAP — it is a trap!",
            "Tap immediately the instant it turns GREEN.",
        ),
    ),
    BrainTestGuide(
        "dsst", "2. High-Speed Symbol Code (20s)",
        "Match the big center symbol to its number (1–6) for 20 seconds.",
        "Find the symbol in the top key & tap its number 1–6",
        listOf(
            "Check the scrambled symbol key bar at the top.",
            "Look at the large symbol in the center box.",
            "Tap its matching number button below as fast as you can.",
        ),
    ),
    BrainTestGuide(
        "stroop", "3. Dual-Rule Stroop Conflict",
        "Follow the box border rule: tap either the INK COLOR or the WRITTEN WORD.",
        "SOLID border = Tap INK COLOR · DASHED = Tap WORD",
        listOf(
            "SOLID border: Ignore the word and tap its INK COLOR.",
            "DASHED border: Tap the WRITTEN WORD itself.",
            "Complete 12 quick trials accurately.",
        ),
    ),
    BrainTestGuide(
        "memory", "4. Reverse Working Memory Span",
        "Watch the tiles flash, then tap them back in REVERSE order.",
        "Watch flashes · Tap tiles back in REVERSE order",
        listOf(
            "Watch the red tiles light up one by one on the 3×3 grid.",
            "Tap them back from the LAST tile back to the FIRST.",
            "Each round gets 1 tile longer (1 retry allowed).",
        ),
    ),
    BrainTestGuide(
        "impulse", "5. Rapid Go / No-Go Brake",
        "Tap GREEN circles fast, but DO NOT tap RED squares.",
        "Tap GREEN circle · Do NOT tap RED square",
        listOf(
            "Signals flash quickly (15 signals total).",
            "GREEN circle = TAP the pad immediately.",
            "RED square = HOLD BACK and do not tap.",
        ),
    ),
    BrainTestGuide(
        "logic", "6. Timed Fluid Logic Deduction",
        "Find the pattern in the number sequence and tap the next number.",
        "Find the pattern & pick the next number",
        listOf(
            "Spot the math rule (+, ×, squares, alternating, or Fibonacci).",
            "Tap the correct 6th number from the 4 choices.",
            "6 quick puzzles — accuracy and speed both count.",
        ),
    ),
)

@Composable
fun DailyBrainAgeExamModal(
    userName: String,
    chronoAge: Int?,
    lastRecord: DailyBrainExamRecord?,
    sound: SoundHapticsEngine,
    onSaveRecord: (DailyBrainExamRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FL.colors
    val dateStr = remember { todayIsoDate() }
    val rng = remember(dateStr) { Mulberry32(fnv1aSeed("FL_TOUGH_BA_$dateStr")) }

    // step: -1 = intro, 0..5 = active guide/test, 6 = results
    var step by remember { mutableIntStateOf(-1) }
    var showingGuide by remember { mutableStateOf(true) }
    var showInlineManual by remember { mutableStateOf(false) }
    val parts = remember { mutableStateListOf<DailyBrainPart>() }
    var finalRec by remember { mutableStateOf<DailyBrainExamRecord?>(null) }

    fun finishRound(key: String, rawScore: Double, detail: String) {
        parts += DailyBrainPart(key, rawScore.roundToInt().coerceIn(0, 100), detail)
        showInlineManual = false
        if (step >= 5) {
            val weights = mapOf("dsst" to 0.22, "reflex" to 0.20, "memory" to 0.18, "stroop" to 0.16, "logic" to 0.14, "impulse" to 0.10)
            var ws = 0.0; var wt = 0.0
            parts.forEach { p -> val w = weights[p.key] ?: 0.15; ws += p.score * w; wt += w }
            val score = (ws / max(0.01, wt)).roundToInt()
            val base = (chronoAge ?: 25).toDouble()
            val expected = if (base <= 26.0) 68.0 + min(7.0, (base - 14.0) * 0.6) else max(46.0, 75.0 - (base - 26.0) * 0.38)
            val age = (base + (expected - score) * 0.44).coerceIn(max(15.0, base - 16.0), min(86.0, base + 22.0)).roundToInt().toDouble()
            val delta = if (chronoAge != null) age - chronoAge else 0.0
            val rec = DailyBrainExamRecord(
                date = dateStr, brainAge = age, deltaYears = delta, score = score,
                ca = chronoAge, conf = if (chronoAge != null) 96 else 86, parts = parts.toList(),
            )
            finalRec = rec
            sound.celebrate(true)
            onSaveRecord(rec)
            step = 6
        } else {
            step++
            showingGuide = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        SurfaceCard(modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp), cornerRadius = 24.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (step) {
                    -1 -> {
                        Text("DEDICATED BRAIN AGE EXAM · $dateStr", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        Text(
                            if (userName.isNotBlank()) "$userName's Daily Tough Brain Age Test" else "Daily Tough Brain Age Test",
                            fontFamily = PlusJakartaSans, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
                        )
                        Text(
                            "100% separate from normal games. Every day generates a fresh 6-test clinical battery: Decoy Reflex, Scrambled Symbol Code, Dual-Rule Stroop, Reverse Memory, Go/No-Go Brake, and Fluid Logic.",
                            fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, lineHeight = 17.sp,
                        )
                        if (lastRecord != null) {
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(10.dp)) {
                                Text(
                                    "Last Exam (${lastRecord.date}): ${lastRecord.brainAge.roundToInt()} yrs · Score ${lastRecord.score}/100",
                                    fontFamily = JetBrainsMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain,
                                )
                            }
                        }
                        TactileButton(
                            onClick = { sound.tap(0); parts.clear(); step = 0; showingGuide = true },
                            isPrimaryCta = true,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) { Text("Start Today's Tough Exam →", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center)) }
                        TactileButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(42.dp)) {
                            Text("Cancel", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                        }
                    }

                    6 -> {
                        finalRec?.let { rec ->
                            Text("DEDICATED EXAM COMPLETE · ${rec.date}", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            Text(
                                "${rec.brainAge.roundToInt()} yrs",
                                fontFamily = JetBrainsMono, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold,
                                color = colors.accent, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                            )
                            val deltaTxt = when {
                                chronoAge == null -> "Set your real age in Settings to compare"
                                rec.deltaYears < 0 -> "${(-rec.deltaYears).roundToInt()} yrs younger than your age!"
                                rec.deltaYears == 0.0 -> "Exact match to your real age"
                                else -> "${rec.deltaYears.roundToInt()} yrs above your age"
                            }
                            Text(
                                deltaTxt, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                                color = if (chronoAge != null && rec.deltaYears <= 0) colors.emerald else colors.amber,
                                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rec.parts.forEach { p ->
                                    val label = BRAIN_EXAM_GUIDES.firstOrNull { it.key == p.key }?.label ?: p.key
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label, fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                            Text("${p.detail} · ${p.score}", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                        }
                                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(colors.bgSubtle)) {
                                            Box(Modifier.fillMaxHeight().fillMaxWidth((p.score / 100f).coerceIn(0.04f, 1f)).clip(RoundedCornerShape(999.dp)).background(colors.accent))
                                        }
                                    }
                                }
                            }
                            TactileButton(onClick = onDismiss, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(46.dp)) {
                                Text("Save Brain Age", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                    }

                    else -> {
                        val g = BRAIN_EXAM_GUIDES[step]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (showingGuide) "Round ${step + 1} of 6 · How to Play" else g.label, fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!showingGuide) {
                                    Text(
                                        "? Manual",
                                        fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colors.accentSoft).clickable { showInlineManual = !showInlineManual }.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                                Text("Quit", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.clickable { onDismiss() })
                            }
                        }
                        // Progress bar
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)).background(colors.bgSubtle)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth((step / 6f).coerceIn(0f, 1f)).background(colors.accent))
                        }

                        if (showingGuide) {
                            Text(g.label, fontFamily = PlusJakartaSans, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            Text(g.goal, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textSub)
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                g.steps.forEachIndexed { i, st ->
                                    Text("${i + 1}. $st", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                }
                            }
                            TactileButton(
                                onClick = { sound.tap(0); showingGuide = false },
                                isPrimaryCta = true,
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                            ) {
                                Text("Start Round ${step + 1} →", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(colors.accentSoft).border(1.dp, colors.borderAccent, RoundedCornerShape(11.dp)).padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text("How to play: ${g.shortRule}", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                            }
                            if (showInlineManual) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(g.goal, fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                    g.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub) }
                                }
                            }
                            when (g.key) {
                                "reflex" -> BrainAgeReflexTest(rng, sound) { s, d -> finishRound("reflex", s, d) }
                                "dsst" -> BrainAgeDsstTest(rng, sound) { s, d -> finishRound("dsst", s, d) }
                                "stroop" -> BrainAgeStroopTest(rng, sound) { s, d -> finishRound("stroop", s, d) }
                                "memory" -> BrainAgeReverseMemTest(rng, sound) { s, d -> finishRound("memory", s, d) }
                                "impulse" -> BrainAgeImpulseTest(rng, sound) { s, d -> finishRound("impulse", s, d) }
                                else -> BrainAgeLogicTest(rng, sound) { s, d -> finishRound("logic", s, d) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrainAgeReflexTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    var trial by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var state by remember { mutableIntStateOf(1) } // 1=wait, 2=green, 3=amber decoy, 0=feedback
    var padText by remember { mutableStateOf("WAIT") }
    var padColor by remember { mutableStateOf(Color(0xFF1E293B)) }
    var t0 by remember { mutableLongStateOf(0L) }
    var armTick by remember { mutableIntStateOf(0) }
    val samples = remember { mutableStateListOf<Double>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(armTick) {
        state = 1; padColor = Color(0xFF1E293B); padText = "WAIT"
        val isFake = rng.nextBool(0.35)
        delay((700 + rng.nextDouble() * 1600).toLong())
        if (state != 1) return@LaunchedEffect
        if (isFake) {
            state = 3; padColor = Color(0xFFD97706); padText = ""
            delay((420 + rng.nextDouble() * 500).toLong())
            if (state == 3) { state = 2; padColor = Color(0xFF059669); padText = ""; t0 = System.nanoTime() }
        } else {
            state = 2; padColor = Color(0xFF059669); padText = ""; t0 = System.nanoTime()
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(padColor)
                .clickable {
                    when (state) {
                        2 -> {
                            val rt = (System.nanoTime() - t0) / 1_000_000.0
                            state = 0
                            if (rt < 110.0) {
                                errors++; sound.softMiss(); padColor = Color(0xFFDC2626); padText = "Too early"
                                scope.launch { delay(620); armTick++ }
                            } else {
                                samples += rt; sound.tap(trial + 1); trial++
                                if (trial >= 6) {
                                    val med = medianOf(samples)
                                    val jit = madOf(samples)
                                    val sc = ((520.0 - med) / 290.0) * 100.0 - max(0.0, (jit - 30.0) * 0.25) - errors * 7.0
                                    onDone(sc.coerceIn(0.0, 100.0), "${med.roundToInt()}ms · ±${jit.roundToInt()}ms")
                                } else {
                                    padColor = Color(0xFF1E293B); padText = "${rt.roundToInt()} ms"
                                    scope.launch { delay(520); armTick++ }
                                }
                            }
                        }
                        1, 3 -> {
                            val fake = state == 3
                            state = 0; errors++; sound.softMiss()
                            padColor = Color(0xFFDC2626); padText = if (fake) "Decoy!" else "Too early"
                            scope.launch { delay(680); armTick++ }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(padText, fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = if (padText == "WAIT") 0.55f else 1f))
        }
        Text("Trial ${trial + 1} / 6 · Tap on Green", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = FL.colors.textSub)
    }
}

@Composable
private fun BrainAgeDsstTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    val colors = FL.colors
    val syms = remember { rng.shuffled(listOf("▲", "●", "■", "◆", "★", "✚")) }
    var cur by remember { mutableIntStateOf(rng.nextInt(6)) }
    var hits by remember { mutableIntStateOf(0) }
    var errs by remember { mutableIntStateOf(0) }
    var remSec by remember { mutableDoubleStateOf(20.0) }
    var alive by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val start = System.nanoTime()
        while (alive) {
            val el = (System.nanoTime() - start) / 1_000_000_000.0
            remSec = max(0.0, 20.0 - el)
            if (remSec <= 0.0) {
                alive = false
                val sc = (max(0.0, hits - errs * 0.8) / 18.0) * 100.0
                onDone(sc.coerceIn(0.0, 100.0), "$hits hits ($errs err)")
                break
            }
            delay(80)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Daily Scrambled Code", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
            Text("${"%.1f".format(remSec)}s", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            syms.forEachIndexed { i, s ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(colors.bgSubtle).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(s, fontSize = 15.sp, color = colors.accent)
                    Text("${i + 1}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = colors.textSub)
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle),
            contentAlignment = Alignment.Center,
        ) { Text(syms[cur], fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent) }
        (1..6).chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { d ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                            .clickable(enabled = alive) {
                                if (d == cur + 1) { hits++; sound.tap(hits) } else { errs++; sound.softMiss() }
                                cur = rng.nextInt(6)
                            }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("$d", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                }
            }
        }
    }
}

@Composable
private fun BrainAgeStroopTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    val colors = FL.colors
    val palette = listOf("RED" to Color(0xFFDC2626), "BLUE" to Color(0xFF2563EB), "GREEN" to Color(0xFF059669), "AMBER" to Color(0xFFD97706))
    var n by remember { mutableIntStateOf(0) }
    var ok by remember { mutableIntStateOf(0) }
    var wordIdx by remember { mutableIntStateOf(0) }
    var inkIdx by remember { mutableIntStateOf(1) }
    var readWord by remember { mutableStateOf(false) }
    var t0 by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }

    fun next() {
        val a = rng.nextInt(4)
        val b = (a + 1 + rng.nextInt(3)) % 4
        wordIdx = a; inkIdx = b; readWord = rng.nextBool(0.35)
        t0 = System.nanoTime()
    }
    LaunchedEffect(Unit) { next() }
    val ans = if (readWord) wordIdx else inkIdx

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Trial ${n + 1}/12 · ${if (readWord) "DASHED = TAP WORD" else "SOLID = TAP INK COLOR"}", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
        Box(
            modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp)).background(colors.bgSubtle)
                .then(
                    if (readWord) Modifier.drawBehind {
                        drawRoundRect(color = colors.accent, cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(width = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))))
                    } else Modifier.border(1.5.dp, colors.borderSoft, RoundedCornerShape(16.dp))
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(palette[wordIdx].first, fontFamily = PlusJakartaSans, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = palette[inkIdx].second)
                Text(if (readWord) "TAP WORD" else "TAP INK", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textMut)
            }
        }
        palette.chunked(2).forEachIndexed { rIdx, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { cIdx, (name, _) ->
                    val k = rIdx * 2 + cIdx
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                            .clickable {
                                val dt = (System.nanoTime() - t0) / 1_000_000.0
                                if (k == ans) { ok++; rts += dt; sound.tap(ok) } else sound.softMiss()
                                n++
                                if (n >= 12) {
                                    val med = if (rts.isNotEmpty()) medianOf(rts) else 1500.0
                                    val sc = (ok / 12.0) * 65.0 + (((1450.0 - med) / 850.0) * 100.0).coerceIn(0.0, 100.0) * 0.35
                                    onDone(sc.coerceIn(0.0, 100.0), "$ok/12 · ${med.roundToInt()}ms")
                                } else next()
                            }.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(name, fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                }
            }
        }
    }
}

@Composable
private fun BrainAgeReverseMemTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    val colors = FL.colors
    var len by remember { mutableIntStateOf(3) }
    var best by remember { mutableIntStateOf(2) }
    var strikes by remember { mutableIntStateOf(0) }
    var seq by remember { mutableStateOf<List<Int>>(emptyList()) }
    var idx by remember { mutableIntStateOf(0) }
    var litTile by remember { mutableIntStateOf(-1) }
    var locked by remember { mutableStateOf(true) }
    var caption by remember { mutableStateOf("Watch carefully...") }
    var roundTick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(roundTick) {
        locked = true; idx = 0
        val s = List(len) { rng.nextInt(9) }
        seq = s
        caption = "Watch $len flashes · Recall in REVERSE"
        delay(500)
        for (k in s) {
            litTile = k; sound.tap(k)
            delay(310)
            litTile = -1
            delay(130)
        }
        caption = "Tap in REVERSE order ($len tiles)"
        locked = false
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(caption, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..2) {
                        val k = r * 3 + c
                        val on = litTile == k
                        Box(
                            Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (on) colors.accent else colors.bgSubtle)
                                .border(1.5.dp, if (on) colors.accent else colors.borderSoft, RoundedCornerShape(14.dp))
                                .clickable(enabled = !locked) {
                                    scope.launch { litTile = k; delay(130); if (litTile == k) litTile = -1 }
                                    if (k != seq[seq.size - 1 - idx]) {
                                        locked = true; strikes++; sound.softMiss()
                                        if (strikes >= 2) {
                                            onDone((((best - 2) / 5.0) * 100.0).coerceIn(0.0, 100.0), "Reverse Span $best")
                                        } else {
                                            caption = "1 strike — retrying length $len"
                                            scope.launch { delay(620); roundTick++ }
                                        }
                                    } else {
                                        sound.tap(idx + 1); idx++
                                        if (idx == len) {
                                            best = len; len++; locked = true
                                            if (len > 7) onDone(100.0, "Reverse Span 7")
                                            else { caption = "Cleared Reverse $best!"; scope.launch { delay(520); roundTick++ } }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrainAgeImpulseTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    val colors = FL.colors
    var n by remember { mutableIntStateOf(0) }
    var goH by remember { mutableIntStateOf(0) }
    var goT by remember { mutableIntStateOf(0) }
    var ngOk by remember { mutableIntStateOf(0) }
    var ngT by remember { mutableIntStateOf(0) }
    var isGo by remember { mutableStateOf(true) }
    var showing by remember { mutableStateOf(false) }
    var tapped by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("Ready…") }
    var t0 by remember { mutableLongStateOf(0L) }
    val rts = remember { mutableStateListOf<Double>() }

    LaunchedEffect(Unit) {
        delay(650)
        for (i in 1..15) {
            n = i; tapped = false
            isGo = rng.nextBool(0.68)
            if (isGo) goT++ else ngT++
            msg = if (isGo) "GO — TAP!" else "NO-GO — HOLD!"
            showing = true
            t0 = System.nanoTime()
            delay(680)
            if (!isGo && !tapped) ngOk++
            showing = false
            delay((220 + rng.nextDouble() * 240).toLong())
        }
        val med = if (rts.isNotEmpty()) medianOf(rts) else 700.0
        val goFrac = if (goT > 0) goH.toDouble() / goT else 1.0
        val ngFrac = if (ngT > 0) ngOk.toDouble() / ngT else 1.0
        val sc = (goFrac * 0.4 + ngFrac * 0.45) * 100.0 + (((680.0 - med) / 380.0) * 100.0).coerceIn(0.0, 100.0) * 0.15
        onDone(sc.coerceIn(0.0, 100.0), "$goH/$goT Go · $ngOk/$ngT Brake")
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Signal $n/15 · Fast Brake Test", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (!showing) colors.bgSubtle else if (isGo) Color(0xFF059669) else Color(0xFFDC2626))
                .clickable {
                    if (tapped || !showing || n == 0) return@clickable
                    tapped = true
                    if (isGo) { goH++; rts += (System.nanoTime() - t0) / 1_000_000.0; sound.tap(goH) }
                    else { sound.softMiss(); msg = "TRAP! Brake on RED" }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (showing) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(62.dp).clip(if (isGo) CircleShape else RoundedCornerShape(10.dp)).background(Color.White))
                    Text(msg, fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun BrainAgeLogicTest(rng: Mulberry32, sound: SoundHapticsEngine, onDone: (Double, String) -> Unit) {
    val colors = FL.colors
    fun makeQ(): Pair<String, Pair<Int, List<Int>>> {
        val t = rng.nextInt(5)
        val a = 2 + rng.nextInt(7)
        val d = 3 + rng.nextInt(6)
        val e = 2 + rng.nextInt(5)
        val g = 2 + rng.nextInt(2)
        val s = IntArray(6)
        for (i in 0..5) {
            s[i] = when (t) {
                0 -> a + d * i
                1 -> (a * g.toDouble().pow(i)).roundToInt()
                2 -> (a + i) * (a + i)
                3 -> if (i == 0) a else s[i - 1] + (if (i % 2 == 1) d else e)
                else -> if (i == 0) a else if (i == 1) a + e else s[i - 1] + s[i - 2]
            }
        }
        val x = s[5]
        val opts = linkedSetOf(x)
        while (opts.size < 4) {
            val delta = rng.nextInt(11) - 5
            opts += if (delta == 0) x + 6 else x + delta
        }
        return (s.take(5).joinToString(", ") + ", ?") to (x to rng.shuffled(opts.toList()))
    }

    var n by remember { mutableIntStateOf(0) }
    var ok by remember { mutableIntStateOf(0) }
    var cur by remember { mutableStateOf(makeQ()) }
    var t0 by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Daily Fluid Logic · ${n + 1}/6", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub)
        Text(cur.first, fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, textAlign = TextAlign.Center)
        cur.second.second.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { v ->
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(colors.bgCard).border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                            .clickable {
                                val dt = (System.nanoTime() - t0) / 1_000_000.0
                                if (v == cur.second.first) { ok++; rts += dt; sound.tap(ok) } else sound.softMiss()
                                n++
                                if (n >= 6) {
                                    val med = if (rts.isNotEmpty()) medianOf(rts) else 8000.0
                                    val sc = (ok / 6.0) * 82.0 + (((9000.0 - med) / 6500.0) * 100.0).coerceIn(0.0, 100.0) * 0.18
                                    onDone(sc.coerceIn(0.0, 100.0), "$ok/6 · ${"%.1f".format(med / 1000.0)}s")
                                } else {
                                    cur = makeQ(); t0 = System.nanoTime()
                                }
                            }.padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("$v", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                }
            }
        }
    }
}
