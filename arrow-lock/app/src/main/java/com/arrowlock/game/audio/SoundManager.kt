package com.arrowlock.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import com.arrowlock.game.game.SoundFx
import java.util.concurrent.Executors

/** Plays the synthesized effects. Buffers are generated once, off the main thread. */
class SoundManager(private val enabled: () -> Boolean) : SoundFx {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val cache = HashMap<String, ShortArray>()
    private var live = 0

    init {
        worker.execute {
            get("tap") { Synth.tap() }
            get("mistake") { Synth.mistake() }
            for (c in 0..6) get("remove$c") { Synth.remove(c) }
        }
    }

    @Synchronized
    private fun get(key: String, make: () -> ShortArray): ShortArray = cache.getOrPut(key, make)

    private fun play(key: String, make: () -> ShortArray) {
        if (!enabled()) return
        worker.execute {
            if (live >= 8) return@execute
            val pcm = get(key, make)
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(Synth.RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                live++
                val ms = pcm.size * 1000L / Synth.RATE + 150
                main.postDelayed({
                    worker.execute {
                        try { track.release() } catch (_: Exception) { }
                        live--
                    }
                }, ms)
            } catch (_: Exception) {
                // Audio is optional: ignore devices or emulators without an output.
            }
        }
    }

    override fun tap() = play("tap") { Synth.tap() }
    override fun remove(combo: Int) { val c = combo.coerceIn(0, 10); play("remove$c") { Synth.remove(c) } }
    override fun mistake() = play("mistake") { Synth.mistake() }
    override fun hint() = play("hint") { Synth.hint() }
    override fun star(i: Int) = play("star$i") { Synth.star(i) }
    override fun win() = play("win") { Synth.win() }
    override fun lose() = play("lose") { Synth.lose() }
    override fun unlock() = play("unlock") { Synth.unlock() }

    fun release() {
        worker.shutdown()
    }
}
