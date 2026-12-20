package com.example.core.barcode

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object ScanFeedbackHelper {
    private fun toneGen(): ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 85)
    } catch (_: Throwable) {
        null
    }

    fun playSuccessBeep(context: Context, beepEnabled: Boolean) {
        if (beepEnabled) {
            toneGen()?.let { tg ->
                tg.startTone(ToneGenerator.TONE_PROP_BEEP, 95)
                tg.releaseDelayed(180)
            }
        }
        vibrate(context, 40L)
    }

    fun playErrorBeep(context: Context, beepEnabled: Boolean) {
        if (beepEnabled) {
            toneGen()?.let { tg ->
                tg.startTone(ToneGenerator.TONE_SUP_ERROR, 180)
                tg.releaseDelayed(260)
            }
        }
        vibrate(context, 120L)
    }

    private fun ToneGenerator.releaseDelayed(ms: Long) {
        Thread {
            try {
                Thread.sleep(ms)
                release()
            } catch (_: Throwable) {
            }
        }.start()
    }

    private fun vibrate(context: Context, durationMs: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: SecurityException) {
        }
    }
}
