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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

private fun advSubLevelSpeed(subLevel: Int): Double = when (subLevel.coerceIn(1, 4)) {
    1 -> 1.0
    2 -> 1.12
    3 -> 1.26
    else -> 1.42
}

// ============================================================================
// iq_7: Mental Rotation Lab (Exact 24-rotation SO(3) group & chiral filter)
// ============================================================================
private data class Vec3(val x: Int, val y: Int, val z: Int)

private object CubeRotationGroup {
    private fun rotX(v: Vec3) = Vec3(v.x, -v.z, v.y)
    private fun rotY(v: Vec3) = Vec3(v.z, v.y, -v.x)
    private fun rotZ(v: Vec3) = Vec3(-v.y, v.x, v.z)

    private fun matKey(m: List<Vec3>) = "${m[0].x},${m[0].y},${m[0].z}|${m[1].x},${m[1].y},${m[1].z}|${m[2].x},${m[2].y},${m[2].z}"

    val matrices: List<List<Vec3>> = run {
        val id = listOf(Vec3(1, 0, 0), Vec3(0, 1, 0), Vec3(0, 0, 1))
        val seen = linkedMapOf(matKey(id) to id)
        val queue = ArrayDeque<List<Vec3>>()
        queue.add(id)
        val ops: List<(Vec3) -> Vec3> = listOf(::rotX, ::rotY, ::rotZ)
        while (queue.isNotEmpty()) {
            val m = queue.removeFirst()
            for (op in ops) {
                val next = m.map(op)
                val k = matKey(next)
                if (!seen.containsKey(k)) {
                    seen[k] = next
                    queue.add(next)
                }
            }
        }
        seen.values.toList()
    }

    fun rotate(cs: List<Vec3>, m: List<Vec3>): List<Vec3> = cs.map { p ->
        Vec3(
            p.x * m[0].x + p.y * m[1].x + p.z * m[2].x,
            p.x * m[0].y + p.y * m[1].y + p.z * m[2].y,
            p.x * m[0].z + p.y * m[1].z + p.z * m[2].z,
        )
    }

    private fun norm(cs: List<Vec3>): List<Vec3> {
        val mx = cs.minOf { it.x }
        val my = cs.minOf { it.y }
        val mz = cs.minOf { it.z }
        return cs.map { Vec3(it.x - mx, it.y - my, it.z - mz) }
    }

    private fun canon(cs: List<Vec3>): String = matrices.minOf { m ->
        norm(rotate(cs, m))
            .map { "${it.x},${it.y},${it.z}" }
            .sorted()
            .joinToString(";")
    }

    fun mirror(cs: List<Vec3>): List<Vec3> = cs.map { Vec3(-it.x, it.y, it.z) }

    private val DIRS = listOf(
        Vec3(1, 0, 0), Vec3(-1, 0, 0),
        Vec3(0, 1, 0), Vec3(0, -1, 0),
        Vec3(0, 0, 1), Vec3(0, 0, -1),
    )

    fun generateChiralShape(n: Int, rng: Random): List<Vec3> {
        repeat(80) {
            val cs = mutableListOf(Vec3(0, 0, 0))
            val set = mutableSetOf(Vec3(0, 0, 0))
            while (cs.size < n) {
                val b = cs.random(rng)
                val d = DIRS.random(rng)
                val p = Vec3(b.x + d.x, b.y + d.y, b.z + d.z)
                if (set.add(p)) cs += p
            }
            if (canon(cs) != canon(mirror(cs))) return cs
        }
        // Fallback known chiral L-3D tetracube
        return listOf(Vec3(0, 0, 0), Vec3(1, 0, 0), Vec3(1, 1, 0), Vec3(1, 1, 1))
    }
}

@Composable
private fun IsoCubeCanvas(cubes: List<Vec3>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sz = 17f
        val a = sz * 0.866f
        val b = sz * 0.5f
        val sorted = cubes.sortedBy { it.x + it.y + it.z }
        fun proj(c: Vec3): Pair<Float, Float> = ((c.x - c.y) * a) to ((c.x + c.y) * b - c.z * sz)

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        val faces = mutableListOf<Pair<List<Pair<Float, Float>>, Color>>()
        val topCol = Color(0xFFFCA5A5)
        val leftCol = Color(0xFFDC2626)
        val rightCol = Color(0xFF991B1B)
        val outlineCol = Color(0xFF0F172A)

        sorted.forEach { c ->
            val (px, py) = proj(c)
            val top = listOf(px to (py - sz), (px + a) to (py - sz + b), px to (py - sz + 2f * b), (px - a) to (py - sz + b))
            val left = listOf((px - a) to (py - sz + b), px to (py - sz + 2f * b), px to (py + 2f * b), (px - a) to (py + b))
            val right = listOf((px + a) to (py - sz + b), px to (py - sz + 2f * b), px to (py + 2f * b), (px + a) to (py + b))
            listOf(top to topCol, left to leftCol, right to rightCol).forEach { (pts, col) ->
                pts.forEach { (x, y) ->
                    minX = min(minX, x); maxX = max(maxX, x)
                    minY = min(minY, y); maxY = max(maxY, y)
                }
                faces += pts to col
            }
        }
        val bw = max(1f, (maxX - minX) + 8f)
        val bh = max(1f, (maxY - minY) + 8f)
        val scale = min(size.width / bw, size.height / bh)
        val ox = (size.width - bw * scale) / 2f - (minX - 4f) * scale
        val oy = (size.height - bh * scale) / 2f - (minY - 4f) * scale
        val stroke = Stroke(width = max(1f, 1f * scale * 0.8f), join = StrokeJoin.Round)
        faces.forEach { (pts, col) ->
            val path = Path().apply {
                pts.forEachIndexed { idx, (x, y) ->
                    val sx = x * scale + ox
                    val sy = y * scale + oy
                    if (idx == 0) moveTo(sx, sy) else lineTo(sx, sy)
                }
                close()
            }
            drawPath(path, color = col, style = Fill)
            drawPath(path, color = outlineCol, style = stroke)
        }
    }
}

