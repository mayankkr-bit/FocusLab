package com.mayank.focuslab.drills

import androidx.compose.runtime.Composable

/**
 * Dispatcher for all 12 Concentration drills (`conc_1`..`conc_12`).
 */
@Composable
fun ConcentrationDrillHost(config: DrillSessionConfig) {
    when (config.gameId) {
        "conc_1" -> SchulteGridDrill(config, reverse = false)
        "conc_2" -> ExcessFilterDrill(config)
        "conc_3" -> Chrono10Drill(config)
        "conc_4" -> ElasticOrbTrackingDrill(config, enableWalls = false)
        "conc_5" -> SchulteGridDrill(config, reverse = true)
        "conc_6" -> PeripheralCountDrill(config)
        "conc_7" -> VisualIntersectDrill(config)
        "conc_8" -> DominantArrowDrill(config)
        "conc_9" -> DigitHunterDrill(config)
        "conc_10" -> ElasticOrbTrackingDrill(config, enableWalls = true)
        "conc_11" -> SwitchStormDrill(config)
        "conc_12" -> RhythmDistractionDrill(config)
        else -> SchulteGridDrill(config, reverse = false)
    }
}
