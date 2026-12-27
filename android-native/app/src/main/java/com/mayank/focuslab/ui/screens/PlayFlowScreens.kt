package com.mayank.focuslab.ui.screens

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.drills.DrillSessionConfig
import com.mayank.focuslab.drills.FocusLabDrillRouter
import com.mayank.focuslab.engine.AdaptiveDifficultyEngine
import com.mayank.focuslab.engine.DrillCatalog
import com.mayank.focuslab.engine.DrillDefinition
import com.mayank.focuslab.engine.DrillRunMetrics
import com.mayank.focuslab.engine.GameCompletionOutcome
import com.mayank.focuslab.engine.ScoringEngine
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BriefingModal(
    drill: DrillDefinition,
    initialStage: Int,
    state: FocusLabState,
    onStart: (stage: Int, subLevel: Int, practiceMode: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FL.colors
    val maxStage = DrillCatalog.getGameFrontierStage(drill, state).coerceIn(1, 15)
    var stage by remember(drill.id, initialStage) { mutableIntStateOf(initialStage.coerceIn(1, maxStage)) }
    var subLevel by remember(drill.id) { mutableIntStateOf(1) }
    var practiceMode by remember(drill.id) { mutableStateOf(false) }

    val adapt = remember(drill.id, state) { AdaptiveDifficultyEngine.computeMod(drill.id, state) }
    val twist = remember(drill.id, stage, state) { DrillCatalog.synthesizeTwist(drill, stage, state) }
    val isBoss = ScoringEngine.isBossStage(stage)
    val bestForStage = state.stageBestScore[DrillCatalog.stageKey(drill.id, stage)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable { onDismiss() }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        SurfaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clickable(enabled = false) { },
            cornerRadius = 24.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(drill.section.displayName.uppercase(), fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, letterSpacing = 0.8.sp)
                    if (isBoss) {
                        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(colors.accentSoft).padding(horizontal = 7.dp, vertical = 2.dp)) {
                            Text("BOSS • ZERO-ERROR", fontFamily = JetBrainsMono, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        }
                    }
                }
                Text(drill.title, fontFamily = PlusJakartaSans, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(drill.desc, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, color = colors.textSub, lineHeight = 18.sp)

                // Stage Selector
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Stage $stage / $maxStage", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(colors.bgSubtle)
                                .clickable(enabled = stage > 1) { stage-- },
                            contentAlignment = Alignment.Center,
                        ) { Text("−", fontFamily = JetBrainsMono, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                        Box(
                            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(colors.bgSubtle)
                                .clickable(enabled = stage < maxStage) { stage++ },
                            contentAlignment = Alignment.Center,
                        ) { Text("+", fontFamily = JetBrainsMono, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain) }
                    }
                }

                // Sub-level 1..4
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1" to "Base", "2" to "Brisk", "3" to "Sharp", "4" to "Apex").forEachIndexed { idx, (_, lbl) ->
                        val lv = idx + 1
                        val active = subLevel == lv
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accentSoft else colors.bgSubtle)
                                .border(1.dp, if (active) colors.accent else colors.borderSoft, RoundedCornerShape(10.dp))
                                .clickable { subLevel = lv }
                                .padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Lv $lv", fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (active) colors.accent else colors.textMain)
                            Text(lbl, fontFamily = PlusJakartaSans, fontSize = 9.sp, color = colors.textSub)
                        }
                    }
                }

                // Adaptive & Twist readouts
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(colors.bgSubtle).padding(8.dp)) {
                        Column {
                            Text("ADAPTIVE", fontFamily = PlusJakartaSans, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMut)
                            Text(adapt.label, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                        }
                    }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(colors.bgSubtle).padding(8.dp)) {
                        Column {
                            Text("BEST SCORE", fontFamily = PlusJakartaSans, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMut)
                            Text(if (bestForStage != null) "$bestForStage pts" else "—", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                        }
                    }
                }

                if (twist != null) {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.purpleSoft).border(1.dp, colors.purple.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(10.dp)) {
                        Column {
                            Text("ACTIVE TWIST · ${twist.name}", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.purple)
                            Text(twist.desc, fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textMain)
                        }
                    }
                }

                if (drill.steps.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("HOW TO PLAY", fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMut)
                        drill.steps.forEachIndexed { i, st ->
                            Text("${i + 1}. $st", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, color = colors.textMain)
                        }
                    }
                }

                // Emerald Practice Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (practiceMode) colors.emeraldSoft else colors.bgSubtle)
                        .border(1.dp, if (practiceMode) colors.emerald else colors.borderSoft, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PRACTICE MODE", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (practiceMode) colors.emerald else colors.textMain)
                        Text("No score, no coins, no timer", fontFamily = PlusJakartaSans, fontSize = 10.sp, color = colors.textSub)
                    }
                    Switch(
                        checked = practiceMode,
                        onCheckedChange = { practiceMode = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.emerald),
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onDismiss, modifier = Modifier.weight(0.9f).height(46.dp)) {
                        Text("Close", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(
                        onClick = { onStart(stage, subLevel, practiceMode) },
                        isPrimaryCta = true,
                        modifier = Modifier.weight(1.4f).height(46.dp),
                    ) {
                        Text(
                            if (practiceMode) "Start Practice" else "Start Drill →",
                            fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
        }
    }
}

private data class TapParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val birthNs: Long,
    val size: Float,
    val kind: String,
)