/** `iq_7`: Mental Rotation Lab */
@Composable
fun MentalRotationLabDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val lv = config.subLevel.coerceIn(1, 4)
    val sp = advSubLevelSpeed(lv) * config.adaptive.speedMult
    val hi = if (lv >= 3) 1 else 0
    val trials = 6 + (s / 3) + hi
    val cubeCount = min(8, 4 + (s - 1) / 3)
    val limitMs = max(5000L, ((14000 - s * 450) / sp).roundToInt().toLong())

    var trial by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var wrong by remember { mutableIntStateOf(0) }
    var isSame by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var leftShape by remember { mutableStateOf<List<Vec3>>(emptyList()) }
    var rightShape by remember { mutableStateOf<List<Vec3>>(emptyList()) }
    var progress by remember { mutableStateOf(1f) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }

    fun finish() {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        val meanMs = if (rts.isNotEmpty()) rts.average() else null
        val spdEff = if (meanMs != null) ((limitMs - meanMs) / limitMs).coerceIn(0.2, 1.0) else 0.5
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_7", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = wrong, speedEfficiency = spdEff,
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$trials", speedLabel = "Shapes Solved",
                practiceMode = config.practiceMode, chanceRate = 0.5,
            )
        )
    }

    fun nextTrial() {
        if (trial >= trials) { finish(); return }
        trial++
        locked = false
        val rng = Random.Default
        val cs = CubeRotationGroup.generateChiralShape(cubeCount, rng)
        val same = rng.nextBoolean()
        val rotM = CubeRotationGroup.matrices.random(rng)
        leftShape = cs
        rightShape = CubeRotationGroup.rotate(if (same) cs else CubeRotationGroup.mirror(cs), rotM)
        isSame = same
        t0 = System.nanoTime()
        progress = 1f
        config.onHudUpdate("Shape $trial / $trials", if (config.practiceMode) "∞" else "Same / Mirror")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextTrial() }

    LaunchedEffect(trial, locked, config.practiceMode) {
        if (locked || config.practiceMode || trial <= 0) return@LaunchedEffect
        val start = System.nanoTime()
        while (true) {
            val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
            progress = (1.0 - elapsedMs / limitMs).toFloat().coerceIn(0f, 1f)
            if (elapsedMs >= limitMs) {
                locked = true
                wrong++
                config.sound.softMiss()
                scope.launch { delay(350); nextTrial() }
                break
            }
            withFrameNanos { }
        }
    }

    fun answer(pickedSame: Boolean) {
        if (locked) return
        locked = true
        if (pickedSame == isSame) {
            hits++
            rts += (System.nanoTime() - t0) / 1_000_000.0
            config.sound.tap(hits)
        } else {
            wrong++
            config.sound.softMiss()
        }
        scope.launch { delay(350); nextTrial() }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Is the right shape the same as the left, or its mirror?")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.bgCard)
                    .border(1.dp, colors.borderSoft, RoundedCornerShape(18.dp))
                    .padding(6.dp),
            ) { IsoCubeCanvas(leftShape, Modifier.fillMaxSize()) }
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.bgCard)
                    .border(1.dp, colors.borderSoft, RoundedCornerShape(18.dp))
                    .padding(6.dp),
            ) { IsoCubeCanvas(rightShape, Modifier.fillMaxSize()) }
        }
        if (!config.practiceMode) IqCountdownBar(progress, maxWidth = 300.dp)
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 300.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.bgCard)
                    .border(1.5.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                    .clickable(enabled = !locked) { answer(true) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("SAME", fontFamily = JetBrainsMono, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.bgCard)
                    .border(1.5.dp, colors.borderSoft, RoundedCornerShape(14.dp))
                    .clickable(enabled = !locked) { answer(false) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("MIRROR", fontFamily = JetBrainsMono, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
        }
    }
}

// ============================================================================
// iq_8: Code Breaker (Mastermind deduction with pegs)
// ============================================================================
private data class GuessRow(val pegs: List<Int>, val exact: Int, val misplaced: Int)

private val CB_PALETTE = listOf(
    Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFF059669),
    Color(0xFFD97706), Color(0xFF7C3AED), Color(0xFF0891B2),
)

