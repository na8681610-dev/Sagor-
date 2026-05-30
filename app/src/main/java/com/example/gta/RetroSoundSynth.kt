package com.example.gta

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

object RetroSoundSynth {
    private const val TAG = "RetroSoundSynth"
    
    private val toneGen: ToneGenerator? by lazy {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 75)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ToneGenerator", e)
            null
        }
    }

    fun playShoot() {
        try {
            // High pitch beep representing bullet fire
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
        } catch (e: Exception) {
            Log.e(TAG, "playShoot error", e)
        }
    }

    fun playSuppressed() {
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 30)
        } catch (e: Exception) {
            Log.e(TAG, "playSuppressed error", e)
        }
    }

    fun playExplosion() {
        try {
            // Heavy alarm buzz low-frequency burst for impact
            toneGen?.startTone(ToneGenerator.TONE_CDMA_PIP, 250)
        } catch (e: Exception) {
            Log.e(TAG, "playExplosion error", e)
        }
    }

    fun playCarHorn() {
        try {
            toneGen?.startTone(ToneGenerator.TONE_DTMF_A, 150)
        } catch (e: Exception) {
            Log.e(TAG, "playCarHorn error", e)
        }
    }

    fun playSiren(high: Boolean) {
        try {
            val tone = if (high) ToneGenerator.TONE_SUP_DIAL else ToneGenerator.TONE_SUP_BUSY
            toneGen?.startTone(tone, 150)
        } catch (e: Exception) {
            Log.e(TAG, "playSiren error", e)
        }
    }

    fun playJingle() {
        Thread {
            try {
                // Synthesized ascending arpeggio for mission success!
                toneGen?.startTone(ToneGenerator.TONE_DTMF_1, 100)
                Thread.sleep(120)
                toneGen?.startTone(ToneGenerator.TONE_DTMF_5, 100)
                Thread.sleep(120)
                toneGen?.startTone(ToneGenerator.TONE_DTMF_9, 100)
                Thread.sleep(120)
                toneGen?.startTone(ToneGenerator.TONE_DTMF_D, 250)
            } catch (e: Exception) {
                Log.e(TAG, "playJingle error", e)
            }
        }.start()
    }

    fun playBustedAlarm() {
        try {
            toneGen?.startTone(ToneGenerator.TONE_SUP_CONGESTION, 600)
        } catch (e: Exception) {
            Log.e(TAG, "playBustedAlarm error", e)
        }
    }
}
