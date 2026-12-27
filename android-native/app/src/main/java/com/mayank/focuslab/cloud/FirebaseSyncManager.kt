package com.mayank.focuslab.cloud

import android.app.Activity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.FocusLabStateStore
import com.mayank.focuslab.data.todayIsoDate
import com.mayank.focuslab.engine.CognitiveMetricsEngine
import com.mayank.focuslab.ui.screens.LeaderboardEntry
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class AuthResult {
    data class Success(val uid: String, val email: String, val displayName: String) : AuthResult()
    data class Cancelled(val message: String = "Sign-in cancelled") : AuthResult()
    data class Error(val message: String) : AuthResult()
}

data class SyncOutcome(
    val mergedState: FocusLabState,
    val pulledFromCloud: Boolean,
    val error: String? = null,
)

/**
 * Firebase Auth (Credential Manager Google Sign-In) + Cloud Firestore sync.
 * Exact project: `focuslab-28ac8`
 * Exact paths:
 *  - `users/{uid}`
 *  - `leaderboard/{uid}`
 *  - `usernames/{key}`
 *  - `daily/{ymd}/scores/{uid}`
 */
class FirebaseSyncManager(private val store: FocusLabStateStore) {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    val currentUid: String? get() = auth.currentUser?.uid
    val currentEmail: String? get() = auth.currentUser?.email
    val currentDisplayName: String? get() = auth.currentUser?.displayName

