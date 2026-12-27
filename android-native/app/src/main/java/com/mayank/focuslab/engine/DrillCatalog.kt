package com.mayank.focuslab.engine

import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.StageAiTwist

enum class DrillSection(val id: String, val displayName: String) {
    CONCENTRATION("concentration", "Concentration"),
    REFLEX("reflex", "Reflex"),
    MEMORY("memory", "Memory"),
    IQ("iq", "IQ"),
}

enum class DifficultyTier(val key: String, val label: String, val symbol: String) {
    EASY("easy", "Easy", "●"),
    MEDIUM("medium", "Medium", "◆"),
    HARD("hard", "Hard", "★"),
    EXTREME("extreme", "Extreme", "⚡"),
}

data class DrillDifficultyInfo(
    val tier: DifficultyTier,
    val coinCost: Int,
)

data class DrillDefinition(
    val id: String,
    val section: DrillSection,
    val num: Int,
    val title: String,
    val desc: String,
    val timedGhost: Boolean = false,
    val steps: List<String> = emptyList(),
    val benefits: List<String> = emptyList(),
    val isCoreAlwaysUnlocked: Boolean = false,
    val masterRuleText: String? = null,
    val masterCoinCost: Int? = null,
)

data class TwistDefinition(
    val id: String,
    val name: String,
    val desc: String,
)

data class UnlockRuleResult(
    val met: Boolean,
    val text: String,
    val coinCost: Int,
)

data class CoachTipSet(
    val acc: String,
    val spd: String,
    val gen: String,
)

/**
 * Exact 1:1 catalog of ALL 46 unique FocusLab drills, final effective titles,
 * difficulty plates, unlock rules, Master-tier gates, and AI Twist catalog.
 */
object DrillCatalog {

    val AI_TWIST_CATALOG: Map<DrillSection, List<TwistDefinition>> = mapOf(
        DrillSection.CONCENTRATION to listOf(
            TwistDefinition("MIRRORED_AXIS", "Mirrored Axis", "Reflects digits horizontally to break passive scanning."),
            TwistDefinition("COUNTER_ORBITAL", "Counter-Orbital Drift", "Nodes orbit in alternating counter-rotating paths."),
            TwistDefinition("CAMOUFLAGE_DECAY", "Camouflage Decay", "Nodes pulse to 25% opacity mid-round."),
            TwistDefinition("PHANTOM_DECOYS", "Phantom Decoys", "Injects look-alike distractor shapes into the field."),
            TwistDefinition("TEMPO_SHIFT", "Tempo Shift", "Modulates rhythmic pacing to prevent autopilot counting."),
        ),
        DrillSection.REFLEX to listOf(
            TwistDefinition("POLARITY_INVERSION", "Polarity Inversion", "Flips solid vs. hollow or ink-color conflict rules dynamically."),
            TwistDefinition("DOUBLE_TAP_GUARD", "Double-Tap Guard", "Gold-bordered targets require 2 rapid confirmation taps."),
            TwistDefinition("ACCELERATING_CADENCE", "Accelerating Cadence", "Tightens stimulus intervals as your streak climbs."),
            TwistDefinition("DECOY_FLASH", "Decoy Flash", "Triggers fake-out peripheral pulses to punish early taps."),
            TwistDefinition("RULE_SWITCH", "Rule Switch", "Alternates Smallest vs. Largest rule every 2 boards."),
        ),
        DrillSection.MEMORY to listOf(
            TwistDefinition("REVERSE_RECALL", "Reverse Recall", "Recalls sequence steps in strict reverse order."),
            TwistDefinition("AXIS_ROTATION_90", "Axis Rotation 90°", "Rotates the grid 90° clockwise between flash and recall."),
            TwistDefinition("DISTRACTOR_INTERFERENCE", "Distractor Interference", "Flashes amber noise cells during the mask curtain."),
            TwistDefinition("N_BACK_DEPTH_UP", "3-Back Escalation", "Deepens working-memory buffer from 2-Back to 3-Back."),
            TwistDefinition("PHANTOM_SHIFT", "Phantom Shift", "Shifts spatial coordinates during recall."),
        ),
    )

