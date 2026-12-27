package com.mayank.focuslab.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.focusLabDataStore: DataStore<Preferences> by preferencesDataStore(name = "focuslab_prefs")

/**
 * Persists all 19 exact FocusLab storage keys in Jetpack DataStore with separate
 * Guest (`fl_guest_data`) vs Signed-In email-keyed (`fl_acct_data_<email>`) state slots.
 */
class FocusLabStateStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    object Keys {
        val TRAINER_V1 = stringPreferencesKey("focuslab_trainer_v1")
        val LEGACY_V9 = stringPreferencesKey("focusly_consumer_v9")
        val GUEST_DATA = stringPreferencesKey("fl_guest_data")
        val LOGGED_IN = stringPreferencesKey("fl_logged_in")
        val SKIPPED_LOGIN = stringPreferencesKey("fl_skipped_login")
        val USER_EMAIL = stringPreferencesKey("fl_user_email")
        val USER_NAME = stringPreferencesKey("fl_user_name")
        val USER_UID = stringPreferencesKey("fl_user_uid")
        val DEVICE_ID = stringPreferencesKey("fl_device_id")
        val TEST_ADS = stringPreferencesKey("fl_test_ads")
        val SPLASH_SEEN = stringPreferencesKey("fl_splash_seen")
        val OS_NOTIF_ASKED = stringPreferencesKey("fl_os_notif_asked")
        val REDEEMED_GIFTS = stringPreferencesKey("fl_redeemed_gifts")
        val GIFT_FAILS = intPreferencesKey("fl_gift_fails")
        val GIFT_LOCK = longPreferencesKey("fl_gift_lock")
        val MUTED = stringPreferencesKey("focuslab_muted")
        val HAPTICS = stringPreferencesKey("focuslab_haptics")
        val LANG = stringPreferencesKey("focuslab_lang")
        val LANG_CHOSEN = booleanPreferencesKey("focuslab_lang_chosen")
        val FLAG_SECURE = booleanPreferencesKey("fl_flag_secure")

