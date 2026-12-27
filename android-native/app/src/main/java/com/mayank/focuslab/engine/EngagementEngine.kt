package com.mayank.focuslab.engine

import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.todayIsoDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CheckInReward(
    val day: Int,
    val coins: Int,
    val freezes: Int,
    val label: String,
    val title: String,
)

data class StreakMedal(
    val days: Int,
    val name: String,
    val coinReward: Int,
    val colorHex1: String,
    val colorHex2: String,
)

data class SkillTreeSpec(
    val key: String,
    val section: DrillSection,
    val name: String,
    val colorHex: String,
)

data class SkillTreeStatus(
    val spec: SkillTreeSpec,
    val xp: Int,
    val level: Int,
    val title: String,
    val perkPct: Int,
    val pctToNext: Float,
)

data class ShopItem(
    val id: String,
    val category: String, // "particles", "frames", "skins"
    val name: String,
    val desc: String,
    val cost: Int,
)

data class CoachRecommendation(
    val drill: DrillDefinition,
    val reason: String,
    val weakestSection: DrillSection,
    val dailyGreeting: String,
)

/**
 * Exact 1:1 ports of:
 * - 7-Day Daily Check-In Ladder (with Day 4 & Day 7 Streak Freezes)
 * - Streak Medals (Spark 3d, Blaze 7d, Torch 14d, Inferno 30d, Phoenix 60d, Legend 100d)
 * - Streak Freeze Rescue (120 coins, max 2)
 * - Skill Tree (XP levels 1-5, thresholds [0, 60, 160, 320, 560], perks [0, 4, 8, 12, 18])
 * - Shop Cosmetics (particles, frames, skins)
 * - Coach Aria Executive Recommendation & Workout Picker
 */
object EngagementEngine {

    const val FREEZE_COST = 120
    const val MAX_FREEZES = 2

    val CHECK_IN_REWARDS: List<CheckInReward> = listOf(
        CheckInReward(1, 15, 0, "+15 Coins", "Warm Start"),
        CheckInReward(2, 20, 0, "+20 Coins", "Momentum"),
        CheckInReward(3, 25, 0, "+25 Coins", "3-Day Spark"),
        CheckInReward(4, 15, 1, "+15 & Freeze", "Streak Shield"),
        CheckInReward(5, 35, 0, "+35 Coins", "Focus Flow"),
        CheckInReward(6, 45, 0, "+45 Coins", "Deep Discipline"),
        CheckInReward(7, 75, 1, "+75 & Freeze", "7-Day Grand Chest"),
    )

    val STREAK_MEDALS: List<StreakMedal> = listOf(
        StreakMedal(3, "Spark", 30, "#B45309", "#F59E0B"),
        StreakMedal(7, "Blaze", 60, "#475569", "#94A3B8"),
        StreakMedal(14, "Torch", 100, "#B45309", "#FBBF24"),
        StreakMedal(30, "Inferno", 200, "#B91C1C", "#F87171"),
        StreakMedal(60, "Phoenix", 350, "#6D28D9", "#A78BFA"),
        StreakMedal(100, "Legend", 600, "#0E7490", "#22D3EE"),
    )

    val SKILL_SPECS: List<SkillTreeSpec> = listOf(
        SkillTreeSpec("concentration", DrillSection.CONCENTRATION, "Focus", "#6366F1"),
        SkillTreeSpec("reflex", DrillSection.REFLEX, "Reflex", "#F59E0B"),
        SkillTreeSpec("memory", DrillSection.MEMORY, "Memory", "#10B981"),
        SkillTreeSpec("iq", DrillSection.IQ, "IQ", "#EC4899"),
    )

    private val LEVEL_THRESHOLDS = listOf(0, 60, 160, 320, 560)
    private val PERK_PCT = listOf(0, 4, 8, 12, 18)
    private val LEVEL_TITLES = listOf("Novice", "Adept", "Expert", "Master", "Grandmaster")

