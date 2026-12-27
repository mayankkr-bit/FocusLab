package com.mayank.focuslab

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mayank.focuslab.ads.AdMobBannerBar
import com.mayank.focuslab.ads.AdMobManager
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.cloud.AuthResult
import com.mayank.focuslab.cloud.FirebaseSyncManager
import com.mayank.focuslab.data.AppTab
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.FocusLabStateStore
import com.mayank.focuslab.data.todayIsoDate
import com.mayank.focuslab.drills.ComboGauntletMode
import com.mayank.focuslab.drills.DailyBrainAgeExamModal
import com.mayank.focuslab.drills.DailySeededChallengeMode
import com.mayank.focuslab.engine.CognitiveMetricsEngine
import com.mayank.focuslab.engine.DrillCatalog
import com.mayank.focuslab.engine.DrillDefinition
import com.mayank.focuslab.engine.DrillSection
import com.mayank.focuslab.engine.EngagementEngine
import com.mayank.focuslab.engine.GameCompletionOutcome
import com.mayank.focuslab.engine.ScoringEngine
import com.mayank.focuslab.i18n.FocusLabStrings
import com.mayank.focuslab.notifications.ReminderReceiver
import com.mayank.focuslab.notifications.ReminderScheduler
import com.mayank.focuslab.security.AntiCopySurface
import com.mayank.focuslab.security.applyFlagSecure
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.FocusLabTheme
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import com.mayank.focuslab.ui.FocusLabAppShell
import com.mayank.focuslab.ui.FocusLabFlaskLogo
import com.mayank.focuslab.ui.OfflineScreen
import com.mayank.focuslab.ui.ProfileSetupScreen
import com.mayank.focuslab.ui.SplashScreen
import com.mayank.focuslab.ui.screens.ArenaScreen
import com.mayank.focuslab.ui.screens.BadgesModal
import com.mayank.focuslab.ui.screens.BriefingModal
import com.mayank.focuslab.ui.screens.DrillArenaLauncher
import com.mayank.focuslab.ui.screens.HubScreen
import com.mayank.focuslab.ui.screens.InsightsScreen
import com.mayank.focuslab.ui.screens.LeaderboardEntry
import com.mayank.focuslab.ui.screens.LeaderboardModal
import com.mayank.focuslab.ui.screens.OnboardingTourOverlay
import com.mayank.focuslab.ui.screens.PrivacyPolicyModal
import com.mayank.focuslab.ui.screens.RestTimerModal
import com.mayank.focuslab.ui.screens.ResultModal
import com.mayank.focuslab.ui.screens.SettingsScreen
import com.mayank.focuslab.ui.screens.ShopModal
import com.mayank.focuslab.ui.screens.ToastHost
import com.mayank.focuslab.ui.screens.TodayScreen
import com.mayank.focuslab.ui.screens.UnlockDrillModal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

private data class ActiveArenaRun(
    val drill: DrillDefinition,
    val stage: Int,
    val subLevel: Int,
    val practiceMode: Boolean,
)

private data class PendingResultView(
    val drill: DrillDefinition,
    val stage: Int,
    val subLevel: Int,
    val practiceMode: Boolean,
    val outcome: GameCompletionOutcome,
)

private data class UnlockPrompt(
    val drill: DrillDefinition,
    val coinCost: Int,
)

class MainActivity : ComponentActivity() {

    private lateinit var stateStore: FocusLabStateStore
    private lateinit var soundEngine: SoundHapticsEngine
    private lateinit var adMobManager: AdMobManager
    private lateinit var syncManager: FirebaseSyncManager

    private val pendingDeepLinkGameId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        stateStore = FocusLabStateStore(applicationContext)
        soundEngine = SoundHapticsEngine(applicationContext)
        adMobManager = AdMobManager(applicationContext)
        syncManager = FirebaseSyncManager(stateStore)

        pendingDeepLinkGameId.value = intent?.getStringExtra(ReminderReceiver.EXTRA_GAME_ID)
            ?.takeIf { it.isNotBlank() }

