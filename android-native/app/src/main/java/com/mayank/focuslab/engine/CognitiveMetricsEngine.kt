package com.mayank.focuslab.engine

import com.mayank.focuslab.data.FocusLabState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class RankTier(
    val name: String,
    val minPts: Int,
    val nextName: String,
    val nextMinPts: Int,
)

data class CognitiveRankInfo(
    val name: String,
    val masteryPts: Int,
    val crests: Int,
    val nextName: String,
    val nextMinPts: Int,
    val pctToNext: Int,
    val isMaxRank: Boolean,
)

data class IqCheckItem(
    val key: String,
    val label: String,
    val cur: Int,
    val req: Int,
)

data class EstimatedIqResult(
    val ready: Boolean,
    val iq: Int?,
    val tier: String,
    val confidenceLabel: String,
    val logicAvg: Int?,
    val overallAvg: Int?,
    val checks: List<IqCheckItem>,
    val calPct: Int,
    val nextHint: String,
)

data class DomainDiagnostic(
    val key: String,
    val label: String,
    val score: Int?,
    val runs: Int,
)

data class BrainAgeResult(
    val liveBrainAge: Double?,
    val deltaYears: Double?,
    val headline: String,
    val domains: List<DomainDiagnostic>,
    val examCount: Int,
)

/**
 * Exact 1:1 ports of:
 * - Cognitive Rank ladder (`Novice` -> `Apex Mind` at 1000 mastery pts)
 * - Strict Age-Normed Estimated IQ (`IQ_CORE`, `IQ_WM`, `IQ_GAME_W`, `IQ_REQ`, Bayesian shrinkage toward 100)
 * - Live Brain Age (`DIAG_DOMAINS` including `refl_10`, `memo_12`, `memo_13`, blended with last 7 daily tough exams)
 * - Fast-Response Human Benchmarks (ONLY 100..2500ms reflex runs)
 */
object CognitiveMetricsEngine {

    private val RANK_TIERS = listOf(
        RankTier("Novice", 0, "Focused", 45),
        RankTier("Focused", 45, "Sharp", 110),
        RankTier("Sharp", 110, "Tactical", 210),
        RankTier("Tactical", 210, "Flow State", 350),
        RankTier("Flow State", 350, "Grandmaster", 550),
        RankTier("Grandmaster", 550, "Apex Mind", 1000),
        RankTier("Apex Mind", 1000, "Apex Mind", 1000),
    )

    val IQ_CORE: Set<String> = (1..11).map { "iq_$it" }.toSet()
    val IQ_WM: Set<String> = setOf("memo_10", "memo_13", "memo_3", "memo_12", "memo_2")
    val IQ_KEY: Set<String> = IQ_CORE + IQ_WM
    val IQ_GAME_W: Map<String, Double> = mapOf(
        "memo_10" to 0.9,
        "memo_13" to 0.85,
        "memo_3" to 0.75,
        "memo_12" to 0.7,
        "memo_2" to 0.6,
    )
    const val IQ_REQ_RUNS = 6
    const val IQ_REQ_CORE = 3
    const val IQ_REQ_KEY = 4

    data class DiagDomainSpec(val key: String, val label: String, val weight: Double, val ids: List<String>)

    val DIAG_DOMAINS = listOf(
        DiagDomainSpec("focus", "Focus", 0.24, listOf("conc_1", "conc_5", "conc_2", "conc_3")),
        DiagDomainSpec("reflex", "Reflex", 0.26, listOf("refl_1", "refl_2", "refl_3", "refl_4", "refl_6", "refl_10")),
        DiagDomainSpec("memory", "Memory", 0.26, listOf("memo_1", "memo_2", "memo_3", "memo_10", "memo_12", "memo_13")),
        DiagDomainSpec("iq", "IQ", 0.24, listOf("iq_1", "iq_2", "iq_7", "iq_9", "iq_10", "iq_11")),
    )

