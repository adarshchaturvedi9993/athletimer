package com.luckydev.athletimer.ui

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.luckydev.athletimer.util.AthletimerLog

@Suppress("DEPRECATION")
fun triggerHaptic(context: Context, view: View, pattern: HapticPattern) {
    try {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) {
            val hapticConst = when (pattern) {
                HapticPattern.TAP, HapticPattern.COUNTDOWN_TICK -> HapticFeedbackConstants.CLOCK_TICK
                HapticPattern.PAUSE_SINGLE -> HapticFeedbackConstants.CONTEXT_CLICK
                HapticPattern.PACE_ON_TARGET -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
                HapticPattern.PACE_SLOWER_ALERT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
                HapticPattern.START_DOUBLE,
                HapticPattern.SWITCH_TRIPLE,
                HapticPattern.FINISH_CELEBRATE -> HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(hapticConst)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val supportsAmplitude = vibrator.hasAmplitudeControl()
            val effect = when (pattern) {
                HapticPattern.TAP -> VibrationEffect.createOneShot(
                    20L,
                    if (supportsAmplitude) 110 else VibrationEffect.DEFAULT_AMPLITUDE
                )
                HapticPattern.COUNTDOWN_TICK -> VibrationEffect.createOneShot(
                    30L,
                    if (supportsAmplitude) 160 else VibrationEffect.DEFAULT_AMPLITUDE
                )
                HapticPattern.PAUSE_SINGLE -> VibrationEffect.createOneShot(
                    55L,
                    if (supportsAmplitude) 195 else VibrationEffect.DEFAULT_AMPLITUDE
                )
                HapticPattern.START_DOUBLE -> {
                    val timings = longArrayOf(0L, 65L, 80L, 90L)
                    if (supportsAmplitude) {
                        VibrationEffect.createWaveform(timings, intArrayOf(0, 210, 0, 255), -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
                HapticPattern.SWITCH_TRIPLE -> {
                    val timings = longArrayOf(0L, 65L, 70L, 65L, 70L, 100L)
                    if (supportsAmplitude) {
                        VibrationEffect.createWaveform(timings, intArrayOf(0, 210, 0, 210, 0, 255), -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
                HapticPattern.FINISH_CELEBRATE -> {
                    val timings = longArrayOf(0L, 90L, 70L, 90L, 70L, 240L)
                    if (supportsAmplitude) {
                        VibrationEffect.createWaveform(timings, intArrayOf(0, 230, 0, 245, 0, 255), -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
                HapticPattern.PACE_ON_TARGET -> {
                    val timings = longArrayOf(0L, 70L, 95L, 70L)
                    if (supportsAmplitude) {
                        VibrationEffect.createWaveform(timings, intArrayOf(0, 235, 0, 235), -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
                HapticPattern.PACE_SLOWER_ALERT -> {
                    val timings = longArrayOf(0L, 230L, 110L, 230L, 110L, 380L)
                    if (supportsAmplitude) {
                        VibrationEffect.createWaveform(timings, intArrayOf(0, 255, 0, 255, 0, 255), -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                vibrator.vibrate(effect, audioAttrs)
            }
        } else {
            val timings = when (pattern) {
                HapticPattern.TAP -> longArrayOf(0L, 20L)
                HapticPattern.COUNTDOWN_TICK -> longArrayOf(0L, 30L)
                HapticPattern.PAUSE_SINGLE -> longArrayOf(0L, 55L)
                HapticPattern.START_DOUBLE -> longArrayOf(0L, 65L, 80L, 90L)
                HapticPattern.SWITCH_TRIPLE -> longArrayOf(0L, 65L, 70L, 65L, 70L, 100L)
                HapticPattern.FINISH_CELEBRATE -> longArrayOf(0L, 90L, 70L, 90L, 70L, 240L)
                HapticPattern.PACE_ON_TARGET -> longArrayOf(0L, 70L, 95L, 70L)
                HapticPattern.PACE_SLOWER_ALERT -> longArrayOf(0L, 230L, 110L, 230L, 110L, 380L)
            }
            vibrator.vibrate(timings, -1)
        }
    } catch (t: Throwable) {
        AthletimerLog.w("HapticFeedback", "Unable to trigger haptic feedback pattern=$pattern", t)
    }
}