    val ALL_DRILLS: List<DrillDefinition> = listOf(
        // Concentration (12: conc_1..12)
        DrillDefinition("conc_1", DrillSection.CONCENTRATION, 1, "Schulte Grid", "Tap ascending numbers in order while keeping peripheral gaze locked center.", timedGhost = true, isCoreAlwaysUnlocked = true, steps = listOf("Fix eyes on the center cell.", "Locate 1, 2, 3... using peripheral vision.", "Complete the grid as fast as possible with zero errors.")),
        DrillDefinition("conc_2", DrillSection.CONCENTRATION, 2, "Excess Filter", "Find and eliminate duplicate or outlier targets amidst dense visual noise.", steps = listOf("Scan the matrix quickly.", "Tap only the target matching the active filter rule.", "Ignore decoy shapes and colors.")),
        DrillDefinition("conc_3", DrillSection.CONCENTRATION, 3, "Chrono-10", "Stop the hidden internal timer exactly on the target second mark.", steps = listOf("Start the stopwatch.", "Count silently at a steady internal pace.", "Tap Stop as close to the target interval as possible.")),
        DrillDefinition("conc_4", DrillSection.CONCENTRATION, 4, "Orbital Lock", "Track highlighted spheres as they bounce with elastic collisions across the arena.", steps = listOf("Memorize the glowing red target orbs.", "Follow their paths during high-speed elastic collisions.", "Tap the original targets once motion stops.")),
        DrillDefinition("conc_5", DrillSection.CONCENTRATION, 5, "Reverse Schulte", "Locate numbers in strict descending order from highest back down to 1.", timedGhost = true, steps = listOf("Spot the highest number first.", "Work backward cleanly to 1.", "Avoid autopilot ascending scans.")),
        DrillDefinition("conc_6", DrillSection.CONCENTRATION, 6, "Peripheral Count", "Maintain center fixation while counting outer-ring flashes simultaneously.", steps = listOf("Keep focus anchored on the center dot.", "Count target flashes along the edges.", "Submit the exact count after the burst ends.")),
        DrillDefinition("conc_7", DrillSection.CONCENTRATION, 7, "Visual Intersect", "Identify the exact intersection count of overlapping moving lines and paths.", steps = listOf("Follow both colored trajectories.", "Count every clean crossing point.", "Pick the exact total before time expires.")),
        DrillDefinition("conc_8", DrillSection.CONCENTRATION, 8, "Dominant Arrow", "Ignore flanking distractors and react strictly to the majority arrow direction.", steps = listOf("Check the full arrow cluster rapidly.", "Resist single-arrow edge distractors.", "Tap the direction shown by the majority.")),
        DrillDefinition("conc_9", DrillSection.CONCENTRATION, 9, "Digit Hunter", "Sweep changing number boards to harvest every instance of the target digit.", steps = listOf("Note the highlighted target digit.", "Tap all matching instances rapidly.", "Avoid false alarms on look-alike numerals.")),
        DrillDefinition("conc_10", DrillSection.CONCENTRATION, 10, "Shadow Tracker", "Follow the glowing target orbs among decoys, then pick them out behind walls.", masterRuleText = "Unlock for 320 coins", masterCoinCost = 320, steps = listOf("Memorize the red target orbs.", "Orbs cross and vanish behind occlusion walls.", "Tap the targets when the orbs stop.")),
        DrillDefinition("conc_11", DrillSection.CONCENTRATION, 11, "Switch Storm", "The rule keeps changing. Follow EVEN/ODD, COLOUR, or OPPOSITE instantly.", masterRuleText = "Master: earn 10 boss crests", steps = listOf("Read the current rule label.", "Tap the matching answer for the number shown.", "Treat every rule flip as a clean reset.")),
        DrillDefinition("conc_12", DrillSection.CONCENTRATION, 12, "Rhythm-Distraction", "Tap strictly on the true beat while ignoring misleading off-beat visual flashes.", steps = listOf("Lock onto the steady pulse rhythm.", "Ignore distractor flashes off the beat.", "Avoid extra off-beat spam taps.")),

        // Reflex (10: refl_1..10)
        DrillDefinition("refl_1", DrillSection.REFLEX, 1, "Vector Swipe", "Swipe in the direction of the arrow rapidly before the impulse timer expires.", isCoreAlwaysUnlocked = true, steps = listOf("Read arrow direction immediately.", "Swipe matching direction cleanly.", "Watch out for gold double-tap guards on higher stages.")),
        DrillDefinition("refl_2", DrillSection.REFLEX, 2, "Chroma Shift", "Strike the moment the pad transitions into the true go-color, ignoring decoys.", steps = listOf("Wait for the target hue shift.", "Do not tap early during fake-out flashes.", "Tap instantly once the true signal fires.")),
        DrillDefinition("refl_3", DrillSection.REFLEX, 3, "Stroop Conflict", "Match the ink color of the displayed word while ignoring what the word spells.", steps = listOf("Suppress automatic reading.", "Focus solely on font ink color.", "Tap the matching color button rapidly.")),
        DrillDefinition("refl_4", DrillSection.REFLEX, 4, "Dual-Node Sync", "Respond to simultaneous left and right reflex cues within tight reaction windows.", steps = listOf("Monitor both node lanes simultaneously.", "Trigger matching lanes as soon as they light.", "Maintain steady cadence under acceleration.")),
        DrillDefinition("refl_5", DrillSection.REFLEX, 5, "Rapid Number Pick", "Pick the smallest or largest digit in lightning-fast alternating bursts.", steps = listOf("Verify the active rule (MIN or MAX).", "Scan numbers rapidly.", "Tap the winner before the next board spawns.")),
        DrillDefinition("refl_6", DrillSection.REFLEX, 6, "Even-Odd Dash", "Classify rapidly flashing integers into Even or Odd lanes with split-second speed.", steps = listOf("Check the final digit only.", "Tap EVEN or ODD immediately.", "Build streak momentum without guessing.")),
        DrillDefinition("refl_7", DrillSection.REFLEX, 7, "Moving Arrow", "Catch the true flight vector of a fast-gliding target arrow across the screen.", steps = listOf("Read arrow head orientation, not motion path.", "Tap the true pointing direction.", "React cleanly inside the time window.")),
        DrillDefinition("refl_8", DrillSection.REFLEX, 8, "Speed Math Check", "Judge whether simple arithmetic equations are True or False under strict time pressure.", steps = listOf("Verify the equation quickly.", "Tap TRUE or FALSE before timeout.", "Favor accuracy on sudden-death Boss stages.")),
        DrillDefinition("refl_9", DrillSection.REFLEX, 9, "Rhythm Reflex", "Tap on the beat as tempo shifts and the closing ring cue disappears.", masterRuleText = "5-day streak + pass Stage 4 of any Reflex drill", steps = listOf("Tap when the ring lands on the circle.", "Adjust cleanly as tempo shifts.", "Hold the pulse once the ring vanishes.")),
        DrillDefinition("refl_10", DrillSection.REFLEX, 10, "Stroop Test", "Classic 3-block Stroop paradigm measuring real Interference Cost in milliseconds.", isCoreAlwaysUnlocked = true, steps = listOf("Block 1: Neutral color swatches.", "Block 2: Congruent word & ink.", "Block 3: Incongruent conflict — tap ink color.")),

        // Memory (13: memo_1..13)
        DrillDefinition("memo_1", DrillSection.MEMORY, 1, "Pattern Recall", "Memorize illuminated matrix tiles and reproduce the exact pattern after curtain drop.", isCoreAlwaysUnlocked = true, steps = listOf("Absorb the spatial pattern as a single chunk.", "Recall carefully after the grid clears.", "Higher stages apply 90° clockwise rotation.")),
        DrillDefinition("memo_2", DrillSection.MEMORY, 2, "Reverse Echo", "Replay flashing tile sequences in strict backward order from last to first.", steps = listOf("Watch each illuminated step carefully.", "Reverse the mental buffer completely.", "Tap tiles from final step back to first.")),
        DrillDefinition("memo_3", DrillSection.MEMORY, 3, "Spatial N-Back", "Signal whenever the current tile matches the position shown N turns earlier.", steps = listOf("Maintain a rolling N-step buffer.", "Tap MATCH when current square equals N-back.", "Ignore non-matching transitions.")),
        DrillDefinition("memo_4", DrillSection.MEMORY, 4, "Delta Spotter", "Inspect two successive visual frames and tap the single element that changed.", steps = listOf("Hold a crisp snapshot of frame 1.", "Compare against frame 2 after the blink.", "Tap the changed, moved, or added object.")),
        DrillDefinition("memo_5", DrillSection.MEMORY, 5, "Mind Path", "Follow a sequential arrow trail across a blank grid and tap the final landing cell.", steps = listOf("Start at the marked origin tile.", "Update coordinates step by step mentally.", "Select the final resting coordinate.")),
        DrillDefinition("memo_6", DrillSection.MEMORY, 6, "Block Rotation", "Remember colored block layout and identify its rotated orientation after masking.", steps = listOf("Anchor on one distinct corner block.", "Mentally rotate the shape as prompted.", "Pick the exact matching configuration.")),
        DrillDefinition("memo_7", DrillSection.MEMORY, 7, "Echo Tones", "Listen to ascending musical tone pads and reproduce the exact audio-visual sequence.", steps = listOf("Watch and hear each pad carefully.", "Replay the exact order step by step.", "Sequence length grows every round.")),
        DrillDefinition("memo_8", DrillSection.MEMORY, 8, "Chimp Sequence", "Flash numbered squares briefly, mask them, and tap ascending from 1 to N.", steps = listOf("Snapshot positions in ascending order.", "Tapping 1 masks all remaining squares.", "Complete the chain cleanly from memory.")),
        DrillDefinition("memo_9", DrillSection.MEMORY, 9, "Running Sum", "Add a rolling stream of briefly shown signed numbers and submit the exact total.", steps = listOf("Keep one running integer in memory.", "Add or subtract each new flash immediately.", "Enter the final cumulative total.")),
        DrillDefinition("memo_10", DrillSection.MEMORY, 10, "Dual N-Back", "Track a position and a letter from N steps back simultaneously.", masterRuleText = "Master: earn 8 boss crests", steps = listOf("Tap POSITION if square matches N turns ago.", "Tap LETTER if letter matches N turns ago.", "Both streams can match on the same turn.")),
        DrillDefinition("memo_11", DrillSection.MEMORY, 11, "Laser Mirror", "Memorize brief mirror placements inside a grid and predict where the beam exits.", steps = listOf("Note each angled mirror before curtain drop.", "Trace beam bounces mentally.", "Tap the true exit port along the border.")),
        DrillDefinition("memo_12", DrillSection.MEMORY, 12, "Number Memory", "Hold increasingly long digit strings in working memory and type them back cleanly.", isCoreAlwaysUnlocked = true, steps = listOf("Chunk digits into pairs or triples.", "Wait for the shrinking cue bar to finish.", "Type back the exact digit sequence via keypad.")),
        DrillDefinition("memo_13", DrillSection.MEMORY, 13, "N-Back Test", "Timed 1-Back, 2-Back, or 3-Back letter working-memory test with balanced accuracy.", isCoreAlwaysUnlocked = true, steps = listOf("Watch the letter stream closely.", "Tap MATCH whenever letter matches N steps back.", "Both hits and correct rejections count.")),

        // IQ (11: iq_1..11)
        DrillDefinition("iq_1", DrillSection.IQ, 1, "Pattern Matrix", "Complete the 3x3 Raven-style visual progression matrix with the missing piece.", isCoreAlwaysUnlocked = true, steps = listOf("Analyze row and column rules.", "Check shape, count, fill, and rotation.", "Select the piece completing both axes.")),
        DrillDefinition("iq_2", DrillSection.IQ, 2, "Number Sequence", "Crack arithmetic, geometric, second-order difference, and alternating series.", steps = listOf("Compute gaps between consecutive terms.", "Check alternating pairs if irregular.", "Pick the exact next integer.")),
        DrillDefinition("iq_3", DrillSection.IQ, 3, "Odd Pattern Out", "Spot the single visual symbol set violating the rule shared by all other options.", steps = listOf("Compare symmetry, sides, fill, and count.", "Verify the rule holds for 3 options.", "Tap the unique exception.")),
        DrillDefinition("iq_4", DrillSection.IQ, 4, "Visual Analogy", "Map transformation A → B and apply the identical relationship to C → ?", steps = listOf("Identify the exact transformation from A to B.", "Apply that shift to C.", "Pick the matching target figure.")),
        DrillDefinition("iq_5", DrillSection.IQ, 5, "Logic Deduction", "Evaluate concise premise clues to deduce the only logically valid conclusion.", steps = listOf("Read every premise carefully.", "Eliminate options that contradict a clue.", "Pick the conclusion guaranteed to be true.")),
        DrillDefinition("iq_6", DrillSection.IQ, 6, "Symbol Balance", "Solve simultaneous visual symbol equations to unlock the hidden value of '?'.", steps = listOf("Start with the single-symbol equation.", "Substitute known values step by step.", "Solve for the target symbol.")),
        DrillDefinition("iq_7", DrillSection.IQ, 7, "Mental Rotation Lab", "Decide whether the 3D rotated block shape is the SAME object or its MIRROR image.", masterRuleText = "Pass Stage 5 of any IQ drill", steps = listOf("Find one unique corner or arm.", "Rotate mentally to match right figure.", "Decide SAME or MIRROR before timer expires.")),
        DrillDefinition("iq_8", DrillSection.IQ, 8, "Code Breaker", "Deduce the hidden 4-color code from black (exact) and white (color) peg clues.", masterRuleText = "Take the brain age test + earn 10 badges", steps = listOf("Pick 4 colors and press Check.", "Black peg: right color & place. White: wrong place.", "Crack the code before guesses run out.")),
        DrillDefinition("iq_9", DrillSection.IQ, 9, "Logic Gates", "Trace AND, OR, XOR, and NOT gate circuits to find the final output or winning flip.", steps = listOf("Evaluate inputs left to right.", "Verify gate truth rules carefully.", "Pick the output or flip that yields target.")),
        DrillDefinition("iq_10", DrillSection.IQ, 10, "Mini Sudoku Sprint", "Solve unique-solution 4x4 and 6x6 Mini Sudoku grids rapidly against the clock.", timedGhost = true, isCoreAlwaysUnlocked = true, steps = listOf("Each row, column, and box uses every digit once.", "Tap an empty cell, then pick a digit.", "Finish cleanly with zero conflicts.")),
        DrillDefinition("iq_11", DrillSection.IQ, 11, "Discount & Bill Dash", "Fast everyday math: % discounts, split bills + tip, and 2-pack unit value deals.", isCoreAlwaysUnlocked = true, steps = listOf("Read the pricing prompt carefully.", "Estimate exact mental percentage or unit cost.", "Tap the best answer quickly.")),
    )

