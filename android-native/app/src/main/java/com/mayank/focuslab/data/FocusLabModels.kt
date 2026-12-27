package com.mayank.focuslab.data

import com.mayank.focuslab.theme.ButtonGradientConfig
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun todayIsoDate(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

@Serializable
data class SectionSkillEma(
    val acc: Double = 72.0,
    val speed: Double = 0.65,
    val streak: Int = 0,
)

@Serializable
data class WarmupState(
    val date: String = todayIsoDate(),
    val drills: List<String> = listOf("conc_1", "refl_1", "memo_1", "iq_1", "refl_3", "conc_3"),
    val completed: List<Boolean> = listOf(false, false, false, false, false, false),
    val rewardClaimed: Boolean = false,
)

@Serializable
data class StageAiTwist(
    val id: String,
    val name: String,
    val desc: String,
    val reason: String = "",
)

@Serializable
data class SessionRecord(
    val gameId: String,
    val section: String,
    val stage: Int,
    val subLevel: Int = 1,
    val scorePts: Int,
    val accuracyPct: Int,
    val passed: Boolean,
    val flawless: Boolean = false,
    val durationSec: Double = 0.0,
    val medianRtMs: Double? = null,
    val cvPct: Double? = null,
    val iesMs: Double? = null,
    val coinsEarned: Int = 0,
    val ts: Long = System.currentTimeMillis(),
    val date: String = todayIsoDate(),
)

@Serializable
data class ProfileInfo(
    val name: String = "",
    val age: Int? = null,
    val gender: String = "",
)

@Serializable
data class DailyBrainPart(
    val key: String,
    val score: Int,
    val detail: String,
)

@Serializable
data class DailyBrainExamRecord(
    val date: String,
    val brainAge: Double,
    val deltaYears: Double,
    val score: Int,
    val ca: Int? = null,
    val conf: Int = 94,
    val parts: List<DailyBrainPart> = emptyList(),
)

@Serializable
data class DailySeededRecord(
    val score: Int,
    val hits: Int,
    val sec: Double,
)

@Serializable
data class FlxState(
    val brain: Double? = null,
    val brainHistory: List<DailyBrainExamRecord> = emptyList(),
    val cdSent: String = "",
    val cdDate: String = "",
    val cdScore: Int = 0,
    val badgesUnlocked: Map<String, Long> = emptyMap(),
)

@Serializable
data class Fx2State(
    val mu: Map<String, Int> = emptyMap(),
)

@Serializable
data class EngageState(
    val checkInDay: Int = 0,
    val checkInLastDate: String = "",
    val checkInStreak: Int = 0,
    val medalsEarned: Map<String, Long> = emptyMap(),
    val skillXp: Map<String, Int> = mapOf(
        "concentration" to 0,
        "reflex" to 0,
        "memory" to 0,
        "iq" to 0,
    ),
    val freezeUsedDates: List<String> = emptyList(),
)

@Serializable
data class V15PowerState(
    val soundTheme: String = "soft",
    val hapticTheme: String = "soft",
    val lastMsgIdx: Map<String, Int> = emptyMap(),
    val playHourCounts: Map<Int, Int> = emptyMap(),
    val tourDone: Boolean = false,
)

@Serializable
data class CosmeticsState(
    val ownedParticles: List<String> = listOf("dot"),
    val activeParticle: String = "dot",
    val ownedFrames: List<String> = listOf("none"),
    val activeFrame: String = "none",
    val ownedSkins: List<String> = listOf("default"),
    val activeSkin: String = "default",
)

@Serializable
data class FocusLabState(
    val onboarded: Boolean = false,
    val priority: String = "concentration",
    val dailyGoal: Int = 3,
    val theme: String = "crimson",
    val btnGradient: ButtonGradientConfig? = null,
    val coins: Int = 180,
    val coinCarry: Double = 0.0,
    val coinsTodayDate: String = todayIsoDate(),
    val coinsTodayTotal: Double = 0.0,
    val coinsTodayByGame: Map<String, Double> = emptyMap(),
    val distractionShield: Boolean = false,
    val bossCrests: Int = 0,
    val gauntletUnlocked: Boolean = false,
    val gauntletBest: Int = 0,
    val dailySeeded: Map<String, DailySeededRecord> = emptyMap(),
    val soundPack: String = "glass",
    val haptics: Boolean = true,
    val profile: ProfileInfo = ProfileInfo(),
    val cloudUsername: String? = null,
    val stageBestScore: Map<String, Int> = emptyMap(),
    val stagePassed: Map<String, Boolean> = emptyMap(),
    val stageBestTimeSec: Map<String, Double> = emptyMap(),
    val stageHeat: Map<String, Double> = emptyMap(),
    val stageAiTwists: Map<String, StageAiTwist> = emptyMap(),
    val sectionSkillEMA: Map<String, SectionSkillEma> = mapOf(
        "concentration" to SectionSkillEma(),
        "reflex" to SectionSkillEma(),
        "memory" to SectionSkillEma(),
        "iq" to SectionSkillEma(),
    ),
    val maxStageUnlocked: Map<String, Int> = defaultMaxStageUnlocked(),
    val todayDate: String = todayIsoDate(),
    val todayCount: Int = 0,
    val streak: Int = 0,
    val lastStreakDate: String? = null,
    val streakFreezes: Int = 0,
    val warmupState: WarmupState = WarmupState(),
    val baselineSnapshot: Map<String, Double>? = null,
    val sessionHistory: List<SessionRecord> = emptyList(),
    val totalCompleted: Int = 0,
    val giftsUsed: Map<String, Long> = emptyMap(),
    val flx: FlxState = FlxState(),
    val fx2: Fx2State = Fx2State(),
    val engage: EngageState = EngageState(),
    val v15: V15PowerState = V15PowerState(),
    val cosmetics: CosmeticsState = CosmeticsState(),
)

/**
 * Exact initial maxStageUnlocked map for all 46 drills matching final script load order.
 */
fun defaultMaxStageUnlocked(): Map<String, Int> = mapOf(
    // Concentration (12)
    "conc_1" to 1, "conc_2" to 0, "conc_3" to 0, "conc_4" to 0, "conc_5" to 0, "conc_6" to 0,
    "conc_7" to 0, "conc_8" to 0, "conc_9" to 0, "conc_10" to 0, "conc_11" to 0, "conc_12" to 0,
    // Reflex (10)
    "refl_1" to 1, "refl_2" to 0, "refl_3" to 0, "refl_4" to 0, "refl_5" to 0,
    "refl_6" to 0, "refl_7" to 0, "refl_8" to 0, "refl_9" to 0, "refl_10" to 1,
    // Memory (13)
    "memo_1" to 1, "memo_2" to 0, "memo_3" to 0, "memo_4" to 0, "memo_5" to 0,
    "memo_6" to 0, "memo_7" to 0, "memo_8" to 0, "memo_9" to 0, "memo_10" to 0,
    "memo_11" to 0, "memo_12" to 1, "memo_13" to 1,
    // IQ (11)
    "iq_1" to 1, "iq_2" to 0, "iq_3" to 0, "iq_4" to 0, "iq_5" to 0, "iq_6" to 0,
    "iq_7" to 0, "iq_8" to 0, "iq_9" to 0, "iq_10" to 1, "iq_11" to 1,
)

enum class AppTab(val route: String, val labelKey: String) {
    Concentration("concentration", "Concentration"),
    Reflex("reflex", "Reflex"),
    Today("today", "Today"),
    Memory("memory", "Memory"),
    Iq("iq", "IQ"),
    Insights("insights", "Insights"),
    Settings("settings", "Settings"),
}
