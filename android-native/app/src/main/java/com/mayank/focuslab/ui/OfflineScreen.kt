package com.mayank.focuslab.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.TactileButton

/**
 * Offline screen matching `fl-offline-screen`: Retry Connection + Continue offline.
 */
@Composable
fun OfflineScreen(
    onRetry: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val colors = FL.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = "No connection",
                    tint = colors.accent,
                    modifier = Modifier.size(36.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "You're Offline",
                fontFamily = PlusJakartaSans,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textMain,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "FocusLab works offline for local training. Reconnect anytime to sync scores and global leaderboards.",
                fontFamily = PlusJakartaSans,
                fontSize = 13.sp,
                color = colors.textSub,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )

            Spacer(modifier = Modifier.height(26.dp))

            TactileButton(
                onClick = onRetry,
                isPrimaryCta = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = "Retry Connection",
                    fontFamily = PlusJakartaSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TactileButton(
                onClick = onContinueOffline,
                isPrimaryCta = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = "Continue offline",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}
