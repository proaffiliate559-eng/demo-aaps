package com.arrowlock.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Calm generative background music: soft pentatonic bell plucks over a slow C - Am - F - G pad,
 * low-pass filtered and faded in. Rendered live on a background thread; nothing is stored.
 */
class MusicPlayer {
    @Volatile private var running = false
    @Volatile private var generation = 0
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        val my = ++generation
        thread = Thread({ loop(my) }, "arrowlock-music").apply { isDaemon = true; start() }
    }

    /** Stops without blocking: the music thread fades out and releases its AudioTrack itself. */
    fun stop() {
        running = false
        thread = null
    }

    val isPlaying: Boolean get() = running

    private fun loop(my: Int) {
        val track = try {
            val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(min, CHUNK * 4))
                .build()
        } catch (_: Exception) {
            running = false
            return
        }
        val gen = MusicGenerator(RATE)
        val buf = ShortArray(CHUNK)
        try {
            track.play()
            while (running && generation == my) {
                gen.render(buf)
                track.write(buf, 0, buf.size)
            }
            // short fade-out
            gen.fadeOut = true
            repeat(4) { gen.render(buf); track.write(buf, 0, buf.size) }
            track.stop()
        } catch (_: Exception) {
        } finally {
            track.release()
        }
    }

    companion object {
        const val RATE = 22050
        const val CHUNK = 1024
    }
}
