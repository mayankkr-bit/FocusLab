package com.mayank.focuslab.engine

import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.SectionSkillEma
import com.mayank.focuslab.data.SessionRecord
import com.mayank.focuslab.data.todayIsoDate
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Verbatim COIN_RULES from www/index.html L3337-3347.
 */
object CoinRules {
    const val BASE_0 = 4.5
    const val BASE_PER_STAGE = 0.55
    const val BASE_MAX = 11.0
    const val SKILL_EXP = 1.65
    const val HEAT_BONUS = 0.20
    const val FAIL_MIN_SKILL = 0.30
    const val FAIL_MULT = 0.30
    const val FIRST_CLEAR = 1.35
    const val REPLAY = 0.45
    const val REPLAY_PB = 0.70
    const val FLAWLESS = 2.0
    const val NEW_BEST = 2.0
    const val BOSS_FIRST = 10
    const val GAME_DAY_FULL = 20.0
    const val GAME_DAY_MULT = 0.30
    const val DAY_FULL = 65.0
    const val DAY_MULT = 0.25
    const val WARMUP_BONUS = 25
}

data class StagePassGate(
    val minAcc: Double,
    val minPts: Int,
    val isBoss: Boolean,
)

data class QualitativeGrade(
    val tier: String,
    val shortLabel: String,
    val passed: Boolean,
    val gate: StagePassGate,
    val remark: String,
)

data class PsychometricTelemetry(
    val medianRtMs: Double?,
    val iqrMs: Double?,
    val cvPct: Double?,
    val consistencyPct: Double?,
    val iesMs: Double?,
    val retentionPct: Double?,
    val trimmedCount: Int,
)

data class DrillRunMetrics(
    val gameId: String,
    val stage: Int,
    val subLevel: Int = 1,
    val correctActions: Int,
    val wrongActions: Int = 0,
    val missedTargets: Int = 0,
    val speedEfficiency: Double = 0.7,
    val volumeRatio: Double = 1.0,
    val durationSec: Double = 0.0,
    val responseTimesMs: List<Double> = emptyList(),
    val primaryResult: String = "",
    val speedLabel: String = "Speed",
    val bossFailed: Boolean = false,
    val practiceMode: Boolean = false,
    val distractionPenalties: Int = 0,
    val interferenceCostMs: Double? = null,
    val accuracyOverridePct: Double? = null,
    val noTimeAxis: Boolean = false,
    val chanceRate: Double? = null,
)

data class PacingResult(
    val advanced: Boolean,
    val newHeat: Double,
    val note: String,
)

data class GameCompletionOutcome(
    val updatedState: FocusLabState,
    val record: SessionRecord?,
    val grade: QualitativeGrade,
    val scorePts: Int,
    val accuracyPct: Int,
    val isFlawless: Boolean,
    val coinsEarned: Int,
    val coinNotes: List<String>,
    val telemetry: PsychometricTelemetry,
    val newBest: Boolean,
    val bossFirstClear: Boolean,
    val warmupBonusAwarded: Boolean,
    val pacing: PacingResult,
    val practiceMode: Boolean,
)

/**
 * Exact 1:1 port of FocusLab scoring, psychometric telemetry, stage pass gates,
 * pacing heat ramp, coin economy (with fractional coinCarry), and Practice Mode isolation.
 */
object ScoringEngine {

    fun isBossStage(stage: Int): Boolean = stage > 0 && stage % 5 == 0

    fun getStagePassGate(stage: Int): StagePassGate {
        val s = max(1, stage)
        val minAcc = min(82.0, ((60.0 + (s - 1) * 1.5) * 10.0).roundToInt() / 10.0)
        val minPts = min(700, 520 + (s - 1) * 12)
        return StagePassGate(minAcc = minAcc, minPts = minPts, isBoss = isBossStage(s))
    }