/** `iq_8`: Code Breaker */
@Composable
fun CodeBreakerDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = config.stage.coerceIn(1, 15)
    val numColors = if (s >= 7) 6 else 5
    val allowRepeats = s >= 4
    val maxGuesses = max(6, 10 - s / 3)
    val totalCodes = 2 + (if (s >= 10) 1 else 0)
    val palette = CB_PALETTE.take(numColors)

    var codeIdx by remember { mutableIntStateOf(0) }
    var solved by remember { mutableIntStateOf(0) }
    var failed by remember { mutableIntStateOf(0) }
    var secret by remember { mutableStateOf<List<Int>>(emptyList()) }
    val curGuess = remember { mutableStateListOf<Int>() }
    val history = remember { mutableStateListOf<GuessRow>() }
    val effs = remember { mutableStateListOf<Double>() }
    var banner by remember { mutableStateOf("Crack the hidden code") }
    var locked by remember { mutableStateOf(false) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }

    fun newCode() {
        if (codeIdx >= totalCodes) {
            val acc = if (effs.isNotEmpty()) ((solved.toDouble() / totalCodes) * 100.0 * effs.average()).coerceIn(0.0, 100.0) else 0.0
            val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
            config.onComplete(
                DrillRunMetrics(
                    gameId = "iq_8", stage = config.stage, subLevel = config.subLevel,
                    correctActions = solved, wrongActions = failed, speedEfficiency = 0.7,
                    durationSec = elapsed, primaryResult = "$solved/$totalCodes cracked",
                    speedLabel = "Codes Cracked", practiceMode = config.practiceMode,
                    accuracyOverridePct = acc,
                )
            )
            return
        }
        codeIdx++
        val rng = Random.Default
        val next = mutableListOf<Int>()
        while (next.size < 4) {
            val v = rng.nextInt(numColors)
            if (allowRepeats || !next.contains(v)) next += v
        }
        secret = next
        curGuess.clear()
        history.clear()
        banner = "Crack the hidden code"
        locked = false
        config.onHudUpdate("Code $codeIdx / $totalCodes", if (config.practiceMode) "∞" else "$maxGuesses guesses")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); newCode() }

    val scroll = rememberScrollState()
    LaunchedEffect(history.size) { scroll.animateScrollTo(scroll.maxValue) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DrillPromptBanner(banner)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 300.dp)
                .heightIn(min = 120.dp, max = 230.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(16.dp))
                .verticalScroll(scroll)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (history.isEmpty()) {
                Text(
                    "No guesses yet",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = colors.textMut,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            } else {
                history.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.pegs.forEach { p ->
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape).background(palette[p]).border(1.5.dp, colors.borderSoft, CircleShape)
                                )
                            }
                        }
                        // 2x2 feedback pegs: solid = exact, ring = misplaced, dashed = absent
                        Canvas(modifier = Modifier.size(25.dp)) {
                            val positions = listOf(5.5f to 5.5f, 19.5f to 5.5f, 5.5f to 19.5f, 19.5f to 19.5f)
                            positions.forEachIndexed { idx, (px, py) ->
                                val c = Offset(px.dp.toPx(), py.dp.toPx())
                                val r = 5.dp.toPx()
                                when {
                                    idx < row.exact -> drawCircle(color = colors.textMain, radius = r, center = c, style = Fill)
                                    idx < row.exact + row.misplaced -> drawCircle(color = colors.textMain, radius = r - 1.dp.toPx(), center = c, style = Stroke(width = 2.dp.toPx()))
                                    else -> drawCircle(
                                        color = colors.borderSoft, radius = r - 1.dp.toPx(), center = c,
                                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Current guess slots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { i ->
                val fillCol = if (i < curGuess.size) palette[curGuess[i]] else colors.bgSubtle
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(fillCol).border(1.5.dp, colors.borderSoft, CircleShape)
                )
            }
        }

        // Palette
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            palette.forEachIndexed { k, col ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                        .clickable(enabled = !locked && curGuess.size < 4) {
                            curGuess += k
                            config.sound.tap(curGuess.size)
                        }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.bgCard)
                    .border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                    .clickable(enabled = !locked && curGuess.isNotEmpty()) { curGuess.removeAt(curGuess.lastIndex) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) { Text("⌫", fontFamily = JetBrainsMono, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (curGuess.size == 4) colors.accent else colors.bgSubtle)
                    .clickable(enabled = !locked && curGuess.size == 4) {
                        val guess = curGuess.toList()
                        var exact = 0
                        val remCode = mutableListOf<Int>()
                        val remGuess = mutableListOf<Int>()
                        for (i in 0..3) {
                            if (guess[i] == secret[i]) exact++
                            else { remCode += secret[i]; remGuess += guess[i] }
                        }
                        var misplaced = 0
                        for (g in remGuess) {
                            val j = remCode.indexOf(g)
                            if (j >= 0) { misplaced++; remCode.removeAt(j) }
                        }
                        history += GuessRow(guess, exact, misplaced)
                        curGuess.clear()
                        val used = history.size
                        config.onHudUpdate("Code $codeIdx / $totalCodes", if (config.practiceMode) "∞" else "${max(0, maxGuesses - used)} left")
                        if (exact == 4) {
                            locked = true
                            solved++
                            effs += (1.0 - (used - 1).toDouble() / maxGuesses).coerceIn(0.3, 1.0)
                            banner = "Cracked!"
                            config.sound.tap(solved)
                            scope.launch { delay(700); newCode() }
                        } else if (used >= maxGuesses && !config.practiceMode) {
                            locked = true
                            failed++
                            banner = "Out of guesses"
                            config.sound.softMiss()
                            scope.launch { delay(900); newCode() }
                        } else if (config.practiceMode && used >= maxGuesses) {
                            banner = "Practice: keep trying! ($exact exact, $misplaced misplaced)"
                        }
                    }
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                Text(
                    "Check",
                    fontFamily = PlusJakartaSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (curGuess.size == 4) Color.White else colors.textMut,
                )
            }
        }

        Text(
            "Solid = right spot • Ring = right colour, wrong spot • Dashed = absent",
            fontFamily = PlusJakartaSans,
            fontSize = 10.5.sp,
            color = colors.textSub,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
    }
}

