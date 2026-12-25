package com.example.core.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.model.AppLanguage
import com.example.core.model.NotificationKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ArenaAlertStyle(
    val accentColor: Int,
    val gradientStart: Int,
    val gradientEnd: Int,
    val categoryLabel: String,
    val targetRoute: String,
    val iconType: String
)

object ArenaNotificationHelper {
    const val EXTRA_TARGET_ROUTE = "extra_arena_target_route"
    private const val CHANNEL_ID = "cyber_arena_heads_up_v2"
    private const val CHANNEL_NAME = "Cyber Arena Pop-Up Alerts"
    private val VIBRATION_PATTERN = longArrayOf(0L, 220L, 100L, 220L)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Heads-up pop-up alerts for sessions, low stock, maintenance, reservations, and customer debts"
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                enableLights(true)
                lightColor = Color.parseColor("#FF4655")
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun resolveStyle(kind: NotificationKind?, language: AppLanguage): ArenaAlertStyle = when (kind) {
        NotificationKind.SESSION_EXPIRED -> ArenaAlertStyle(
            accentColor = Color.parseColor("#FF4655"),
            gradientStart = Color.parseColor("#FF4655"),
            gradientEnd = Color.parseColor("#BE123C"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "انتهت الجلسة"
                AppLanguage.FR -> "SESSION EXPIRÉE"
                AppLanguage.EN -> "SESSION EXPIRED"
            },
            targetRoute = "SESSIONS",
            iconType = "TIMER"
        )
        NotificationKind.SESSION_EXPIRING -> ArenaAlertStyle(
            accentColor = Color.parseColor("#F59E0B"),
            gradientStart = Color.parseColor("#FBBF24"),
            gradientEnd = Color.parseColor("#D97706"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "تنبيه الوقت"
                AppLanguage.FR -> "TEMPS RESTANT"
                AppLanguage.EN -> "LOW TIME"
            },
            targetRoute = "SESSIONS",
            iconType = "TIMER"
        )
        NotificationKind.LOW_STOCK -> ArenaAlertStyle(
            accentColor = Color.parseColor("#FB923C"),
            gradientStart = Color.parseColor("#FB923C"),
            gradientEnd = Color.parseColor("#C2410C"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "مخزون منخفض"
                AppLanguage.FR -> "STOCK FAIBLE"
                AppLanguage.EN -> "LOW STOCK"
            },
            targetRoute = "INVENTORY",
            iconType = "BOX"
        )
        NotificationKind.MAINTENANCE -> ArenaAlertStyle(
            accentColor = Color.parseColor("#06B6D4"),
            gradientStart = Color.parseColor("#22D3EE"),
            gradientEnd = Color.parseColor("#0369A1"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "صيانة"
                AppLanguage.FR -> "MAINTENANCE"
                AppLanguage.EN -> "MAINTENANCE"
            },
            targetRoute = "MAINTENANCE",
            iconType = "WRENCH"
        )
        NotificationKind.CUSTOMER_DEBT -> ArenaAlertStyle(
            accentColor = Color.parseColor("#F43F5E"),
            gradientStart = Color.parseColor("#FB7185"),
            gradientEnd = Color.parseColor("#9F1239"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "ديون الزبائن"
                AppLanguage.FR -> "DETTE CLIENT"
                AppLanguage.EN -> "CUSTOMER DEBT"
            },
            targetRoute = "CUSTOMERS",
            iconType = "WALLET"
        )
        NotificationKind.RESERVATION_UPCOMING -> ArenaAlertStyle(
            accentColor = Color.parseColor("#8B5CF6"),
            gradientStart = Color.parseColor("#A78BFA"),
            gradientEnd = Color.parseColor("#5B21B6"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "حجز قادم"
                AppLanguage.FR -> "RÉSERVATION"
                AppLanguage.EN -> "RESERVATION"
            },
            targetRoute = "RESERVATIONS",
            iconType = "CALENDAR"
        )
        NotificationKind.DAILY_CLOSING -> ArenaAlertStyle(
            accentColor = Color.parseColor("#22C55E"),
            gradientStart = Color.parseColor("#4ADE80"),
            gradientEnd = Color.parseColor("#15803D"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "تقرير اليوم"
                AppLanguage.FR -> "CLÔTURE JOUR"
                AppLanguage.EN -> "DAILY CLOSING"
            },
            targetRoute = "FINANCE",
            iconType = "CHECK"
        )
        null -> ArenaAlertStyle(
            accentColor = Color.parseColor("#FF4655"),
            gradientStart = Color.parseColor("#FF4655"),
            gradientEnd = Color.parseColor("#F59E0B"),
            categoryLabel = when (language) {
                AppLanguage.AR -> "تنبيه النظام"
                AppLanguage.FR -> "SYSTÈME"
                AppLanguage.EN -> "SYSTEM ALERT"
            },
            targetRoute = "NOTIFICATIONS",
            iconType = "BOLT"
        )
    }