    suspend fun signInWithGoogle(activity: Activity): AuthResult {
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(WEB_OAUTH_CLIENT_ID)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authRes = auth.signInWithCredential(firebaseCred).await()
                val user = authRes.user
                    ?: return AuthResult.Error("Google sign-in returned no user account.")
                val uid = user.uid
                val email = user.email.orEmpty().trim().lowercase()
                val displayName = user.displayName
                    ?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { "Player" }
                store.switchSignedInAccount(uid = uid, email = email, displayName = displayName)
                AuthResult.Success(uid = uid, email = email, displayName = displayName)
            } else {
                AuthResult.Error("Unsupported sign-in credential type.")
            }
        } catch (_: GetCredentialCancellationException) {
            AuthResult.Cancelled()
        } catch (t: Throwable) {
            AuthResult.Error(t.localizedMessage ?: "Google sign-in failed.")
        }
    }

    suspend fun signOut(activity: Activity) {
        runCatching { auth.signOut() }
        runCatching {
            CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
        }
        store.signOutToGuest()
    }

    /**
     * Conflict-safe pull-before-push sync for `users/{uid}` and `leaderboard/{uid}`.
     */
    suspend fun syncUserState(localState: FocusLabState, forcePush: Boolean = false): SyncOutcome {
        val user = auth.currentUser ?: return SyncOutcome(localState, pulledFromCloud = false)
        val uid = user.uid
        return try {
            val docRef = db.collection(COL_USERS).document(uid)
            val snap = docRef.get().await()
            var effective = localState
            var pulled = false

            if (snap.exists() && !forcePush) {
                val remotePayload = snap.getString("payload")
                val remoteState = remotePayload?.let {
                    runCatching { json.decodeFromString<FocusLabState>(it) }.getOrNull()
                }
                if (remoteState != null && isRemoteNewerOrRicher(remoteState, localState)) {
                    effective = remoteState
                    pulled = true
                    store.saveState(effective)
                }
            }

            pushUserAndLeaderboard(uid, effective)
            SyncOutcome(mergedState = effective, pulledFromCloud = pulled)
        } catch (t: Throwable) {
            SyncOutcome(
                mergedState = localState,
                pulledFromCloud = false,
                error = t.localizedMessage ?: "Cloud sync unavailable",
            )
        }
    }

    private fun isRemoteNewerOrRicher(remote: FocusLabState, local: FocusLabState): Boolean {
        if (remote.totalCompleted != local.totalCompleted) {
            return remote.totalCompleted > local.totalCompleted
        }
        if (remote.sessionHistory.size != local.sessionHistory.size) {
            return remote.sessionHistory.size > local.sessionHistory.size
        }
        val remoteClears = remote.stagePassed.values.count { it }
        val localClears = local.stagePassed.values.count { it }
        if (remoteClears != localClears) return remoteClears > localClears
        return remote.coins > local.coins
    }

    suspend fun pushUserAndLeaderboard(uid: String, state: FocusLabState) {
        val now = System.currentTimeMillis()
        val encoded = json.encodeToString(state)
        val userDoc = mapOf(
            "payload" to encoded,
            "updatedAt" to now,
            "coins" to state.coins,
            "streak" to state.streak,
            "totalCompleted" to state.totalCompleted,
            "bossCrests" to state.bossCrests,
            "theme" to state.theme,
            "name" to state.profile.name.ifBlank { currentDisplayName ?: "Player" },
            "email" to currentEmail.orEmpty(),
        )
        db.collection(COL_USERS).document(uid).set(userDoc, SetOptions.merge()).await()

        val rankInfo = CognitiveMetricsEngine.computeRank(state)
        val totalClears = state.stagePassed.values.count { it }
        val avgScore = if (state.sessionHistory.isNotEmpty()) {
            state.sessionHistory.takeLast(20).map { it.scorePts }.average().toInt()
        } else 0
        val leaderboardScore = (totalClears * 120) + (state.bossCrests * 250) + (avgScore) + (state.streak * 15)
        val displayName = state.cloudUsername
            ?.takeIf { it.isNotBlank() }
            ?: state.profile.name.takeIf { it.isNotBlank() }
            ?: currentDisplayName?.takeIf { it.isNotBlank() }
            ?: "Player"

        val lbDoc = mapOf(
            "uid" to uid,
            "name" to displayName.take(24),
            "score" to leaderboardScore,
            "streak" to state.streak,
            "rankName" to rankInfo.name,
            "bossCrests" to state.bossCrests,
            "updatedAt" to now,
        )
        db.collection(COL_LEADERBOARD).document(uid).set(lbDoc, SetOptions.merge()).await()

        val handle = normalizeUsernameKey(displayName)
        if (handle.length >= 3) {
            runCatching {
                val uRef = db.collection(COL_USERNAMES).document(handle)
                val uSnap = uRef.get().await()
                if (!uSnap.exists() || uSnap.getString("uid") == uid) {
                    uRef.set(
                        mapOf("uid" to uid, "name" to displayName.take(24), "updatedAt" to now),
                        SetOptions.merge(),
                    ).await()
                }
            }
        }
    }

    suspend fun pushDailySeededScore(dateStr: String, score: Int, state: FocusLabState) {
        val uid = auth.currentUser?.uid ?: return
        val displayName = state.cloudUsername
            ?.takeIf { it.isNotBlank() }
            ?: state.profile.name.takeIf { it.isNotBlank() }
            ?: currentDisplayName?.takeIf { it.isNotBlank() }
            ?: "Player"
        val rankName = CognitiveMetricsEngine.computeRank(state).name
        runCatching {
            val docRef = db.collection(COL_DAILY)
                .document(dateStr)
                .collection("scores")
                .document(uid)
            docRef.set(
                mapOf(
                    "uid" to uid,
                    "name" to displayName.take(24),
                    "score" to score,
                    "streak" to state.streak,
                    "rankName" to rankName,
                    "updatedAt" to System.currentTimeMillis(),
                ),
                SetOptions.merge(),
            ).await()
        }
    }

    suspend fun fetchGlobalLeaderboard(limit: Long = 50L): Result<List<LeaderboardEntry>> =
        runCatching {
            val snap = db.collection(COL_LEADERBOARD)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                val score = (doc.getLong("score") ?: 0L).toInt()
                val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Player"
                LeaderboardEntry(
                    uid = doc.getString("uid") ?: doc.id,
                    name = name,
                    score = score,
                    streak = (doc.getLong("streak") ?: 0L).toInt(),
                    rankName = doc.getString("rankName") ?: "Novice",
                )
            }
        }

    suspend fun fetchDailyLeaderboard(
        dateStr: String = todayIsoDate(),
        limit: Long = 50L,
    ): Result<List<LeaderboardEntry>> = runCatching {
        val snap = db.collection(COL_DAILY)
            .document(dateStr)
            .collection("scores")
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
        snap.documents.mapNotNull { doc ->
            val score = (doc.getLong("score") ?: 0L).toInt()
            val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "Player"
            LeaderboardEntry(
                uid = doc.getString("uid") ?: doc.id,
                name = name,
                score = score,
                streak = (doc.getLong("streak") ?: 0L).toInt(),
                rankName = doc.getString("rankName") ?: "Novice",
            )
        }
    }

    suspend fun deleteAccountAndCloudData(activity: Activity, state: FocusLabState): Result<Unit> =
        runCatching {
            val user = auth.currentUser
            val uid = user?.uid
            if (!uid.isNullOrBlank()) {
                runCatching { db.collection(COL_USERS).document(uid).delete().await() }
                runCatching { db.collection(COL_LEADERBOARD).document(uid).delete().await() }
                runCatching {
                    db.collection(COL_DAILY)
                        .document(todayIsoDate())
                        .collection("scores")
                        .document(uid)
                        .delete()
                        .await()
                }
                val handle = normalizeUsernameKey(
                    state.cloudUsername ?: state.profile.name
                )
                if (handle.length >= 3) {
                    runCatching {
                        val ref = db.collection(COL_USERNAMES).document(handle)
                        if (ref.get().await().getString("uid") == uid) {
                            ref.delete().await()
                        }
                    }
                }
            }
            if (user != null) {
                runCatching { user.delete().await() }
                runCatching { auth.signOut() }
            }
            runCatching {
                CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
            }
            store.wipeAllAccountData()
        }

    private fun normalizeUsernameKey(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(24)

    companion object {
        const val WEB_OAUTH_CLIENT_ID =
            "1008925709123-opapq62krqmnpbm5so84b82raa5kd9kf.apps.googleusercontent.com"
        const val COL_USERS = "users"
        const val COL_LEADERBOARD = "leaderboard"
        const val COL_USERNAMES = "usernames"
        const val COL_DAILY = "daily"
    }
}