    val SHOP_ITEMS: List<ShopItem> = listOf(
        // Tap Particle Effects
        ShopItem("dot", "particles", "Minimal Dot", "Clean subtle tap ripple", 0),
        ShopItem("sparks", "particles", "Crimson Sparks", "Hot ember burst on every hit", 90),
        ShopItem("ripple", "particles", "Liquid Ripple", "Smooth expanding glass ring", 110),
        ShopItem("shatter", "particles", "Neon Shatter", "Crisp prism shard explosion", 150),
        // Avatar Frames
        ShopItem("none", "frames", "Default", "Clean minimal ring", 0),
        ShopItem("metallic", "frames", "Metallic Slate", "Brushed silver prestige bezel", 100),
        ShopItem("frosted", "frames", "Frosted Ice", "Glowing sapphire glass aura", 140),
        ShopItem("crimson", "frames", "Crimson Pulse", "Breathing red master frame", 200),
        // Arena Board Skins
        ShopItem("default", "skins", "Theme Match", "Follows active app theme", 0),
        ShopItem("carbon", "skins", "Carbon Grid", "Dark matte micro-dot matrix", 160),
        ShopItem("liquid", "skins", "Liquid Glass", "Deep indigo-violet glassmorphism", 210),
        ShopItem("paper", "skins", "Warm Paper", "Calm editorial cream studio", 130),
        ShopItem("neon", "skins", "Neon Cyan", "High-contrast cyber grid", 240),
    )

    fun canClaimCheckInToday(state: FocusLabState): Boolean =
        state.engage.checkInLastDate != todayIsoDate()

    fun nextCheckInDay(state: FocusLabState): Int {
        val today = LocalDate.now()
        val last = runCatching { LocalDate.parse(state.engage.checkInLastDate) }.getOrNull()
        val isConsecutive = last != null && last == today.minusDays(1)
        return when {
            last == today -> state.engage.checkInDay.coerceIn(1, 7)
            isConsecutive -> if (state.engage.checkInDay >= 7) 1 else state.engage.checkInDay + 1
            else -> 1
        }
    }

    fun claimDailyCheckIn(state: FocusLabState): Pair<FocusLabState, CheckInReward?> {
        if (!canClaimCheckInToday(state)) return state to null
        val day = nextCheckInDay(state)
        val reward = CHECK_IN_REWARDS.firstOrNull { it.day == day } ?: return state to null
        val nextFreezes = (state.streakFreezes + reward.freezes).coerceAtMost(MAX_FREEZES)
        val updated = state.copy(
            coins = state.coins + reward.coins,
            streakFreezes = nextFreezes,
            engage = state.engage.copy(
                checkInDay = day,
                checkInLastDate = todayIsoDate(),
                checkInStreak = state.engage.checkInStreak + 1,
            ),
        )
        return updated to reward
    }

    fun buyStreakFreeze(state: FocusLabState): Pair<FocusLabState, Boolean> {
        if (state.streakFreezes >= MAX_FREEZES || state.coins < FREEZE_COST) return state to false
        return state.copy(
            coins = state.coins - FREEZE_COST,
            streakFreezes = state.streakFreezes + 1,
        ) to true
    }

    fun claimNewStreakMedals(state: FocusLabState): Pair<FocusLabState, List<StreakMedal>> {
        val newlyEarned = STREAK_MEDALS.filter {
            state.streak >= it.days && !state.engage.medalsEarned.containsKey(it.days.toString())
        }
        if (newlyEarned.isEmpty()) return state to emptyList()
        val medalsMap = state.engage.medalsEarned.toMutableMap()
        var bonusCoins = 0
        val now = System.currentTimeMillis()
        newlyEarned.forEach {
            medalsMap[it.days.toString()] = now
            bonusCoins += it.coinReward
        }
        return state.copy(
            coins = state.coins + bonusCoins,
            engage = state.engage.copy(medalsEarned = medalsMap),
        ) to newlyEarned
    }

