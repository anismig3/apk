package com.example.features.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.localization.AppStrings
import com.example.core.model.AppLanguage
import com.example.ui.components.ArenaCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Exclusive 4-digit PIN authentication screen.
 * No username or password inputs — employees unlock directly with their assigned PIN.
 */
@Composable
fun LoginScreen(
    strings: AppStrings,
    currentLanguage: AppLanguage,
    pinErrorTrigger: Int,
    onLanguageChange: (AppLanguage) -> Unit,
    onLoginPin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(pinErrorTrigger) {
        if (pinErrorTrigger > 0) {
            pin = ""
            repeat(3) {
                shakeOffset.animateTo(18f, tween(45))
                shakeOffset.animateTo(-18f, tween(45))
            }
            shakeOffset.animateTo(0f, tween(45))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_login_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AccentViolet.copy(alpha = 0.22f),
                            BgPrimary.copy(alpha = 0.88f),
                            BgPrimary
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Standalone badge + Language switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = strings.standaloneBadge, color = AccentCyanBright)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val active = lang == currentLanguage
                        Surface(
                            onClick = { onLanguageChange(lang) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) AccentViolet else CardSurface,
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        ) {
                            Text(
                                text = lang.code.uppercase(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MonoTextStyle.copy(
                                    fontSize = 11.sp,
                                    color = if (active) TextPrimary else TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            // Brand Crest
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, AccentViolet.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cyber_arena_icon),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.loginTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.loginSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            ArenaCard(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                borderColor = AccentViolet.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AccentCyanBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.enterPin,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // 4-Digit PIN Indicator Dots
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
                                .padding(vertical = 6.dp),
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
                                                    onLoginPin(next)
                                                    pin = ""
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp)
                                        .testTag("pin_key_$key"),
                                    shape = RoundedCornerShape(16.dp),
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
                                                    fontSize = 22.sp,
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

            Spacer(Modifier.height(16.dp))

            // Quick Reference PIN chips
            ArenaCard(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                containerColor = BgSecondary,
                borderColor = BorderSubtle
            ) {
                Text(
                    text = if (currentLanguage == AppLanguage.AR) "رموز PIN الافتراضية:"
                    else if (currentLanguage == AppLanguage.FR) "Codes PIN par défaut :"
                    else "Default staff PINs:",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentCyanBright,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PinBadge(if (currentLanguage == AppLanguage.AR) "مالك" else "Owner", "1111")
                    PinBadge(if (currentLanguage == AppLanguage.AR) "مسير" else "Mgr", "4444")
                    PinBadge(if (currentLanguage == AppLanguage.AR) "كاشير" else "Cash", "2222")
                    PinBadge(if (currentLanguage == AppLanguage.AR) "تقني" else "Tech", "3333")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun PinBadge(roleLabel: String, code: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(roleLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(code, style = MonoTextStyle.copy(fontSize = 13.sp, color = TextPrimary))
    }
}