    fun computeRank(state: FocusLabState): CognitiveRankInfo {
        val totalClears = state.stagePassed.values.count { it }
        val avgAcc = if (state.sessionHistory.isNotEmpty()) {
            state.sessionHistory.map { it.accuracyPct }.average()
        } else 0.0
        val crests = state.bossCrests
        val masteryPts = totalClears * 10 + crests * 25 + (avgAcc * 0.5).roundToInt()

        var current = RANK_TIERS.first()
        for (tier in RANK_TIERS) {
            if (masteryPts >= tier.minPts) current = tier
        }
        val isMax = current.name == "Apex Mind"
        val pct = if (isMax) {
            100
        } else {
            (((masteryPts - current.minPts).toDouble() / max(1, current.nextMinPts - current.minPts)) * 100.0)
                .roundToInt().coerceIn(8, 100)
        }
        return CognitiveRankInfo(
            name = current.name,
            masteryPts = masteryPts,
            crests = crests,
            nextName = current.nextName,
            nextMinPts = current.nextMinPts,
            pctToNext = pct,
            isMaxRank = isMax,
        )
    }

    fun expectedScoreForAge(age: Int?): Double {
        val a = (age ?: 25).coerceIn(10, 95).toDouble()
        return when {
            a <= 24.0 -> 61.0 + ((a - 10.0) / 14.0) * 14.0
            a <= 28.0 -> 75.0
            else -> max(44.0, 75.0 - (a - 28.0) * 0.42)
        }
    }

    fun iqCenterForAge(age: Int?): Double {
        if (age == null || age < 10) return 0.62
        return (0.64 - max(0, age - 28) * 0.0022 - max(0, 20 - age) * 0.009).coerceIn(0.48, 0.66)
    }

    fun computeEstimatedIq(state: FocusLabState): EstimatedIqResult {
        val age = state.profile.age?.takeIf { it in 6..100 }
        val linked = state.sessionHistory.filter { it.gameId in IQ_KEY }
        val byGame = linked.groupBy { it.gameId }
        val coreUnique = byGame.keys.count { it in IQ_CORE }

        val checks = listOf(
            IqCheckItem("age", "Profile Age", if (age != null) 1 else 0, 1),
            IqCheckItem("runs", "IQ-Linked Runs", linked.size, IQ_REQ_RUNS),
            IqCheckItem("core", "Core IQ Drills", coreUnique, IQ_REQ_CORE),
            IqCheckItem("key", "Unique Key Drills", byGame.size, IQ_REQ_KEY),
        )
        val calPct = ((checks.sumOf { min(1.0, it.cur.toDouble() / it.req) } / checks.size) * 100.0).roundToInt()
        val ready = checks.all { it.cur >= it.req }

        val iqRuns = state.sessionHistory.filter { it.section == "iq" }.takeLast(15)
        val recentLinked = linked.takeLast(24)
        val overallAvg = if (recentLinked.isNotEmpty()) recentLinked.map { it.scorePts }.average().roundToInt() else null
        val logicAvg = if (iqRuns.isNotEmpty()) iqRuns.map { it.scorePts }.average().roundToInt() else null

        if (!ready) {
            val missing = checks.firstOrNull { it.cur < it.req }
            val nextHint = when {
                missing == null -> "Calibrating..."
                missing.key == "age" -> "Set your Age in Profile"
                else -> "Need ${missing.req - missing.cur} more ${missing.label.lowercase()}"
            }
            return EstimatedIqResult(
                ready = false,
                iq = null,
                tier = "Calibrating $calPct%",
                confidenceLabel = "$calPct% Data",
                logicAvg = logicAvg,
                overallAvg = overallAvg,
                checks = checks,
                calPct = calPct,
                nextHint = nextHint,
            )
        }

        var pSum = 0.0
        var wSum = 0.0
        var effN = 0.0
        var stageSum = 0.0
        byGame.forEach { (id, allRuns) ->
            val runs = allRuns.takeLast(6)
            val perfs = runs.map { r ->
                val acc = r.accuracyPct.coerceIn(0, 100) / 100.0
                val cons = (100.0 - (r.cvPct ?: (100.0 - r.accuracyPct))).coerceIn(0.0, 100.0) / 100.0
                (r.scorePts / 1000.0).coerceIn(0.0, 1.0) * 0.70 + acc * 0.20 + cons * 0.10
            }
            val gw = IQ_GAME_W[id] ?: 1.0
            pSum += recencyAvg(perfs, 0.68) * gw
            wSum += gw
            effN += min(runs.size, 3) * gw
            stageSum += runs.takeLast(3).map { it.stage }.average()
        }

        val perfIdx = if (wSum > 0) (pSum / wSum).coerceIn(0.0, 1.0) else 0.0
        val z = (perfIdx - iqCenterForAge(age)) / 0.145
        val avgStage = if (byGame.isNotEmpty()) stageSum / byGame.size else 1.0
        val masteryAdj = if (avgStage >= 3.0 && perfIdx * 1000.0 >= 700.0) min(3.0, (avgStage - 2.0) * 0.75) else 0.0
        val reliability = effN / (effN + 8.0)
        val iq = (100.0 + (z * 15.0 + masteryAdj) * reliability).roundToInt().coerceIn(70, 142)

        val tier = when {
            iq >= 130 -> "Very Superior"
            iq >= 120 -> "Superior"
            iq >= 110 -> "High Average"
            iq >= 90 -> "Average"
            iq >= 80 -> "Low Average"
            else -> "Below Average"
        }
        val conf = if (linked.size >= 18 && byGame.size >= 7) "Very High" else if (linked.size >= 10) "High" else "Moderate"

        return EstimatedIqResult(
            ready = true,
            iq = iq,
            tier = tier,
            confidenceLabel = conf,
            logicAvg = logicAvg,
            overallAvg = overallAvg,
            checks = checks,
            calPct = 100,
            nextHint = "Updated live from IQ & working memory drills",
        )
    }

