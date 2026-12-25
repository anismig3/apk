package com.example.features.guide

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.ArenaFormatters
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
internal fun GuideStageContainer(
    accent: Color,
    content: @Composable BoxScope.() -> Unit
) {
    val inf = rememberInfiniteTransition(label = "stage_glow")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_a"
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = glowAlpha), BgSecondary, BgPrimary)
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(24.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/** 1. Live Home Dashboard Demo */
@Composable
internal fun DashboardGuideDemo(currency: String) {
    val inf = rememberInfiniteTransition(label = "dash_demo")
    val wave by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "wave")
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1200); tick = (tick + 1) % 3 } }
    val rev = listOf(12400.0, 14800.0, 16250.0)[tick]
    val active = listOf(5, 7, 6)[tick]

    GuideStageContainer(AccentViolet) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniDemoKpi("REV", ArenaFormatters.formatDzd(rev, currency), AccentCyanBright, Modifier.weight(1f))
                MiniDemoKpi("LIVE", ArenaFormatters.formatNumber(active), StatusSuccess, Modifier.weight(1f))
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    val heights = listOf(0.42f, 0.7f, 0.52f, 0.88f, 0.63f, 0.95f, 0.74f)
                    val gap = 8.dp.toPx()
                    val bw = (size.width - gap * (heights.size - 1)) / heights.size
                    heights.forEachIndexed { i, base ->
                        val pulse = kotlin.math.sin((wave * 6.28f) + i * 0.8f) * 0.09f
                        val h = ((base + pulse).coerceIn(0.2f, 1f)) * size.height
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(AccentCyanBright, AccentViolet)),
                            topLeft = Offset(i * (bw + gap), size.height - h),
                            size = Size(bw, h),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }
        }
    }
}

