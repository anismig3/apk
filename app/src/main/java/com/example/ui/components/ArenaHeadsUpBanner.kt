package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.ArenaFormatters
import com.example.core.model.AppLanguage
import com.example.core.model.NotificationKind
import com.example.core.notifications.ArenaNotificationHelper
import com.example.ui.theme.*
import com.example.viewmodel.AppRoute
import kotlinx.coroutines.delay

data class HeadsUpAlertBannerData(
    val id: Long,
    val title: String,
    val message: String,
    val kind: NotificationKind?,
    val timestampMs: Long = System.currentTimeMillis()
)

@Composable
fun ArenaHeadsUpBanner(
    alert: HeadsUpAlertBannerData?,
    language: AppLanguage,
    onOpenRoute: (AppRoute) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = alert != null
    val current = alert

    // Auto-dismiss progress bar
    val progress = remember { Animatable(1f) }
    LaunchedEffect(current?.id) {
        if (current != null) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 4800, easing = LinearEasing)
            )
            delay(60L)
            onDismiss()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "banner_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { -it - 80 },
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(tween(220)),
        exit = slideOutVertically(
            targetOffsetY = { -it - 80 },
            animationSpec = tween(220)
        ) + fadeOut(tween(180)),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        current?.let { data ->
            val style = remember(data.kind, language) {
                ArenaNotificationHelper.resolveStyle(data.kind, language)
            }
            val accent = Color(style.accentColor)
            val gradStart = Color(style.gradientStart)
            val gradEnd = Color(style.gradientEnd)
            val icon = when (data.kind) {
                NotificationKind.SESSION_EXPIRED, NotificationKind.SESSION_EXPIRING -> Icons.Default.Timer
                NotificationKind.LOW_STOCK -> Icons.Default.Inventory2
                NotificationKind.MAINTENANCE -> Icons.Default.Build
                NotificationKind.CUSTOMER_DEBT -> Icons.Default.AccountBalanceWallet
                NotificationKind.RESERVATION_UPCOMING -> Icons.Default.EventAvailable
                NotificationKind.DAILY_CLOSING -> Icons.Default.CheckCircle
                null -> Icons.Default.Bolt
            }
            val route = when (style.targetRoute) {
                "SESSIONS" -> AppRoute.SESSIONS
                "INVENTORY" -> AppRoute.INVENTORY
                "MAINTENANCE" -> AppRoute.MAINTENANCE
                "CUSTOMERS" -> AppRoute.CUSTOMERS
                "RESERVATIONS" -> AppRoute.RESERVATIONS
                "FINANCE" -> AppRoute.FINANCE
                else -> AppRoute.NOTIFICATIONS
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF161822),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = accent.copy(alpha = 0.35f), spotColor = accent.copy(alpha = 0.45f))
                    .pointerInput(data.id) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -18f) onDismiss()
                        }
                    }
                    .clickable {
                        onOpenRoute(route)
                        onDismiss()
                    }
                    .testTag("arena_heads_up_banner")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Semantic vertical glowing pill bar
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Brush.verticalGradient(listOf(gradStart, gradEnd)))
                        )
                        Spacer(Modifier.width(10.dp))

                        // Gradient icon badge with gentle pulse
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .scale(pulseScale)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = style.categoryLabel,
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))

                        // Content column
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(accent, CircleShape)
                                    )
                                    Text(
                                        text = style.categoryLabel,
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = ArenaFormatters.formatTime24(data.timestampMs),
                                    style = MonoTextStyle.copy(
                                        fontSize = 10.sp,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = data.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = data.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Dismiss button (48dp touch target)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("dismiss_heads_up_banner")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Slim auto-dismiss countdown progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0xFF252836))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(gradStart, gradEnd)))
                        )
                    }
                }
            }
        }
    }
}