    fun computeSkillTree(state: FocusLabState): List<SkillTreeStatus> =
        SKILL_SPECS.map { spec ->
            val xp = state.engage.skillXp[spec.key] ?: 0
            var levelIdx = 0
            for (i in 1 until LEVEL_THRESHOLDS.size) {
                if (xp >= LEVEL_THRESHOLDS[i]) levelIdx = i
            }
            val curFloor = LEVEL_THRESHOLDS[levelIdx]
            val nextCeil = LEVEL_THRESHOLDS.getOrNull(levelIdx + 1)
            val pct = if (nextCeil == null) 1f
            else ((xp - curFloor).toFloat() / (nextCeil - curFloor).coerceAtLeast(1)).coerceIn(0f, 1f)
            SkillTreeStatus(
                spec = spec,
                xp = xp,
                level = levelIdx + 1,
                title = LEVEL_TITLES[levelIdx],
                perkPct = PERK_PCT[levelIdx],
                pctToNext = pct,
            )
        }

    fun buyOrEquipCosmetic(state: FocusLabState, item: ShopItem): FocusLabState {
        val c = state.cosmetics
        return when (item.category) {
            "particles" -> {
                if (item.id in c.ownedParticles) state.copy(cosmetics = c.copy(activeParticle = item.id))
                else if (state.coins >= item.cost) state.copy(
                    coins = state.coins - item.cost,
                    cosmetics = c.copy(ownedParticles = c.ownedParticles + item.id, activeParticle = item.id),
                ) else state
            }
            "frames" -> {
                if (item.id in c.ownedFrames) state.copy(cosmetics = c.copy(activeFrame = item.id))
                else if (state.coins >= item.cost) state.copy(
                    coins = state.coins - item.cost,
                    cosmetics = c.copy(ownedFrames = c.ownedFrames + item.id, activeFrame = item.id),
                ) else state
            }
            "skins" -> {
                if (item.id in c.ownedSkins) state.copy(cosmetics = c.copy(activeSkin = item.id))
                else if (state.coins >= item.cost) state.copy(
                    coins = state.coins - item.cost,
                    cosmetics = c.copy(ownedSkins = c.ownedSkins + item.id, activeSkin = item.id),
                ) else state
            }
            else -> state
        }
    }

    fun recommendWorkout(state: FocusLabState, mode: String): List<String> {
        val weakest = findWeakestSection(state)
        return when (mode) {
            "2min" -> listOf("conc_1", "refl_2", "memo_12")
            "weakest" -> DrillCatalog.sectionDrills(weakest).take(3).map { it.id }
            else -> listOf("conc_1", "refl_10", "memo_12", "memo_13", "iq_10", "iq_11")
        }
    }

    fun findWeakestSection(state: FocusLabState): DrillSection {
        val scores = DrillSection.entries.associateWith { sec ->
            state.sectionSkillEMA[sec.id]?.acc ?: 72.0
        }
        return scores.minByOrNull { it.value }?.key ?: DrillSection.CONCENTRATION
    }

    fun coachAriaRecommendation(state: FocusLabState): CoachRecommendation {
        val weakest = findWeakestSection(state)
        val candidates = DrillCatalog.sectionDrills(weakest).filter {
            DrillCatalog.getGameFrontierStage(it, state) >= 1
        }
        val drill = candidates.firstOrNull() ?: DrillCatalog.ALL_DRILLS.first()
        val hour = java.time.LocalTime.now().hour
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        val reason = "${weakest.displayName} is your highest-leverage pillar today — 1 focused run raises your live Balance & Brain Age."
        return CoachRecommendation(
            drill = drill,
            reason = reason,
            weakestSection = weakest,
            dailyGreeting = greeting,
        )
    }

    /** Deterministic daily seed via Mulberry32 PRNG matching Daily Seeded Challenge. */
    fun dailySeedDrillId(dateStr: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)): String {
        var h = 2166136261L.toInt()
        for (ch in dateStr) {
            h = h xor ch.code
            h *= 16777619
        }
        val idx = ((h ushr 0) % DrillCatalog.ALL_DRILLS.size.toLong()).toInt()
        return DrillCatalog.ALL_DRILLS[idx].id
    }
}