    fun showAlert(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        kind: NotificationKind? = null,
        language: AppLanguage = AppLanguage.AR,
        timestampMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val style = resolveStyle(kind, language)
        val badgeBitmap = renderBadgeBitmap(style.gradientStart, style.gradientEnd, style.iconType)
        val timeText = "\u2066${SimpleDateFormat("HH:mm", Locale.US).format(Date(timestampMs))}\u2069"
        val openLabel = when (language) {
            AppLanguage.AR -> "فتح التطبيق"
            AppLanguage.FR -> "Ouvrir"
            AppLanguage.EN -> "Open"
        }
        val footerBrand = when (language) {
            AppLanguage.AR -> "CYBER ARENA · تنبيه فوري"
            AppLanguage.FR -> "CYBER ARENA · ALERTE INSTANTANÉE"
            AppLanguage.EN -> "CYBER ARENA · LIVE ALERT"
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, style.targetRoute)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val compactView = RemoteViews(context.packageName, R.layout.notification_arena_compact).apply {
            setInt(R.id.notif_accent_bar, "setColorFilter", style.accentColor)
            setInt(R.id.notif_category_dot, "setColorFilter", style.accentColor)
            setImageViewBitmap(R.id.notif_badge_icon, badgeBitmap)
            setTextViewText(R.id.notif_category_label, style.categoryLabel)
            setTextColor(R.id.notif_category_label, style.accentColor)
            setTextViewText(R.id.notif_time_text, timeText)
            setTextViewText(R.id.notif_title_text, title)
            setTextViewText(R.id.notif_body_text, message)
        }

        val expandedView = RemoteViews(context.packageName, R.layout.notification_arena_expanded).apply {
            setInt(R.id.notif_accent_bar, "setColorFilter", style.accentColor)
            setInt(R.id.notif_category_dot, "setColorFilter", style.accentColor)
            setImageViewBitmap(R.id.notif_badge_icon, badgeBitmap)
            setTextViewText(R.id.notif_category_label, style.categoryLabel)
            setTextColor(R.id.notif_category_label, style.accentColor)
            setTextViewText(R.id.notif_time_text, timeText)
            setTextViewText(R.id.notif_title_text, title)
            setTextViewText(R.id.notif_body_text, message)
            setTextViewText(R.id.notif_footer_brand, footerBrand)
            setTextViewText(R.id.notif_footer_cta, if (language == AppLanguage.AR) "↙ $openLabel" else "$openLabel ↗")
            setTextColor(R.id.notif_footer_cta, style.accentColor)
        }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_arena)
            .setColor(style.accentColor)
            .setSubText(style.categoryLabel)
            .setContentTitle(title)
            .setContentText(message)
            .setTicker("$title — $message")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactView)
            .setCustomHeadsUpContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setLargeIcon(badgeBitmap)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_notification_arena, openLabel, contentIntent)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setWhen(timestampMs)
            .setShowWhen(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Generates a crisp anti-aliased rounded-square gradient badge with a subtle glossy highlight
     * and geometric white icon tailored to the alert category.
     */
    private fun renderBadgeBitmap(startColor: Int, endColor: Int, iconType: String): Bitmap {
        val size = 160
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(6f, 6f, size - 6f, size - 6f)
        val radius = 38f

        // Base diagonal gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                startColor, endColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle glossy top highlight
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 6f, 0f, size * 0.55f,
                Color.argb(72, 255, 255, 255),
                Color.argb(0, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(6f, 6f, size - 6f, size * 0.55f), radius, radius, glossPaint)

        // Inner hairline stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(95, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        // Crisp white vector glyph
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.WHITE
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        val cx = size / 2f
        val cy = size / 2f

        when (iconType) {
            "TIMER" -> {
                canvas.drawCircle(cx, cy + 4f, 36f, stroke)
                canvas.drawLine(cx - 12f, cy - 42f, cx + 12f, cy - 42f, stroke)
                canvas.drawLine(cx, cy + 4f, cx, cy - 16f, stroke)
                canvas.drawLine(cx, cy + 4f, cx + 16f, cy + 12f, stroke)
            }
            "BOX" -> {
                val box = RectF(cx - 34f, cy - 26f, cx + 34f, cy + 32f)
                canvas.drawRoundRect(box, 10f, 10f, stroke)
                canvas.drawLine(cx - 34f, cy - 6f, cx + 34f, cy - 6f, stroke)
                canvas.drawLine(cx, cy - 26f, cx, cy - 6f, stroke)
            }
            "WRENCH" -> {
                canvas.drawLine(cx - 26f, cy + 26f, cx + 16f, cy - 16f, stroke)
                canvas.drawCircle(cx + 22f, cy - 22f, 14f, stroke)
                canvas.drawCircle(cx - 26f, cy + 26f, 6f, fill)
            }
            "WALLET" -> {
                val wRect = RectF(cx - 38f, cy - 26f, cx + 38f, cy + 28f)
                canvas.drawRoundRect(wRect, 12f, 12f, stroke)
                canvas.drawRoundRect(RectF(cx + 12f, cy - 7f, cx + 38f, cy + 11f), 6f, 6f, stroke)
                canvas.drawCircle(cx + 22f, cy + 2f, 4f, fill)
            }
            "CALENDAR" -> {
                val cRect = RectF(cx - 34f, cy - 24f, cx + 34f, cy + 34f)
                canvas.drawRoundRect(cRect, 10f, 10f, stroke)
                canvas.drawLine(cx - 34f, cy - 4f, cx + 34f, cy - 4f, stroke)
                canvas.drawLine(cx - 16f, cy - 36f, cx - 16f, cy - 18f, stroke)
                canvas.drawLine(cx + 16f, cy - 36f, cx + 16f, cy - 18f, stroke)
            }
            "CHECK" -> {
                val p = Path().apply {
                    moveTo(cx - 28f, cy + 2f)
                    lineTo(cx - 8f, cy + 22f)
                    lineTo(cx + 30f, cy - 20f)
                }
                canvas.drawPath(p, stroke)
            }
            else -> {
                // Sharp Cyber Arena Lightning Bolt
                val bolt = Path().apply {
                    moveTo(cx + 8f, cy - 40f)
                    lineTo(cx - 26f, cy + 6f)
                    lineTo(cx - 2f, cy + 6f)
                    lineTo(cx - 10f, cy + 40f)
                    lineTo(cx + 26f, cy - 6f)
                    lineTo(cx + 2f, cy - 6f)
                    close()
                }
                canvas.drawPath(bolt, fill)
            }
        }
        return bmp
    }
}