// ============================================================================
// iq_9: Logic Gates (Flip ONE switch to light the bulb)
// ============================================================================
private data class GatePuzzle(
    val g1: String,
    val g2: String,
    val invC: Boolean,
    val inputs: List<Int>,
    val winners: List<Int>,
)

private fun evalGate(type: String, a: Int, b: Int): Int = when (type) {
    "AND" -> a and b
    "OR" -> a or b
    else -> a xor b
}

private fun genGatePuzzle(complex: Boolean, rng: Random): GatePuzzle {
    val g1Types = listOf("AND", "OR")
    val g2Types = if (complex) listOf("AND", "OR", "XOR") else listOf("AND", "OR")
    repeat(60) {
        val g1 = g1Types.random(rng)
        val g2 = g2Types.random(rng)
        val invC = rng.nextBoolean()
        val inp = List(3) { if (rng.nextBoolean()) 1 else 0 }
        fun run(arr: List<Int>): Int {
            val x = evalGate(g1, arr[0], arr[1])
            val c = if (invC) 1 - arr[2] else arr[2]
            return evalGate(g2, x, c)
        }
        if (run(inp) == 0) {
            val winners = (0..2).filter { idx ->
                val cp = inp.toMutableList()
                cp[idx] = 1 - cp[idx]
                run(cp) == 1
            }
            if (winners.isNotEmpty()) return GatePuzzle(g1, g2, invC, inp, winners)
        }
    }
    return GatePuzzle("AND", "AND", false, listOf(1, 0, 1), listOf(1))
}

/** `iq_9`: Logic Gates */
@Composable
fun LogicGatesDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = max(1, config.stage)
    val rounds = min(10, 5 + s)
    val timePerMs = max(5500L, 11000L - (s - 1) * 750L)
    val complex = s >= 3

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var bulbLit by remember { mutableStateOf(false) }
    var pickedIdx by remember { mutableIntStateOf(-1) }
    var puzzle by remember { mutableStateOf<GatePuzzle?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        val meanMs = if (rts.isNotEmpty()) rts.average() else null
        val spdEff = if (hits == 0) 0.0 else if (meanMs != null) ((timePerMs - meanMs) / max(1000.0, timePerMs - 1400.0)).coerceIn(0.0, 1.0) else 0.5
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_9", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = misses, speedEfficiency = spdEff,
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Circuits Lit",
                bossFailed = bossFailed, practiceMode = config.practiceMode, chanceRate = 0.33,
            )
        )
    }

    fun nextCircuit() {
        if (round >= rounds) { finish(false); return }
        round++; locked = false; bulbLit = false; pickedIdx = -1
        puzzle = genGatePuzzle(complex, Random.Default)
        t0 = System.nanoTime()
        config.onHudUpdate("$round / $rounds", if (config.practiceMode) "∞" else "${"%.1f".format(timePerMs / 1000.0)}s")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextCircuit() }

    LaunchedEffect(round, locked, config.practiceMode) {
        if (locked || config.practiceMode || round <= 0) return@LaunchedEffect
        val start = System.nanoTime()
        while (true) {
            val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
            val rem = max(0.0, timePerMs - elapsedMs)
            config.onHudUpdate("$round / $rounds", "${"%.1f".format(rem / 1000.0)}s")
            if (rem <= 0.0) {
                locked = true; misses++; config.sound.softMiss()
                if (config.bossMode) finish(true)
                else scope.launch { delay(260); nextCircuit() }
                break
            }
            withFrameNanos { }
        }
    }

    val cur = puzzle ?: return
    val labels = listOf("A", "B", "C")
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Flip ONE switch to light the bulb")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 345.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(20.dp))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Circuit schematic drawn with Canvas wires + crisp Compose boxes for labels
            Box(modifier = Modifier.fillMaxWidth().height(136.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = size.width / 300f
                    val sy = size.height / 135f
                    val wire = colors.borderSoft
                    val sw = 2.5.dp.toPx()
                    drawLine(wire, Offset(48f * sx, 28f * sy), Offset(105f * sx, 38f * sy), sw)
                    drawLine(wire, Offset(48f * sx, 68f * sy), Offset(105f * sx, 54f * sy), sw)
                    drawLine(wire, Offset(158f * sx, 46f * sy), Offset(195f * sx, 62f * sy), sw)
                    drawLine(wire, Offset(48f * sx, 108f * sy), Offset((if (cur.invC) 115f else 195f) * sx, (if (cur.invC) 108f else 80f) * sy), sw)
                    if (cur.invC) drawLine(wire, Offset(160f * sx, 108f * sy), Offset(195f * sx, 80f * sy), sw)
                    drawLine(wire, Offset(248f * sx, 70f * sy), Offset(268f * sx, 70f * sy), sw)
                }

                // Inputs A, B, C
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    labels.forEachIndexed { idx, lbl ->
                        val on = cur.inputs[idx] == 1
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (on) colors.emeraldSoft else colors.bgSubtle)
                                .border(1.5.dp, if (on) colors.emerald else colors.borderSoft, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("$lbl:${cur.inputs[idx]}", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (on) colors.emerald else colors.textMain)
                        }
                    }
                }

                // Gate 1
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp, end = 34.dp)
                        .size(width = 56.dp, height = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.purpleSoft)
                        .border(2.dp, colors.purple, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(cur.g1, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.purple) }

                // Optional NOT on C
                if (cur.invC) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp, end = 24.dp)
                            .size(width = 48.dp, height = 28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.amberSoft)
                            .border(2.dp, colors.amber, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text("NOT", fontFamily = JetBrainsMono, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber) }
                }

                // Gate 2
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 44.dp)
                        .size(width = 56.dp, height = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.accentSoft)
                        .border(2.dp, colors.accent, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(cur.g2, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent) }

                // Bulb
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (bulbLit) Color(0xFFFEF08A) else colors.bgSubtle)
                        .border(2.dp, if (bulbLit) Color(0xFFEAB308) else colors.borderSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("💡", fontSize = 13.sp) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 345.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            labels.forEachIndexed { idx, lbl ->
                val vis = when {
                    !locked -> 0
                    idx == pickedIdx && cur.winners.contains(idx) -> 1
                    idx == pickedIdx -> 2
                    else -> 0
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                        .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(14.dp))
                        .clickable(enabled = !locked) {
                            locked = true; pickedIdx = idx
                            val ok = cur.winners.contains(idx)
                            if (ok) {
                                hits++; bulbLit = true
                                rts += (System.nanoTime() - t0) / 1_000_000.0
                                config.sound.tap(hits)
                            } else {
                                misses++; config.sound.softMiss()
                            }
                            scope.launch {
                                if (!ok && config.bossMode) finish(true)
                                else { delay(380); nextCircuit() }
                            }
                        }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Flip $lbl", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("${cur.inputs[idx]} → ${1 - cur.inputs[idx]}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = colors.textMut)
                }
            }
        }
    }
}

