package com.example.features.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.AppStrings
import com.example.ui.components.ArenaCard
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Full-screen 4-digit PIN lock overlay shown when returning from background
 * if the user enabled optional App Lock in Settings.
 */
@Composable
fun AppLockOverlay(
    strings: AppStrings,
    businessName: String,
    errorTrigger: Int,
    onUnlockPin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            pin = ""
            repeat(3) {
                shakeOffset.animateTo(18f, tween(45))
                shakeOffset.animateTo(-18f, tween(45))
            }
            shakeOffset.animateTo(0f, tween(45))
        }
    }

    // Consume all touch events behind the lock screen
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary.copy(alpha = 0.97f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ArenaCard(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            borderColor = AccentViolet.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AccentVioletSoft)
                        .border(1.5.dp, AccentCyanBright.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = strings.appLockTitle,
                        tint = AccentCyanBright,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = businessName.ifBlank { strings.appTitle },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.appLockedSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { i ->
                                val filled = i < pin.length
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp)
                                        .size(if (filled) 18.dp else 16.dp)
                                        .background(
                                            if (filled) AccentViolet else BgSecondary,
                                            CircleShape
                                        )
                                        .border(
                                            width = 2.dp,
                                            color = if (filled) AccentCyanBright else BorderSubtle,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("C", "0", "<")
                        )
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { key ->
                                    val isSpecial = key == "C" || key == "<"
                                    Surface(
                                        onClick = {
                                            when (key) {
                                                "C" -> pin = ""
                                                "<" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                else -> if (pin.length < 4) {
                                                    val next = pin + key
                                                    pin = next
                                                    if (next.length == 4) {
                                                        onUnlockPin(next)
                                                        pin = ""
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .testTag("lock_pin_key_$key"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSpecial) CardSurfaceElevated else BgSecondary,
                                        border = BorderStroke(
                                            1.dp,
                                            if (key == "C") AccentCyan.copy(alpha = 0.45f) else BorderSubtle
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (key == "<") {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = AccentVioletBright
                                                )
                                            } else {
                                                Text(
                                                    text = key,
                                                    style = MonoTextStyle.copy(
                                                        fontSize = 20.sp,
                                                        color = if (key == "C") AccentCyanBright else TextPrimary
                                                    )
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
}
