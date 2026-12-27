package com.mayank.focuslab.drills

import androidx.compose.runtime.Composable

/**
 * Dispatcher for all 11 IQ & Logic drills (`iq_1`..`iq_11`).
 */
@Composable
fun IqDrillHost(config: DrillSessionConfig) {
    when (config.gameId) {
        "iq_1" -> PatternMatrixDrill(config)
        "iq_2" -> NumberSequenceDrill(config)
        "iq_3" -> OddPatternOutDrill(config)
        "iq_4" -> VisualAnalogyDrill(config)
        "iq_5" -> LogicDeductionDrill(config)
        "iq_6" -> SymbolBalanceDrill(config)
        "iq_7" -> MentalRotationLabDrill(config)
        "iq_8" -> CodeBreakerDrill(config)
        "iq_9" -> LogicGatesDrill(config)
        "iq_10" -> MiniSudokuSprintDrill(config)
        "iq_11" -> DiscountBillDashDrill(config)
        else -> PatternMatrixDrill(config)
    }
}

/**
 * Unified router covering ALL 46 unique FocusLab drills:
 * - Concentration: `conc_1`..`conc_12` (12)
 * - Reflex:        `refl_1`..`refl_10` (10)
 * - Memory:        `memo_1`..`memo_13` (13)
 * - IQ & Logic:    `iq_1`..`iq_11`     (11)
 */
@Composable
fun FocusLabDrillRouter(config: DrillSessionConfig) {
    when {
        config.gameId.startsWith("conc_") -> ConcentrationDrillHost(config)
        config.gameId.startsWith("refl_") -> ReflexDrillHost(config)
        config.gameId.startsWith("memo_") -> MemoryDrillHost(config)
        config.gameId.startsWith("iq_") -> IqDrillHost(config)
        else -> ConcentrationDrillHost(config)
    }
}