/** 2. Devices (PC / PS5 / Billiards) Demo */
@Composable
internal fun DevicesGuideDemo() {
    var activeIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1100); activeIdx = (activeIdx + 1) % 3 } }

    GuideStageContainer(StatusSuccess) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cards = listOf(
                Triple("PC-01", Icons.Default.Computer, AccentCyanBright),
                Triple("PS5-02", Icons.Default.SportsEsports, AccentVioletBright),
                Triple("BL-01", Icons.Default.Adjust, StatusSuccess)
            )
            cards.forEachIndexed { idx, (code, icon, accent) ->
                val focused = idx == activeIdx
                val scale by animateFloatAsState(if (focused) 1.07f else 0.94f, spring(dampingRatio = 0.65f), label = "dev_s")
                val bg by animateColorAsState(if (focused) CardSurfaceElevated else CardSurface, label = "dev_bg")
                val dotColor = if (focused) accent else TextMuted

                Surface(
                    modifier = Modifier.weight(1f).height(142.dp).scale(scale),
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) accent else BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                        }
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = code, tint = accent, modifier = Modifier.size(28.dp))
                        }
                        Text(code, style = MonoTextStyle.copy(fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/** 3. Live Session Countdown Ring Demo */
@Composable
internal fun SessionsGuideDemo() {
    val inf = rememberInfiniteTransition(label = "ses_demo")
    val sweep by inf.animateFloat(
        initialValue = 280f,
        targetValue = 75f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep"
    )
    var secs by remember { mutableIntStateOf(2712) }
    LaunchedEffect(Unit) { while (true) { delay(1000); secs = if (secs <= 2690) 2712 else secs - 1 } }
    val hh = secs / 3600
    val mm = (secs % 3600) / 60
    val ss = secs % 60
    val timeText = ArenaFormatters.ltr(String.format(java.util.Locale.US, "%02d:%02d:%02d", hh, mm, ss))

    GuideStageContainer(AccentCyanBright) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(134.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(CardSurfaceElevated, 0f, 360f, false, style = stroke)
                    drawArc(
                        brush = Brush.sweepGradient(listOf(AccentViolet, AccentCyanBright, AccentViolet)),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(timeText, style = MonoTextStyle.copy(fontSize = 15.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
                    Text("PC-04", style = MonoTextStyle.copy(fontSize = 10.sp, color = AccentCyanBright))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniActionBadge(Icons.Default.Pause, "PAUSE", StatusWarning, secs % 3 == 0)
                MiniActionBadge(Icons.Default.AddCircleOutline, "+30m", AccentCyanBright, secs % 3 == 1)
                MiniActionBadge(Icons.Default.CheckCircle, "PAY", StatusSuccess, secs % 3 == 2)
            }
        }
    }
}

/** 4. Barcode Laser Scanner POS Demo */
@Composable
internal fun CashierGuideDemo() {
    val inf = rememberInfiniteTransition(label = "pos_scan")
    val laserY by inf.animateFloat(0.12f, 0.88f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "laser")
    val cartBump by inf.animateFloat(1f, 1.18f, infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bump")
    var qty by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) { while (true) { delay(1500); qty = (qty % 5) + 1 } }

    GuideStageContainer(AccentViolet) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(116.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(12.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bars = listOf(4f, 2f, 6f, 3f, 2f, 5f, 2f, 4f, 7f, 2f, 3f, 5f, 2f, 4f, 3f, 6f)
                    var x = 8f
                    val maxX = size.width - 8f
                    var i = 0
                    while (x < maxX) {
                        val w = bars[i % bars.size] * 1.4f
                        if (i % 2 == 0) {
                            drawRect(Color(0xFF0B0B10), Offset(x, 6f), Size(w, size.height - 22f))
                        }
                        x += w + 3.5f
                        i++
                    }
                    // Sweeping crimson laser line
                    val ly = size.height * laserY
                    drawLine(AccentViolet.copy(alpha = 0.35f), Offset(0f, ly), Offset(size.width, ly), strokeWidth = 10f)
                    drawLine(AccentViolet, Offset(0f, ly), Offset(size.width, ly), strokeWidth = 3.5f)
                }
                Text(
                    "6130001000014",
                    style = MonoTextStyle.copy(fontSize = 9.sp, color = Color(0xFF0B0B10)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.scale(cartBump)) {
                    Box(
                        modifier = Modifier.size(60.dp).clip(CircleShape).background(AccentCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = AccentCyanBright, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd).size(24.dp).clip(CircleShape).background(AccentViolet),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+$qty", style = MonoTextStyle.copy(fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
                    }
                }
                Text(
                    ArenaFormatters.formatDzd(qty * 150.0, "DZD"),
                    style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/** 5. Inventory & Customers Loyalty Demo */
@Composable
internal fun InventoryCustomersGuideDemo() {
    val inf = rememberInfiniteTransition(label = "inv_demo")
    val floatY by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")

    GuideStageContainer(StatusWarning) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnimatedStockRow("Energy", 0.85f, StatusSuccess)
                    AnimatedStockRow("Snacks", 0.55f, AccentCyanBright)
                    AnimatedStockRow("Drinks", 0.22f, StatusWarning)
                }
            }
            Surface(
                modifier = Modifier.weight(0.9f).graphicsLayer { translationY = floatY },
                shape = RoundedCornerShape(16.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = AccentCyanBright, modifier = Modifier.size(34.dp))
                    Text("VIP", style = MonoTextStyle.copy(fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Bold))
                    Text("+250 PTS", style = MonoTextStyle.copy(fontSize = 11.sp, color = StatusSuccess))
                }
            }
        }
    }
}

/** 6. Finance & Cash Register Flow Demo */
@Composable
internal fun FinanceGuideDemo() {
    val inf = rememberInfiniteTransition(label = "fin_demo")
    val progress by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "fin_p")

    GuideStageContainer(StatusSuccess) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.alpha(0.5f + 0.5f * (1f - progress))) {
                Icon(Icons.Default.ArrowDownward, null, tint = StatusSuccess, modifier = Modifier.size(28.dp).graphicsLayer { translationY = progress * 14f })
                Text("+2 500", style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess, fontWeight = FontWeight.Bold))
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardSurfaceElevated,
                border = BorderStroke(1.5.dp, StatusSuccess.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AccountBalanceWallet, null, tint = AccentCyanBright, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("OPEN", style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusSuccess, fontWeight = FontWeight.Bold))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.alpha(0.5f + 0.5f * progress)) {
                Icon(Icons.Default.ArrowUpward, null, tint = StatusDanger, modifier = Modifier.size(28.dp).graphicsLayer { translationY = -progress * 14f })
                Text("-800", style = MonoTextStyle.copy(fontSize = 12.sp, color = StatusDanger, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/** 7. Interactive Reports Bar Chart Demo */
@Composable
internal fun ReportsGuideDemo(currency: String) {
    var selected by remember { mutableIntStateOf(2) }
    LaunchedEffect(Unit) { while (true) { delay(950); selected = (selected + 1) % 5 } }
    val values = listOf(4200.0, 6800.0, 9500.0, 5600.0, 11200.0)
    val maxV = 12000.0

    GuideStageContainer(AccentCyanBright) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AccentViolet.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AccentCyanBright.copy(alpha = 0.55f))
            ) {
                Text(
                    ArenaFormatters.formatSignedDzd(values[selected], currency),
                    style = MonoTextStyle.copy(fontSize = 13.sp, color = AccentCyanBright, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                values.forEachIndexed { idx, v ->
                    val active = idx == selected
                    val hFrac by animateFloatAsState((v / maxV).toFloat(), spring(dampingRatio = 0.65f), label = "rep_h")
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxHeight(hFrac)
                            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(
                                if (active) Brush.verticalGradient(listOf(AccentCyanBright, AccentViolet))
                                else Brush.verticalGradient(listOf(CardSurfaceElevated, BgSecondary))
                            )
                            .border(
                                if (active) 1.5.dp else 0.dp,
                                if (active) AccentCyanBright else Color.Transparent,
                                RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                            )
                    )
                }
            }
        }
    }
}

