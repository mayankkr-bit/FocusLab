package com.mayank.focuslab.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.FocusLabStateStore
import com.mayank.focuslab.data.ProfileInfo
import com.mayank.focuslab.engine.CognitiveMetricsEngine
import com.mayank.focuslab.engine.DrillCatalog
import com.mayank.focuslab.engine.DrillSection
import com.mayank.focuslab.engine.EngagementEngine
import com.mayank.focuslab.security.GiftRedeemResult
import com.mayank.focuslab.security.GiftVault
import com.mayank.focuslab.theme.BTN_GRAD_PRESETS
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.FocusLabPalettes
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import com.mayank.focuslab.ui.GradientStudioCard
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val SUPPORTED_LANGS = listOf(
    "en" to "English", "hi" to "हिन्दी", "es" to "Español", "fr" to "Français",
    "de" to "Deutsch", "pt" to "Português", "ar" to "العربية", "ja" to "日本語",
    "ko" to "한국어", "zh" to "中文", "ru" to "Русский", "tr" to "Türkçe", "id" to "Bahasa",
)

@Composable
fun InsightsScreen(
    state: FocusLabState,
    onToast: (String) -> Unit,
) {
    val colors = FL.colors
    val ctx = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Progress, 2=History
    var showGlossary by remember { mutableStateOf(false) }

    val rank = remember(state) { CognitiveMetricsEngine.computeRank(state) }
    val iq = remember(state) { CognitiveMetricsEngine.computeEstimatedIq(state) }
    val brainAge = remember(state) { CognitiveMetricsEngine.computeLiveBrainAge(state) }
    val reflexMed = remember(state) { CognitiveMetricsEngine.computeFastReflexMedianMs(state) }
    val last10 = remember(state.sessionHistory) { state.sessionHistory.takeLast(10) }
    val avgScore = if (state.sessionHistory.isNotEmpty()) state.sessionHistory.takeLast(20).map { it.scorePts }.average().roundToInt() else 0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Insights", fontFamily = PlusJakartaSans, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.bgSubtle).clickable { showGlossary = !showGlossary },
                    contentAlignment = Alignment.Center,
                ) { Text("?", fontFamily = JetBrainsMono, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent) }
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(colors.accentSoft)
                        .clickable {
                            val ok = exportReportCardPng(ctx, state, rank.name, iq.iq, brainAge.liveBrainAge, reflexMed, avgScore)
                            onToast(if (ok) "Report Card saved to Pictures/FocusLab" else "Could not save PNG")
                        }.padding(horizontal = 10.dp, vertical = 7.dp),
                ) { Text("Export PNG", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent) }
            }
        }

        if (showGlossary) {
            SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Metric Glossary", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("• IES (Inverse Efficiency): Median RT ÷ Accuracy fraction (lower is sharper).", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    Text("• CV% (Coefficient of Variation): Reaction consistency (lower is steadier).", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    Text("• Brain Age: Weighted blend of Live Drill Domains + Dedicated Tough Exam.", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    Text("• Human Benchmark: Uses ONLY 100–2500ms fast reflex responses.", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                }
            }
        }

        // Sub-tabs
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Overview", "Progress", "History").forEachIndexed { idx, label ->
                val active = subTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) colors.accent else colors.bgCard)
                        .border(1.dp, if (active) colors.accent else colors.borderSoft, RoundedCornerShape(12.dp))
                        .clickable { subTab = idx }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.White else colors.textSub)
                }
            }
        }

        when (subTab) {
            0 -> {
                // Brain Score Ring + Rank
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(colors.bgSubtle, 0f, 360f, false, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(colors.accent, -90f, (avgScore / 1000f) * 360f, false, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$avgScore", fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                Text("AVG", fontFamily = PlusJakartaSans, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = colors.textMut)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rank.name, fontFamily = PlusJakartaSans, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            Text("${rank.masteryPts} mastery pts • ${rank.crests} boss crests", fontFamily = JetBrainsMono, fontSize = 11.sp, color = colors.textSub)
                            Text(
                                if (rank.isMaxRank) "Maximum Rank Achieved" else "Next: ${rank.nextName} (${rank.nextMinPts} pts)",
                                fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                            )
                        }
                    }
                }

                // Age-Normed Estimated IQ + Calibration Checklist
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Estimated IQ (Age-Normed)", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                Text(iq.tier, fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.purple)
                            }
                            Text(
                                if (iq.ready && iq.iq != null) "${iq.iq}" else "${iq.calPct}%",
                                fontFamily = JetBrainsMono, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = colors.purple,
                            )
                        }
                        if (!iq.ready) {
                            Text(iq.nextHint, fontFamily = PlusJakartaSans, fontSize = 11.5.sp, color = colors.textSub)
                        }
                        iq.checks.forEach { chk ->
                            val done = chk.cur >= chk.req
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${if (done) "✓" else "○"} ${chk.label}", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, color = if (done) colors.emerald else colors.textSub)
                                Text("${min(chk.cur, chk.req)}/${chk.req}", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (done) colors.emerald else colors.textMain)
                            }
                        }
                    }
                }

                // 4-Skill Diamond Radar
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("4-Skill Balance Radar", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain, modifier = Modifier.fillMaxWidth())
                        val vals = DrillSection.entries.map { sec ->
                            ((state.sectionSkillEMA[sec.id]?.acc ?: 72.0) / 100.0).toFloat().coerceIn(0.1f, 1f)
                        }
                        Box(modifier = Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val r = min(cx, cy)
                                val angles = listOf(-PI / 2, 0.0, PI / 2, PI)
                                listOf(0.33f, 0.66f, 1f).forEach { scale ->
                                    val grid = Path().apply {
                                        angles.forEachIndexed { i, a ->
                                            val px = cx + cos(a).toFloat() * r * scale
                                            val py = cy + sin(a).toFloat() * r * scale
                                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                                        }
                                        close()
                                    }
                                    drawPath(grid, colors.borderSoft, style = Stroke(1.2.dp.toPx()))
                                }
                                val poly = Path().apply {
                                    angles.forEachIndexed { i, a ->
                                        val px = cx + cos(a).toFloat() * r * vals[i]
                                        val py = cy + sin(a).toFloat() * r * vals[i]
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(poly, colors.accent.copy(alpha = 0.24f))
                                drawPath(poly, colors.accent, style = Stroke(2.2.dp.toPx()))
                            }
                            Text("Focus", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.align(Alignment.TopCenter))
                            Text("Reflex", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.align(Alignment.CenterEnd))
                            Text("Memory", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.align(Alignment.BottomCenter))
                            Text("IQ", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.align(Alignment.CenterStart))
                        }
                    }
                }

                // Fast-Response Human Benchmarks
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Fast-Response Reflex Benchmark", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        Text(
                            if (reflexMed != null) "$reflexMed ms median (100–2500ms reflex runs only)" else "Play a Reflex drill to record your fast-response benchmark.",
                            fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                        )
                        Text("Human average visual reaction: 240–280 ms · Pro gamer: 150–190 ms", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    }
                }
            }

            1 -> {
                // Last 10 Games Bar Chart
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Last 10 Games (Score)", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        if (last10.isEmpty()) {
                            Text("Complete a drill to unlock score charts.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub)
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                last10.forEach { rec ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight((rec.scorePts / 1000f).coerceIn(0.08f, 1f))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(if (rec.passed) colors.emerald else colors.accent),
                                    )
                                }
                            }
                        }
                    }
                }

                // Accuracy Curve Canvas
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Accuracy Trend", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        if (last10.size < 2) {
                            Text("Play at least 2 drills to plot your accuracy curve.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub)
                        } else {
                            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                                val stepX = size.width / max(1, last10.size - 1)
                                val path = Path()
                                last10.forEachIndexed { idx, rec ->
                                    val x = idx * stepX
                                    val y = size.height * (1f - (rec.accuracyPct / 100f).coerceIn(0f, 1f))
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    drawCircle(colors.purple, radius = 4.dp.toPx(), center = Offset(x, y))
                                }
                                drawPath(path, colors.purple, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                    }
                }

                // Training Mix Donut
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Training Mix", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        val total = max(1, state.sessionHistory.size)
                        val mixColors = listOf(Color(0xFF6366F1), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFFEC4899))
                        val counts = DrillSection.entries.map { sec -> state.sessionHistory.count { it.section == sec.id } }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Canvas(modifier = Modifier.size(96.dp)) {
                                var start = -90f
                                if (state.sessionHistory.isEmpty()) {
                                    drawArc(colors.bgSubtle, 0f, 360f, false, style = Stroke(14.dp.toPx()))
                                } else {
                                    counts.forEachIndexed { idx, c ->
                                        val sweep = (c.toFloat() / total) * 360f
                                        if (sweep > 0f) {
                                            drawArc(mixColors[idx], start, sweep, false, style = Stroke(14.dp.toPx()))
                                            start += sweep
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DrillSection.entries.forEachIndexed { idx, sec ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(9.dp).clip(CircleShape).background(mixColors[idx]))
                                        Text("${sec.displayName}: ${counts[idx]}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = colors.textMain)
                                    }
                                }
                            }
                        }
                    }
                }

                // 14-Day Heatmap
                SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("14-Day Training Heatmap", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        val today = LocalDate.now()
                        val fmt = DateTimeFormatter.ISO_LOCAL_DATE
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            (13 downTo 0).forEach { offset ->
                                val d = today.minusDays(offset.toLong()).format(fmt)
                                val cnt = state.sessionHistory.count { it.date == d }
                                val bg = when {
                                    cnt == 0 -> colors.bgSubtle
                                    cnt == 1 -> colors.accent.copy(alpha = 0.35f)
                                    cnt <= 3 -> colors.accent.copy(alpha = 0.65f)
                                    else -> colors.accent
                                }
                                Box(
                                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(bg),
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (state.sessionHistory.isEmpty()) {
                    SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Text("No sessions logged yet. Start any drill from Today or a skill tab!", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, color = colors.textSub, modifier = Modifier.padding(18.dp))
                    }
                } else {
                    state.sessionHistory.asReversed().take(30).forEach { rec ->
                        val title = DrillCatalog.BY_ID[rec.gameId]?.title ?: rec.gameId
                        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 15.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$title · Stg ${rec.stage}", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                    Text("${rec.date} • ${rec.accuracyPct}% acc${rec.medianRtMs?.let { " • ${it.roundToInt()}ms" } ?: ""}", fontFamily = JetBrainsMono, fontSize = 10.5.sp, color = colors.textSub)
                                }
                                Text(
                                    "${rec.scorePts}",
                                    fontFamily = JetBrainsMono, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                                    color = if (rec.passed) colors.emerald else colors.accent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun exportReportCardPng(
    context: Context,
    state: FocusLabState,
    rankName: String,
    iq: Int?,
    brainAge: Double?,
    reflexMs: Int?,
    avgScore: Int,
): Boolean {
    return runCatching {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.parseColor("#0F172A"))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#DC2626") }
        canvas.drawRoundRect(60f, 60f, w - 60f, h - 60f, 48f, 48f, paint.apply { color = android.graphics.Color.parseColor("#1E293B") })

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE; textSize = 58f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#94A3B8"); textSize = 34f
        }
        val accentP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F87171"); textSize = 72f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("FocusLab Cognitive Report", 120f, 190f, titleP)
        val display = state.profile.name.ifBlank { "FocusLab Athlete" }
        canvas.drawText("$display • Rank: $rankName", 120f, 260f, subP)

        val rows = listOf(
            "AVG BRAIN SCORE" to "$avgScore / 1000",
            "ESTIMATED IQ" to (iq?.toString() ?: "Calibrating"),
            "LIVE BRAIN AGE" to (brainAge?.let { "${it.roundToInt()} yrs" } ?: "—"),
            "FAST REFLEX MEDIAN" to (reflexMs?.let { "$it ms" } ?: "—"),
            "ACTIVE STREAK" to "${state.streak} days",
            "TOTAL DRILLS" to "${state.totalCompleted}",
        )
        var y = 420f
        rows.forEach { (k, v) ->
            canvas.drawText(k, 120f, y, subP)
            canvas.drawText(v, 120f, y + 76f, accentP)
            y += 145f
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "FocusLab_Report_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FocusLab")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        true
    }.getOrDefault(false)
}

/**
 * Strictly clean Settings screen honoring all fl-v15-power exclusions:
 * NO PC download card, NO duplicate Sound & Haptic Themes card, NO test buttons,
 * NO duplicate haptics toggle, NO Smart Reminders Settings card, NO Adaptive toggle.
 */
@Composable
fun SettingsScreen(
    state: FocusLabState,
    lang: String,
    soundOn: Boolean,
    flagSecure: Boolean,
    isLoggedIn: Boolean,
    userEmail: String,
    store: FocusLabStateStore,
    sound: SoundHapticsEngine,
    onSignInGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onReplayTour: () -> Unit,
    onWatchFreezeAd: () -> Unit,
    onToast: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val colors = FL.colors
    var nameInput by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var ageInput by remember(state.profile.age) { mutableStateOf(state.profile.age?.toString().orEmpty()) }
    var giftInput by remember { mutableStateOf("") }
    var giftMsg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", fontFamily = PlusJakartaSans, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)

        // Profile
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profile", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput, onValueChange = { nameInput = it }, singleLine = true,
                        label = { Text("Name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = ageInput, onValueChange = { if (it.length <= 2) ageInput = it.filter(Char::isDigit) }, singleLine = true,
                        label = { Text("Age") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(0.7f),
                    )
                }
                TactileButton(
                    onClick = {
                        val parsedAge = ageInput.toIntOrNull()?.takeIf { it in 6..99 }
                        scope.launch {
                            store.updateState { it.copy(profile = ProfileInfo(nameInput.trim(), parsedAge, it.profile.gender)) }
                            sound.tap(1)
                            onToast("Profile saved")
                        }
                    },
                    isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(40.dp),
                ) { Text("Save Profile", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center)) }
            }
        }

        // 8 Themes
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Appearance · 8 Themes", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                FocusLabPalettes.All.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { pal ->
                            val active = state.theme == pal.id
                            TactileButton(
                                onClick = {
                                    sound.tap(0)
                                    scope.launch { store.updateState { it.copy(theme = pal.id) } }
                                },
                                isPrimaryCta = active, cornerRadius = 11.dp, modifier = Modifier.weight(1f).height(38.dp),
                            ) {
                                Text(pal.label, fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.White else colors.textMain, maxLines = 1, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                    }
                }
            }
        }

        // Live Gradient Studio
        GradientStudioCard(
            current = state.btnGradient ?: BTN_GRAD_PRESETS.first(),
            onUpdate = { cfg -> scope.launch { store.updateState { it.copy(btnGradient = cfg) } } },
        )

        // 13 Languages
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Language (13 Supported)", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                SUPPORTED_LANGS.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (code, label) ->
                            val active = lang == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) colors.accentSoft else colors.bgSubtle)
                                    .border(1.dp, if (active) colors.accent else colors.borderSoft, RoundedCornerShape(10.dp))
                                    .clickable { scope.launch { store.setLanguage(code) }; sound.tap(0) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, fontFamily = PlusJakartaSans, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (active) colors.accent else colors.textMain, maxLines = 1)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Training Preferences + SINGLE Unified Sound Toggle + Streak Freeze Ad
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Daily Goal & Focus", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4, 5, 6).forEach { g ->
                        val active = state.dailyGoal == g
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.accent else colors.bgSubtle)
                                .clickable { scope.launch { store.updateState { it.copy(dailyGoal = g) } }; sound.tap(0) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("$g", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.White else colors.textMain) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sound", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        Text(if (soundOn) "ON" else "Silent", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    }
                    Switch(
                        checked = soundOn,
                        onCheckedChange = { en -> scope.launch { store.setSoundEnabled(en) }; if (en) sound.tap(1) },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Screen Protection", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        Text("Block screenshots & screen capture", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                    }
                    Switch(
                        checked = flagSecure,
                        onCheckedChange = { en -> scope.launch { store.setFlagSecure(en) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent),
                    )
                }
                if (state.streakFreezes < EngagementEngine.MAX_FREEZES) {
                    TactileButton(onClick = onWatchFreezeAd, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                        Text("Watch Ad for Free Streak Freeze (${state.streakFreezes}/${EngagementEngine.MAX_FREEZES})", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        // Gift Vault
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gift Code", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                OutlinedTextField(
                    value = giftInput, onValueChange = { giftInput = it }, singleLine = true,
                    placeholder = { Text("Enter gift code", color = colors.textMut) },
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = colors.textMain),
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                )
                TactileButton(
                    onClick = {
                        scope.launch {
                            when (val res = GiftVault.redeem(giftInput, store, state)) {
                                is GiftRedeemResult.Success -> { sound.celebrate(false); giftInput = ""; giftMsg = res.message to true }
                                is GiftRedeemResult.Error -> { sound.softMiss(); giftMsg = res.message to false }
                            }
                        }
                    },
                    isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(42.dp),
                ) { Text("Redeem Code", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center)) }
                giftMsg?.let { (txt, ok) -> Text(txt, fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (ok) colors.emerald else colors.accent) }
            }
        }

        // Account & Privacy + Quick Guide Replay
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account & Privacy", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(if (isLoggedIn) "Signed in: $userEmail" else "Guest Mode (local storage only)", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, color = colors.textSub)
                if (isLoggedIn) {
                    TactileButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                        Text("Sign Out", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                } else {
                    TactileButton(onClick = onSignInGoogle, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                        Text("Sign in with Google", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onOpenPrivacyPolicy, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Privacy Policy", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(onClick = onReplayTour, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Replay Guide", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                }
                if (!confirmDelete) {
                    Text(
                        "Delete Account & Wipe Data",
                        fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().clickable { confirmDelete = true }.padding(vertical = 6.dp),
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TactileButton(onClick = { confirmDelete = false }, modifier = Modifier.weight(1f).height(38.dp)) {
                            Text("Cancel", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                        }
                        TactileButton(
                            onClick = { confirmDelete = false; onDeleteAccount() },
                            isPrimaryCta = true, modifier = Modifier.weight(1f).height(38.dp),
                        ) { Text("Confirm Delete", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