        setContent {
            val scope = rememberCoroutineScope()
            val state by stateStore.stateFlow.collectAsState(initial = FocusLabState())
            val lang by stateStore.langFlow.collectAsState(initial = "en")
            val soundOn by stateStore.isSoundEnabledFlow.collectAsState(initial = true)
            val loggedIn by stateStore.isLoggedInFlow.collectAsState(initial = false)
            val skippedLogin by stateStore.hasSkippedLoginFlow.collectAsState(initial = false)
            val flagSecure by stateStore.flagSecureFlow.collectAsState(initial = false)

            var showSplash by remember { mutableStateOf(true) }
            var isFirstLaunch by remember { mutableStateOf(true) }
            var offlineDismissed by remember { mutableStateOf(false) }
            var isOnline by remember { mutableStateOf(hasNetworkConnection()) }
            var currentTab by remember { mutableStateOf(AppTab.Today) }
            var userEmail by remember { mutableStateOf("") }
            var userUid by remember { mutableStateOf("") }
            var authBusy by remember { mutableStateOf(false) }

            // Modals & Active Modes
            var briefingDrill by remember { mutableStateOf<Pair<DrillDefinition, Int>?>(null) }
            var activeRun by remember { mutableStateOf<ActiveArenaRun?>(null) }
            var resultView by remember { mutableStateOf<PendingResultView?>(null) }
            var showGauntlet by remember { mutableStateOf(false) }
            var gauntletStep by remember { mutableStateOf("Gauntlet") }
            var gauntletTimer by remember { mutableStateOf("") }
            var showDailySeeded by remember { mutableStateOf(false) }
            var seededStep by remember { mutableStateOf("Daily Seeded") }
            var seededTimer by remember { mutableStateOf("") }
            var showBrainAgeExam by remember { mutableStateOf(false) }
            var showBadges by remember { mutableStateOf(false) }
            var showLeaderboard by remember { mutableStateOf(false) }
            var showShop by remember { mutableStateOf(false) }
            var showRestTimer by remember { mutableStateOf(false) }
            var showPrivacy by remember { mutableStateOf(false) }
            var showTour by remember { mutableStateOf(false) }
            var unlockPrompt by remember { mutableStateOf<UnlockPrompt?>(null) }

            // Leaderboard state
            var globalLb by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
            var dailyLb by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
            var lbLoading by remember { mutableStateOf(false) }
            var lbError by remember { mutableStateOf<String?>(null) }

            // Toast state
            var toastMessage by remember { mutableStateOf<String?>(null) }
            var toastNonce by remember { mutableIntStateOf(0) }
            val showToast: (String) -> Unit = { msg ->
                toastMessage = msg
                toastNonce++
            }

            LaunchedEffect(toastNonce) {
                if (toastMessage != null) {
                    delay(2600L)
                    toastMessage = null
                }
            }

            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) {
                    ReminderScheduler.scheduleAll(applicationContext, state)
                    showToast("Daily focus reminders enabled")
                }
            }

            val requestOsNotifIfNeeded: () -> Unit = {
                scope.launch {
                    if (!stateStore.hasAskedOsNotif()) {
                        stateStore.markOsNotifAsked()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReminderScheduler.scheduleAll(applicationContext, state)
                            }
                        } else {
                            ReminderScheduler.scheduleAll(applicationContext, state)
                        }
                    }
                }
            }

            val refreshLeaderboards: () -> Unit = {
                scope.launch {
                    lbLoading = true
                    lbError = null
                    val gRes = syncManager.fetchGlobalLeaderboard()
                    val dRes = syncManager.fetchDailyLeaderboard(todayIsoDate())
                    gRes.onSuccess { globalLb = it }
                    dRes.onSuccess { dailyLb = it }
                    if (gRes.isFailure && dRes.isFailure) {
                        lbError = gRes.exceptionOrNull()?.localizedMessage ?: "Unable to load leaderboard"
                    }
                    lbLoading = false
                }
            }

            val pushCloudSync: (FocusLabState, Boolean) -> Unit = { target, forcePush ->
                if (loggedIn && syncManager.currentUid != null && hasNetworkConnection()) {
                    scope.launch {
                        syncManager.syncUserState(target, forcePush = forcePush)
                    }
                }
            }

            val handleGoogleSignIn: () -> Unit = {
                if (!authBusy) {
                    authBusy = true
                    soundEngine.tap(0)
                    scope.launch {
                        when (val res = syncManager.signInWithGoogle(this@MainActivity)) {
                            is AuthResult.Success -> {
                                userEmail = res.email
                                userUid = res.uid
                                val syncRes = syncManager.syncUserState(state, forcePush = false)
                                ReminderScheduler.scheduleAll(applicationContext, syncRes.mergedState)
                                showToast(
                                    if (syncRes.pulledFromCloud) "Signed in · Cloud progress restored"
                                    else "Signed in as ${res.displayName}"
                                )
                            }
                            is AuthResult.Cancelled -> Unit
                            is AuthResult.Error -> showToast(res.message)
                        }
                        authBusy = false
                    }
                }
            }

            val handleWatchFreezeAd: () -> Unit = {
                if (state.streakFreezes >= EngagementEngine.MAX_FREEZES) {
                    showToast("Streak Freezes already full (${EngagementEngine.MAX_FREEZES}/${EngagementEngine.MAX_FREEZES})")
                } else {
                    adMobManager.showRewardedForFreeze(
                        activity = this@MainActivity,
                        onRewardEarned = {
                            soundEngine.celebrate(false)
                            scope.launch {
                                val next = stateStore.updateState {
                                    it.copy(streakFreezes = (it.streakFreezes + 1).coerceAtMost(EngagementEngine.MAX_FREEZES))
                                }
                                pushCloudSync(next, true)
                                showToast("+1 Streak Freeze earned!")
                            }
                        },
                        onUnavailable = { msg -> showToast(msg) },
                    )
                }
            }

            LaunchedEffect(Unit) {
                isFirstLaunch = stateStore.markSplashSeen()
                stateStore.getOrCreateDeviceId()
                val override = stateStore.getTestAdsOverride()
                adMobManager.initialize(override)
                userEmail = stateStore.getUserEmail()
                userUid = stateStore.getUserUid()
                if (syncManager.currentUid != null) {
                    userUid = syncManager.currentUid.orEmpty()
                    userEmail = syncManager.currentEmail ?: userEmail
                    if (hasNetworkConnection()) {
                        syncManager.syncUserState(state, forcePush = false)
                    }
                }
                ReminderScheduler.scheduleAll(applicationContext, state)
            }

            LaunchedEffect(soundOn) {
                soundEngine.enabled = soundOn
            }

            LaunchedEffect(flagSecure) {
                applyFlagSecure(flagSecure)
            }

            // Show onboarding tour once after user completes profile setup
            val readyForMainApp = !showSplash && (isOnline || offlineDismissed) && (loggedIn || skippedLogin) && (state.onboarded || state.profile.name.isNotBlank())
            LaunchedEffect(readyForMainApp, state.v15.tourDone) {
                if (readyForMainApp && !state.v15.tourDone && activeRun == null && !showGauntlet && !showDailySeeded && !showBrainAgeExam) {
                    showTour = true
                }
            }

            // Handle notification deep-link drill intent
            val deepLinkId by pendingDeepLinkGameId
            LaunchedEffect(readyForMainApp, deepLinkId) {
                if (readyForMainApp && !deepLinkId.isNullOrBlank()) {
                    val drill = DrillCatalog.BY_ID[deepLinkId]
                    pendingDeepLinkGameId.value = null
                    if (drill != null) {
                        val stage = DrillCatalog.getGameFrontierStage(drill, state).coerceAtLeast(1)
                        briefingDrill = drill to stage
                    }
                }
            }

            val inArena = activeRun != null || showGauntlet || showDailySeeded
            val rankInfo = remember(state) { CognitiveMetricsEngine.computeRank(state) }

            FocusLabTheme(
                themeId = state.theme,
                gradientConfig = state.btnGradient,
                langCode = lang,
                inArena = inArena,
            ) {
                AntiCopySurface {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            showSplash -> SplashScreen(
                                isFirstLaunch = isFirstLaunch,
                                onFinished = { showSplash = false },
                            )
                            !isOnline && !offlineDismissed -> OfflineScreen(
                                onRetry = { isOnline = hasNetworkConnection() },
                                onContinueOffline = { offlineDismissed = true },
                            )
                            !loggedIn && !skippedLogin -> LoginWelcomeScreen(
                                lang = lang,
                                busy = authBusy,
                                onContinueWithGoogle = handleGoogleSignIn,
                                onContinueAsGuest = {
                                    soundEngine.tap(1)
                                    scope.launch { stateStore.skipLoginAsGuest() }
                                },
                            )
                            !state.onboarded && state.profile.name.isBlank() -> ProfileSetupScreen(
                                initialProfile = state.profile,
                                onSave = { profile ->
                                    soundEngine.celebrate(false)
                                    scope.launch {
                                        val next = stateStore.updateState {
                                            it.copy(profile = profile, onboarded = true)
                                        }
                                        pushCloudSync(next, true)
                                        ReminderScheduler.scheduleAll(applicationContext, next)
                                    }
                                },
                                onSkip = {
                                    soundEngine.tap(0)
                                    scope.launch {
                                        val next = stateStore.updateState { it.copy(onboarded = true) }
                                        ReminderScheduler.scheduleAll(applicationContext, next)
                                    }
                                },
                            )
                            else -> {
                                val scrollState = rememberScrollState()
                                FocusLabAppShell(
                                    currentTab = currentTab,
                                    coins = state.coins,
                                    streak = state.streak,
                                    rankName = rankInfo.name,
                                    crests = state.bossCrests,
                                    langCode = lang,
                                    showScrollToTop = scrollState.value > 220,
                                    inArena = inArena,
                                    onSelectTab = {
                                        soundEngine.tap(0)
                                        currentTab = it
                                        scope.launch { scrollState.scrollTo(0) }
                                    },
                                    onOpenShop = {
                                        soundEngine.tap(1)
                                        showShop = true
                                    },
                                    onOpenCoach = {
                                        soundEngine.tap(2)
                                        val rec = EngagementEngine.coachAriaRecommendation(state)
                                        val stage = DrillCatalog.getGameFrontierStage(rec.drill, state).coerceAtLeast(1)
                                        briefingDrill = rec.drill to stage
                                        showToast("Coach Aria: ${rec.reason}")
                                    },
                                    onOpenSettings = {
                                        soundEngine.tap(0)
                                        currentTab = AppTab.Settings
                                        scope.launch { scrollState.scrollTo(0) }
                                    },
                                    onOpenLeaderboard = {
                                        soundEngine.tap(1)
                                        showLeaderboard = true
                                        refreshLeaderboards()
                                    },
                                    onOpenBadges = {
                                        soundEngine.tap(2)
                                        showBadges = true
                                    },
                                    onScrollToTop = {
                                        scope.launch { scrollState.animateScrollTo(0) }
                                    },
                                ) { contentModifier ->
                                    when {
                                        activeRun != null -> {
                                            val run = activeRun!!
                                            DrillArenaLauncher(
                                                drill = run.drill,
                                                stage = run.stage,
                                                subLevel = run.subLevel,
                                                practiceMode = run.practiceMode,
                                                state = state,
                                                sound = soundEngine,
                                                onExit = { activeRun = null },
                                                onMetricsComplete = { metrics ->
                                                    val completedRun = run
                                                    activeRun = null
                                                    scope.launch {
                                                        val currentHour = LocalTime.now().hour
                                                        val outcome = ScoringEngine.completeGame(state, metrics)
                                                        val withHour = outcome.updatedState.copy(
                                                            v15 = outcome.updatedState.v15.copy(
                                                                playHourCounts = outcome.updatedState.v15.playHourCounts.toMutableMap().apply {
                                                                    this[currentHour] = (this[currentHour] ?: 0) + 1
                                                                },
                                                            ),
                                                        )
                                                        val (finalState, newMedals) = EngagementEngine.claimNewStreakMedals(withHour)
                                                        stateStore.saveState(finalState)
                                                        ReminderScheduler.scheduleAll(applicationContext, finalState)
                                                        pushCloudSync(finalState, true)
                                                        if (newMedals.isNotEmpty()) {
                                                            showToast("Medal unlocked: ${newMedals.first().name}!")
                                                        }

                                                        adMobManager.maybeShowInterstitial(
                                                            activity = this@MainActivity,
                                                            completedCount = finalState.totalCompleted,
                                                        ) {
                                                            resultView = PendingResultView(
                                                                drill = completedRun.drill,
                                                                stage = completedRun.stage,
                                                                subLevel = completedRun.subLevel,
                                                                practiceMode = completedRun.practiceMode,
                                                                outcome = outcome.copy(updatedState = finalState),
                                                            )
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                        showGauntlet -> {
                                            ArenaScreen(
                                                title = "Combo Gauntlet",
                                                subtitle = "Sudden-Death Cross-Section Sprint",
                                                arenaSkin = state.cosmetics.activeSkin,
                                                particleStyle = state.cosmetics.activeParticle,
                                                bossMode = true,
                                                practiceMode = false,
                                                hudStep = gauntletStep,
                                                hudTimer = gauntletTimer,
                                                onExit = { showGauntlet = false },
                                            ) {
                                                ComboGauntletMode(
                                                    bestScore = state.gauntletBest,
                                                    sound = soundEngine,
                                                    onHudUpdate = { s, t ->
                                                        gauntletStep = s
                                                        gauntletTimer = t
                                                    },
                                                    onFinish = { score, earnedCoins ->
                                                        showGauntlet = false
                                                        scope.launch {
                                                            val next = stateStore.updateState {
                                                                it.copy(
                                                                    coins = it.coins + earnedCoins,
                                                                    gauntletBest = maxOf(it.gauntletBest, score),
                                                                    totalCompleted = it.totalCompleted + 1,
                                                                )
                                                            }
                                                            pushCloudSync(next, true)
                                                            ReminderScheduler.scheduleAll(applicationContext, next)
                                                            showToast("Gauntlet score: $score (+$earnedCoins coins)")
                                                        }
                                                    },
                                                    onExit = { showGauntlet = false },
                                                )
                                            }
                                        }
                                        showDailySeeded -> {
                                            val today = todayIsoDate()
                                            ArenaScreen(
                                                title = "Daily Seeded Challenge",
                                                subtitle = today,
                                                arenaSkin = state.cosmetics.activeSkin,
                                                particleStyle = state.cosmetics.activeParticle,
                                                bossMode = false,
                                                practiceMode = false,
                                                hudStep = seededStep,
                                                hudTimer = seededTimer,
                                                onExit = { showDailySeeded = false },
                                            ) {
                                                DailySeededChallengeMode(
                                                    dateStr = today,
                                                    existingRecord = state.dailySeeded[today],
                                                    sound = soundEngine,
                                                    onHudUpdate = { s, t ->
                                                        seededStep = s
                                                        seededTimer = t
                                                    },
                                                    onComplete = { record, rewardCoins ->
                                                        showDailySeeded = false
                                                        scope.launch {
                                                            val next = stateStore.updateState {
                                                                it.copy(
                                                                    coins = it.coins + rewardCoins,
                                                                    dailySeeded = it.dailySeeded + (today to record),
                                                                    totalCompleted = it.totalCompleted + 1,
                                                                )
                                                            }
                                                            pushCloudSync(next, true)
                                                            if (loggedIn && hasNetworkConnection()) {
                                                                syncManager.pushDailySeededScore(today, record.score, next)
                                                            }
                                                            ReminderScheduler.scheduleAll(applicationContext, next)
                                                            showToast("Daily Challenge: ${record.score} pts (+$rewardCoins coins)")
                                                        }
                                                    },
                                                    onExit = { showDailySeeded = false },
                                                )
                                            }
                                        }
                                        else -> {
                                            Column(modifier = contentModifier) {
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                        .verticalScroll(scrollState)
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    when (currentTab) {
                                                        AppTab.Today -> TodayScreen(
                                                            state = state,
                                                            onOpenDrill = { drill, stage ->
                                                                soundEngine.tap(0)
                                                                briefingDrill = drill to stage.coerceAtLeast(1)
                                                            },
                                                            onOpenBrainAgeExam = {
                                                                soundEngine.tap(1)
                                                                showBrainAgeExam = true
                                                            },
                                                            onOpenDailySeeded = {
                                                                soundEngine.tap(1)
                                                                showDailySeeded = true
                                                            },
                                                            onOpenComboGauntlet = {
                                                                soundEngine.tap(2)
                                                                showGauntlet = true
                                                            },
                                                            onClaimCheckIn = {
                                                                scope.launch {
                                                                    val (next, reward) = EngagementEngine.claimDailyCheckIn(state)
                                                                    if (reward != null) {
                                                                        soundEngine.celebrate(false)
                                                                        stateStore.saveState(next)
                                                                        pushCloudSync(next, true)
                                                                        showToast("Day ${reward.day} reward: ${reward.label}!")
                                                                    } else {
                                                                        showToast("Today's check-in already claimed")
                                                                    }
                                                                }
                                                            },
                                                            onBuyFreeze = {
                                                                scope.launch {
                                                                    val (next, ok) = EngagementEngine.buyStreakFreeze(state)
                                                                    if (ok) {
                                                                        soundEngine.celebrate(false)
                                                                        stateStore.saveState(next)
                                                                        pushCloudSync(next, true)
                                                                        showToast("+1 Streak Freeze purchased!")
                                                                    } else {
                                                                        showToast("Need ${EngagementEngine.FREEZE_COST} coins (max ${EngagementEngine.MAX_FREEZES})")
                                                                    }
                                                                }
                                                            },
                                                            onWatchFreezeAd = handleWatchFreezeAd,
                                                            onOpenRestTimer = {
                                                                soundEngine.tap(0)
                                                                showRestTimer = true
                                                            },
                                                            onOpenShop = {
                                                                soundEngine.tap(1)
                                                                showShop = true
                                                            },
                                                        )
                                                        AppTab.Concentration -> HubScreen(
                                                            section = DrillSection.CONCENTRATION,
                                                            state = state,
                                                            onOpenDrill = { drill, stage ->
                                                                soundEngine.tap(0)
                                                                briefingDrill = drill to stage.coerceAtLeast(1)
                                                            },
                                                            onRequestUnlock = { drill, cost ->
                                                                unlockPrompt = UnlockPrompt(drill, cost)
                                                            },
                                                        )
                                                        AppTab.Reflex -> HubScreen(
                                                            section = DrillSection.REFLEX,
                                                            state = state,
                                                            onOpenDrill = { drill, stage ->
                                                                soundEngine.tap(0)
                                                                briefingDrill = drill to stage.coerceAtLeast(1)
                                                            },
                                                            onRequestUnlock = { drill, cost ->
                                                                unlockPrompt = UnlockPrompt(drill, cost)
                                                            },
                                                        )
                                                        AppTab.Memory -> HubScreen(
                                                            section = DrillSection.MEMORY,
                                                            state = state,
                                                            onOpenDrill = { drill, stage ->
                                                                soundEngine.tap(0)
                                                                briefingDrill = drill to stage.coerceAtLeast(1)
                                                            },
                                                            onRequestUnlock = { drill, cost ->
                                                                unlockPrompt = UnlockPrompt(drill, cost)
                                                            },
                                                        )
                                                        AppTab.Iq -> HubScreen(
                                                            section = DrillSection.IQ,
                                                            state = state,
                                                            onOpenDrill = { drill, stage ->
                                                                soundEngine.tap(0)
                                                                briefingDrill = drill to stage.coerceAtLeast(1)
                                                            },
                                                            onRequestUnlock = { drill, cost ->
                                                                unlockPrompt = UnlockPrompt(drill, cost)
                                                            },
                                                        )
                                                        AppTab.Insights -> InsightsScreen(
                                                            state = state,
                                                            onToast = showToast,
                                                        )
                                                        AppTab.Settings -> SettingsScreen(
                                                            state = state,
                                                            lang = lang,
                                                            soundOn = soundOn,
                                                            flagSecure = flagSecure,
                                                            isLoggedIn = loggedIn,
                                                            userEmail = userEmail,
                                                            store = stateStore,
                                                            sound = soundEngine,
                                                            onSignInGoogle = handleGoogleSignIn,
                                                            onSignOut = {
                                                                scope.launch {
                                                                    syncManager.signOut(this@MainActivity)
                                                                    userEmail = ""
                                                                    userUid = ""
                                                                    showToast("Signed out to Guest mode")
                                                                }
                                                            },
                                                            onDeleteAccount = {
                                                                scope.launch {
                                                                    val res = syncManager.deleteAccountAndCloudData(this@MainActivity, state)
                                                                    if (res.isSuccess) {
                                                                        userEmail = ""
                                                                        userUid = ""
                                                                        showToast("Account and local data deleted")
                                                                    } else {
                                                                        showToast(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
                                                                    }
                                                                }
                                                            },
                                                            onOpenPrivacyPolicy = { showPrivacy = true },
                                                            onReplayTour = { showTour = true },
                                                            onWatchFreezeAd = handleWatchFreezeAd,
                                                            onToast = showToast,
                                                        )
                                                    }
                                                }
                                                // AdMob Banner strictly on outer screens ONLY (never inside active Arena)
                                                AdMobBannerBar(adUnitId = adMobManager.bannerAdUnitId)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // === Overlays & Modals ===
                        briefingDrill?.let { (drill, initialStage) ->
                            BriefingModal(
                                drill = drill,
                                initialStage = initialStage,
                                state = state,
                                onStart = { stage, subLevel, practiceMode ->
                                    soundEngine.tap(1)
                                    briefingDrill = null
                                    activeRun = ActiveArenaRun(drill, stage, subLevel, practiceMode)
                                },
                                onDismiss = { briefingDrill = null },
                            )
                        }

                        resultView?.let { rv ->
                            ResultModal(
                                drill = rv.drill,
                                outcome = rv.outcome,
                                onRetry = {
                                    soundEngine.tap(0)
                                    resultView = null
                                    activeRun = ActiveArenaRun(rv.drill, rv.stage, rv.subLevel, rv.practiceMode)
                                },
                                onNextStage = {
                                    soundEngine.tap(1)
                                    val nextStage = (rv.stage + 1).coerceAtMost(15)
                                    resultView = null
                                    activeRun = ActiveArenaRun(rv.drill, nextStage, rv.subLevel, rv.practiceMode)
                                },
                                onDone = {
                                    soundEngine.tap(0)
                                    resultView = null
                                },
                            )
                        }

                        if (showBrainAgeExam) {
                            DailyBrainAgeExamModal(
                                userName = state.profile.name,
                                chronoAge = state.profile.age,
                                lastRecord = state.flx.brainHistory.lastOrNull(),
                                sound = soundEngine,
                                onSaveRecord = { rec ->
                                    scope.launch {
                                        val next = stateStore.updateState {
                                            it.copy(
                                                flx = it.flx.copy(
                                                    brain = rec.brainAge,
                                                    brainHistory = (it.flx.brainHistory + rec).takeLast(30),
                                                ),
                                                coins = it.coins + 25,
                                            )
                                        }
                                        pushCloudSync(next, true)
                                        ReminderScheduler.scheduleAll(applicationContext, next)
                                        showToast("Brain Age saved: ${rec.brainAge.toInt()} yrs (+25 coins)")
                                    }
                                },
                                onDismiss = { showBrainAgeExam = false },
                            )
                        }

                        if (showBadges) {
                            BadgesModal(state = state, onDismiss = { showBadges = false })
                        }

                        if (showLeaderboard) {
                            LeaderboardModal(
                                globalEntries = globalLb,
                                dailyEntries = dailyLb,
                                loading = lbLoading,
                                errorText = lbError,
                                myUid = userUid.ifBlank { syncManager.currentUid.orEmpty() },
                                onRefresh = refreshLeaderboards,
                                onDismiss = { showLeaderboard = false },
                            )
                        }

                        if (showShop) {
                            ShopModal(
                                state = state,
                                onBuyOrEquip = { item ->
                                    scope.launch {
                                        val next = EngagementEngine.buyOrEquipCosmetic(state, item)
                                        if (next != state) {
                                            soundEngine.celebrate(false)
                                            stateStore.saveState(next)
                                            pushCloudSync(next, true)
                                            showToast("${item.name} equipped!")
                                        } else {
                                            showToast("Need ${item.cost} coins for ${item.name}")
                                        }
                                    }
                                },
                                onBuyFreeze = {
                                    scope.launch {
                                        val (next, ok) = EngagementEngine.buyStreakFreeze(state)
                                        if (ok) {
                                            soundEngine.celebrate(false)
                                            stateStore.saveState(next)
                                            pushCloudSync(next, true)
                                            showToast("+1 Streak Freeze purchased!")
                                        } else {
                                            showToast("Need ${EngagementEngine.FREEZE_COST} coins (max ${EngagementEngine.MAX_FREEZES})")
                                        }
                                    }
                                },
                                onDismiss = { showShop = false },
                            )
                        }

                        if (showRestTimer) {
                            RestTimerModal(onDismiss = { showRestTimer = false })
                        }

                        unlockPrompt?.let { prompt ->
                            UnlockDrillModal(
                                drill = prompt.drill,
                                coinCost = prompt.coinCost,
                                currentCoins = state.coins,
                                onConfirmUnlock = {
                                    scope.launch {
                                        if (state.coins >= prompt.coinCost) {
                                            soundEngine.celebrate(false)
                                            val next = stateStore.updateState {
                                                it.copy(
                                                    coins = it.coins - prompt.coinCost,
                                                    maxStageUnlocked = it.maxStageUnlocked + (prompt.drill.id to 1),
                                                )
                                            }
                                            pushCloudSync(next, true)
                                            showToast("${prompt.drill.title} unlocked!")
                                            unlockPrompt = null
                                            briefingDrill = prompt.drill to 1
                                        } else {
                                            showToast("Not enough coins")
                                        }
                                    }
                                },
                                onDismiss = { unlockPrompt = null },
                            )
                        }

                        if (showPrivacy) {
                            PrivacyPolicyModal(onDismiss = { showPrivacy = false })
                        }

                        if (showTour) {
                            OnboardingTourOverlay(
                                onFinish = {
                                    showTour = false
                                    scope.launch {
                                        stateStore.updateState {
                                            it.copy(v15 = it.v15.copy(tourDone = true))
                                        }
                                    }
                                    requestOsNotifIfNeeded()
                                },
                            )
                        }

                        ToastHost(
                            message = toastMessage,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 86.dp),
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkGameId.value = intent.getStringExtra(ReminderReceiver.EXTRA_GAME_ID)
            ?.takeIf { it.isNotBlank() }
    }

    private fun hasNetworkConnection(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

@Composable
private fun LoginWelcomeScreen(
    lang: String,
    busy: Boolean,
    onContinueWithGoogle: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val colors = FL.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .padding(horizontal = 24.dp, vertical = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 340.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SurfaceCard(
                cornerRadius = 26.dp,
                modifier = Modifier.size(88.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FocusLabFlaskLogo(
                        modifier = Modifier.size(52.dp),
                        accentColor = colors.accent,
                        strokeColor = colors.textMain,
                        fillColor = colors.bgCard,
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "FocusLab",
                fontFamily = PlusJakartaSans,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textMain,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sign in to save your IQ scores, streaks, and brain training progress across devices.",
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                color = colors.textSub,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )
            Spacer(modifier = Modifier.height(28.dp))
            TactileButton(
                onClick = { if (!busy) onContinueWithGoogle() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = if (busy) "Signing in…" else FocusLabStrings.t("Continue with Google", lang),
                    fontFamily = PlusJakartaSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = FocusLabStrings.t("Continue as Guest →", lang),
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSub,
                modifier = Modifier
                    .padding(8.dp)
                    .clickableNoRipple(onContinueAsGuest),
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = FocusLabStrings.t("Secure sign-in powered by Google Firebase", lang),
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMut,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    return this.then(
        Modifier.clickable(interactionSource = src, indication = null, onClick = onClick)
    )
}