    fun getQualitativeGrade(scorePts: Int, accuracyPct: Int, stage: Int = 1, bossFailed: Boolean = false): QualitativeGrade {
        val gate = getStagePassGate(stage)
        val passed = !bossFailed && scorePts >= gate.minPts && accuracyPct >= gate.minAcc
        if (bossFailed) {
            return QualitativeGrade(
                tier = "Boss Failed — Zero-Error Rule",
                shortLabel = "Boss Failed",
                passed = false,
                gate = gate,
                remark = "Sudden-Death Boss rule triggered: any wrong tap or missed target immediately terminates a Boss Stage.",
            )
        }
        return when {
            scorePts >= 850 && passed -> QualitativeGrade(
                tier = "Excellent — Peak Flow",
                shortLabel = "Peak Flow",
                passed = true,
                gate = gate,
                remark = "Elite speed-accuracy balance.",
            )
            scorePts >= 720 && passed -> QualitativeGrade(
                tier = "Strong — Clear Mastery",
                shortLabel = "Mastery",
                passed = true,
                gate = gate,
                remark = "Consistent control under stage pressure.",
            )
            passed -> QualitativeGrade(
                tier = "Passed — Stage Cleared",
                shortLabel = "Passed",
                passed = true,
                gate = gate,
                remark = "Cleared the stage gate. Push speed and steadiness for Peak Flow.",
            )
            else -> QualitativeGrade(
                tier = "Keep Training — Below Gate",
                shortLabel = "Retry",
                passed = false,
                gate = gate,
                remark = "Target ${gate.minPts} pts and ${gate.minAcc}% accuracy to clear Stage $stage.",
            )
        }
    }