// ============================================================================
// iq_10: Mini Sudoku Sprint (MRV unique-solution backtracking solver)
// ============================================================================
private data class SudokuPuzzle(
    val size: Int,
    val boxR: Int,
    val boxC: Int,
    val sol: Array<IntArray>,
    val puzzle: Array<IntArray>,
    val blanks: Int,
)

private object MiniSudokuGenerator {
    fun countSolutions(grid: Array<IntArray>, size: Int, boxR: Int, boxC: Int, limit: Int = 2): Int {
        val g = Array(size) { r -> grid[r].clone() }
        var count = 0

        fun candidates(r: Int, c: Int): List<Int> {
            val used = BooleanArray(size + 1)
            for (i in 0 until size) { used[g[r][i]] = true; used[g[i][c]] = true }
            val br = r - (r % boxR)
            val bc = c - (c % boxC)
            for (i in 0 until boxR) for (j in 0 until boxC) used[g[br + i][bc + j]] = true
            val out = mutableListOf<Int>()
            for (d in 1..size) if (!used[d]) out += d
            return out
        }

        fun solve() {
            if (count >= limit) return
            var bestR = -1; var bestC = -1; var best: List<Int>? = null
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (g[r][c] != 0) continue
                    val cs = candidates(r, c)
                    if (cs.isEmpty()) return
                    if (best == null || cs.size < best.size) { best = cs; bestR = r; bestC = c }
                }
            }
            if (best == null) { count++; return }
            for (v in best) {
                g[bestR][bestC] = v
                solve()
                if (count >= limit) break
            }
            g[bestR][bestC] = 0
        }

        solve()
        return count
    }

    fun generate(size: Int, blanks: Int, rng: Random = Random.Default): SudokuPuzzle {
        val base: Array<IntArray>
        val boxR: Int
        val boxC: Int
        if (size == 4) {
            base = arrayOf(
                intArrayOf(1, 2, 3, 4),
                intArrayOf(3, 4, 1, 2),
                intArrayOf(2, 1, 4, 3),
                intArrayOf(4, 3, 2, 1),
            )
            boxR = 2; boxC = 2
        } else {
            base = arrayOf(
                intArrayOf(1, 2, 3, 4, 5, 6),
                intArrayOf(4, 5, 6, 1, 2, 3),
                intArrayOf(2, 3, 1, 5, 6, 4),
                intArrayOf(5, 6, 4, 2, 3, 1),
                intArrayOf(3, 1, 2, 6, 4, 5),
                intArrayOf(6, 4, 5, 3, 1, 2),
            )
            boxR = 2; boxC = 3
        }
        val target = blanks.coerceIn(1, size * size - size)
        var best: SudokuPuzzle? = null
        repeat(8) {
            val digitMap = (1..size).shuffled(rng)
            val rows = (0 until size / boxR).shuffled(rng).flatMap { b ->
                (0 until boxR).shuffled(rng).map { r -> b * boxR + r }
            }
            val cols = (0 until size / boxC).shuffled(rng).flatMap { st ->
                (0 until boxC).shuffled(rng).map { c -> st * boxC + c }
            }
            val sol = Array(size) { r -> IntArray(size) { c -> digitMap[base[rows[r]][cols[c]] - 1] } }
            val puzzle = Array(size) { r -> sol[r].clone() }
            var removed = 0
            val order = (0 until size * size).shuffled(rng)
            for (idx in order) {
                if (removed >= target) break
                val r = idx / size; val c = idx % size
                val keep = puzzle[r][c]
                puzzle[r][c] = 0
                if (countSolutions(puzzle, size, boxR, boxC, 2) == 1) removed++
                else puzzle[r][c] = keep
            }
            if (best == null || removed > best!!.blanks) {
                best = SudokuPuzzle(size, boxR, boxC, sol, puzzle, removed)
            }
            if (removed >= target) return best!!
        }
        return best!!
    }
}