    val BY_ID: Map<String, DrillDefinition> = ALL_DRILLS.associateBy { it.id }

    fun getGameDifficulty(drill: DrillDefinition?): DrillDifficultyInfo {
        if (drill == null) return DrillDifficultyInfo(DifficultyTier.EASY, 60)
        val n = drill.num
        val isIq = drill.section == DrillSection.IQ
        return when {
            (isIq && n >= 7) || (!isIq && n >= 10) || drill.id == "refl_9" ->
                DrillDifficultyInfo(DifficultyTier.EXTREME, 220)
            (isIq && n <= 2) || (!isIq && n <= 3) ->
                DrillDifficultyInfo(DifficultyTier.EASY, if (n <= 2) 60 else 75)
            (isIq && n <= 5) || (!isIq && n <= 6) ->
                DrillDifficultyInfo(DifficultyTier.MEDIUM, 95 + maxOf(0, n - 4) * 20)
            else ->
                DrillDifficultyInfo(DifficultyTier.HARD, 165)
        }
    }

    fun sectionDrills(section: DrillSection): List<DrillDefinition> =
        ALL_DRILLS.filter { it.section == section }.sortedBy { it.num }

    fun stageKey(gameId: String, stage: Int): String = "${gameId}_$stage"

    fun getGameUnlockRule(drill: DrillDefinition, state: FocusLabState): UnlockRuleResult {
        if (drill.isCoreAlwaysUnlocked || drill.num <= 1) {
            return UnlockRuleResult(met = true, text = "Core drill", coinCost = 0)
        }

        // Check Master-tier override rules verbatim (L16949-16956)
        if (drill.masterRuleText != null) {
            if ((state.fx2.mu[drill.id] ?: 0) == 1) {
                return UnlockRuleResult(met = true, text = "Master drill unlocked", coinCost = 0)
            }
            val condMet = when (drill.id) {
                "memo_10" -> state.bossCrests >= 8
                "iq_7" -> hasPassedStageInSection(state, DrillSection.IQ, 5)
                "conc_10" -> false
                "refl_9" -> state.streak >= 5 && hasPassedStageInSection(state, DrillSection.REFLEX, 4)
                "iq_8" -> state.flx.brain != null && state.flx.badgesUnlocked.size >= 10
                "conc_11" -> state.bossCrests >= 10
                else -> false
            }
            val alreadyPlayed = state.stageBestScore.keys.any { it.startsWith("${drill.id}_") }
            return UnlockRuleResult(
                met = condMet || alreadyPlayed,
                text = drill.masterRuleText,
                coinCost = drill.masterCoinCost ?: 0,
            )
        }

        val diff = getGameDifficulty(drill)
        val n = drill.num
        val prev = ALL_DRILLS.find { it.section == drill.section && it.num == n - 1 }
        val prevSt2 = prev != null && state.stagePassed[stageKey(prev.id, 2)] == true
        val prevStrongRuns = if (prev != null) {
            state.sessionHistory.count { it.gameId == prev.id && it.passed && it.scorePts >= 720 }
        } else 0

        val secIds = sectionDrills(drill.section).map { it.id }.toSet()
        val totalClears = state.stagePassed.entries.count { (k, v) ->
            v && secIds.any { id -> k.startsWith("${id}_") }
        }
        val highestStage = state.stagePassed.entries
            .filter { (k, v) -> v && secIds.any { id -> k.startsWith("${id}_") } }
            .maxOfOrNull { (k, _) -> k.substringAfterLast('_').toIntOrNull() ?: 1 } ?: 0
        val secRuns = state.sessionHistory.filter { it.section == drill.section.id }
        val avgAcc = if (secRuns.isNotEmpty()) secRuns.map { it.accuracyPct }.average().toInt() else 0
        val bossCleared = state.stagePassed.entries.any { (k, v) ->
            v && secIds.any { id -> k.startsWith("${id}_") } && ((k.substringAfterLast('_').toIntOrNull() ?: 0) % 5 == 0)
        }

        return when (n) {
            2 -> UnlockRuleResult(
                met = prevSt2 || prevStrongRuns >= 2,
                text = "Clear Stg 2 of #1 or score 720+ twice (${minOf(2, prevStrongRuns)}/2)",
                coinCost = diff.coinCost,
            )
            3 -> UnlockRuleResult(
                met = prevSt2 && totalClears >= 3,
                text = "Clear Stg 2 of #2 & 3 section stages (${minOf(3, totalClears)}/3)",
                coinCost = diff.coinCost,
            )
            4 -> UnlockRuleResult(
                met = highestStage >= 3 && avgAcc >= 72 && secRuns.size >= 3,
                text = "Reach Stg 3 in section & 72%+ avg acc ($avgAcc%)",
                coinCost = diff.coinCost,
            )
            5 -> UnlockRuleResult(
                met = prevSt2 && totalClears >= 6,
                text = "Clear Stg 2 of #4 & 6 section stages (${minOf(6, totalClears)}/6)",
                coinCost = diff.coinCost,
            )
            6 -> UnlockRuleResult(
                met = bossCleared || totalClears >= 8,
                text = "Beat a section Boss (Stg 5) or clear 8 stages (${minOf(8, totalClears)}/8)",
                coinCost = diff.coinCost,
            )
            else -> {
                val needClears = 8 + (n - 6) * 2
                val met = (totalClears >= needClears && avgAcc >= 76) || (state.bossCrests >= 2 && prevSt2)
                UnlockRuleResult(
                    met = met,
                    text = "Clear $needClears section stages (${minOf(needClears, totalClears)}/$needClears) & 76%+ acc",
                    coinCost = diff.coinCost,
                )
            }
        }
    }

