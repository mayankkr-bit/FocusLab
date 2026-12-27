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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.engine.DrillDefinition
import com.mayank.focuslab.engine.EngagementEngine
import com.mayank.focuslab.engine.ShopItem
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import kotlinx.coroutines.delay

data class LeaderboardEntry(
    val uid: String,
    val name: String,
    val score: Int,
    val streak: Int = 0,
    val rankName: String = "Novice",
)

private data class BadgeSpec(
    val id: String,
    val title: String,
    val tier: String, // bronze, silver, gold
    val rule: String,
    val check: (FocusLabState) -> Boolean,
)

private val BADGE_SPECS = listOf(
    BadgeSpec("first_run", "First Spark", "bronze", "Complete 1 drill") { it.totalCompleted >= 1 },
    BadgeSpec("streak_3", "3-Day Spark", "bronze", "Reach a 3-day streak") { it.streak >= 3 },
    BadgeSpec("streak_7", "7-Day Blaze", "silver", "Reach a 7-day streak") { it.streak >= 7 },
    BadgeSpec("streak_30", "30-Day Inferno", "gold", "Reach a 30-day streak") { it.streak >= 30 },
    BadgeSpec("clears_5", "Pathfinder", "bronze", "Clear 5 stages") { it.stagePassed.values.count { v -> v } >= 5 },
    BadgeSpec("clears_15", "Strategist", "silver", "Clear 15 stages") { it.stagePassed.values.count { v -> v } >= 15 },
    BadgeSpec("clears_30", "Grand Tactician", "gold", "Clear 30 stages") { it.stagePassed.values.count { v -> v } >= 30 },
    BadgeSpec("boss_1", "Boss Slayer", "silver", "Earn 1 boss crest") { it.bossCrests >= 1 },
    BadgeSpec("boss_5", "Crown Keeper", "gold", "Earn 5 boss crests") { it.bossCrests >= 5 },
    BadgeSpec("flawless", "Zero Error", "silver", "Complete a flawless run") { it.sessionHistory.any { r -> r.flawless } },
    BadgeSpec("brain_exam", "Age Audited", "silver", "Take the Brain Age Exam") { it.flx.brain != null || it.flx.brainHistory.isNotEmpty() },
    BadgeSpec("peak_flow", "Peak Flow", "gold", "Score 900+ on any drill") { it.sessionHistory.any { r -> r.scorePts >= 900 } },
)

