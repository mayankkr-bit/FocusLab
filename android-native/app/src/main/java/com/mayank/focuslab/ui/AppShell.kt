package com.mayank.focuslab.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.data.AppTab
import com.mayank.focuslab.i18n.FocusLabStrings
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.badgeGlossShine
import com.mayank.focuslab.theme.parseHexColor

private val BOTTOM_NAV_ORDER = listOf(
    AppTab.Concentration,
    AppTab.Reflex,
    AppTab.Today,
    AppTab.Memory,
    AppTab.Iq,
    AppTab.Insights,
)

/**
 * Exact FocusLab App Shell:
 * - Pinned Fixed 2-Row Top Header (NO notification bell anywhere, zero overlap on 360dp phones)
 * - 6-item Bottom Navigation Bar (`Concentration`, `Reflex`, `Today` elevated orb, `Memory`, `IQ`, `Insights`)
 * - Responsive left sidebar rail on wide tablets/foldables (>= 860dp)
 * - Floating Scroll-to-Top button on outer scrollable tabs
 */
@Composable
fun FocusLabAppShell(
    currentTab: AppTab,
    coins: Int,
    streak: Int,
    rankName: String,
    crests: Int,
    langCode: String,
    showScrollToTop: Boolean,
    inArena: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onOpenShop: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenBadges: () -> Unit,
    onScrollToTop: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val colors = FL.colors

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 860.dp

        if (isWide && !inArena) {
            Row(modifier = Modifier.fillMaxSize()) {
                TabletSidebarRail(
                    currentTab = currentTab,
                    langCode = langCode,
                    onSelectTab = onSelectTab,
                    onOpenSettings = onOpenSettings,
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    PinnedTwoRowHeader(
                        coins = coins,
                        streak = streak,
                        rankName = rankName,
                        crests = crests,
                        onOpenShop = onOpenShop,
                        onOpenCoach = onOpenCoach,
                        onOpenSettings = onOpenSettings,
                        onOpenLeaderboard = onOpenLeaderboard,
                        onOpenBadges = onOpenBadges,
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content(Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!inArena) {
                    PinnedTwoRowHeader(
                        coins = coins,
                        streak = streak,
                        rankName = rankName,
                        crests = crests,
                        onOpenShop = onOpenShop,
                        onOpenCoach = onOpenCoach,
                        onOpenSettings = onOpenSettings,
                        onOpenLeaderboard = onOpenLeaderboard,
                        onOpenBadges = onOpenBadges,
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content(Modifier.fillMaxSize())
                    // Floating Scroll-to-Top button on outer tabs
                    if (!inArena) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showScrollToTop,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut(),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 14.dp, bottom = 14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgElevated)
                                    .border(1.dp, colors.borderAccent, CircleShape)
                                    .clickable(onClick = onScrollToTop),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Scroll to top",
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
                if (!inArena) {
                    BottomNavBar(
                        currentTab = currentTab,
                        langCode = langCode,
                        onSelectTab = onSelectTab,
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedTwoRowHeader(
    coins: Int,
    streak: Int,
    rankName: String,
    crests: Int,
    onOpenShop: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenBadges: () -> Unit,
) {
    val colors = FL.colors
    val infinite = rememberInfiniteTransition(label = "logoOrbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "angle",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgPage)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        // Row 1: Logo + Title (`weight(1f)` guarantees zero overlap on 360dp phones) | Coins+SHOP | Coach Aria | Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.bgCard)
                        .border(1.dp, colors.borderSoft, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer { rotationZ = orbitAngle }
                            .border(1.dp, colors.accent.copy(alpha = 0.25f), CircleShape),
                    )
                    FocusLabFlaskLogo(
                        modifier = Modifier.size(20.dp),
                        accentColor = colors.accent,
                        strokeColor = colors.textMain,
                        fillColor = colors.bgCard,
                    )
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.textMain, fontWeight = FontWeight.ExtraBold)) {
                                append("Focus")
                            }
                            withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.ExtraBold)) {
                                append("Lab")
                            }
                        },
                        fontFamily = PlusJakartaSans,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Brain Trainer",
                        fontFamily = PlusJakartaSans,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMut,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Coins + SHOP pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(colors.amberSoft)
                    .border(1.dp, colors.amber.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                    .clickable(onClick = onOpenShop)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Coins",
                    tint = colors.amber,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$coins",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textMain,
                    maxLines = 1,
                )
                Text(
                    text = "SHOP",
                    fontFamily = PlusJakartaSans,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.amber,
                    maxLines = 1,
                )
            }

            // Coach Aria avatar button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.purpleSoft)
                    .border(1.dp, colors.purple.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onOpenCoach),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Coach Aria",
                    tint = colors.purple,
                    modifier = Modifier.size(16.dp),
                )
            }

            // Settings gear icon
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.bgCard)
                    .border(1.dp, colors.borderSoft, CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = colors.textSub,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Row 2: Rank Pill + Crest Emblem + Streak | Board Pill + Badges Pill (NO notification bell!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.accentSoft)
                        .border(1.dp, colors.borderAccent, RoundedCornerShape(99.dp))
                        .badgeGlossShine(true)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = rankName,
                        fontFamily = PlusJakartaSans,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.accent,
                        maxLines = 1,
                    )
                    if (crests > 0) {
                        Text(
                            text = "· $crests",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textSub,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = if (streak > 0) colors.amber else colors.textMut,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "${streak}d Streak",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (streak > 0) colors.textMain else colors.textSub,
                        maxLines = 1,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeaderMiniPill(
                    icon = Icons.Rounded.Leaderboard,
                    label = "Board",
                    tint = colors.blue,
                    bg = colors.blueSoft,
                    shine = false,
                    onClick = onOpenLeaderboard,
                )
                HeaderMiniPill(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "Badges",
                    tint = colors.emerald,
                    bg = colors.emeraldSoft,
                    shine = true,
                    onClick = onOpenBadges,
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.borderSoft),
    )
}

@Composable
private fun HeaderMiniPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    shine: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
            .badgeGlossShine(shine)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = tint,
            maxLines = 1,
        )
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.Concentration -> Icons.Rounded.CenterFocusStrong
    AppTab.Reflex -> Icons.Rounded.Bolt
    AppTab.Today -> Icons.Rounded.Home
    AppTab.Memory -> Icons.Rounded.Memory
    AppTab.Iq -> Icons.Rounded.Psychology
    AppTab.Insights -> Icons.Rounded.Insights
    AppTab.Settings -> Icons.Rounded.Settings
}