/** `iq_10`: Mini Sudoku Sprint */
@Composable
fun MiniSudokuSprintDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = max(1, config.stage)
    val is6 = s >= 4
    val size = if (is6) 6 else 4
    val targetBlanks = if (is6) min(18, 9 + (s - 4) * 2) else min(9, 5 + (s - 1) * 2)
    val data = remember(config.stage, config.subLevel) { MiniSudokuGenerator.generate(size, targetBlanks) }
    val totalBlanks = data.blanks
    val targetFast = if (size == 6) 20.0 + totalBlanks * 2.2 else 4.0 + totalBlanks * 1.6
    val targetSlow = targetFast * (if (size == 6) 2.8 else 3.0)

    val vals = remember(data) {
        mutableStateListOf<Int>().apply {
            for (r in 0 until size) for (c in 0 until size) add(data.puzzle[r][c])
        }
    }
    val fixed = remember(data) {
        BooleanArray(size * size) { i -> data.puzzle[i / size][i % size] != 0 }
    }
    val badFlash = remember(data) { mutableStateMapOf<Int, Int>() }
    val wrongJobs = remember { mutableMapOf<Int, Job>() }

    var selIdx by remember(data) { mutableIntStateOf((0 until size * size).firstOrNull { !fixed[it] } ?: -1) }
    var filledOk by remember(data) { mutableIntStateOf(0) }
    var wrong by remember(data) { mutableIntStateOf(0) }
    var finished by remember(data) { mutableStateOf(false) }
    val startNs = remember(data) { System.nanoTime() }
    var lastTapNs by remember(data) { mutableLongStateOf(startNs) }
    val rts = remember(data) { mutableStateListOf<Double>() }

    fun isOpen(idx: Int): Boolean {
        if (idx !in 0 until size * size) return false
        return !fixed[idx] && vals[idx] != data.sol[idx / size][idx % size]
    }

    fun selectNextOpen(fromIdx: Int) {
        val total = size * size
        for (k in 1..total) {
            val cand = (fromIdx + k) % total
            if (isOpen(cand)) { selIdx = cand; return }
        }
        selIdx = -1
    }

    LaunchedEffect(data, finished) {
        if (finished) return@LaunchedEffect
        config.onHudUpdate("0/$totalBlanks", "0.0s")
        while (!finished) {
            val sec = (System.nanoTime() - startNs) / 1_000_000_000.0
            config.onHudUpdate("$filledOk/$totalBlanks", "${"%.1f".format(sec)}s")
            delay(250)
        }
    }

    fun placeDigit(d: Int) {
        if (finished || !isOpen(selIdx)) return
        val idx = selIdx
        val r = idx / size; val c = idx % size
        wrongJobs.remove(idx)?.cancel()
        badFlash.remove(idx)

        if (d == data.sol[r][c]) {
            val now = System.nanoTime()
            rts += (now - lastTapNs) / 1_000_000.0
            lastTapNs = now
            vals[idx] = d
            filledOk++
            config.sound.tap(filledOk)
            if (filledOk >= totalBlanks) {
                finished = true
                selIdx = -1
                val sec = (now - startNs) / 1_000_000_000.0
                val spdEff = ((targetSlow - sec) / (targetSlow - targetFast)).coerceIn(0.0, 1.0)
                scope.launch {
                    delay(180)
                    config.onComplete(
                        DrillRunMetrics(
                            gameId = "iq_10", stage = config.stage, subLevel = config.subLevel,
                            correctActions = filledOk, wrongActions = wrong, speedEfficiency = spdEff,
                            durationSec = sec, responseTimesMs = rts.toList(),
                            primaryResult = "${"%.1f".format(sec)}s", speedLabel = "Sudoku Time",
                            practiceMode = config.practiceMode, chanceRate = 1.0 / size,
                        )
                    )
                }
            } else {
                selectNextOpen(idx)
            }
        } else {
            wrong++
            config.sound.softMiss()
            badFlash[idx] = d
            if (config.bossMode && wrong >= 3) {
                finished = true
                val sec = (System.nanoTime() - startNs) / 1_000_000_000.0
                config.onComplete(
                    DrillRunMetrics(
                        gameId = "iq_10", stage = config.stage, subLevel = config.subLevel,
                        correctActions = filledOk, wrongActions = wrong, speedEfficiency = 0.0,
                        durationSec = sec, primaryResult = "$filledOk/$totalBlanks",
                        bossFailed = true, practiceMode = config.practiceMode, chanceRate = 1.0 / size,
                    )
                )
                return
            }
            wrongJobs[idx] = scope.launch {
                delay(480)
                badFlash.remove(idx)
                wrongJobs.remove(idx)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DrillPromptBanner("Fill every row, column & ${data.boxR}×${data.boxC} box with 1–$size")

        // Grid with thicker box divider gaps
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (size == 6) 330.dp else 280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.textMain.copy(alpha = 0.16f))
                .border(2.dp, colors.borderSoft, RoundedCornerShape(16.dp))
                .padding(3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for (r in 0 until size) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if ((r + 1) % data.boxR == 0 && r < size - 1) 3.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (c in 0 until size) {
                        val idx = r * size + c
                        val isFixed = fixed[idx]
                        val isSelected = idx == selIdx
                        val badVal = badFlash[idx]
                        val isSolved = !isFixed && vals[idx] == data.sol[r][c]
                        val bg = when {
                            badVal != null -> colors.accentSoft
                            isSelected -> colors.accentSoft
                            isSolved -> colors.emeraldSoft
                            isFixed -> colors.bgSubtle
                            else -> colors.bgCard
                        }
                        val brd = when {
                            badVal != null -> colors.accent
                            isSelected -> colors.accent
                            isSolved -> colors.emerald
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(end = if ((c + 1) % data.boxC == 0 && c < size - 1) 3.dp else 0.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .border(if (isSelected || badVal != null) 2.dp else 1.dp, brd, RoundedCornerShape(6.dp))
                                .clickable(enabled = isOpen(idx)) { selIdx = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            val txt = badVal?.toString() ?: if (vals[idx] > 0) vals[idx].toString() else ""
                            Text(
                                text = txt,
                                fontFamily = JetBrainsMono,
                                fontSize = if (size == 6) 18.sp else 22.sp,
                                fontWeight = if (isFixed) FontWeight.ExtraBold else FontWeight.Bold,
                                color = when {
                                    badVal != null -> colors.accent
                                    isSolved -> colors.emerald
                                    else -> colors.textMain
                                },
                            )
                        }
                    }
                }
            }
        }

        // Numpad
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 330.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (d in 1..size) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bgCard)
                        .border(1.5.dp, colors.borderSoft, RoundedCornerShape(12.dp))
                        .clickable(enabled = !finished && selIdx >= 0) { placeDigit(d) }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$d", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }
            }
        }
    }
}