    fun computeLiveBrainAge(state: FocusLabState): BrainAgeResult {
        val ca = state.profile.age?.takeIf { it in 6..100 } ?: 25
        val expected = expectedScoreForAge(ca)

        var wSum = 0.0
        var sSum = 0.0
        val diagnostics = DIAG_DOMAINS.map { spec ->
            val perGame = mutableListOf<Double>()
            var domRuns = 0
            spec.ids.forEach { id ->
                val rs = state.sessionHistory.filter { it.gameId == id }.takeLast(5)
                if (rs.isNotEmpty()) {
                    perGame += recencyAvg(rs.map { (it.scorePts / 10.0) * 0.75 + it.accuracyPct * 0.25 }, 0.7)
                    domRuns += rs.size
                }
            }
            val score = if (perGame.isNotEmpty()) perGame.average().roundToInt() else null
            if (score != null) {
                sSum += score * spec.weight
                wSum += spec.weight
            }
            DomainDiagnostic(spec.key, spec.label, score, domRuns)
        }

        val livePerf = if (wSum > 0.0) sSum / wSum else null
        val examHistory = state.flx.brainHistory.takeLast(7)
        val examAvg = if (examHistory.isNotEmpty()) examHistory.map { it.brainAge }.average() else state.flx.brain

        val liveAgeFromDrills = livePerf?.let { (ca - (it - expected) * 0.42).coerceIn(14.0, 88.0) }
        val blended = when {
            liveAgeFromDrills != null && examAvg != null -> liveAgeFromDrills * 0.55 + examAvg * 0.45
            examAvg != null -> examAvg
            liveAgeFromDrills != null -> liveAgeFromDrills
            else -> null
        }

        val roundedAge = blended?.let { (it * 10.0).roundToInt() / 10.0 }
        val delta = roundedAge?.let { ((it - ca) * 10.0).roundToInt() / 10.0 }
        val headline = when {
            roundedAge == null -> "Run a drill or take the Daily Brain Age Exam"
            delta != null && delta <= -1.0 -> "${(-delta).toInt()} yrs younger than your age"
            delta != null && delta >= 1.0 -> "${delta.toInt()} yrs above your age — keep training"
            else -> "Matched closely to your chronological age"
        }

        return BrainAgeResult(
            liveBrainAge = roundedAge,
            deltaYears = delta,
            headline = headline,
            domains = diagnostics,
            examCount = examHistory.size,
        )
    }

    /**
     * FAST-RESPONSE median reaction time ONLY (100..2500ms reflex runs — never mixes IQ times!).
     */
    fun computeFastReflexMedianMs(state: FocusLabState): Int? {
        val rts = state.sessionHistory
            .filter { it.section == "reflex" }
            .mapNotNull { it.medianRtMs }
            .filter { it in 100.0..2500.0 }
            .sorted()
        if (rts.isEmpty()) return null
        return rts[rts.size / 2].roundToInt()
    }

    private fun recencyAvg(values: List<Double>, decay: Double): Double {
        if (values.isEmpty()) return 0.0
        var num = 0.0
        var den = 0.0
        values.forEachIndexed { idx, v ->
            val age = values.lastIndex - idx
            val w = decay.pow(age)
            num += v * w
            den += w
        }
        return if (den > 0.0) num / den else 0.0
    }
}