/** 8. Security PIN, Roles & Backup Sync Demo */
@Composable
internal fun SettingsSecurityGuideDemo() {
    val inf = rememberInfiniteTransition(label = "sec_demo")
    val angle by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "rot")
    val pulse by inf.animateFloat(0.92f, 1.06f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")

    GuideStageContainer(AccentVioletBright) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Sync,
                    contentDescription = null,
                    tint = AccentCyanBright.copy(alpha = 0.5f),
                    modifier = Modifier.size(96.dp).graphicsLayer { rotationZ = angle }
                )
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = AccentVioletBright,
                    modifier = Modifier.size(44.dp).scale(pulse)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniActionBadge(Icons.Default.Pin, "PIN LOCK", AccentCyanBright, true)
                MiniActionBadge(Icons.Default.Backup, "JSON BACKUP", StatusSuccess, true)
                MiniActionBadge(Icons.Default.DeleteForever, "SAFE RESET", StatusDanger, false)
            }
        }
    }
}

@Composable
private fun MiniDemoKpi(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MonoTextStyle.copy(fontSize = 10.sp, color = TextMuted))
            Text(value, style = MonoTextStyle.copy(fontSize = 14.sp, color = color, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun MiniActionBadge(icon: ImageVector, text: String, color: Color, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) color.copy(alpha = 0.2f) else CardSurface,
        border = BorderStroke(1.dp, if (active) color else BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) color else TextMuted, modifier = Modifier.size(15.dp))
            Text(text, style = MonoTextStyle.copy(fontSize = 10.sp, color = if (active) color else TextSecondary, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun AnimatedStockRow(label: String, level: Float, color: Color) {
    val inf = rememberInfiniteTransition(label = "stk_$label")
    val mod by inf.animateFloat(-0.08f, 0.08f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "m")
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MonoTextStyle.copy(fontSize = 10.sp, color = TextSecondary))
        Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)).background(BgSecondary)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((level + mod).coerceIn(0.15f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(color)
            )
        }
    }
}
