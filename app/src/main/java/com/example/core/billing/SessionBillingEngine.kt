package com.example.core.billing

import com.example.core.model.BillingRounding
import com.example.core.model.SessionStatus
import com.example.core.model.SessionType
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

data class BillingSnapshot(
    val elapsedMillis: Long,
    val billableSeconds: Long,
    val billableMinutes: Long,
    val remainingMillis: Long?,
    val currentCostDzd: Double,
    val isExpired: Boolean,
    val isExpiringSoon: Boolean
)

/**
 * Pure timestamp-based billing engine.
 * Never depends on an in-memory UI counter — always derives elapsed time,
 * remaining prepaid/fixed duration, and cost directly from persisted epoch timestamps.
 * Defaults to exact second-by-second billing precision (2 decimal places).
 */
object SessionBillingEngine {

    const val EXPIRING_SOON_THRESHOLD_MS = 5 * 60 * 1000L

    fun calculateSnapshot(
        sessionType: SessionType,
        status: SessionStatus,
        startedAtMs: Long,
        endedAtMs: Long?,
        pausedAtMs: Long?,
        totalPausedMs: Long,
        plannedDurationMinutes: Int?,
        prepaidAmountDzd: Double,
        hourlyRateDzd: Double,
        rounding: BillingRounding = BillingRounding.EXACT_SECOND,
        minimumChargeDzd: Double = 0.0,
        nowMs: Long = System.currentTimeMillis()
    ): BillingSnapshot {
        val effectiveEnd = when (status) {
            SessionStatus.COMPLETED, SessionStatus.CANCELLED -> endedAtMs ?: nowMs
            SessionStatus.PAUSED -> pausedAtMs ?: nowMs
            SessionStatus.ACTIVE -> nowMs
        }

        val rawElapsed = max(0L, effectiveEnd - startedAtMs - totalPausedMs)
        val elapsedSeconds = rawElapsed / 1000L
        val rawMinutes = rawElapsed / 60_000.0

        val isExactSecond = rounding == BillingRounding.EXACT_SECOND || rounding.minutesStep <= 0
        val step = max(1, rounding.minutesStep)
        val billableMinutes = if (rawElapsed == 0L) {
            0L
        } else if (isExactSecond) {
            elapsedSeconds / 60L
        } else {
            (ceil(rawMinutes / step) * step).toLong().coerceAtLeast(step.toLong())
        }

        val plannedMs = plannedDurationMinutes?.let { it.toLong() * 60_000L }
        val remainingMs = plannedMs?.let { max(0L, it - rawElapsed) }
        val isExpired = remainingMs != null && remainingMs == 0L && status == SessionStatus.ACTIVE
        val isExpiringSoon = remainingMs != null &&
            remainingMs in 1..EXPIRING_SOON_THRESHOLD_MS &&
            status == SessionStatus.ACTIVE

        val costDzd = when (sessionType) {
            SessionType.OPEN -> {
                if (status == SessionStatus.CANCELLED) {
                    0.0
                } else if (isExactSecond) {
                    val exact = (elapsedSeconds / 3600.0) * hourlyRateDzd
                    roundTo2Decimals(max(if (elapsedSeconds > 0L) minimumChargeDzd else 0.0, exact))
                } else {
                    val computed = (billableMinutes / 60.0) * hourlyRateDzd
                    roundToNearest10(max(if (rawElapsed > 0L) minimumChargeDzd else 0.0, computed))
                }
            }
            SessionType.PREPAID -> {
                if (prepaidAmountDzd > 0.0) {
                    roundTo2Decimals(prepaidAmountDzd)
                } else {
                    val mins = plannedDurationMinutes ?: 0
                    roundTo2Decimals((mins / 60.0) * hourlyRateDzd)
                }
            }
            SessionType.FIXED -> {
                val mins = plannedDurationMinutes ?: 0
                if (prepaidAmountDzd > 0.0) roundTo2Decimals(prepaidAmountDzd)
                else roundTo2Decimals((mins / 60.0) * hourlyRateDzd)
            }
        }

        return BillingSnapshot(
            elapsedMillis = rawElapsed,
            billableSeconds = elapsedSeconds,
            billableMinutes = billableMinutes,
            remainingMillis = remainingMs,
            currentCostDzd = costDzd,
            isExpired = isExpired,
            isExpiringSoon = isExpiringSoon
        )
    }

    fun calculateDurationForAmount(amountDzd: Double, hourlyRateDzd: Double): Int {
        if (hourlyRateDzd <= 0.0 || amountDzd <= 0.0) return 0
        return ((amountDzd / hourlyRateDzd) * 60.0).toInt().coerceAtLeast(1)
    }

    fun calculatePriceForDuration(durationMinutes: Int, hourlyRateDzd: Double): Double {
        if (durationMinutes <= 0 || hourlyRateDzd <= 0.0) return 0.0
        return roundTo2Decimals((durationMinutes / 60.0) * hourlyRateDzd)
    }

    fun roundTo2Decimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }

    fun roundToNearest10(value: Double): Double {
        return (value / 10.0).roundToLong() * 10.0
    }

    fun formatDurationHms(millis: Long): String {
        val totalSeconds = max(0L, millis / 1000L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "\u2066" + String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds) + "\u2069"
    }
}
