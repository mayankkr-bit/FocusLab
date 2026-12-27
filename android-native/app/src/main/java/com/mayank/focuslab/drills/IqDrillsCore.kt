package com.mayank.focuslab.drills

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Shared geometric tile model matching `renderIQTileSVG` (www/index.html L12133-12173).
 * shape: 0=triangle, 1=square, 2=circle, 3=diamond, 4=arrow
 * fill:  0=none, 1=solid, 2=translucent (0x33)
 */
data class IqTile(
    val shape: Int = 0,
    val color: Int = 0,
    val fill: Int = 1,
    val rot: Int = 0,
    val count: Int = 1,
    val dots: Int = 0,
) {
    fun semanticKey(includeDots: Boolean = true): String =
        "$shape-$color-$fill-${if (shape == 4) rot else 0}-$count${if (includeDots) "-$dots" else ""}"
}

private val IQ_TILE_COLORS = listOf(
    Color(0xFFDC2626),
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFD97706),
    Color(0xFF7C3AED),
)

@Composable
fun IqTileCanvas(
    tile: IqTile,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val u = min(size.width, size.height) / 100f
        val strokeCol = IQ_TILE_COLORS[tile.color.mod(IQ_TILE_COLORS.size)]
        val fillCol: Color? = when (tile.fill) {
            1 -> strokeCol
            2 -> strokeCol.copy(alpha = 0.2f)
            else -> null
        }

        fun drawSingle(cx: Float, cy: Float, r: Float) {
            rotate(degrees = tile.rot.toFloat(), pivot = Offset(cx, cy)) {
                val strokeW = (if (tile.shape == 4) 2.4f else 2.6f) * u
                val strokeStyle = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                when (tile.shape) {
                    0 -> { // Triangle
                        val p = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r * 0.92f, cy + r * 0.8f)
                            lineTo(cx - r * 0.92f, cy + r * 0.8f)
                            close()
                        }
                        if (fillCol != null) drawPath(p, color = fillCol, style = Fill)
                        drawPath(p, color = strokeCol, style = strokeStyle)
                    }
                    1 -> { // Square
                        val side = r * 1.64f
                        val tl = Offset(cx - r * 0.82f, cy - r * 0.82f)
                        val cr = CornerRadius(3f * u, 3f * u)
                        if (fillCol != null) drawRoundRect(color = fillCol, topLeft = tl, size = Size(side, side), cornerRadius = cr, style = Fill)
                        drawRoundRect(color = strokeCol, topLeft = tl, size = Size(side, side), cornerRadius = cr, style = strokeStyle)
                    }
                    2 -> { // Circle
                        val rad = r * 0.86f
                        if (fillCol != null) drawCircle(color = fillCol, radius = rad, center = Offset(cx, cy), style = Fill)
                        drawCircle(color = strokeCol, radius = rad, center = Offset(cx, cy), style = strokeStyle)
                    }
                    3 -> { // Diamond
                        val p = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r * 0.85f, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r * 0.85f, cy)
                            close()
                        }
                        if (fillCol != null) drawPath(p, color = fillCol, style = Fill)
                        drawPath(p, color = strokeCol, style = strokeStyle)
                    }
                    else -> { // Directional Arrow
                        val p = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r * 0.78f, cy + r * 0.15f)
                            lineTo(cx + r * 0.28f, cy + r * 0.15f)
                            lineTo(cx + r * 0.28f, cy + r * 0.92f)
                            lineTo(cx - r * 0.28f, cy + r * 0.92f)
                            lineTo(cx - r * 0.28f, cy + r * 0.15f)
                            lineTo(cx - r * 0.78f, cy + r * 0.15f)
                            close()
                        }
                        if (fillCol != null) drawPath(p, color = fillCol, style = Fill)
                        drawPath(p, color = strokeCol, style = strokeStyle)
                    }
                }
            }
        }

        when (tile.count) {
            1 -> drawSingle(50f * u, 50f * u, 26f * u)
            2 -> {
                drawSingle(31f * u, 50f * u, 17f * u)
                drawSingle(69f * u, 50f * u, 17f * u)
            }
            else -> {
                drawSingle(50f * u, 28f * u, 15f * u)
                drawSingle(30f * u, 68f * u, 15f * u)
                drawSingle(70f * u, 68f * u, 15f * u)
            }
        }

        if (tile.dots > 0) {
            val dPos = when (tile.dots) {
                1 -> listOf(50f to 88f)
                2 -> listOf(40f to 88f, 60f to 88f)
                else -> listOf(32f to 88f, 50f to 88f, 68f to 88f)
            }
            dPos.forEach { (dx, dy) ->
                drawCircle(color = dotColor, radius = 4f * u, center = Offset(dx * u, dy * u))
            }
        }
    }
}

