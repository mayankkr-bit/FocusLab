package com.mayank.focuslab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.focuslab.data.ProfileInfo
import com.mayank.focuslab.theme.FL
import com.mayank.focuslab.theme.JetBrainsMono
import com.mayank.focuslab.theme.PlusJakartaSans
import com.mayank.focuslab.theme.SurfaceCard
import com.mayank.focuslab.theme.TactileButton

private val GENDER_OPTIONS = listOf("Female", "Male", "Other", "Prefer not to say")

/**
 * Profile Setup Welcome matching `profile-welcome`:
 * Name, Age (6–100), and Gender chips used for Age-Normed IQ & Live Brain Age calibration.
 */
@Composable
fun ProfileSetupScreen(
    initialProfile: ProfileInfo = ProfileInfo(),
    onSave: (ProfileInfo) -> Unit,
    onSkip: (() -> Unit)? = null,
) {
    val colors = FL.colors
    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var ageText by remember(initialProfile) { mutableStateOf(initialProfile.age?.toString().orEmpty()) }
    var gender by remember(initialProfile) { mutableStateOf(initialProfile.gender) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPage)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        SurfaceCard(
            cornerRadius = 26.dp,
            backgroundColor = colors.bgElevated,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
            ) {
                Text(
                    text = "Welcome to FocusLab",
                    fontFamily = PlusJakartaSans,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textMain,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your age helps calibrate Age-Normed Estimated IQ and Live Brain Age benchmarks.",
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    color = colors.textSub,
                    lineHeight = 18.sp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Display Name",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(32)
                        errorMsg = null
                    },
                    singleLine = true,
                    placeholder = { Text("Enter your name", color = colors.textMut) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderSoft,
                        focusedTextColor = colors.textMain,
                        unfocusedTextColor = colors.textMain,
                        focusedContainerColor = colors.bgSubtle,
                        unfocusedContainerColor = colors.bgSubtle,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Age (6 – 100)",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { input ->
                        ageText = input.filter { it.isDigit() }.take(3)
                        errorMsg = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("e.g. 24", color = colors.textMut) },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textMain,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderSoft,
                        focusedContainerColor = colors.bgSubtle,
                        unfocusedContainerColor = colors.bgSubtle,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Gender",
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GENDER_OPTIONS.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            pair.forEach { option ->
                                val selected = gender == option
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.accentSoft else colors.bgSubtle)
                                        .border(
                                            1.dp,
                                            if (selected) colors.accent else colors.borderSoft,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { gender = option }
                                        .padding(vertical = 11.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = option,
                                        fontFamily = PlusJakartaSans,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) colors.accent else colors.textSub,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMsg!!,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                TactileButton(
                    onClick = {
                        val trimmedName = name.trim()
                        val age = ageText.toIntOrNull()
                        when {
                            trimmedName.isEmpty() -> errorMsg = "Please enter your name."
                            age == null || age !in 6..100 -> errorMsg = "Enter an age between 6 and 100."
                            else -> onSave(ProfileInfo(name = trimmedName, age = age, gender = gender))
                        }
                    },
                    isPrimaryCta = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = "Save Profile & Start →",
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                if (onSkip != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onSkip)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Skip for now",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSub,
                        )
                    }
                }
            }
        }
    }
}
