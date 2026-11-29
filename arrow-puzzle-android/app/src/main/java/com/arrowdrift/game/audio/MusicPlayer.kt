package com.arrowdrift.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File
import kotlin.concurrent.thread

/** Loops the synthesized background tune. Rendered once to the cache on first use. */
class MusicPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    @Volatile private var wanted = false
    @Volatile private var preparing = false

    fun setPlaying(play: Boolean) {
        wanted = play
        if (play) start() else player?.let { if (it.isPlaying) it.pause() }
    }

    private fun start() {
        player?.let { if (!it.isPlaying) it.start(); return }
        if (preparing) return
        preparing = true
        thread(name = "music-render", isDaemon = true) {
            try {
                val file = File(appContext.cacheDir, "sfx-v1/music.wav").apply { parentFile?.mkdirs() }
                if (!file.exists() || file.length() < 1024) file.writeBytes(Synth.toWav(Synth.music()))
                val mp = MediaPlayer().apply {
                    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    setDataSource(file.absolutePath)
                    isLooping = true
                    setVolume(0.32f, 0.32f)
                    prepare()
                }
                player = mp
                if (wanted) mp.start()
            } catch (_: Exception) {
                // Music is optional; the game keeps working silently if audio fails.
            } finally {
                preparing = false
            }
        }
    }

    fun release() {
        player?.release()
        player = null
    }
}