    private fun hasPassedStageInSection(state: FocusLabState, section: DrillSection, minStage: Int): Boolean {
        val ids = sectionDrills(section).map { it.id }.toSet()
        return state.stagePassed.entries.any { (k, v) ->
            v && ids.any { id -> k.startsWith("${id}_") } &&
                (k.substringAfterLast('_').toIntOrNull() ?: 0) >= minStage
        }
    }

    fun getGameFrontierStage(drill: DrillDefinition, state: FocusLabState): Int {
        val existing = state.maxStageUnlocked[drill.id] ?: 0
        if (existing > 0) return existing
        if (getGameUnlockRule(drill, state).met) return 1
        return 0
    }

    fun supportedTwists(gameId: String, stage: Int): List<String> = when (gameId) {
        "conc_1" -> if (stage <= 2) listOf("MIRRORED_AXIS", "CAMOUFLAGE_DECAY") else listOf("COUNTER_ORBITAL", "CAMOUFLAGE_DECAY")
        "conc_5" -> when {
            stage <= 2 -> listOf("MIRRORED_AXIS", "CAMOUFLAGE_DECAY")
            stage == 3 -> listOf("CAMOUFLAGE_DECAY")
            else -> listOf("COUNTER_ORBITAL", "CAMOUFLAGE_DECAY")
        }
        "conc_2" -> if (stage < 5) listOf("TEMPO_SHIFT") else emptyList()
        "conc_3" -> if (stage <= 2) listOf("TEMPO_SHIFT") else emptyList()
        "conc_4" -> if (stage < 3) listOf("CAMOUFLAGE_DECAY") else emptyList()
        "conc_6" -> if (stage < 3) listOf("PHANTOM_DECOYS") else emptyList()
        "refl_1" -> listOf("DOUBLE_TAP_GUARD")
        "refl_2" -> if (stage < 4) listOf("DECOY_FLASH") else emptyList()
        "refl_3" -> listOf("POLARITY_INVERSION")
        "refl_4" -> listOf("ACCELERATING_CADENCE")
        "refl_5" -> if (stage < 3) listOf("ACCELERATING_CADENCE") else emptyList()
        "memo_1" -> listOf("AXIS_ROTATION_90")
        "memo_2" -> listOf("DISTRACTOR_INTERFERENCE")
        "memo_3" -> if (stage <= 4) listOf("N_BACK_DEPTH_UP") else emptyList()
        else -> emptyList()
    }

