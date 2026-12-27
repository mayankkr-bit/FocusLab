package com.mayank.focuslab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.theme.BTN_GRAD_PRESETS
import com.mayank.focuslab.theme.ButtonGradientConfig
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SWATCH_COLORS
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton
import com.mayank.focuslab.theme.isLightHex
import com.mayank.focuslab.theme.parseHexColor

/**
 * Live Theme Accent & Button Gradient Studio matching www/index.html L9674-9742:
 * 7 presets, 16 swatches for Start & End colors, angle slider (0-360°), and animated CTA preview.
 */
@Composable
fun GradientStudioCard(
    current: ButtonGradientConfig,
    onUpdate: (ButtonGradientConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FL.colors
    SurfaceCard(modifier = modifier.fillMaxWidth(), cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Accent & Button Gradient",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textMain,
                )
                Text(
                    text = "${current.angle.toInt()}°",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSub,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BTN_GRAD_PRESETS.forEach { preset ->
                    val selected = current.c1.equals(preset.c1, true) && current.c2.equals(preset.c2, true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(parseHexColor(preset.c1), parseHexColor(preset.c2)))
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.textMain else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onUpdate(preset) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = preset.name,
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLightHex(preset.c1)) Color(0xFF0F172A) else Color.White,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Start Color",
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSub,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SwatchRow(
                selectedHex = current.c1,
                onSelect = { hex -> onUpdate(current.copy(id = "custom", name = "Custom", c1 = hex)) },
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "End Color",
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSub,
            )
            Spacer(modifier = Modifier.height(6.dp))
            SwatchRow(
                selectedHex = current.c2,
                onSelect = { hex -> onUpdate(current.copy(id = "custom", name = "Custom", c2 = hex)) },
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Gradient Angle",
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textSub,
            )
            Slider(
                value = current.angle,
                onValueChange = { onUpdate(current.copy(angle = it)) },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.accent,
                    activeTrackColor = colors.accent,
                    inactiveTrackColor = colors.bgSubtle,
                ),
            )

            Spacer(modifier = Modifier.height(6.dp))

            TactileButton(
                onClick = {},
                isPrimaryCta = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Text(
                    text = "Live Button Preview",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLightHex(current.c1) && isLightHex(current.c2)) Color(0xFF0F172A) else Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}

@Composable
private fun SwatchRow(
    selectedHex: String,
    onSelect: (String) -> Unit,
) {
    val colors = FL.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SWATCH_COLORS.forEach { hex ->
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) colors.textMain else colors.borderSoft,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(hex) },
            )
        }
    }
}