@Composable
private fun BottomNavBar(
    currentTab: AppTab,
    langCode: String,
    onSelectTab: (AppTab) -> Unit,
) {
    val colors = FL.colors
    val grad = FL.gradient

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgElevated)
            .border(1.dp, colors.borderSoft)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            BOTTOM_NAV_ORDER.forEach { tab ->
                val selected = currentTab == tab
                if (tab == AppTab.Today) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectTab(tab) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(parseHexColor(grad.c1), parseHexColor(grad.c2))
                                    )
                                )
                                .border(2.dp, colors.bgElevated, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tabIcon(tab),
                                contentDescription = "Today",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = FocusLabStrings.t(tab.labelKey, langCode),
                            fontFamily = PlusJakartaSans,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selected) colors.accent else colors.textMut,
                            maxLines = 1,
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = tabIcon(tab),
                            contentDescription = tab.labelKey,
                            tint = if (selected) colors.accent else colors.textMut,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FocusLabStrings.t(tab.labelKey, langCode).take(6),
                            fontFamily = PlusJakartaSans,
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) colors.accent else colors.textMut,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletSidebarRail(
    currentTab: AppTab,
    langCode: String,
    onSelectTab: (AppTab) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = FL.colors
    Column(
        modifier = Modifier
            .width(190.dp)
            .fillMaxHeight()
            .background(colors.bgCard)
            .border(1.dp, colors.borderSoft)
            .statusBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "FocusLab",
            fontFamily = PlusJakartaSans,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textMain,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        )
        BOTTOM_NAV_ORDER.forEach { tab ->
            val selected = currentTab == tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.accentSoft else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = tabIcon(tab),
                    contentDescription = tab.labelKey,
                    tint = if (selected) colors.accent else colors.textSub,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = FocusLabStrings.t(tab.labelKey, langCode),
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) colors.accent else colors.textMain,
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = colors.textSub, modifier = Modifier.size(18.dp))
            Text("Settings", fontFamily = PlusJakartaSans, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
        }
    }
}