    fun synthesizeTwist(drill: DrillDefinition, stage: Int, state: FocusLabState): StageAiTwist? {
        if (stage <= 1) return null
        val allowed = supportedTwists(drill.id, stage)
        if (allowed.isEmpty()) return null
        val key = stageKey(drill.id, stage)
        val existing = state.stageAiTwists[key]
        if (existing != null && allowed.contains(existing.id)) return existing

        val pool = (AI_TWIST_CATALOG[drill.section] ?: emptyList()).filter { allowed.contains(it.id) }
        if (pool.isEmpty()) return null
        val ema = state.sectionSkillEMA[drill.section.id]
        val chosen = pool[(stage - 2) % pool.size]
        val accText = "${(ema?.acc ?: 72.0).toInt()}% EMA"
        return StageAiTwist(
            id = chosen.id,
            name = chosen.name,
            desc = chosen.desc,
            reason = "Calibrated to ${drill.section.displayName} ($accText).",
        )
    }

    val COACH_TIPS: Map<String, CoachTipSet> = mapOf(
        "memo_10" to CoachTipSet("Rehearse the last N positions as a short loop in your head.", "Decide at once, then tap before the next flash.", "Say each letter silently so the two streams stay separate."),
        "iq_7" to CoachTipSet("Find one unique corner of the shape and rotate just that.", "Count the cubes in each arm to rule out a mirror fast.", "A mirror shape has the same parts but reversed handedness."),
        "conc_10" to CoachTipSet("Don't stare at one orb; keep a soft wide focus.", "Memorize targets by position, then follow their paths.", "Track the centroid of your target group through occlusion walls."),
        "refl_9" to CoachTipSet("Tap slightly on the beat, not after you see the ring land.", "Count the beat out loud to hold the rhythm.", "When the ring vanishes, keep the last tempo steady."),
        "iq_8" to CoachTipSet("Use each peg result to rule out colors and positions.", "Change one thing at a time between guesses.", "Start with two colors twice to learn quickly."),
        "conc_11" to CoachTipSet("Read the rule label before looking at the number.", "Treat each rule change as a reset.", "OPPOSITE means tap the answer you would normally NOT pick."),
        "conc_1" to CoachTipSet("Keep your gaze on the center cell and use peripheral vision.", "Group numbers mentally in triplets to sweep faster.", "Avoid darting your eyes back to tiles you already cleared."),
        "refl_10" to CoachTipSet("Focus on the ink color shape, never pronounce the word.", "Reset posture before Block 3 incongruent conflict.", "Fast consistent taps minimize your Interference Cost."),
    )
}
