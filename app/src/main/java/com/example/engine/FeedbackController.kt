package com.example.engine

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.KeyKind
import com.example.data.KeyboardSettings

class FeedbackController(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun trigger(kind: KeyKind, settings: KeyboardSettings) {
        if (settings.vibrationEnabled && settings.vibrationDurationMs > 0) {
            vibrate(settings.vibrationDurationMs.toLong())
        }
        if (settings.soundEnabled && settings.soundVolume > 0.01f) {
            playSound(kind, settings.soundVolume)
        }
    }

    fun triggerTick(settings: KeyboardSettings) {
        if (settings.vibrationEnabled && settings.vibrationDurationMs > 0) {
            vibrate((settings.vibrationDurationMs / 2).coerceAtLeast(6).toLong())
        }
    }

    private fun vibrate(durationMs: Long) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe no-op on restricted devices
        }
    }

    private fun playSound(kind: KeyKind, volume: Float) {
        val am = audioManager ?: return
        val effect = when (kind) {
            KeyKind.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
            KeyKind.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyKind.ENTER -> AudioManager.FX_KEYPRESS_RETURN
            else -> AudioManager.FX_KEYPRESS_STANDARD
        }
        try {
            am.playSoundEffect(effect, volume.coerceIn(0f, 1f))
        } catch (_: Exception) {
            // Safe no-op
        }
    }
}
