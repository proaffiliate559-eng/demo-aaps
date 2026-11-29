package com.arrowdrift.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

enum class Sfx(val volume: Float) {
    TAP(0.55f), CLICK(0.45f), REMOVE(0.8f), MISTAKE(0.9f), HINT(0.8f), COMPLETE(0.9f), GAME_OVER(0.85f), STAR(0.7f)
}

/** Plays the synthesized effects and drives haptic feedback. */
class SoundManager(context: Context) {

    var soundEnabled = true
    var hapticsEnabled = true

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()

    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val loaded = ConcurrentHashMap.newKeySet<Int>()
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded += sampleId }
        thread(name = "sfx-render", isDaemon = true) {
            val dir = File(appContext.cacheDir, "sfx-v1").apply { mkdirs() }
            for (sfx in Sfx.entries) {
                val file = File(dir, "${sfx.name.lowercase()}.wav")
                if (!file.exists() || file.length() < 64) {
                    val samples = when (sfx) {
                        Sfx.TAP -> Synth.tap()
                        Sfx.CLICK -> Synth.uiClick()
                        Sfx.REMOVE -> Synth.remove()
                        Sfx.MISTAKE -> Synth.mistake()
                        Sfx.HINT -> Synth.hint()
                        Sfx.COMPLETE -> Synth.levelComplete()
                        Sfx.GAME_OVER -> Synth.gameOver()
                        Sfx.STAR -> Synth.star()
                    }
                    file.writeBytes(Synth.toWav(samples))
                }
                ids[sfx] = pool.load(file.absolutePath, 1)
            }
        }
    }

    /** [pitch] in 0.5..2.0; used to make consecutive removals rise in pitch like a combo. */
    fun play(sfx: Sfx, pitch: Float = 1f) {
        if (!soundEnabled) return
        val id = ids[sfx] ?: return
        if (id !in loaded) return
        pool.play(id, sfx.volume, sfx.volume, 1, 0, pitch.coerceIn(0.5f, 2f))
    }

    fun vibrate(kind: Haptic) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= 26) {
            val effect = when (kind) {
                Haptic.LIGHT -> VibrationEffect.createOneShot(12, 60)
                Haptic.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 40, 50, 60), intArrayOf(0, 200, 0, 255), -1)
                Haptic.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 30, 60, 30, 60, 50), intArrayOf(0, 120, 0, 160, 0, 220), -1)
            }
            v.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(if (kind == Haptic.ERROR) 120L else 20L)
        }
    }

    fun release() = pool.release()
}

enum class Haptic { LIGHT, ERROR, SUCCESS }
