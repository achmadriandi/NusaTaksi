package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

class TaxiAudioEngine {
    @Volatile
    private var running = false

    @Volatile
    private var paused = true

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var targetRpm: Float = 850f

    @Volatile
    private var throttle: Boolean = false

    @Volatile
    private var horn: Boolean = false

    @Volatile
    private var blinkerOn: Boolean = false

    @Volatile
    private var isElectric: Boolean = false

    private var audioThread: Thread? = null

    fun updateTelemetry(
        rpm: Float,
        throttlePressed: Boolean,
        hornPressed: Boolean,
        blinkerActive: Boolean,
        electricVehicle: Boolean
    ) {
        targetRpm = rpm.coerceIn(700f, 7000f)
        throttle = throttlePressed
        horn = hornPressed
        blinkerOn = blinkerActive
        isElectric = electricVehicle
    }

    fun start() {
        paused = false
        if (running) return
        running = true
        audioThread = thread(start = true, isDaemon = true, name = "NusaTaksiAudio") {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                running = false
                return@thread
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes((minBuf * 2).coerceAtLeast(2048))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w("TaxiAudio", "AudioTrack init failed: ${e.message}")
                running = false
                return@thread
            }

            try {
                track.play()
                val chunkSamples = 512
                val pcm = ShortArray(chunkSamples)
                var enginePhase = 0.0
                var subPhase = 0.0
                var hornPhase1 = 0.0
                var hornPhase2 = 0.0
                var smoothRpm = 850.0
                var tickTimer = 0
                var prevBlinker = false

                while (running) {
                    if (paused || isMuted) {
                        pcm.fill(0)
                        track.write(pcm, 0, pcm.size)
                        Thread.sleep(24L)
                        continue
                    }

                    val rTarget = targetRpm.toDouble()
                    val tBoost = if (throttle) 1.0 else 0.45
                    val elec = isElectric
                    val hornNow = horn
                    val blinkNow = blinkerOn

                    if (!blinkNow) {
                        tickTimer = 0
                    } else if (!prevBlinker) {
                        tickTimer = 0
                    }
                    prevBlinker = blinkNow

                    for (i in 0 until chunkSamples) {
                        smoothRpm += (rTarget - smoothRpm) * 0.0018
                        val baseFreq = if (elec) {
                            110.0 + (smoothRpm - 750.0) * 0.065
                        } else {
                            28.0 + (smoothRpm - 750.0) * 0.017
                        }

                        enginePhase += 2.0 * PI * baseFreq / sampleRate
                        subPhase += 2.0 * PI * (baseFreq * 2.0) / sampleRate
                        if (enginePhase > 2.0 * PI) enginePhase -= 2.0 * PI
                        if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI

                        var sample = if (elec) {
                            (sin(enginePhase) * 0.08 + sin(subPhase) * 0.04) * tBoost
                        } else {
                            val fundamental = sin(enginePhase) * 0.12
                            val secondHarm = sin(subPhase) * 0.08
                            val thirdHarm = sin(enginePhase * 3.0) * 0.045
                            (fundamental + secondHarm + thirdHarm) * (0.65 + tBoost * 0.45)
                        }

                        if (hornNow) {
                            // Classic Indonesian dual-tone taxi/bus horn (F4 + A4)
                            hornPhase1 += 2.0 * PI * 349.23 / sampleRate
                            hornPhase2 += 2.0 * PI * 440.0 / sampleRate
                            if (hornPhase1 > 2.0 * PI) hornPhase1 -= 2.0 * PI
                            if (hornPhase2 > 2.0 * PI) hornPhase2 -= 2.0 * PI
                            sample += (sin(hornPhase1) * 0.24 + sin(hornPhase2) * 0.20 + sin(hornPhase1 * 2.0) * 0.07)
                        }

                        if (blinkNow) {
                            val cycle = tickTimer % (sampleRate / 2)
                            if (cycle < 180 || (cycle in (sampleRate / 4)..(sampleRate / 4 + 140))) {
                                sample += 0.12 * sin(tickTimer * 0.45)
                            }
                            tickTimer++
                        }

                        val clamped = (sample * 16000.0).coerceIn(-32000.0, 32000.0)
                        pcm[i] = clamped.toInt().toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (e: Exception) {
                Log.w("TaxiAudio", "Audio playback stopped: ${e.message}")
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            }
        }
    }

    fun pause() {
        paused = true
    }

    fun resume() {
        paused = false
    }

    fun release() {
        running = false
        paused = true
        audioThread?.interrupt()
        audioThread = null
    }
}
