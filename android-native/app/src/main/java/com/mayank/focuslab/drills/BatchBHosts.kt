package com.mayank.focuslab.drills

import androidx.compose.runtime.Composable

@Composable
fun ReflexDrillHost(config: DrillSessionConfig) {
    when (config.gameId) {
        "refl_1" -> VectorSwipeDrill(config)
        "refl_2" -> ChromaShiftDrill(config)
        "refl_3" -> StroopDrill(config, classicThreeBlock = false)
        "refl_4" -> DualNodeSyncDrill(config)
        "refl_5" -> RapidNumberPickDrill(config)
        "refl_6" -> EvenOddDashDrill(config)
        "refl_7" -> MovingArrowDrill(config)
        "refl_8" -> SpeedMathCheckDrill(config)
        "refl_9" -> RhythmReflexDrill(config)
        "refl_10" -> StroopDrill(config, classicThreeBlock = true)
        else -> VectorSwipeDrill(config)
    }
}

@Composable
fun MemoryDrillHost(config: DrillSessionConfig) {
    when (config.gameId) {
        "memo_1" -> PatternRecallDrill(config)
        "memo_2" -> ReverseEchoDrill(config)
        "memo_3" -> SpatialNBackDrill(config)
        "memo_4" -> DeltaSpotterDrill(config)
        "memo_5" -> MindPathDrill(config)
        "memo_6" -> BlockRotationDrill(config)
        "memo_7" -> EchoTonesDrill(config)
        "memo_8" -> ChimpSequenceDrill(config)
        "memo_9" -> RunningSumDrill(config)
        "memo_10" -> DualNBackDrill(config)
        "memo_11" -> LaserMirrorDrill(config)
        "memo_12" -> NumberMemoryDrill(config)
        "memo_13" -> LetterNBackTestDrill(config)
        else -> PatternRecallDrill(config)
    }
}