@Composable
fun BadgesModal(state: FocusLabState, onDismiss: () -> Unit) {
    val colors = FL.colors
    val shine by rememberInfiniteTransition(label = "badgeShine").animateFloat(
        initialValue = -0.3f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "gloss",
    )
    val earnedCount = BADGE_SPECS.count { it.check(state) || state.flx.badgesUnlocked.containsKey(it.id) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable { onDismiss() }.padding(16.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 390.dp).clickable(enabled = false) { }, cornerRadius = 24.dp) {
            Column(Modifier.fillMaxWidth().heightIn(max = 580.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Badges", fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        Text("$earnedCount / ${BADGE_SPECS.size} unlocked", fontFamily = JetBrainsMono, fontSize = 11.sp, color = colors.accent)
                    }
                    Text("Close", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.clickable { onDismiss() })
                }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BADGE_SPECS.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { badge ->
                                val unlocked = badge.check(state) || state.flx.badgesUnlocked.containsKey(badge.id)
                                val tierColor = when (badge.tier) {
                                    "gold" -> Color(0xFFF59E0B)
                                    "silver" -> Color(0xFF94A3B8)
                                    else -> Color(0xFFB45309)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (unlocked) Brush.linearGradient(
                                                colorStops = arrayOf(
                                                    (shine - 0.16f).coerceIn(0f, 1f) to tierColor.copy(alpha = 0.14f),
                                                    shine.coerceIn(0f, 1f) to tierColor.copy(alpha = 0.30f),
                                                    (shine + 0.16f).coerceIn(0f, 1f) to tierColor.copy(alpha = 0.14f),
                                                )
                                            ) else Brush.linearGradient(listOf(colors.bgSubtle, colors.bgSubtle))
                                        )
                                        .border(if (unlocked) 1.5.dp else 1.dp, if (unlocked) tierColor else colors.borderSoft, RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(badge.tier.uppercase(), fontFamily = JetBrainsMono, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, color = if (unlocked) tierColor else colors.textMut)
                                    Text(badge.title, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (unlocked) colors.textMain else colors.textMut)
                                    Text(badge.rule, fontFamily = PlusJakartaSans, fontSize = 10.sp, color = colors.textSub)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardModal(
    globalEntries: List<LeaderboardEntry>,
    dailyEntries: List<LeaderboardEntry>,
    loading: Boolean,
    errorText: String?,
    myUid: String,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FL.colors
    var tab by remember { mutableIntStateOf(0) } // 0=Global, 1=Daily
    val activeList = if (tab == 0) globalEntries else dailyEntries

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable { onDismiss() }.padding(16.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 390.dp).clickable(enabled = false) { }, cornerRadius = 24.dp) {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Leaderboard", fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Refresh", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.accent, modifier = Modifier.clickable { onRefresh() })
                        Text("Close", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.clickable { onDismiss() })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Global", "Today").forEachIndexed { i, lbl ->
                        val active = tab == i
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent else colors.bgSubtle)
                                .clickable { tab = i }.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(lbl, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (active) Color.White else colors.textSub) }
                    }
                }
                when {
                    loading -> Text("Loading live rankings...", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, color = colors.textSub, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                    errorText != null -> Text(errorText, fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.accent, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp))
                    activeList.isEmpty() -> Text("No scores posted yet. Sign in and finish a drill to appear here!", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp))
                    else -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeList.forEachIndexed { idx, entry ->
                            val isMe = entry.uid == myUid && myUid.isNotEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(if (isMe) colors.accentSoft else colors.bgSubtle)
                                    .border(1.dp, if (isMe) colors.accent else Color.Transparent, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("#${idx + 1}", fontFamily = JetBrainsMono, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (idx < 3) colors.amber else colors.textSub)
                                    Column {
                                        Text(entry.name.ifBlank { "Player" }, fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                                        Text("${entry.rankName} • ${entry.streak}d streak", fontFamily = PlusJakartaSans, fontSize = 10.sp, color = colors.textSub)
                                    }
                                }
                                Text("${entry.score}", fontFamily = JetBrainsMono, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopModal(
    state: FocusLabState,
    onBuyOrEquip: (ShopItem) -> Unit,
    onBuyFreeze: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FL.colors
    val c = state.cosmetics
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable { onDismiss() }.padding(16.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 390.dp).clickable(enabled = false) { }, cornerRadius = 24.dp) {
            Column(Modifier.fillMaxWidth().heightIn(max = 600.dp).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Cosmetics Shop", fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                        Text("Balance: ${state.coins} Focus Coins", fontFamily = JetBrainsMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = colors.amber)
                    }
                    Text("Close", fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.clickable { onDismiss() })
                }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Streak Freeze slot
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.bgSubtle).padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Streak Freeze (${state.streakFreezes}/${EngagementEngine.MAX_FREEZES})", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                            Text("Auto-protects your streak if you miss a day", fontFamily = PlusJakartaSans, fontSize = 10.5.sp, color = colors.textSub)
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (state.streakFreezes < EngagementEngine.MAX_FREEZES && state.coins >= EngagementEngine.FREEZE_COST) colors.accent else colors.borderSoft)
                                .clickable(enabled = state.streakFreezes < EngagementEngine.MAX_FREEZES && state.coins >= EngagementEngine.FREEZE_COST) { onBuyFreeze() }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) { Text(if (state.streakFreezes >= EngagementEngine.MAX_FREEZES) "MAX" else "${EngagementEngine.FREEZE_COST}c", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) }
                    }

                    listOf("particles" to "Tap Particles", "frames" to "Avatar Frames", "skins" to "Arena Board Skins").forEach { (cat, heading) ->
                        Text(heading, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                        EngagementEngine.SHOP_ITEMS.filter { it.category == cat }.forEach { item ->
                            val owned = when (cat) {
                                "particles" -> item.id in c.ownedParticles
                                "frames" -> item.id in c.ownedFrames
                                else -> item.id in c.ownedSkins
                            }
                            val equipped = when (cat) {
                                "particles" -> item.id == c.activeParticle
                                "frames" -> item.id == c.activeFrame
                                else -> item.id == c.activeSkin
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                                    .background(if (equipped) colors.emeraldSoft else colors.bgSubtle)
                                    .border(1.dp, if (equipped) colors.emerald else Color.Transparent, RoundedCornerShape(13.dp))
                                    .padding(11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                                    Text(item.desc, fontFamily = PlusJakartaSans, fontSize = 10.5.sp, color = colors.textSub)
                                }
                                Box(
                                    Modifier.clip(RoundedCornerShape(9.dp))
                                        .background(if (equipped) colors.emerald else if (owned) colors.textMain else colors.accent)
                                        .clickable(enabled = !equipped && (owned || state.coins >= item.cost)) { onBuyOrEquip(item) }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Text(if (equipped) "Active" else if (owned) "Equip" else "${item.cost}c", fontFamily = JetBrainsMono, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RestTimerModal(onDismiss: () -> Unit) {
    val colors = FL.colors
    var remSec by remember { mutableIntStateOf(60) }
    LaunchedEffect(Unit) {
        while (remSec > 0) {
            delay(1000)
            remSec--
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).padding(24.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 320.dp), cornerRadius = 24.dp) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Eye Rest Timer", fontFamily = PlusJakartaSans, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text("Look at something 20 feet away and blink slowly.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, textAlign = TextAlign.Center)
                Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(colors.bgSubtle, 0f, 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(colors.emerald, -90f, (remSec / 60f) * 360f, false, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text("${remSec}s", fontFamily = JetBrainsMono, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                }
                TactileButton(onClick = onDismiss, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    Text(if (remSec == 0) "Refreshed — Done" else "End Rest Early", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

@Composable
fun UnlockDrillModal(
    drill: DrillDefinition,
    coinCost: Int,
    currentCoins: Int,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FL.colors
    val canAfford = coinCost > 0 && currentCoins >= coinCost
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable { onDismiss() }.padding(20.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 340.dp).clickable(enabled = false) { }, cornerRadius = 22.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Locked Drill", fontFamily = PlusJakartaSans, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.amber)
                Text(drill.title, fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(
                    if (coinCost > 0) "Unlock permanently for $coinCost Focus Coins (Balance: $currentCoins)."
                    else "Complete the mastery requirement shown on the drill card to unlock.",
                    fontFamily = PlusJakartaSans, fontSize = 12.5.sp, color = colors.textSub,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(42.dp)) {
                        Text("Close", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textMain, modifier = Modifier.align(Alignment.Center))
                    }
                    if (coinCost > 0) {
                        TactileButton(
                            onClick = { if (canAfford) onConfirmUnlock() },
                            isPrimaryCta = canAfford,
                            modifier = Modifier.weight(1.2f).height(42.dp),
                        ) {
                            Text(if (canAfford) "Unlock ($coinCost c)" else "Need $coinCost c", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = if (canAfford) Color.White else colors.textMut, modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyModal(onDismiss: () -> Unit) {
    val colors = FL.colors
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)).clickable { onDismiss() }.padding(18.dp), contentAlignment = Alignment.Center) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 380.dp).clickable(enabled = false) { }, cornerRadius = 22.dp) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Privacy Policy", fontFamily = PlusJakartaSans, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text("FocusLab stores your training progress, streaks, and preferences locally on your device. If you sign in with Google, progress syncs securely to your private Firebase Firestore document and optional Leaderboard entry.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, lineHeight = 18.sp)
                Text("You may delete your account and wipe all cloud + local records at any time from Settings → Account & Privacy.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, lineHeight = 18.sp)
                Text("Non-intrusive ads powered by Google AdMob help keep FocusLab free. No drills are locked behind paid subscriptions.", fontFamily = PlusJakartaSans, fontSize = 12.sp, color = colors.textSub, lineHeight = 18.sp)
                TactileButton(onClick = onDismiss, isPrimaryCta = true, modifier = Modifier.fillMaxWidth().height(42.dp)) {
                    Text("Got It", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

private val TOUR_STEPS = listOf(
    "Today Hub" to "Start with your Daily Brain Age Exam, Coach Aria recommendation, and 7-day check-in ladder.",
    "Memory & 4 Pillars" to "Train 46 unique drills across Concentration, Reflex, Memory, and IQ.",
    "Always-On Adaptive" to "Every drill scales automatically based on your last 3 runs — zero manual tweaking needed.",
    "Badges & Leaderboard" to "Earn bronze, silver, and gold mastery badges and compete globally or daily.",
    "Settings & Privacy" to "Switch among 8 themes, 13 languages, Gradient Studio, single Sound toggle, and Gift Vault.",
)

@Composable
fun OnboardingTourOverlay(onFinish: () -> Unit) {
    val colors = FL.colors
    var step by remember { mutableIntStateOf(0) }
    val (title, body) = TOUR_STEPS[step]
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f)).padding(22.dp), contentAlignment = Alignment.BottomCenter) {
        SurfaceCard(Modifier.fillMaxWidth().widthIn(max = 360.dp), cornerRadius = 22.dp) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QUICK GUIDE · ${step + 1} / ${TOUR_STEPS.size}", fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                Text(title, fontFamily = PlusJakartaSans, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                Text(body, fontFamily = PlusJakartaSans, fontSize = 12.5.sp, color = colors.textSub, lineHeight = 18.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TactileButton(onClick = onFinish, modifier = Modifier.weight(0.8f).height(42.dp)) {
                        Text("Skip", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = colors.textSub, modifier = Modifier.align(Alignment.Center))
                    }
                    TactileButton(
                        onClick = { if (step >= TOUR_STEPS.lastIndex) onFinish() else step++ },
                        isPrimaryCta = true, modifier = Modifier.weight(1.4f).height(42.dp),
                    ) {
                        Text(if (step >= TOUR_STEPS.lastIndex) "Let's Train!" else "Next →", fontFamily = PlusJakartaSans, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

@Composable
fun ToastHost(message: String?, modifier: Modifier = Modifier) {
    if (message.isNullOrBlank()) return
    val colors = FL.colors
    Box(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.textMain)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(message, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.bgCard)
    }
}
