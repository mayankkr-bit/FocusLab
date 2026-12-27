package com.mayank.focuslab

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.audio.SoundHapticsEngine
import com.mayank.focuslab.data.AppTab
import com.mayank.focuslab.data.FocusLabState
import com.mayank.focuslab.data.FocusLabStateStore
import com.mayank.focuslab.i18n.FocusLabStrings
import com.mayank.focuslab.security.AntiCopySurface
import com.mayank.focuslab.security.GiftRedeemResult
import com.mayank.focuslab.security.GiftVault
import com.mayank.focuslab.security.applyFlagSecure
import com.mayank.focuslab.theme.BTN_GRAD_PRESETS
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.FocusLabPalettes
import com.mayank.focuslab.theme.FocusLabTheme
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import com.mayank.focuslab.ui.FocusLabAppShell
import com.mayank.focuslab.ui.FocusLabFlaskLogo
import com.mayank.focuslab.ui.GradientStudioCard
import com.mayank.focuslab.ui.OfflineScreen
import com.mayank.focuslab.ui.ProfileSetupScreen
import com.mayank.focuslab.ui.SplashScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var stateStore: FocusLabStateStore
    private lateinit var soundEngine: SoundHapticsEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        stateStore = FocusLabStateStore(applicationContext)
        soundEngine = SoundHapticsEngine(applicationContext)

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

            LaunchedEffect(Unit) {
                isFirstLaunch = stateStore.markSplashSeen()
                stateStore.getOrCreateDeviceId()
            }
            LaunchedEffect(soundOn) {
                soundEngine.enabled = soundOn
            }
            LaunchedEffect(flagSecure) {
                applyFlagSecure(flagSecure)
            }

            FocusLabTheme(
                themeId = state.theme,
                gradientConfig = state.btnGradient,
                langCode = lang,
                inArena = false,
            ) {
                AntiCopySurface {
                    when {
                        showSplash -> SplashScreen(
                            isFirstLaunch = isFirstLaunch,
                            onFinished = { showSplash = false },
                        )
                        !isOnline && !offlineDismissed -> OfflineScreen(
                            onRetry = {
                                isOnline = hasNetworkConnection()
                            },
                            onContinueOffline = {
                                offlineDismissed = true
                            },
                        )
                        !loggedIn && !skippedLogin -> LoginWelcomeScreen(
                            lang = lang,
                            onContinueWithGoogle = {
                                soundEngine.tap(0)
                                // Phase 8 wires Credential Manager + Firebase Auth
                            },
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
                                    stateStore.updateState {
                                        it.copy(profile = profile, onboarded = true)
                                    }
                                }
                            },
                            onSkip = {
                                soundEngine.tap(0)
                                scope.launch {
                                    stateStore.updateState { it.copy(onboarded = true) }
                                }
                            },
                        )
                        else -> {
                            val scrollState = rememberScrollState()
                            FocusLabAppShell(
                                currentTab = currentTab,
                                coins = state.coins,
                                streak = state.streak,
                                rankName = "Novice",
                                crests = state.bossCrests,
                                langCode = lang,
                                showScrollToTop = scrollState.value > 220,
                                inArena = false,
                                onSelectTab = {
                                    soundEngine.tap(0)
                                    currentTab = it
                                },
                                onOpenShop = { soundEngine.tap(1) },
                                onOpenCoach = { soundEngine.tap(2) },
                                onOpenSettings = {
                                    soundEngine.tap(0)
                                    currentTab = AppTab.Settings
                                },
                                onOpenLeaderboard = { soundEngine.tap(1) },
                                onOpenBadges = { soundEngine.tap(2) },
                                onScrollToTop = {
                                    scope.launch { scrollState.animateScrollTo(0) }
                                },
                            ) { modifier ->
                                Column(
                                    modifier = modifier
                                        .verticalScroll(scrollState)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (currentTab == AppTab.Settings) {
                                        Phase2SettingsPreview(
                                            state = state,
                                            lang = lang,
                                            soundOn = soundOn,
                                            flagSecure = flagSecure,
                                            store = stateStore,
                                            sound = soundEngine,
                                        )
                                    } else {
                                        SurfaceCard(modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(18.dp)) {
                                                Text(
                                                    text = FocusLabStrings.t(currentTab.labelKey, lang),
                                                    fontFamily = PlusJakartaSans,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = FL.colors.textMain,
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Phase 2 foundation active — 8 themes, Gradient Studio, Sound/Haptics, DataStore, Gift Vault, and 13 languages ready. Core engines arrive in Phase 3.",
                                                    fontFamily = PlusJakartaSans,
                                                    fontSize = 13.sp,
                                                    color = FL.colors.textSub,
                                                    lineHeight = 19.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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
    onContinueWithGoogle: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val colors = FL.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                onClick = onContinueWithGoogle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = FocusLabStrings.t("Continue with Google", lang),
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
private fun Phase2SettingsPreview(
    state: FocusLabState,
    lang: String,
    soundOn: Boolean,
    flagSecure: Boolean,
    store: FocusLabStateStore,
    sound: SoundHapticsEngine,
) {
    val scope = rememberCoroutineScope()
    val colors = FL.colors
    var giftInput by remember { mutableStateOf("") }
    var giftMsg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    // Appearance: 8 Themes
    SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appearance · 8 Themes", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
            FocusLabPalettes.All.chunked(4).forEach { rowThemes ->
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowThemes.forEach { pal ->
                        val active = state.theme == pal.id
                        TactileButton(
                            onClick = {
                                sound.tap(0)
                                scope.launch { store.updateState { it.copy(theme = pal.id) } }
                            },
                            isPrimaryCta = active,
                            cornerRadius = 12.dp,
                            modifier = Modifier.weight(1f).height(40.dp),
                        ) {
                            Text(
                                text = pal.label,
                                fontFamily = PlusJakartaSans,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.White else colors.textMain,
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
            }
        }
    }

    // Live Gradient Studio
    GradientStudioCard(
        current = state.btnGradient ?: BTN_GRAD_PRESETS.first(),
        onUpdate = { cfg ->
            scope.launch { store.updateState { it.copy(btnGradient = cfg) } }
        },
    )

    // Unified Single Sound Toggle (ON / Silent) + FLAG_SECURE
    SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sound", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text(if (soundOn) "ON (Audio + Haptics)" else "Silent", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                }
                Switch(
                    checked = soundOn,
                    onCheckedChange = { enabled ->
                        scope.launch { store.setSoundEnabled(enabled) }
                        if (enabled) sound.tap(1)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent),
                )
            }
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Screen Protection", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
                    Text("Block screenshots & screen capture", fontFamily = PlusJakartaSans, fontSize = 11.sp, color = colors.textSub)
                }
                Switch(
                    checked = flagSecure,
                    onCheckedChange = { enabled -> scope.launch { store.setFlagSecure(enabled) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.accent),
                )
            }
        }
    }

    // Gift Code Redeemer (exact 7-round salted hash vault)
    SurfaceCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gift Code", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textMain)
            OutlinedTextField(
                value = giftInput,
                onValueChange = { giftInput = it },
                singleLine = true,
                placeholder = { Text("Enter gift code", color = colors.textMut) },
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = colors.textMain),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            TactileButton(
                onClick = {
                    scope.launch {
                        when (val res = GiftVault.redeem(giftInput, store, state)) {
                            is GiftRedeemResult.Success -> {
                                sound.celebrate(false)
                                giftInput = ""
                                giftMsg = res.message to true
                            }
                            is GiftRedeemResult.Error -> {
                                sound.softMiss()
                                giftMsg = res.message to false
                            }
                        }
                    }
                },
                isPrimaryCta = true,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Text("Redeem Code", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.align(Alignment.Center))
            }
            giftMsg?.let { (txt, ok) ->
                Text(txt, fontFamily = PlusJakartaSans, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (ok) colors.emerald else colors.accent)
            }
        }
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    return this.then(
        androidx.compose.foundation.clickable(interactionSource = src, indication = null, onClick = onClick)
    )
}