// ============================================================================
// iq_11: Discount & Bill Dash (discount, split bill + tip, 2-pack unit price)
// ============================================================================
private data class DashChoice(val title: String, val subtitle: String? = null, val value: String)
private data class DashCard(
    val type: String,
    val tag: String,
    val main: String,
    val sub: String,
    val ans: String,
    val chance: Double,
    val choices: List<DashChoice>,
)

private fun fmtNum(n: Int): String = "%,d".format(n)

private fun makeDiscountDashCard(rng: Random = Random.Default): DashCard {
    val mode = listOf("discount", "split", "unit").random(rng)
    if (mode == "discount") {
        val prices = listOf(200, 300, 400, 500, 600, 800, 900, 1000, 1200, 1500, 1600, 1800, 2000, 2400)
        val pcts = listOf(10, 15, 20, 25, 30, 40, 50)
        var price = 800; var pct = 25
        repeat(30) {
            val p = prices.random(rng); val d = pcts.random(rng)
            if ((p * d) % 100 == 0) { price = p; pct = d; return@repeat }
        }
        val off = (price * pct) / 100
        val ans = price - off
        val deltaStep = max(10, ((price * 0.05) / 10.0).roundToInt() * 10)
        val opts = linkedSetOf(ans)
        listOf(off, ans + deltaStep, ans - deltaStep, ans + deltaStep * 2, ans - deltaStep * 2)
            .filter { it > 0 && it != ans && it < price }
            .forEach { if (opts.size < 4) opts += it }
        val mults = listOf(-4, -3, -2, -1, 1, 2, 3, 4)
        var guard = 0
        while (opts.size < 4 && guard++ < 60) {
            val cand = ans + mults.random(rng) * deltaStep
            if (cand > 0) opts += cand
        }
        return DashCard(
            type = "discount", tag = "% Discount",
            main = "$pct% OFF", sub = "Original price: ${fmtNum(price)} — Final price?",
            ans = ans.toString(), chance = 0.25,
            choices = opts.shuffled(rng).map { DashChoice(title = fmtNum(it), value = it.toString()) },
        )
    }
    if (mode == "split") {
        val people = listOf(2, 3, 4, 5, 6).random(rng)
        val basePer = listOf(120, 140, 150, 160, 180, 200, 220, 240, 250, 300, 350, 400).random(rng)
        val addTip = rng.nextFloat() < 0.45f
        val tipPct = if (addTip) listOf(10, 20).random(rng) else 0
        val bill = basePer * people
        val ans = basePer + (basePer * tipPct) / 100
        val step = listOf(10, 15, 20, 25).random(rng)
        val opts = linkedSetOf(ans)
        if (addTip) opts += basePer
        val mults = listOf(-3, -2, -1, 1, 2, 3)
        var guard = 0
        while (opts.size < 4 && guard++ < 80) {
            val cand = ans + mults.random(rng) * step
            if (cand > 0) opts += cand
        }
        return DashCard(
            type = "split", tag = if (addTip) "Split + Tip" else "Split Bill",
            main = "${fmtNum(bill)} ÷ $people",
            sub = if (addTip) "Split evenly + $tipPct% tip — Per person?" else "Split evenly — Per person?",
            ans = ans.toString(), chance = 0.25,
            choices = opts.shuffled(rng).map { DashChoice(title = fmtNum(it), value = it.toString()) },
        )
    }
    val sizes = listOf(200 to 500, 250 to 500, 250 to 750, 400 to 1000, 500 to 750, 500 to 1000)
    val skews = listOf(-0.16, -0.12, -0.09, -0.06, 0.06, 0.09, 0.12, 0.16)
    repeat(40) {
        val (s1, s2) = sizes.random(rng)
        val u = 0.5 + rng.nextDouble() * 1.5
        val skew = skews.random(rng)
        val pA = max(10, ((s1 * u) / 5.0).roundToInt() * 5)
        val pB = max(10, ((s2 * u * (1.0 + skew)) / 5.0).roundToInt() * 5)
        val unitA = pA.toDouble() / s1
        val unitB = pB.toDouble() / s2
        if (kotlin.math.abs(unitA - unitB) / min(unitA, unitB) >= 0.035) {
            val flip = rng.nextBoolean()
            val (szA, prA, uA) = if (flip) Triple(s2, pB, unitB) else Triple(s1, pA, unitA)
            val (szB, prB, uB) = if (flip) Triple(s1, pA, unitA) else Triple(s2, pB, unitB)
            return DashCard(
                type = "unit", tag = "Best Unit Value",
                main = "Cheaper per 100g?", sub = "Compare both packs mentally — tap the better deal",
                ans = if (uA < uB) "A" else "B", chance = 0.5,
                choices = listOf(
                    DashChoice("Pack A", "${szA}g for $prA", "A"),
                    DashChoice("Pack B", "${szB}g for $prB", "B"),
                ),
            )
        }
    }
    return DashCard(
        type = "unit", tag = "Best Unit Value",
        main = "Cheaper per 100g?", sub = "Compare both packs mentally — tap the better deal",
        ans = "B", chance = 0.5,
        choices = listOf(
            DashChoice("Pack A", "250g for 150", "A"),
            DashChoice("Pack B", "500g for 270", "B"),
        ),
    )
}