@Composable
internal fun IqCountdownBar(progress: Float, maxWidth: Dp = 320.dp) {
    val colors = FL.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = maxWidth)
            .height(6.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.bgSubtle),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accent),
        )
    }
}

internal fun iqOptionBg(
    state: Int, // 0=normal, 1=ok, 2=wrong
    bgCard: Color,
    emeraldSoft: Color,
    accentSoft: Color,
): Color = when (state) {
    1 -> emeraldSoft
    2 -> accentSoft
    else -> bgCard
}

internal fun iqOptionBorder(
    state: Int,
    borderSoft: Color,
    emerald: Color,
    accent: Color,
): Color = when (state) {
    1 -> emerald
    2 -> accent
    else -> borderSoft
}

private fun subLevelSpeed(subLevel: Int): Double = when (subLevel.coerceIn(1, 4)) {
    1 -> 1.0
    2 -> 1.12
    3 -> 1.26
    else -> 1.42
}

private fun buildSpeedEff(hits: Int, rts: List<Double>, timeMs: Long): Double {
    if (hits == 0) return 0.0
    val mean = if (rts.isNotEmpty()) rts.average() else timeMs.toDouble()
    return (1.0 - mean / max(1000.0, timeMs.toDouble())).coerceIn(0.0, 1.0)
}

@Composable
private fun rememberRoundCountdown(
    roundKey: Int,
    locked: Boolean,
    timeMs: Long,
    practiceMode: Boolean,
    onTimeout: () -> Unit,
): Float {
    var progress by remember { mutableStateOf(1f) }
    LaunchedEffect(roundKey, locked, timeMs, practiceMode) {
        if (locked || practiceMode || roundKey <= 0) {
            if (roundKey > 0 && practiceMode) progress = 1f
            return@LaunchedEffect
        }
        val start = System.nanoTime()
        progress = 1f
        while (true) {
            val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
            val remFrac = (1.0 - elapsedMs / timeMs.toDouble()).toFloat().coerceIn(0f, 1f)
            progress = remFrac
            if (elapsedMs >= timeMs) {
                onTimeout()
                break
            }
            withFrameNanos { }
        }
    }
    return progress
}

private data class IqTileChoice(val tile: IqTile, val ok: Boolean)