    /**
     * MAD / IQR trimmed psychometric telemetry (CV%, consistency%, retention%, IES).
     */
    fun analyzePsychometricTelemetry(
        rawRtsMs: List<Double>,
        accuracyPct: Double,
    ): PsychometricTelemetry {
        val valid = rawRtsMs.filter { it.isFinite() && it in 80.0..30_000.0 }.sorted()
        if (valid.isEmpty()) {
            return PsychometricTelemetry(null, null, null, null, null, null, 0)
        }

        val med = percentile(valid, 0.5)
        val q1 = percentile(valid, 0.25)
        val q3 = percentile(valid, 0.75)
        val iqr = max(0.0, q3 - q1)
        val lo = max(80.0, q1 - 1.5 * iqr)
        val hi = q3 + 1.5 * iqr
        val trimmed = valid.filter { it in lo..hi }.ifEmpty { valid }

        val trimMean = trimmed.average()
        val trimStd = if (trimmed.size >= 2) {
            sqrt(trimmed.sumOf { (it - trimMean).pow(2) } / trimmed.size)
        } else 0.0
        val cvPct = if (trimMean > 0.0) min(100.0, (trimStd / trimMean) * 100.0) else 0.0
        val consistencyPct = (100.0 - cvPct * 1.15).coerceIn(0.0, 100.0)

        val accFrac = (accuracyPct / 100.0).coerceAtLeast(0.15)
        val iesMs = med / accFrac

        val retentionPct = if (trimmed.size >= 4) {
            val mid = trimmed.size / 2
            val firstHalf = trimmed.take(mid).average()
            val secondHalf = trimmed.drop(mid).average()
            if (firstHalf > 0) (100.0 - ((secondHalf - firstHalf) / firstHalf) * 100.0).coerceIn(40.0, 115.0)
            else 100.0
        } else null

        return PsychometricTelemetry(
            medianRtMs = med,
            iqrMs = iqr,
            cvPct = cvPct,
            consistencyPct = consistencyPct,
            iesMs = iesMs,
            retentionPct = retentionPct,
            trimmedCount = trimmed.size,
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        if (sorted.size == 1) return sorted[0]
        val idx = p * (sorted.size - 1)
        val lo = floor(idx).toInt()
        val hi = min(sorted.lastIndex, lo + 1)
        val frac = idx - lo
        return sorted[lo] + (sorted[hi] - sorted[lo]) * frac
    }

    private fun guessAdjust(accFrac: Double, exponent: Double = 1.0): Double {
        val c = accFrac.coerceIn(0.0, 1.0)
        return c.pow(exponent)
    }

    private fun sanitizeNonNeg(value: Double, fallback: Double = 0.0): Double =
        if (value.isFinite() && value >= 0.0) value else fallback

    private fun sanitizeInt(value: Int): Int = max(0, value)

    /**
     * Exact `completeGame()` pipeline with Practice Mode isolation and defensive sanitization.
     */
    fun completeGame(
        state: FocusLabState,
        rawMetrics: DrillRunMetrics,
    ): GameCompletionOutcome {
        val drill = DrillCatalog.BY_ID[rawMetrics.gameId] ?: DrillCatalog.ALL_DRILLS.first()
        val st = max(1, rawMetrics.stage)
        val correct = sanitizeInt(rawMetrics.correctActions)
        val wrong = sanitizeInt(rawMetrics.wrongActions)
        val missed = sanitizeInt(rawMetrics.missedTargets)
        val total = max(1, correct + wrong + missed)

        val computedAcc = if (rawMetrics.accuracyOverridePct != null && rawMetrics.accuracyOverridePct.isFinite()) {
            rawMetrics.accuracyOverridePct.coerceIn(0.0, 100.0)
        } else {
            ((correct.toDouble() / total) * 100.0).coerceIn(0.0, 100.0)
        }
        val accRounded = computedAcc.roundToInt().coerceIn(0, 100)
        val spdEff = sanitizeNonNeg(rawMetrics.speedEfficiency, 0.7).coerceIn(0.0, 1.0)
        val volFactor = sanitizeNonNeg(rawMetrics.volumeRatio, 1.0).coerceIn(0.25, 1.0)
        val durationSec = sanitizeNonNeg(rawMetrics.durationSec, 0.0)

        val telemetry = analyzePsychometricTelemetry(rawMetrics.responseTimesMs, computedAcc)

        // S-curve speed scaling & score calculation (0..1000)
        val sCurveSpd = if (rawMetrics.noTimeAxis) computedAcc / 100.0 else (spdEff * spdEff * (3.0 - 2.0 * spdEff))
        val consFrac = telemetry.consistencyPct?.div(100.0)
        val isFlawless = !rawMetrics.bossFailed && wrong == 0 && missed == 0 && correct >= 2
        val shieldBonus = if (state.distractionShield) 0.05 else 0.0
        val rawPts = if (consFrac != null) {
            (computedAcc * 0.56 + sCurveSpd * 100.0 * 0.28 + consFrac * 100.0 * 0.16) * 10.0 * volFactor
        } else {
            (computedAcc * 0.65 + sCurveSpd * 100.0 * 0.35) * 10.0 * volFactor
        }
        val flawlessBonus = if (isFlawless) 15.0 else 0.0
        val distractionPenalty = sanitizeInt(rawMetrics.distractionPenalties) * 120.0
        val scorePts = ((rawPts * (1.0 + shieldBonus)) + flawlessBonus - distractionPenalty)
            .roundToInt().coerceIn(0, 1000)

        val effectiveBossFail = if (rawMetrics.practiceMode) false else rawMetrics.bossFailed
        val grade = getQualitativeGrade(scorePts, accRounded, st, effectiveBossFail)

        // PRACTICE MODE: zero mutations to state, coins, streak, history, heat, crests, or best scores!
        if (rawMetrics.practiceMode) {
            return GameCompletionOutcome(
                updatedState = state,
                record = null,
                grade = grade.copy(tier = "Practice Complete", shortLabel = "Practice"),
                scorePts = scorePts,
                accuracyPct = accRounded,
                isFlawless = isFlawless,
                coinsEarned = 0,
                coinNotes = listOf("Practice mode — no coins or stats recorded"),
                telemetry = telemetry,
                newBest = false,
                bossFirstClear = false,
                warmupBonusAwarded = false,
                pacing = PacingResult(false, state.stageHeat[DrillCatalog.stageKey(drill.id, st)] ?: 0.0, "Practice"),
                practiceMode = true,
            )
        }

        // Exact COIN_RULES calculation with fractional coinCarry bank
        val kStage = DrillCatalog.stageKey(drill.id, st)
        val wasCleared = state.stagePassed[kStage] == true
        val prevBest0 = state.stageBestScore[kStage] ?: 0
        val newBest = prevBest0 > 0 && scorePts > prevBest0 && scorePts >= (prevBest0 * 1.03)
        val firstBossClear = grade.passed && grade.gate.isBoss && !wasCleared
        val today = todayIsoDate()

        var coinNotes = mutableListOf<String>()
        var coinsEarned = 0
        var newCarry = state.coinCarry
        val coinDayMatches = state.coinsTodayDate == today
        var usedGame = if (coinDayMatches) (state.coinsTodayByGame[drill.id] ?: 0.0) else 0.0
        var usedAll = if (coinDayMatches) state.coinsTodayTotal else 0.0
        val newByGame = (if (coinDayMatches) state.coinsTodayByGame else emptyMap()).toMutableMap()

        val skillAcc = guessAdjust(computedAcc / 100.0, 1.0)
        val timeQ = if (rawMetrics.noTimeAxis) skillAcc else sCurveSpd
        val stabForCoin = consFrac ?: skillAcc
        val skillQ = if (effectiveBossFail) 0.0 else (skillAcc * (0.55 + 0.30 * timeQ + 0.15 * stabForCoin) * volFactor).coerceIn(0.0, 1.0)

        val currentHeat = state.stageHeat[kStage] ?: 0.0
        if (!effectiveBossFail && correct >= 2 && skillAcc >= 0.3) {
            val stageBase = min(CoinRules.BASE_MAX, CoinRules.BASE_0 + (st - 1) * CoinRules.BASE_PER_STAGE)
            var c = stageBase * skillQ.pow(CoinRules.SKILL_EXP) * (1.0 + CoinRules.HEAT_BONUS * currentHeat)
            coinNotes += "Skill ${(skillQ * 100.0).roundToInt()}%"
            when {
                !grade.passed -> {
                    if (skillQ >= CoinRules.FAIL_MIN_SKILL) {
                        c *= CoinRules.FAIL_MULT
                        coinNotes += "Not cleared ×${CoinRules.FAIL_MULT}"
                    } else c = 0.0
                }
                !wasCleared -> {
                    c *= CoinRules.FIRST_CLEAR
                    coinNotes += "First clear ×${CoinRules.FIRST_CLEAR}"
                }
                else -> {
                    val rm = if (newBest) CoinRules.REPLAY_PB else CoinRules.REPLAY
                    c *= rm
                    coinNotes += "Replay ×$rm"
                }
            }
            if (grade.passed && isFlawless) {
                c += CoinRules.FLAWLESS
                coinNotes += "Flawless +${CoinRules.FLAWLESS.toInt()}"
            }
            if (grade.passed && newBest) {
                c += CoinRules.NEW_BEST
                coinNotes += "New best +${CoinRules.NEW_BEST.toInt()}"
            }
            if (c > 0.0) {
                var capMult = 1.0
                if (usedGame >= CoinRules.GAME_DAY_FULL) {
                    capMult *= CoinRules.GAME_DAY_MULT
                    coinNotes += "Drill daily limit"
                }
                if (usedAll >= CoinRules.DAY_FULL) {
                    capMult *= CoinRules.DAY_MULT
                    coinNotes += "Daily limit"
                }
                c *= capMult
                usedGame += c
                usedAll += c
                newByGame[drill.id] = usedGame
                val bank = newCarry + c
                coinsEarned = floor(bank + 1e-9).toInt()
                newCarry = bank - coinsEarned
            }
        }
        if (firstBossClear) {
            coinsEarned += CoinRules.BOSS_FIRST
            coinNotes += "Boss first clear +${CoinRules.BOSS_FIRST}"
        }

        // Pacing heat ramp update
        val pacing = pacingUpdate(currentHeat, st, grade.passed, scorePts, grade.gate.minPts, effectiveBossFail)
        val newHeatMap = state.stageHeat.toMutableMap()
        newHeatMap[kStage] = pacing.newHeat
        val newMaxUnlocked = state.maxStageUnlocked.toMutableMap()
        if (grade.passed && (pacing.advanced || st >= (newMaxUnlocked[drill.id] ?: 1))) {
            newMaxUnlocked[drill.id] = max(newMaxUnlocked[drill.id] ?: 1, st + 1)
            if (pacing.advanced) {
                newHeatMap[DrillCatalog.stageKey(drill.id, st + 1)] = 0.0
            }
        }

        // Best scores & passed flags
        val newBestMap = state.stageBestScore.toMutableMap()
        newBestMap[kStage] = max(newBestMap[kStage] ?: 0, scorePts)
        val newPassedMap = state.stagePassed.toMutableMap()
        if (grade.passed) newPassedMap[kStage] = true
        val newBestTimeMap = state.stageBestTimeSec.toMutableMap()
        if (grade.passed && durationSec > 0.0) {
            val prevT = newBestTimeMap[kStage]
            newBestTimeMap[kStage] = if (prevT == null || prevT <= 0.0) durationSec else min(prevT, durationSec)
        }

        // Daily warmup bonus check (+25 coins shared cap)
        var warmup = if (state.warmupState.date == today) state.warmupState else state.warmupState.copy(
            date = today, completed = List(state.warmupState.drills.size) { false }, rewardClaimed = false,
        )
        var warmupBonusAwarded = false
        val wIdx = warmup.drills.indexOf(drill.id)
        if (wIdx >= 0 && grade.passed && !warmup.completed.getOrElse(wIdx) { false }) {
            val comp = warmup.completed.toMutableList()
            comp[wIdx] = true
            warmup = warmup.copy(completed = comp)
            if (comp.all { it } && !warmup.rewardClaimed) {
                warmup = warmup.copy(rewardClaimed = true)
                coinsEarned += CoinRules.WARMUP_BONUS
                warmupBonusAwarded = true
                coinNotes += "Daily Routine +${CoinRules.WARMUP_BONUS}"
            }
        }

        // Update streak & daily count
        val todayCount = if (state.todayDate == today) state.todayCount + 1 else 1
        var newStreak = state.streak
        var newLastStreakDate = state.lastStreakDate
        if (grade.passed && newLastStreakDate != today) {
            val yesterday = java.time.LocalDate.now().minusDays(1).toString()
            newStreak = if (newLastStreakDate == yesterday) state.streak + 1 else 1
            newLastStreakDate = today
        }

        // Section EMA update
        val prevEma = state.sectionSkillEMA[drill.section.id] ?: SectionSkillEma()
        val alpha = 0.25
        val updatedEma = SectionSkillEma(
            acc = prevEma.acc * (1.0 - alpha) + computedAcc * alpha,
            speed = prevEma.speed * (1.0 - alpha) + sCurveSpd * alpha,
            streak = if (grade.passed) prevEma.streak + 1 else 0,
        )
        val newEmaMap = state.sectionSkillEMA.toMutableMap().apply { put(drill.section.id, updatedEma) }

        // Skill Tree XP gain (+10 base, +6 pass, +4 flawless)
        val xpGain = 10 + (if (grade.passed) 6 else 0) + (if (isFlawless) 4 else 0)
        val xpKey = when (drill.section) {
            DrillSection.CONCENTRATION -> "concentration"
            DrillSection.REFLEX -> "reflex"
            DrillSection.MEMORY -> "memory"
            DrillSection.IQ -> "iq"
        }
        val newXp = state.engage.skillXp.toMutableMap().apply { put(xpKey, (this[xpKey] ?: 0) + xpGain) }

        // Record play hour for smart notification learning (waking hours 07..23)
        val hour = java.time.LocalTime.now().hour
        val newHours = state.v15.playHourCounts.toMutableMap()
        if (hour in 7..23) newHours[hour] = (newHours[hour] ?: 0) + 1

        val record = SessionRecord(
            gameId = drill.id,
            section = drill.section.id,
            stage = st,
            subLevel = rawMetrics.subLevel,
            scorePts = scorePts,
            accuracyPct = accRounded,
            passed = grade.passed,
            flawless = isFlawless,
            durationSec = durationSec,
            medianRtMs = telemetry.medianRtMs,
            cvPct = telemetry.cvPct,
            iesMs = telemetry.iesMs,
            coinsEarned = coinsEarned,
            ts = System.currentTimeMillis(),
            date = today,
        )

        val nextHistory = (state.sessionHistory + record).takeLast(300)
        val updatedState = state.copy(
            coins = state.coins + coinsEarned,
            coinCarry = newCarry,
            coinsTodayDate = today,
            coinsTodayTotal = usedAll,
            coinsTodayByGame = newByGame,
            bossCrests = state.bossCrests + (if (firstBossClear) 1 else 0),
            stageBestScore = newBestMap,
            stagePassed = newPassedMap,
            stageBestTimeSec = newBestTimeMap,
            stageHeat = newHeatMap,
            maxStageUnlocked = newMaxUnlocked,
            sectionSkillEMA = newEmaMap,
            todayDate = today,
            todayCount = todayCount,
            streak = newStreak,
            lastStreakDate = newLastStreakDate,
            warmupState = warmup,
            sessionHistory = nextHistory,
            totalCompleted = state.totalCompleted + 1,
            engage = state.engage.copy(skillXp = newXp),
            v15 = state.v15.copy(playHourCounts = newHours),
        )

        return GameCompletionOutcome(
            updatedState = updatedState,
            record = record,
            grade = grade,
            scorePts = scorePts,
            accuracyPct = accRounded,
            isFlawless = isFlawless,
            coinsEarned = coinsEarned,
            coinNotes = coinNotes,
            telemetry = telemetry,
            newBest = newBest,
            bossFirstClear = firstBossClear,
            warmupBonusAwarded = warmupBonusAwarded,
            pacing = pacing,
            practiceMode = false,
        )
    }

    private fun pacingUpdate(
        heat0: Double,
        stage: Int,
        passed: Boolean,
        scorePts: Int,
        minPts: Int,
        bossFailed: Boolean,
    ): PacingResult {
        if (!passed || bossFailed) {
            val h = max(0.0, heat0 - 0.12)
            val note = if (heat0 > h) "Intensity eased to ${(h * 100).roundToInt()}%" else ""
            return PacingResult(false, h, note)
        }
        val perf = ((scorePts - minPts).toDouble() / max(1, 1000 - minPts)).coerceIn(0.0, 1.0)
        val runsNeeded = if (stage <= 2) 1.0 else if (stage <= 5) 1.6 else 2.2
        val gain = (1.0 / runsNeeded) * (0.68 + 0.52 * perf)
        val heat1 = min(1.0, heat0 + gain)
        return if (heat1 >= 0.999) {
            PacingResult(true, 1.0, "Stage mastered — Advancing!")
        } else {
            PacingResult(false, heat1, "Ramp ${(heat1 * 100).roundToInt()}%")
        }
    }
}