/** `iq_11`: Discount & Bill Dash */
@Composable
fun DiscountBillDashDrill(config: DrillSessionConfig) {
    val colors = FL.colors
    val scope = rememberCoroutineScope()
    val s = max(1, config.stage)
    val rounds = min(14, 7 + s)
    val timePerMs = max(4500L, 9500L - (s - 1) * 650L)

    var round by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var chanceSum by remember { mutableDoubleStateOf(0.0) }
    var locked by remember { mutableStateOf(true) }
    var pickedVal by remember { mutableStateOf<String?>(null) }
    var card by remember { mutableStateOf<DashCard?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var startNs by remember { mutableLongStateOf(System.nanoTime()) }
    val rts = remember { mutableStateListOf<Double>() }

    fun finish(bossFailed: Boolean) {
        val elapsed = (System.nanoTime() - startNs) / 1_000_000_000.0
        val meanMs = if (rts.isNotEmpty()) rts.average() else null
        val spdEff = if (bossFailed || hits == 0) 0.0 else if (meanMs != null) ((timePerMs - meanMs) / max(1000.0, timePerMs - 1400.0)).coerceIn(0.0, 1.0) else 0.4
        val denom = if (bossFailed) max(1, round) else max(1, rounds)
        config.onComplete(
            DrillRunMetrics(
                gameId = "iq_11", stage = config.stage, subLevel = config.subLevel,
                correctActions = hits, wrongActions = misses, speedEfficiency = spdEff,
                durationSec = elapsed, responseTimesMs = rts.toList(),
                primaryResult = "$hits/$rounds", speedLabel = "Deals Solved",
                bossFailed = bossFailed, practiceMode = config.practiceMode,
                chanceRate = chanceSum / denom,
            )
        )
    }

    fun nextCard() {
        if (round >= rounds) { finish(false); return }
        round++
        pickedVal = null
        val next = makeDiscountDashCard()
        card = next
        chanceSum += next.chance
        locked = false
        t0 = System.nanoTime()
        config.onHudUpdate("$round / $rounds", if (config.practiceMode) "∞" else "${"%.1f".format(timePerMs / 1000.0)}s")
    }

    LaunchedEffect(Unit) { startNs = System.nanoTime(); nextCard() }

    LaunchedEffect(round, locked, config.practiceMode) {
        if (locked || config.practiceMode || round <= 0) return@LaunchedEffect
        val start = System.nanoTime()
        while (true) {
            val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
            val rem = max(0.0, timePerMs - elapsedMs)
            config.onHudUpdate("$round / $rounds", "${"%.1f".format(rem / 1000.0)}s")
            if (rem <= 0.0) {
                locked = true; misses++; config.sound.softMiss()
                if (config.bossMode) finish(true)
                else scope.launch { delay(320); nextCard() }
                break
            }
            withFrameNanos { }
        }
    }

    val cur = card ?: return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 345.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.borderSoft, RoundedCornerShape(22.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(cur.tag.uppercase(), fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, letterSpacing = 0.6.sp)
            }
            Text(cur.main, fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, textAlign = TextAlign.Center)
            Text(cur.sub, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = colors.textSub, textAlign = TextAlign.Center)
        }

        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 345.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            cur.choices.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { ch ->
                        val vis = when {
                            !locked -> 0
                            ch.value == cur.ans -> 1
                            ch.value == pickedVal -> 2
                            else -> 0
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(iqOptionBg(vis, colors.bgCard, colors.emeraldSoft, colors.accentSoft))
                                .border(1.5.dp, iqOptionBorder(vis, colors.borderSoft, colors.emerald, colors.accent), RoundedCornerShape(16.dp))
                                .clickable(enabled = !locked) {
                                    locked = true; pickedVal = ch.value
                                    val ok = ch.value == cur.ans
                                    if (ok) { hits++; rts += (System.nanoTime() - t0) / 1_000_000.0; config.sound.tap(hits) }
                                    else { misses++; config.sound.softMiss() }
                                    scope.launch {
                                        if (!ok && config.bossMode) finish(true)
                                        else { delay(if (ok) 280 else 520); nextCard() }
                                    }
                                }
                                .padding(vertical = 15.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                ch.title,
                                fontFamily = if (ch.subtitle == null) JetBrainsMono else PlusJakartaSans,
                                fontSize = if (ch.subtitle == null) 18.sp else 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textMain,
                            )
                            if (ch.subtitle != null) {
                                Text(ch.subtitle, fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
                            }
                        }
                    }
                }
            }
        }
    }
}