        fun accountSlot(email: String) =
            stringPreferencesKey("fl_acct_data_${email.trim().lowercase()}")
    }

    val stateFlow: Flow<FocusLabState> = context.focusLabDataStore.data.map { prefs ->
        decodeState(prefs)
    }

    val langFlow: Flow<String> = context.focusLabDataStore.data.map { prefs ->
        prefs[Keys.LANG] ?: "en"
    }

    val isSoundEnabledFlow: Flow<Boolean> = context.focusLabDataStore.data.map { prefs ->
        prefs[Keys.MUTED] != "1"
    }

    val isLoggedInFlow: Flow<Boolean> = context.focusLabDataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN] == "1"
    }

    val hasSkippedLoginFlow: Flow<Boolean> = context.focusLabDataStore.data.map { prefs ->
        prefs[Keys.SKIPPED_LOGIN] == "1"
    }

    val flagSecureFlow: Flow<Boolean> = context.focusLabDataStore.data.map { prefs ->
        prefs[Keys.FLAG_SECURE] ?: false
    }

    private fun decodeState(prefs: Preferences): FocusLabState {
        val email = prefs[Keys.USER_EMAIL]?.trim()?.lowercase().orEmpty()
        val loggedIn = prefs[Keys.LOGGED_IN] == "1"
        val raw = if (loggedIn && email.isNotEmpty()) {
            prefs[Keys.accountSlot(email)] ?: prefs[Keys.TRAINER_V1] ?: prefs[Keys.LEGACY_V9]
        } else {
            prefs[Keys.GUEST_DATA] ?: prefs[Keys.TRAINER_V1] ?: prefs[Keys.LEGACY_V9]
        }
        return if (raw.isNullOrBlank()) {
            FocusLabState()
        } else {
            runCatching { json.decodeFromString<FocusLabState>(raw) }
                .getOrElse { FocusLabState() }
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val existing = context.focusLabDataStore.data.first()[Keys.DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing
        val created = "and_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        context.focusLabDataStore.edit { it[Keys.DEVICE_ID] = created }
        return created
    }

    suspend fun saveState(state: FocusLabState) {
        val encoded = json.encodeToString(state)
        context.focusLabDataStore.edit { prefs ->
            prefs[Keys.TRAINER_V1] = encoded
            val email = prefs[Keys.USER_EMAIL]?.trim()?.lowercase().orEmpty()
            val loggedIn = prefs[Keys.LOGGED_IN] == "1"
            if (loggedIn && email.isNotEmpty()) {
                prefs[Keys.accountSlot(email)] = encoded
            } else {
                prefs[Keys.GUEST_DATA] = encoded
            }
        }
    }

    suspend fun updateState(transform: (FocusLabState) -> FocusLabState): FocusLabState {
        var nextState = FocusLabState()
        context.focusLabDataStore.edit { prefs ->
            val current = decodeState(prefs)
            nextState = transform(current)
            val encoded = json.encodeToString(nextState)
            prefs[Keys.TRAINER_V1] = encoded
            val email = prefs[Keys.USER_EMAIL]?.trim()?.lowercase().orEmpty()
            if (prefs[Keys.LOGGED_IN] == "1" && email.isNotEmpty()) {
                prefs[Keys.accountSlot(email)] = encoded
            } else {
                prefs[Keys.GUEST_DATA] = encoded
            }
        }
        return nextState
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.focusLabDataStore.edit { prefs ->
            prefs[Keys.MUTED] = if (enabled) "0" else "1"
            prefs[Keys.HAPTICS] = if (enabled) "1" else "0"
            val updated = decodeState(prefs).copy(
                soundPack = if (enabled) "glass" else "silent",
                haptics = enabled,
                v15 = decodeState(prefs).v15.copy(
                    soundTheme = if (enabled) "soft" else "silent",
                    hapticTheme = if (enabled) "soft" else "silent",
                ),
            )
            val encoded = json.encodeToString(updated)
            prefs[Keys.TRAINER_V1] = encoded
            val email = prefs[Keys.USER_EMAIL]?.trim()?.lowercase().orEmpty()
            if (prefs[Keys.LOGGED_IN] == "1" && email.isNotEmpty()) {
                prefs[Keys.accountSlot(email)] = encoded
            } else {
                prefs[Keys.GUEST_DATA] = encoded
            }
        }
    }

    suspend fun setLanguage(code: String) {
        context.focusLabDataStore.edit {
            it[Keys.LANG] = code
            it[Keys.LANG_CHOSEN] = true
        }
    }

    suspend fun markSplashSeen(): Boolean {
        var first = false
        context.focusLabDataStore.edit { prefs ->
            first = prefs[Keys.SPLASH_SEEN] != "1"
            prefs[Keys.SPLASH_SEEN] = "1"
        }
        return first
    }

    suspend fun hasAskedOsNotif(): Boolean =
        context.focusLabDataStore.data.first()[Keys.OS_NOTIF_ASKED] == "1"

    suspend fun markOsNotifAsked() {
        context.focusLabDataStore.edit { it[Keys.OS_NOTIF_ASKED] = "1" }
    }

    suspend fun skipLoginAsGuest() {
        context.focusLabDataStore.edit { prefs ->
            prefs[Keys.SKIPPED_LOGIN] = "1"
            val guestRaw = prefs[Keys.GUEST_DATA]
            if (!guestRaw.isNullOrBlank()) {
                prefs[Keys.TRAINER_V1] = guestRaw
            }
        }
    }

    suspend fun switchSignedInAccount(uid: String, email: String, displayName: String) {
        val normEmail = email.trim().lowercase()
        context.focusLabDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN] = "1"
            prefs.remove(Keys.SKIPPED_LOGIN)
            prefs[Keys.USER_UID] = uid
            prefs[Keys.USER_EMAIL] = normEmail
            prefs[Keys.USER_NAME] = displayName
            val acctRaw = prefs[Keys.accountSlot(normEmail)]
            if (!acctRaw.isNullOrBlank()) {
                prefs[Keys.TRAINER_V1] = acctRaw
            } else {
                val fresh = json.encodeToString(FocusLabState())
                prefs[Keys.accountSlot(normEmail)] = fresh
                prefs[Keys.TRAINER_V1] = fresh
            }
        }
    }

    suspend fun signOutToGuest() {
        context.focusLabDataStore.edit { prefs ->
            prefs.remove(Keys.LOGGED_IN)
            prefs.remove(Keys.USER_UID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            val guestRaw = prefs[Keys.GUEST_DATA] ?: json.encodeToString(FocusLabState())
            prefs[Keys.TRAINER_V1] = guestRaw
        }
    }

    suspend fun wipeAllAccountData() {
        context.focusLabDataStore.edit { prefs ->
            val email = prefs[Keys.USER_EMAIL]?.trim()?.lowercase().orEmpty()
            if (email.isNotEmpty()) prefs.remove(Keys.accountSlot(email))
            prefs.remove(Keys.LOGGED_IN)
            prefs.remove(Keys.USER_UID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            val fresh = json.encodeToString(FocusLabState())
            prefs[Keys.GUEST_DATA] = fresh
            prefs[Keys.TRAINER_V1] = fresh
        }
    }

    suspend fun setFlagSecure(enabled: Boolean) {
        context.focusLabDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun getRedeemedGifts(): Map<String, Long> {
        val raw = context.focusLabDataStore.data.first()[Keys.REDEEMED_GIFTS] ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Long>>(raw) }.getOrElse { emptyMap() }
    }

    suspend fun saveRedeemedGifts(used: Map<String, Long>) {
        context.focusLabDataStore.edit {
            it[Keys.REDEEMED_GIFTS] = json.encodeToString(used)
        }
    }

    suspend fun getGiftLockUntil(): Long =
        context.focusLabDataStore.data.first()[Keys.GIFT_LOCK] ?: 0L

    suspend fun recordGiftFailure(): Long {
        var lockUntil = 0L
        context.focusLabDataStore.edit { prefs ->
            val fails = (prefs[Keys.GIFT_FAILS] ?: 0) + 1
            if (fails >= 5) {
                lockUntil = System.currentTimeMillis() + 60_000L
                prefs[Keys.GIFT_LOCK] = lockUntil
                prefs[Keys.GIFT_FAILS] = 0
            } else {
                prefs[Keys.GIFT_FAILS] = fails
            }
        }
        return lockUntil
    }

    suspend fun resetGiftFailures() {
        context.focusLabDataStore.edit { prefs ->
            prefs[Keys.GIFT_FAILS] = 0
        }
    }

    suspend fun getUserEmail(): String =
        context.focusLabDataStore.data.first()[Keys.USER_EMAIL].orEmpty()

    suspend fun getUserUid(): String =
        context.focusLabDataStore.data.first()[Keys.USER_UID].orEmpty()

    suspend fun getUserName(): String =
        context.focusLabDataStore.data.first()[Keys.USER_NAME].orEmpty()

    suspend fun getTestAdsOverride(): String? =
        context.focusLabDataStore.data.first()[Keys.TEST_ADS]
}
