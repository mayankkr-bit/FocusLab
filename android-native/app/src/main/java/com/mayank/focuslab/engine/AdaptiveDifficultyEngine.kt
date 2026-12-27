package com.mayank.focuslab.engine

import com.mayank.focuslab.data.FocusLabState
import kotlin.math.roundToInt

data class AdaptiveMod(
    val on: Boolean = true,
    val level: Double,
    val label: String,
    val shortBadge: String,
    val paceMult: Double,
    val loadDelta: Int,
    val speedMult: Double,
    val runsCount: Int,
    val avgScore: Int?,
    val avgAcc: Int?,
)

/**
 * ALWAYS-ON Universal Adaptive Difficulty (no Settings toggle).
 * Verbatim 1:1 port of `window.flGetAdaptiveMod` from www/index.html L23832-23878.
 * Reads last 3 runs per exact drill ID.
 */
object AdaptiveDifficultyEngine {

    fun computeMod(gameId: String, state: FocusLabState): AdaptiveMod {
        val runs = state.sessionHistory.filter { it.gameId == gameId }.takeLast(3)
        if (runs.isEmpty()) {
            return AdaptiveMod(
                level = 0.0,
                label = "Baseline (0/3)",
                shortBadge = "Base",
                paceMult = 1.0,
                loadDelta = 0,
                speedMult = 1.0,
                runsCount = 0,
                avgScore = null,
                avgAcc = null,
            )
        }
        val avgScore = runs.map { it.scorePts }.average().roundToInt()
        val avgAcc = runs.map { it.accuracyPct }.average().roundToInt()
        val fails = runs.count { !it.passed }

        return when {
            runs.size >= 2 && avgScore >= 820 && avgAcc >= 86 && fails == 0 ->
                AdaptiveMod(
                    level = 1.0,
                    label = "Step Up +1",
                    shortBadge = "Adapt ↑",
                    paceMult = 0.86,
                    loadDelta = 1,
                    speedMult = 1.14,
                    runsCount = runs.size,
                    avgScore = avgScore,
                    avgAcc = avgAcc,
                )
            runs.size >= 3 && avgScore >= 690 && avgAcc >= 78 && fails <= 1 ->
                AdaptiveMod(
                    level = 0.5,
                    label = "Rising",
                    shortBadge = "Adapt ↗",
                    paceMult = 0.93,
                    loadDelta = 0,
                    speedMult = 1.07,
                    runsCount = runs.size,
                    avgScore = avgScore,
                    avgAcc = avgAcc,
                )
            avgScore < 480 || avgAcc < 62 || fails >= 2 ->
                AdaptiveMod(
                    level = -1.0,
                    label = "Eased -1",
                    shortBadge = "Adapt ↓",
                    paceMult = 1.18,
                    loadDelta = -1,
                    speedMult = 0.86,
                    runsCount = runs.size,
                    avgScore = avgScore,
                    avgAcc = avgAcc,
                )
            else ->
                AdaptiveMod(
                    level = 0.0,
                    label = "Steady",
                    shortBadge = "Adapt =",
                    paceMult = 1.0,
                    loadDelta = 0,
                    speedMult = 1.0,
                    runsCount = runs.size,
                    avgScore = avgScore,
                    avgAcc = avgAcc,
                )
        }
    }

    /** Scales a time/duration threshold (lower = harder). */
    fun scaleTimeMs(baseMs: Long, mod: AdaptiveMod, minMs: Long = 200L, maxMs: Long = 30_000L): Long =
        (baseMs * mod.paceMult).toLong().coerceIn(minMs, maxMs)

    /** Scales a speed/tempo value (higher = harder). */
    fun scaleSpeed(baseSpeed: Float, mod: AdaptiveMod, minSpeed: Float = 20f, maxSpeed: Float = 600f): Float =
        (baseSpeed * mod.speedMult).toFloat().coerceIn(minSpeed, maxSpeed)

    /** Scales a discrete load/count delta (+1 / 0 / -1). */
    fun scaleLoad(baseLoad: Int, mod: AdaptiveMod, minLoad: Int = 1, maxLoad: Int = 18): Int =
        (baseLoad + mod.loadDelta).coerceIn(minLoad, maxLoad)
}