private fun buildIq1Matrix(tier: Int, rng: Random): Pair<List<IqTile>, List<IqTileChoice>> {
    val shBase = listOf(0, 1, 2, 3).shuffled(rng).take(3)
    val colBase = listOf(0, 1, 2, 3, 4).shuffled(rng).take(3)
    val useArrowRot = tier >= 2 && rng.nextFloat() < 0.45f
    val useCount = tier >= 2 && !useArrowRot && rng.nextFloat() < 0.5f
    val useFill = tier >= 3 || rng.nextFloat() < 0.5f
    val rotStep = if (rng.nextBoolean()) 90 else -90
    val startRot = listOf(0, 90, 180, 270).random(rng)

    val cells = ArrayList<IqTile>(9)
    for (row in 0..2) {
        for (col in 0..2) {
            val sIdx = if (useArrowRot) 4 else shBase[(row + col) % 3]
            val cIdx = colBase[(row + (if (tier >= 2) col else 0)) % 3]
            val fIdx = if (useFill) (row + col) % 3 else 1
            val rot = if (useArrowRot) (((startRot + (row + col) * rotStep) % 360) + 360) % 360 else 0
            val cnt = if (useCount) col + 1 else 1
            val dots = if (tier >= 3 && !useCount) row + 1 else 0
            cells += IqTile(shape = sIdx, color = cIdx, fill = fIdx, rot = rot, count = cnt, dots = dots)
        }
    }
    val ans = cells[8]
    val used = mutableSetOf(ans.semanticKey())
    val opts = mutableListOf(IqTileChoice(ans, true))
    var guard = 0
    while (opts.size < 4 && guard++ < 80) {
        var d = ans
        when (rng.nextInt(5)) {
            0 -> if (!useArrowRot) d = d.copy(shape = shBase.random(rng)) else d = d.copy(color = (d.color + 1) % 5)
            1 -> d = d.copy(color = colBase.random(rng))
            2 -> d = d.copy(fill = (d.fill + 1 + rng.nextInt(2)) % 3)
            3 -> if (useArrowRot) d = d.copy(rot = (d.rot + 90 * (1 + rng.nextInt(3))) % 360) else d = d.copy(color = (d.color + 1) % 5)
            4 -> if (useCount) d = d.copy(count = 1 + (d.count % 3)) else d = d.copy(color = (d.color + 1) % 5)
        }
        val k = d.semanticKey()
        if (used.add(k)) opts += IqTileChoice(d, false)
    }
    return cells to opts.shuffled(rng)
}

