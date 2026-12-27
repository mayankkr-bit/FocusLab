package com.mayank.focuslab.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.todayIsoDate
import com.mayank.focuslab.engine.AdaptiveDifficultyEngine
import com.mayank.focuslab.engine.CognitiveMetricsEngine
import com.mayank.focuslab.engine.DifficultyTier
import com.mayank.focuslab.engine.DrillCatalog
import com.mayank.focuslab.engine.DrillDefinition
import com.mayank.focuslab.engine.DrillSection
import com.mayank.focuslab.engine.EngagementEngine
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import com.mayank.focuslab.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: FocusLabState,
    onOpenDrill: (DrillDefinition, Int) -> Unit,
    onOpenBrainAgeExam: () -> Unit,
    onOpenDailySeeded: () -> Unit,
    onOpenComboGauntlet: () -> Unit,
    onClaimCheckIn: () -> Unit,
    onBuyFreeze: () -> Unit,
    onWatchFreezeAd: () -> Unit,
    onOpenRestTimer: () -> Unit,
    onOpenShop: () -> Unit,
) {
    val colors = FL.colors
    var workoutMode by remember { mutableStateOf("full") }
    val workoutIds = remember(state, workoutMode) { EngagementEngine.recommendWorkout(state, workoutMode) }
    val coach = remember(state) { EngagementEngine.coachAriaRecommendation(state) }
    val brainAge = remember(state) { CognitiveMetricsEngine.computeLiveBrainAge(state) }
    val skillStatuses = remember(state) { EngagementEngine.computeSkillTree(state) }
    val canClaimCheckIn = remember(state) { EngagementEngine.canClaimCheckInToday(state) }
    val nextDay = remember(state) { EngagementEngine.nextCheckInDay(state) }
    val today = remember { todayIsoDate() }
    val seededDone = state.dailySeeded[today]
    val totalClears = state.stagePassed.values.count { it }
    val gauntletUnlocked = state.gauntletUnlocked || totalClears >= 3
    val todayCompleted = state.todayDate == today && state.todayCount > 0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Neural Brain Age Hero Card
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${coach.dailyGreeting}${if (state.profile.name.isNotBlank()) ", ${state.profile.name}" else ""}",
                            fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.accent,
                        )
                        Text(
                            "Neural Brain Age",
                            fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accentSoft)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            if (brainAge.liveBrainAge != null) "${brainAge.liveBrainAge.roundToInt()} yrs" else "—",
                            fontFamily = JetBrainsMono, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent,
                        )
                    }
                }
                Text(
                    brainAge.headline,
                    fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub,
                )
                // Daily Goal Progress
                val goalProgress = (if (state.todayDate == today) state.todayCount else 0).toFloat() / state.dailyGoal.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Daily Goal", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
                        Text(
                            "${if (state.todayDate == today) state.todayCount else 0}/${state.dailyGoal} drills",
                            fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(colors.bgSubtle)) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(goalProgress.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(colors.accent, colors.purple))),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onOpenBrainAgeExam, isPrimaryCta = true, modifier = Modifier.weight(1f).height(42.dp)) {
                        Text("Daily Brain Age Exam", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(onClick = onOpenRestTimer, modifier = Modifier.height(42.dp)) {
                        Text("60s Rest", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp))
                    }
                }
            }
        }

        // 2. Coach Aria Card
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("COACH ARIA · RECOMMENDED", fontFamily = PlusJakartaSans, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, letterSpacing = 0.6.sp)
                    Text(coach.weakestSection.displayName, fontFamily = JetBrainsMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.purple)
                }
                Text(coach.drill.title, fontFamily = PlusJakartaSans, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(coach.reason, fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, lineHeight = 17.sp)
                TactileButton(
                    onClick = {
                        val st = DrillCatalog.getGameFrontierStage(coach.drill, state).coerceAtLeast(1)
                        onOpenDrill(coach.drill, st)
                    },
                    isPrimaryCta = true,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                ) {
                    Text("Train ${coach.drill.title} →", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
        }

        // 3. Workout Picker (2min / weakest / full)
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Today's Workout", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("2min" to "2-Min Quick", "weakest" to "Weakest", "full" to "Full 6").forEach { (key, label) ->
                        val active = workoutMode == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accentSoft else colors.bgSubtle)
                                .border(1.dp, if (active) colors.borderAccent else colors.borderSoft, RoundedCornerShape(10.dp))
                                .clickable { workoutMode = key }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (active) colors.accent else colors.textSub)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    workoutIds.forEachIndexed { idx, id ->
                        val drill = DrillCatalog.BY_ID[id] ?: return@forEachIndexed
                        val front = DrillCatalog.getGameFrontierStage(drill, state).coerceAtLeast(1)
                        val playedToday = state.sessionHistory.any { it.gameId == id && it.date == today }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (playedToday) colors.emeraldSoft else colors.bgSubtle)
                                .border(1.dp, if (playedToday) colors.emerald.copy(alpha = 0.4f) else colors.borderSoft, RoundedCornerShape(12.dp))
                                .clickable { onOpenDrill(drill, front) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(26.dp).clip(CircleShape).background(if (playedToday) colors.emerald else colors.bgCard),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(if (playedToday) "✓" else "${idx + 1}", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (playedToday) Color.White else colors.textMain)
                                }
                                Column {
                                    Text(drill.title, fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                                    Text("${drill.section.displayName} • Stg $front", fontFamily = PlusJakartaSans, fontSize = 10.5.sp, color = colors.textSub)
                                }
                            }
                            Text(if (playedToday) "Done" else "Play →", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = if (playedToday) colors.emerald else colors.accent)
                        }
                    }
                }
            }
        }

        // 4. Daily Seeded Challenge + Combo Gauntlet
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SurfaceCard(
                modifier = Modifier.weight(1f).clickable { onOpenDailySeeded() },
                cornerRadius = 18.dp,
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DAILY SEEDED", fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber)
                    Text("Global Board", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text(
                        if (seededDone != null) "${seededDone.score} PTS today" else "1 try • Same seed",
                        fontFamily = PlusJakartaSans, fontSize = 10.5.sp, color = colors.textSub,
                    )
                }
            }
            SurfaceCard(
                modifier = Modifier.weight(1f).clickable { onOpenComboGauntlet() },
                cornerRadius = 18.dp,
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ENDLESS 3-MIN", fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                    Text("Combo Gauntlet", fontFamily = PlusJakartaSans, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text(
                        if (gauntletUnlocked) "Best: ${state.gauntletBest} PTS" else "Clear 3 stages",
                        fontFamily = PlusJakartaSans, fontSize = 10.5.sp, color = colors.textSub,
                    )
                }
            }
        }

        // 5. 7-Day Check-In Ladder
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("7-Day Check-In Ladder", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("Day $nextDay/7", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    EngagementEngine.CHECK_IN_REWARDS.forEach { rew ->
                        val claimed = rew.day < nextDay || (rew.day == nextDay && !canClaimCheckIn)
                        val isTodaySlot = rew.day == nextDay && canClaimCheckIn
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (claimed) colors.emeraldSoft else if (isTodaySlot) colors.accentSoft else colors.bgSubtle)
                                .border(1.dp, if (isTodaySlot) colors.accent else Color.Transparent, RoundedCornerShape(10.dp))
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("D${rew.day}", fontFamily = JetBrainsMono, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = if (claimed) colors.emerald else if (isTodaySlot) colors.accent else colors.textMut)
                            Text(if (rew.freezes > 0) "❄+${rew.coins}" else "+${rew.coins}", fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.textMain, maxLines = 1)
                        }
                    }
                }
                if (canClaimCheckIn) {
                    val r = EngagementEngine.CHECK_IN_REWARDS.first { it.day == nextDay }
                    TactileButton(onClick = onClaimCheckIn, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(40.dp)) {
                        Text("Claim Day ${r.day}: ${r.label}", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }

        // 6. Streak Freeze Rescue Card (shown if streak > 0 and no drill yet today)
        if (state.streak > 0 && !todayCompleted) {
            SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Protect your ${state.streak}-day streak", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber)
                        Text("❄ ${state.streakFreezes}/${EngagementEngine.MAX_FREEZES}", fontFamily = JetBrainsMono, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    }
                    Text("Complete 1 drill today or hold a Streak Freeze backup.", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, color = colors.textSub)
                    if (state.streakFreezes < EngagementEngine.MAX_FREEZES) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactileButton(onClick = onBuyFreeze, modifier = Modifier.weight(1f).height(38.dp)) {
                                Text("Buy (${EngagementEngine.FREEZE_COST}c)", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                            }
                            TactileButton(onClick = onWatchFreezeAd, isPrimaryCta = true, modifier = Modifier.weight(1f).height(38.dp)) {
                                Text("Free via Ad", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                    }
                }
            }
        }

        // 7. Streak Medals
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Streak Medals", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("${state.streak}d streak", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EngagementEngine.STREAK_MEDALS.forEach { medal ->
                        val earned = state.engage.medalsEarned.containsKey(medal.days.toString()) || state.streak >= medal.days
                        val c1 = parseHexColor(medal.colorHex1, colors.accent)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (earned) c1.copy(alpha = 0.14f) else colors.bgSubtle)
                                .border(1.dp, if (earned) c1.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(10.dp))
                                .padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${medal.days}d", fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = if (earned) c1 else colors.textMut)
                            Text(medal.name, fontFamily = PlusJakartaSans, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (earned) colors.textMain else colors.textMut, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 8. Skill Tree (Lv 1–5)
        SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Skill Tree (Lv 1–5)", fontFamily = PlusJakartaSans, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("Shop →", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent, modifier = Modifier.clickable { onOpenShop() })
                }
                skillStatuses.forEach { sk ->
                    val col = parseHexColor(sk.spec.colorHex, colors.accent)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sk.spec.name} · Lv ${sk.level} (${sk.title})", fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                            Text("${sk.xp} XP · +${sk.perkPct}%", fontFamily = JetBrainsMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = col)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(colors.bgSubtle)) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(sk.pctToNext).clip(RoundedCornerShape(999.dp)).background(col))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HubScreen(
    section: DrillSection,
    state: FocusLabState,
    onOpenDrill: (DrillDefinition, Int) -> Unit,
    onRequestUnlock: (DrillDefinition, Int) -> Unit,
) {
    val colors = FL.colors
    val drills = remember(section) { DrillCatalog.sectionDrills(section) }
    val shine by rememberInfiniteTransition(label = "plateShine").animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "shineOffset",
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "${section.displayName} (${drills.size} drills)",
            fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
        )
        drills.forEach { drill ->
            val frontier = DrillCatalog.getGameFrontierStage(drill, state)
            val unlocked = frontier >= 1
            val diff = DrillCatalog.getGameDifficulty(drill)
            val rule = DrillCatalog.getGameUnlockRule(drill, state)
            val adapt = AdaptiveDifficultyEngine.computeMod(drill.id, state)
            val bestScore = state.stageBestScore.entries
                .filter { it.key.startsWith("${drill.id}_") }
                .maxOfOrNull { it.value }
            val diffColor = when (diff.tier) {
                DifficultyTier.EASY -> colors.emerald
                DifficultyTier.MEDIUM -> colors.amber
                DifficultyTier.HARD -> colors.accent
                DifficultyTier.EXTREME -> colors.purple
            }
            val isBossNext = unlocked && frontier % 5 == 0

            SurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (unlocked) onOpenDrill(drill, frontier)
                        else onRequestUnlock(drill, rule.coinCost)
                    },
                cornerRadius = 18.dp,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            // Difficulty plate with subtle gloss shimmer
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colorStops = arrayOf(
                                                (shine - 0.18f).coerceIn(0f, 1f) to diffColor.copy(alpha = 0.12f),
                                                shine.coerceIn(0f, 1f) to diffColor.copy(alpha = 0.28f),
                                                (shine + 0.18f).coerceIn(0f, 1f) to diffColor.copy(alpha = 0.12f),
                                            )
                                        )
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    "${diff.tier.symbol} ${diff.tier.label}",
                                    fontFamily = PlusJakartaSans, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = diffColor,
                                )
                            }
                            if (adapt.runsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.bgSubtle)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(adapt.shortBadge, fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = colors.textSub)
                                }
                            }
                            if (isBossNext) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.accentSoft)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text("BOSS STG $frontier", fontFamily = JetBrainsMono, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                                }
                            }
                        }
                        Text(
                            if (unlocked) "Stg $frontier" else "🔒",
                            fontFamily = JetBrainsMono, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) colors.accent else colors.textMut,
                        )
                    }
                    Text(
                        "${drill.num}. ${drill.title}",
                        fontFamily = PlusJakartaSans, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain,
                    )
                    Text(
                        if (unlocked) drill.desc else "🔒 ${rule.text}",
                        fontFamily = PlusJakartaSans, fontSize = 11.5.sp,
                        color = if (unlocked) colors.textSub else colors.amber,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (bestScore != null) "Best: $bestScore pts" else if (unlocked) "Ready to play" else if (rule.coinCost > 0) "Unlock: ${rule.coinCost}c" else "Locked",
                            fontFamily = JetBrainsMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.textMut,
                        )
                        Text(
                            if (unlocked) "Play →" else if (rule.coinCost > 0) "Unlock →" else "Locked",
                            fontFamily = PlusJakartaSans, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (unlocked) colors.accent else colors.textSub,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
