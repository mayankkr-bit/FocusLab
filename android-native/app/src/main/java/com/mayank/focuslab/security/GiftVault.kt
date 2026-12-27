package com.mayank.focuslab.security

import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.FocusLabStateStore
import com.mayank.focuslab.data.defaultMaxStageUnlocked

sealed interface GiftRedeemResult {
    data class Success(val message: String, val updatedState: FocusLabState, val celebrate: Boolean = true) : GiftRedeemResult
    data class Error(val message: String) : GiftRedeemResult
}

/**
 * Exact 1:1 port of `_flHashGift` and `redeemFLGiftCode` from www/index.html L15925-16020.
 * 7-round salted dual-hash vault with 5-fail / 60s lockout and cloud-synced `giftsUsed`.
 */
object GiftVault {
    private const val SALT_PREFIX = "FL@2026#SALT::"
    private const val SALT_SUFFIX = "::MK9"

    private sealed interface VaultReward {
        data class Coins(val amount: Int) : VaultReward
        data object UnlockAll : VaultReward
    }

    private val VAULT: Map<String, VaultReward> = mapOf(
        "3434911681863249" to VaultReward.Coins(1200),
        "bccfea93cf6868b5" to VaultReward.UnlockAll,
    )

    fun hashGiftCode(raw: String): String {
        val s = SALT_PREFIX + raw.trim().uppercase() + SALT_SUFFIX
        var h1 = 0x811c9dc5L and 0xFFFFFFFFL
        var h2 = 0x9e3779b1L and 0xFFFFFFFFL
        for (r in 0 until 7) {
            for (ch in s) {
                val c = ch.code.toLong() and 0xFFFFL
                h1 = (h1 xor c) and 0xFFFFFFFFL
                h1 = (h1 * 0x01000193L) and 0xFFFFFFFFL
                h2 = (h2 xor (c + (h1 and 0xFFL))) and 0xFFFFFFFFL
                h2 = (h2 * 0x85ebca6bL) and 0xFFFFFFFFL
                h2 = (h2 xor (h2 ushr 13)) and 0xFFFFFFFFL
            }
            h1 = (h1 xor (h2 ushr 7)) and 0xFFFFFFFFL
            h2 = (h2 xor (h1 ushr 11)) and 0xFFFFFFFFL
        }
        return h1.toString(16).padStart(8, '0') + h2.toString(16).padStart(8, '0')
    }

    suspend fun redeem(
        rawInput: String,
        store: FocusLabStateStore,
        currentState: FocusLabState,
    ): GiftRedeemResult {
        val code = rawInput.trim().uppercase()
        if (code.isEmpty()) {
            return GiftRedeemResult.Error("Please enter a gift code.")
        }

        val now = System.currentTimeMillis()
        val lockUntil = store.getGiftLockUntil()
        if (lockUntil > now) {
            val sec = ((lockUntil - now) + 999L) / 1000L
            return GiftRedeemResult.Error("Too many attempts. Try again in ${sec}s.")
        }

        val digest = hashGiftCode(code)
        val reward = VAULT[digest]
        if (reward == null) {
            store.recordGiftFailure()
            return GiftRedeemResult.Error("Invalid gift code.")
        }

        store.resetGiftFailures()
        val mergedUsed = LinkedHashMap<String, Long>()
        mergedUsed.putAll(store.getRedeemedGifts())
        currentState.giftsUsed.forEach { (k, v) -> if (!mergedUsed.containsKey(k)) mergedUsed[k] = v }

        if (mergedUsed.containsKey(digest)) {
            return GiftRedeemResult.Error("This gift code has already been redeemed.")
        }

        mergedUsed[digest] = now
        store.saveRedeemedGifts(mergedUsed)

        val updated = store.updateState { st ->
            when (reward) {
                is VaultReward.Coins -> st.copy(
                    coins = st.coins + reward.amount,
                    giftsUsed = st.giftsUsed + mergedUsed,
                )
                is VaultReward.UnlockAll -> {
                    val allIds = defaultMaxStageUnlocked().keys
                    val unlockedMap = st.maxStageUnlocked.toMutableMap()
                    val muMap = st.fx2.mu.toMutableMap()
                    allIds.forEach { id ->
                        muMap[id] = 1
                        unlockedMap[id] = maxOf(1, unlockedMap[id] ?: 0)
                    }
                    st.copy(
                        gauntletUnlocked = true,
                        maxStageUnlocked = unlockedMap,
                        fx2 = st.fx2.copy(mu = muMap),
                        giftsUsed = st.giftsUsed + mergedUsed,
                    )
                }
            }
        }

        val msg = when (reward) {
            is VaultReward.Coins -> "+${reward.amount} Coins added!"
            is VaultReward.UnlockAll -> "All drills & Gauntlet unlocked!"
        }
        return GiftRedeemResult.Success(msg, updated)
    }
}