/** `iq_1`: Pattern Matrix (Raven's 3×3) */
@Composable
fun PatternMatrixDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * (config.adaptive.speedMult)
    val rounds = min(8, 4 + floor((s - 1) / 3.0).toInt() + (if (lv >= 3) 1 else 0))
    val tier = if (s <= 2) (if (s == 2 && lv >= 3) 2 else 1) else if (s <= 6) 2 else 3
    val timeMs = max(9500L, ((22000 - (s - 1) * 650) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var pickedIdx by remember { mutableIntStateOf(-1) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var puzzle by remember { mutableStateOf<Pair<List<IqTile>, List<IqTileChoice>>?>(null) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_1",
                stage = config.stage,
                subLevel = config.subLevel,
                correctActions = hits,
                wrongActions = wrong,
                missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed,
                responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds",
                speedLabel = "Matrices Solved",
                bossFailed = bossFailed,
                practiceMode = config.practiceMode,
                chanceRate = 0.25,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) {
            finish(false)
            return
        }
        round++
        pickedIdx = -1
        locked = false
        puzzle = buildIq1Matrix(tier, Random.Default)
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Logic")
    }

    LaunchedEffect(Unit) {
        startNs = System.nanoTime()
        nextRound()
    }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true
            timeouts++
            config.sound.softMiss()
            scope.launch {
                delay(if (config.bossMode) 650 else 850)
                if (config.bossMode) finish(true) else nextRound()
            }
        }
    }

    val cur = puzzle ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DrillPromptBanner("Find the missing tile that completes the 3×3 pattern")
        if (!config.practiceMode) IqCountdownBar(progress)

        Column(
            modifier = Modifier
                .widthIn(max = 256.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            for (r in 0..2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        if (idx == 8) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.accentSoft)
                                    .border(2.dp, colors.accent, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("?", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.bgSubtle)
                                    .border(1.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                IqTileCanvas(cur.first[idx], colors.textMain, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cur.second.forEachIndexed { idx, opt ->
                val vis = when {
                    !locked -> 0
                    opt.ok -> 1
                    idx == pickedIdx -> 2
                    else -> 0
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                        .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                        .clickable(enabled = !locked) {
                            locked = true
                            pickedIdx = idx
                            if (opt.ok) {
                                hits++
                                rts += (System.nanoTime() - t0) / 1_000_000.0
                                config.sound.tap(hits)
                            } else {
                                wrong++
                                config.sound.softMiss()
                            }
                            scope.launch {
                                delay(if (opt.ok) 420 else if (config.bossMode) 650 else 850)
                                if (!opt.ok && config.bossMode) finish(true) else nextRound()
                            }
                        }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IqTileCanvas(opt.tile, colors.textMain, Modifier.fillMaxSize())
                }
            }
        }
    }
}

private data class Iq2Puzzle(val shown: List<Int>, val ans: Int, val choices: List<Int>)

private fun buildIq2Seq(tier: Int, rng: Random): Iq2Puzzle {
    val modePool = when (tier) {
        1 -> listOf(0, 1, 2)
        2 -> listOf(1, 2, 3, 4)
        else -> listOf(2, 3, 4, 5, 6)
    }
    val mode = modePool.random(rng)
    val arr = mutableListOf<Int>()
    when (mode) {
        0 -> {
            val start = 3 + rng.nextInt(18)
            val step = 3 + rng.nextInt(9)
            repeat(5) { i -> arr += start + i * step }
        }
        1 -> {
            var v = 2 + rng.nextInt(10)
            var d = 2 + rng.nextInt(5)
            val inc = 2 + rng.nextInt(3)
            repeat(5) { arr += v; v += d; d += inc }
        }
        2 -> {
            var v = 2 + rng.nextInt(5)
            val k = rng.nextInt(4)
            repeat(5) { arr += v; v = v * 2 + k }
        }
        3 -> {
            val a = 2 + rng.nextInt(6)
            val b = a + 1 + rng.nextInt(5)
            arr += a; arr += b
            for (i in 2..5) arr += arr[i - 1] + arr[i - 2]
        }
        4 -> {
            val base = 2 + rng.nextInt(4)
            val off = rng.nextInt(5) - 2
            repeat(5) { i -> arr += (base + i) * (base + i) + off }
        }
        5 -> {
            var v = 10 + rng.nextInt(15)
            val up = 6 + rng.nextInt(7)
            val dn = 2 + rng.nextInt(4)
            repeat(6) { i -> arr += v; v += if (i % 2 == 0) up else -dn }
        }
        else -> {
            var v = 2 + rng.nextInt(5)
            val k = 3 + rng.nextInt(5)
            repeat(6) { i -> arr += v; v = if (i % 2 == 0) v * 2 else v + k }
        }
    }
    val ans = arr.removeAt(arr.lastIndex)
    val set = mutableSetOf(ans)
    val deltas = listOf(-6, -4, -3, -2, -1, 1, 2, 3, 4, 6, 8, -8)
    while (set.size < 4) {
        val c = ans + deltas.random(rng)
        if (c > 0) set += c
    }
    return Iq2Puzzle(arr, ans, set.shuffled(rng))
}

/** `iq_2`: Number Sequence */
@Composable
fun NumberSequenceDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * config.adaptive.speedMult
    val rounds = min(9, 5 + floor((s - 1) / 3.0).toInt() + (if (lv >= 3) 1 else 0))
    val tier = if (s <= 2) (if (s == 2 && lv >= 3) 2 else 1) else if (s <= 6) 2 else 3
    val timeMs = max(8500L, ((20000 - (s - 1) * 600) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var pickedVal by remember { mutableStateOf<Int?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var puzzle by remember { mutableStateOf<Iq2Puzzle?>(null) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_2", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Sequences Solved",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 0.25,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) { finish(false); return }
        round++
        pickedVal = null
        locked = false
        puzzle = buildIq2Seq(tier, Random.Default)
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Series")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextRound() }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true; timeouts++; config.sound.softMiss()
            scope.launch { delay(if (config.bossMode) 650 else 850); if (config.bossMode) finish(true) else nextRound() }
        }
    }

    val cur = puzzle ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DrillPromptBanner("Find the next number in the logical sequence")
        if (!config.practiceMode) IqCountdownBar(progress)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cur.shown.forEach { n ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.bgSubtle)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text("$n", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.accentSoft)
                    .border(2.dp, colors.accent, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text("?", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cur.choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { v ->
                        val vis = when {
                            !locked -> 0
                            v == cur.ans -> 1
                            v == pickedVal -> 2
                            else -> 0
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                                .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                                .clickable(enabled = !locked) {
                                    locked = true
                                    pickedVal = v
                                    val ok = v == cur.ans
                                    if (ok) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                                    else { wrong++; config.sound.softMiss() }
                                    scope.launch {
                                        delay(if (ok) 400 else if (config.bossMode) 650 else 850)
                                        if (!ok && config.bossMode) finish(true) else nextRound()
                                    }
                                }
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$v", fontFamily = JetBrainsMono, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        }
                    }
                }
            }
        }
    }
}

private data class OddCard(val tile: IqTile, val isOdd: Boolean)

private fun buildIq3Cards(cards: Int, tier: Int, roundNum: Int, rng: Random): List<OddCard> {
    val rule = rng.nextInt(if (tier == 1) 3 else 5)
    val oddIdx = rng.nextInt(cards)
    val baseShape = rng.nextInt(4)
    val baseFill = rng.nextInt(3)
    val baseCount = 1 + rng.nextInt(3)
    val baseDots = 1 + rng.nextInt(3)
    val baseRot = listOf(0, 90, 180, 270).random(rng)
    return (0 until cards).map { i ->
        val isOdd = i == oddIdx
        OddCard(
            tile = IqTile(
                shape = if (rule == 0) (if (isOdd) (baseShape + 1) % 4 else baseShape) else if (rule == 4) 4 else i % 4,
                color = (i + roundNum) % 5,
                fill = if (rule == 1) (if (isOdd) (baseFill + 1) % 3 else baseFill) else i % 2,
                count = if (rule == 2) (if (isOdd) 1 + (baseCount % 3) else baseCount) else 1,
                dots = if (rule == 3) (if (isOdd) 1 + (baseDots % 3) else baseDots) else 0,
                rot = if (rule == 4) (if (isOdd) (baseRot + 180) % 360 else baseRot) else 0,
            ),
            isOdd = isOdd,
        )
    }
}

/** `iq_3`: Odd Pattern Out */
@Composable
fun OddPatternOutDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * config.adaptive.speedMult
    val rounds = min(10, 5 + floor((s - 1) / 2.0).toInt() + (if (lv >= 3) 1 else 0))
    val cardsCount = if (s <= 3) 4 else 6
    val tier = if (s <= 2) (if (s == 2 && lv >= 3) 2 else 1) else if (s <= 6) 2 else 3
    val timeMs = max(7500L, ((16500 - (s - 1) * 520) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var pickedIdx by remember { mutableIntStateOf(-1) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var cards by remember { mutableStateOf<List<OddCard>>(emptyList()) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_3", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Outliers Found",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 1.0 / cardsCount,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) { finish(false); return }
        round++
        pickedIdx = -1
        locked = false
        cards = buildIq3Cards(cardsCount, tier, round, Random.Default)
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Scan")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextRound() }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true; timeouts++; config.sound.softMiss()
            scope.launch { delay(if (config.bossMode) 650 else 800); if (config.bossMode) finish(true) else nextRound() }
        }
    }

    if (cards.isEmpty()) return
    val cols = if (cardsCount == 6) 3 else 2
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Tap the ONE pattern that breaks the hidden rule")
        if (!config.practiceMode) IqCountdownBar(progress)

        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 310.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cards.chunked(cols).forEachIndexed { rowIdx, rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEachIndexed { colIdx, item ->
                        val idx = rowIdx * cols + colIdx
                        val vis = when {
                            !locked -> 0
                            item.isOdd -> 1
                            idx == pickedIdx -> 2
                            else -> 0
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                                .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(18.dp))
                                .clickable(enabled = !locked) {
                                    locked = true
                                    pickedIdx = idx
                                    if (item.isOdd) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                                    else { wrong++; config.sound.softMiss() }
                                    scope.launch {
                                        delay(if (item.isOdd) 380 else if (config.bossMode) 650 else 800)
                                        if (!item.isOdd && config.bossMode) finish(true) else nextRound()
                                    }
                                }
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            IqTileCanvas(item.tile, colors.textMain, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

private data class AnalogyPuzzle(val a: IqTile, val b: IqTile, val c: IqTile, val opts: List<IqTileChoice>)

private fun buildIq4Analogy(dualRule: Boolean, rng: Random): AnalogyPuzzle {
    val ops: List<(IqTile) -> IqTile> = listOf(
        { t -> t.copy(fill = if (t.fill == 1) 0 else 1) },
        { t -> t.copy(rot = (t.rot + 90) % 360) },
        { t -> t.copy(count = when (t.count) { 1 -> 2; 2 -> 3; else -> 1 }) },
        { t -> t.copy(color = (t.color + 1) % 5) },
    )
    val op1 = rng.nextInt(ops.size)
    val op2 = if (dualRule) (op1 + 1 + rng.nextInt(ops.size - 1)) % ops.size else -1
    fun apply(t: IqTile): IqTile {
        var r = ops[op1](t)
        if (op2 >= 0) r = ops[op2](r)
        return r
    }
    val useArrow = op1 == 1 || op2 == 1
    val a = IqTile(
        shape = if (useArrow) 4 else rng.nextInt(4),
        color = rng.nextInt(5),
        fill = rng.nextInt(2),
        rot = if (useArrow) listOf(0, 90, 180, 270).random(rng) else 0,
        count = 1 + rng.nextInt(2),
    )
    val b = apply(a)
    val c = IqTile(
        shape = if (useArrow) 4 else (a.shape + 1) % 4,
        color = (a.color + 2) % 5,
        fill = if (a.fill == 1) 0 else 1,
        rot = if (useArrow) (a.rot + 180) % 360 else 0,
        count = if (a.count == 1) 2 else 1,
    )
    val d = apply(c)
    val used = mutableSetOf(d.semanticKey(includeDots = false))
    val opts = mutableListOf(IqTileChoice(d, true))
    val validOps = if (d.shape == 4) ops else listOf(ops[0], ops[2], ops[3])
    var guard = 0
    while (opts.size < 4 && guard++ < 60) {
        val alt = validOps.random(rng)(d)
        val k = alt.semanticKey(includeDots = false)
        if (used.add(k)) opts += IqTileChoice(alt, false)
    }
    return AnalogyPuzzle(a, b, c, opts.shuffled(rng))
}

/** `iq_4`: Visual Analogy (A → B :: C → ?) */
@Composable
fun VisualAnalogyDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * config.adaptive.speedMult
    val rounds = min(9, 5 + floor((s - 1) / 3.0).toInt() + (if (lv >= 3) 1 else 0))
    val dualRule = s >= 3 || (s == 2 && lv >= 3)
    val timeMs = max(8500L, ((18500 - (s - 1) * 550) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var pickedIdx by remember { mutableIntStateOf(-1) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var puzzle by remember { mutableStateOf<AnalogyPuzzle?>(null) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_4", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Analogies Solved",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 0.25,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) { finish(false); return }
        round++
        pickedIdx = -1
        locked = false
        puzzle = buildIq4Analogy(dualRule, Random.Default)
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Map")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextRound() }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true; timeouts++; config.sound.softMiss()
            scope.launch { delay(if (config.bossMode) 650 else 850); if (config.bossMode) finish(true) else nextRound() }
        }
    }

    val cur = puzzle ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Apply the same transformation from A → B to C → ?")
        if (!config.practiceMode) IqCountdownBar(progress)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle).padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) { IqTileCanvas(cur.a, colors.textMain, Modifier.fillMaxSize()) }
                Text("→", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                Box(
                    Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle).padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) { IqTileCanvas(cur.b, colors.textMain, Modifier.fillMaxSize()) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.borderSoft))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle).padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) { IqTileCanvas(cur.c, colors.textMain, Modifier.fillMaxSize()) }
                Text("→", fontFamily = JetBrainsMono, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                Box(
                    Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)).background(colors.accentSoft).border(2.dp, colors.accent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("?", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cur.opts.forEachIndexed { idx, opt ->
                val vis = when {
                    !locked -> 0
                    opt.ok -> 1
                    idx == pickedIdx -> 2
                    else -> 0
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                        .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                        .clickable(enabled = !locked) {
                            locked = true; pickedIdx = idx
                            if (opt.ok) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                            else { wrong++; config.sound.softMiss() }
                            scope.launch {
                                delay(if (opt.ok) 400 else if (config.bossMode) 650 else 850)
                                if (!opt.ok && config.bossMode) finish(true) else nextRound()
                            }
                        }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IqTileCanvas(opt.tile, colors.textMain, Modifier.fillMaxSize())
                }
            }
        }
    }
}