@Composable
fun ArenaScreen(
    title: String,
    subtitle: String,
    arenaSkin: String,
    particleStyle: String,
    bossMode: Boolean,
    practiceMode: Boolean,
    hudStep: String,
    hudTimer: String,
    onExit: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = FL.colors
    val particles = remember { mutableStateListOf<TapParticle>() }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(particles.size > 0) {
        while (particles.isNotEmpty()) {
            val now = System.nanoTime()
            particles.removeAll { (now - it.birthNs) > 450_000_000L }
            frameTick++
            withFrameNanos { }
        }
    }

    val skinBg: Brush = when (arenaSkin) {
        "carbon" -> Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
        "liquid" -> Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F172A)))
        "paper" -> Brush.verticalGradient(listOf(Color(0xFFFBF7EE), Color(0xFFF3ECE0)))
        "neon" -> Brush.verticalGradient(listOf(Color(0xFF041C2C), Color(0xFF062C43)))
        else -> Brush.verticalGradient(listOf(colors.bgPage, colors.bgPage))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skinBg)
            .pointerInput(particleStyle) {
                detectTapGestures { offset ->
                    if (particleStyle == "none") return@detectTapGestures
                    val now = System.nanoTime()
                    val count = when (particleStyle) {
                        "sparks" -> 8
                        "shatter" -> 10
                        else -> 1
                    }
                    repeat(count) { i ->
                        val ang = (2.0 * PI * i / count) + Random.nextDouble() * 0.4
                        val spd = if (particleStyle == "dot" || particleStyle == "ripple") 0f else (90f + Random.nextFloat() * 140f)
                        particles += TapParticle(
                            x = offset.x, y = offset.y,
                            vx = (cos(ang) * spd).toFloat(),
                            vy = (sin(ang) * spd).toFloat(),
                            birthNs = now,
                            size = if (particleStyle == "ripple") 18f else 5f,
                            kind = particleStyle,
                        )
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal locked HUD header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bgCard.copy(alpha = 0.9f))
                        .border(1.dp, colors.borderSoft, RoundedCornerShape(10.dp))
                        .clickable { onExit() }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(if (practiceMode) "Finish" else "← Exit", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(title, fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (arenaSkin == "carbon" || arenaSkin == "liquid" || arenaSkin == "neon") Color.White else colors.textMain, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(subtitle, fontFamily = PlusJakartaSans, fontSize = 10.sp, color = if (arenaSkin == "carbon" || arenaSkin == "liquid" || arenaSkin == "neon") Color.White.copy(alpha = 0.72f) else colors.textSub)
                        if (bossMode) {
                            Text("BOSS", fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        } else if (practiceMode) {
                            Text("PRACTICE", fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = colors.emerald)
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(hudStep, fontFamily = JetBrainsMono, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                    Text(if (practiceMode) "∞" else hudTimer, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (arenaSkin == "carbon" || arenaSkin == "liquid" || arenaSkin == "neon") Color.White.copy(alpha = 0.8f) else colors.textSub)
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }

        // Particle burst overlay
        if (particles.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _tick = frameTick
                val now = System.nanoTime()
                particles.forEach { p ->
                    val t = ((now - p.birthNs) / 450_000_000f).coerceIn(0f, 1f)
                    val alpha = (1f - t).coerceIn(0f, 1f)
                    val px = p.x + p.vx * t
                    val py = p.y + p.vy * t
                    when (p.kind) {
                        "ripple" -> drawCircle(colors.accent.copy(alpha = alpha * 0.55f), radius = p.size + t * 52f, center = Offset(p.x, p.y), style = Stroke(width = 3f * (1f - t)))
                        "sparks" -> drawCircle(Color(0xFFF59E0B).copy(alpha = alpha), radius = p.size * (1f - t * 0.5f), center = Offset(px, py))
                        "shatter" -> drawLine(Color(0xFF22D3EE).copy(alpha = alpha), Offset(px, py), Offset(px + p.vx * 0.08f, py + p.vy * 0.08f), strokeWidth = 3f, cap = StrokeCap.Round)
                        else -> drawCircle(colors.accent.copy(alpha = alpha * 0.45f), radius = 12f + t * 24f, center = Offset(p.x, p.y))
                    }
                }
            }
        }
    }
}

@Composable
fun DrillArenaLauncher(
    drill: DrillDefinition,
    stage: Int,
    subLevel: Int,
    practiceMode: Boolean,
    state: FocusLabState,
    sound: SoundHapticsEngine,
    onExit: () -> Unit,
    onMetricsComplete: (DrillRunMetrics) -> Unit,
) {
    var hudStep by remember { mutableStateOf("Ready") }
    var hudTimer by remember { mutableStateOf(if (practiceMode) "∞" else "—") }
    val bossMode = !practiceMode && ScoringEngine.isBossStage(stage)
    val twist = remember(drill.id, stage, state) { DrillCatalog.synthesizeTwist(drill, stage, state) }
    val adaptive = remember(drill.id, state) { AdaptiveDifficultyEngine.computeMod(drill.id, state) }

    val config = remember(drill.id, stage, subLevel, practiceMode) {
        DrillSessionConfig(
            gameId = drill.id,
            stage = stage,
            subLevel = subLevel,
            bossMode = bossMode,
            practiceMode = practiceMode,
            twist = twist,
            adaptive = adaptive,
            sound = sound,
            onHudUpdate = { s, t -> hudStep = s; hudTimer = t },
            onComplete = onMetricsComplete,
        )
    }

    ArenaScreen(
        title = drill.title,
        subtitle = "Stage $stage · Lv $subLevel",
        arenaSkin = state.cosmetics.activeSkin,
        particleStyle = state.cosmetics.activeParticle,
        bossMode = bossMode,
        practiceMode = practiceMode,
        hudStep = hudStep,
        hudTimer = hudTimer,
        onExit = onExit,
    ) {
        FocusLabDrillRouter(config)
    }
}

@Composable
fun ResultModal(
    drill: DrillDefinition,
    outcome: GameCompletionOutcome,
    onRetry: () -> Unit,
    onNextStage: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = FL.colors
    val passed = outcome.grade.passed
    val confetti = remember {
        List(54) {
            Triple(Random.nextFloat(), Random.nextFloat() * 0.6f + 0.4f, listOf(Color(0xFFDC2626), Color(0xFFF59E0B), Color(0xFF2563EB), Color(0xFF059669), Color(0xFF7C3AED)).random())
        }
    }
    val anim by rememberInfiniteTransition(label = "celebrate").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "rays",
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (passed && !outcome.practiceMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                confetti.forEachIndexed { idx, (xf, spd, col) ->
                    val y = ((anim * spd + (idx % 7) * 0.13f) % 1.1f) * size.height
                    drawCircle(col.copy(alpha = (1f - y / size.height).coerceIn(0f, 0.8f)), radius = 5.dp.toPx(), center = Offset(xf * size.width, y))
                }
            }
        }
        SurfaceCard(modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp), cornerRadius = 24.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(if (outcome.practiceMode) colors.emeraldSoft else if (passed) colors.emeraldSoft else colors.accentSoft)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (outcome.practiceMode) "PRACTICE COMPLETE" else outcome.grade.tier.uppercase(),
                        fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                        color = if (outcome.practiceMode || passed) colors.emerald else colors.accent,
                    )
                }

                Text(drill.title, fontFamily = PlusJakartaSans, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(
                    if (outcome.practiceMode) "${outcome.accuracyPct}%" else "${outcome.scorePts}",
                    fontFamily = JetBrainsMono, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (passed) colors.emerald else colors.accent,
                )
                Text(outcome.grade.remark, fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, textAlign = TextAlign.Center)

                // Grade Bar
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(colors.bgSubtle)) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth((outcome.scorePts / 1000f).coerceIn(0.05f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (passed) colors.emerald else colors.accent),
                    )
                }

                // Telemetry Grid
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricChip("Accuracy", "${outcome.accuracyPct}%", Modifier.weight(1f))
                    MetricChip("Median RT", outcome.telemetry.medianRtMs?.let { "${it.roundToInt()}ms" } ?: "—", Modifier.weight(1f))
                    MetricChip("Coins", if (outcome.practiceMode) "0" else "+${outcome.coinsEarned}", Modifier.weight(1f))
                }
                if (outcome.telemetry.iesMs != null || outcome.telemetry.cvPct != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricChip("CV%", outcome.telemetry.cvPct?.let { "${it.roundToInt()}%" } ?: "—", Modifier.weight(1f))
                        MetricChip("IES", outcome.telemetry.iesMs?.let { "${it.roundToInt()}ms" } ?: "—", Modifier.weight(1f))
                        MetricChip("Retention", outcome.telemetry.retentionPct?.let { "${it.roundToInt()}%" } ?: "—", Modifier.weight(1f))
                    }
                }

                if (outcome.coinNotes.isNotEmpty() && !outcome.practiceMode) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        outcome.coinNotes.forEach { note ->
                            Text("• $note", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onDone, modifier = Modifier.weight(1f).height(44.dp)) {
                        Text("Done", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(onClick = onRetry, modifier = Modifier.weight(1f).height(44.dp)) {
                        Text("Retry", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    if (passed && !outcome.practiceMode) {
                        TactileButton(onClick = onNextStage, isPrimaryCta = true, modifier = Modifier.weight(1.2f).height(44.dp)) {
                            Text("Next →", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = FL.colors
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(colors.bgSubtle).padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.textMut)
        Text(value, fontFamily = JetBrainsMono, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
    }
}