private data class DeductionPuzzle(val clues: List<String>, val question: String, val ans: String, val choices: List<String>)

/** `iq_5`: Logic Deduction (Relational Inequalities) */
@Composable
fun LogicDeductionDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * config.adaptive.speedMult
    val rounds = min(9, 5 + floor((s - 1) / 3.0).toInt() + (if (lv >= 3) 1 else 0))
    val vars = if (s <= 2) (if (s == 2 && lv == 4) 4 else 3) else 4
    val timeMs = max(8500L, ((19500 - (s - 1) * 580) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<String?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var puzzle by remember { mutableStateOf<DeductionPuzzle?>(null) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_5", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Deductions Solved",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 1.0 / vars,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) { finish(false); return }
        round++; picked = null; locked = false
        val rng = Random.Default
        val pool = listOf("A", "B", "C", "D", "K", "M", "P", "X").shuffled(rng).take(vars)
        val clues = (0 until pool.size - 1).map { i ->
            if (rng.nextBoolean()) "${pool[i]}  >  ${pool[i + 1]}" else "${pool[i + 1]}  <  ${pool[i]}"
        }.shuffled(rng)
        val (q, ans) = if (vars == 3) {
            listOf(
                "Which is the LARGEST?" to pool[0],
                "Which is the SMALLEST?" to pool[2],
                "Which is in the MIDDLE?" to pool[1],
            ).random(rng)
        } else {
            listOf(
                "Which is the LARGEST?" to pool[0],
                "Which is the SMALLEST?" to pool[3],
            ).random(rng)
        }
        puzzle = DeductionPuzzle(clues, q, ans, pool.shuffled(rng))
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Deduce")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextRound() }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true; timeouts++; config.sound.softMiss()
            scope.launch { delay(if (config.bossMode) 650 else 850); if (config.bossMode) finish(true) else nextRound() }
        }
    }

    val cur = puzzle ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Deduce the correct answer from the clues")
        if (!config.practiceMode) IqCountdownBar(progress)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cur.clues.forEach { clue ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bgSubtle)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(clue, fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }
            }
            Text(cur.question, fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, modifier = Modifier.padding(top = 4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 320.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cur.choices.forEach { ch ->
                val vis = when {
                    !locked -> 0
                    ch == cur.ans -> 1
                    ch == picked -> 2
                    else -> 0
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                        .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                        .clickable(enabled = !locked) {
                            locked = true; picked = ch
                            val ok = ch == cur.ans
                            if (ok) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                            else { wrong++; config.sound.softMiss() }
                            scope.launch {
                                delay(if (ok) 400 else if (config.bossMode) 650 else 850)
                                if (!ok && config.bossMode) finish(true) else nextRound()
                            }
                        }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(ch, fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }
            }
        }
    }
}

private data class EquationPuzzle(val lines: List<String>, val ans: Int, val choices: List<Int>)

/** `iq_6`: Symbol Balance (Simultaneous Equations) */
@Composable
fun SymbolBalanceDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = subLevelSpeed(lv) * config.adaptive.speedMult
    val rounds = min(8, 4 + floor((s - 1) / 3.0).toInt() + (if (lv >= 3) 1 else 0))
    val eqCount = if (s <= 2) (if (s == 2 && lv == 4) 3 else 2) else 3
    val useMul = s >= 4 || (s == 3 && lv >= 3)
    val timeMs = max(10000L, ((24000 - (s - 1) * 700) / sp).roundToInt().toLong())

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }
    var puzzle by remember { mutableStateOf<EquationPuzzle?>(null) }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_6", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, missedTargets = timeouts,
                speedEfficiency = buildSpeedEff(hits, rts, timeMs),
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Equations Solved",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 0.25,
            )
        )
    }

    fun nextRound() {
        if (round >= rounds) { finish(false); return }
        round++; picked = null; locked = false
        val rng = Random.Default
        val a = 2 + rng.nextInt(8)
        val b = 2 + rng.nextInt(8)
        val c = 2 + rng.nextInt(7)
        val lines = mutableListOf<String>()
        val ans: Int
        if (eqCount == 2) {
            lines += "▲ + ▲ = ${a + a}"
            lines += "▲ + ● = ${a + b}"
            if (useMul && rng.nextBoolean()) {
                lines += "● × 2 = ?"
                ans = b * 2
            } else {
                lines += "● + ● = ?"
                ans = b + b
            }
        } else {
            lines += "▲ + ▲ = ${a + a}"
            lines += "▲ + ● = ${a + b}"
            lines += "● + ■ = ${b + c}"
            if (useMul && rng.nextBoolean()) {
                lines += "▲ × ■ = ?"
                ans = a * c
            } else {
                lines += "▲ + ■ = ?"
                ans = a + c
            }
        }
        val set = mutableSetOf(ans)
        val deltas = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 5)
        while (set.size < 4) {
            val cand = ans + deltas.random(rng)
            if (cand > 0) set += cand
        }
        puzzle = EquationPuzzle(lines, ans, set.shuffled(rng))
        t0 = System.nanoTime()
        config.onHudUpdate("Round $round / $rounds", if (config.practiceMode) "∞" else "Solve")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextRound() }

    val progress = rememberRoundCountdown(round, locked, timeMs, config.practiceMode) {
        if (!locked) {
            locked = true; timeouts++; config.sound.softMiss()
            scope.launch { delay(if (config.bossMode) 650 else 850); if (config.bossMode) finish(true) else nextRound() }
        }
    }

    val cur = puzzle ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Solve the symbol equations to find the value of ?")
        if (!config.practiceMode) IqCountdownBar(progress)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cur.lines.forEachIndexed { idx, line ->
                val isTarget = idx == cur.lines.lastIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isTarget) colors.accentSoft else colors.bgSubtle)
                        .border(1.dp, if (isTarget) colors.borderAccent else Color.Transparent, RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = line,
                        fontFamily = JetBrainsMono,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTarget) colors.accent else colors.textMain,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cur.choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { v ->
                        val vis = when {
                            !locked -> 0
                            v == cur.ans -> 1
                            v == picked -> 2
                            else -> 0
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                                .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                                .clickable(enabled = !locked) {
                                    locked = true; picked = v
                                    val ok = v == cur.ans
                                    if (ok) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                                    else { wrong++; config.sound.softMiss() }
                                    scope.launch {
                                        delay(if (ok) 400 else if (config.bossMode) 650 else 850)
                                        if (!ok && config.bossMode) finish(true) else nextRound()
                                    }
                                }
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$v", fontFamily = JetBrainsMono, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        }
                    }
                }
            }
        }
    }
}
