package com.example.reminder

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

object WaterRingtoneGenerator {

    private const val DEFAULT_SAMPLE_RATE = 22050
    private const val DEFAULT_CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16

    data class WavAudio(
        val sampleRate: Int,
        val channels: Int,
        val pcmSamples: ShortArray,
    )

    /**
     * Generates a refreshing 4-note ascending water-droplet marimba chime as a WAV file.
     */
    fun generateChimeWav(
        outputFile: File,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        channels: Int = DEFAULT_CHANNELS,
    ) {
        val pcm = generateChimePcm(sampleRate = sampleRate, channels = channels)
        writeWavFile(outputFile, sampleRate, channels, pcm)
    }

    /**
     * Combines an intro water-droplet chime, a brief pause, the synthesized TTS voice WAV,
     * and a gentle closing sparkle chime into a single polished reminder ringtone WAV.
     */
    fun buildCombinedRingtone(voiceWavFile: File, outputFile: File): Boolean {
        val voice = readWavFile(voiceWavFile) ?: return false
        if (voice.pcmSamples.isEmpty()) return false

        val introChime = generateChimePcm(
            sampleRate = voice.sampleRate,
            channels = voice.channels,
        )
        val pauseSamples = ShortArray((voice.sampleRate * 0.16 * voice.channels).toInt())
        val outroSparkle = generateSingleDropPcm(
            frequencyHz = 1046.50, // C6 sparkle
            durationSec = 0.45,
            amplitude = 0.35,
            sampleRate = voice.sampleRate,
            channels = voice.channels,
        )

        val combined = ShortArray(
            introChime.size + pauseSamples.size + voice.pcmSamples.size + pauseSamples.size + outroSparkle.size
        )
        var offset = 0
        introChime.copyInto(combined, offset)
        offset += introChime.size
        pauseSamples.copyInto(combined, offset)
        offset += pauseSamples.size
        voice.pcmSamples.copyInto(combined, offset)
        offset += voice.pcmSamples.size
        pauseSamples.copyInto(combined, offset)
        offset += pauseSamples.size
        outroSparkle.copyInto(combined, offset)

        writeWavFile(outputFile, voice.sampleRate, voice.channels, combined)
        return true
    }

    fun generateChimePcm(
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        channels: Int = DEFAULT_CHANNELS,
    ): ShortArray {
        // Ascending C-major pentatonic / droplet arpeggio: C5 -> E5 -> G5 -> C6
        val notes = listOf(
            Triple(523.25, 0.00, 0.34),
            Triple(659.25, 0.13, 0.34),
            Triple(783.99, 0.26, 0.36),
            Triple(1046.50, 0.39, 0.55),
        )
        val totalDurationSec = 1.05
        val frameCount = (sampleRate * totalDurationSec).toInt()
        val mixBuffer = DoubleArray(frameCount)

        for ((freq, startSec, noteDuration) in notes) {
            val startFrame = (startSec * sampleRate).toInt()
            val noteFrames = (noteDuration * sampleRate).toInt()
            for (i in 0 until noteFrames) {
                val frameIdx = startFrame + i
                if (frameIdx >= frameCount) break
                val t = i.toDouble() / sampleRate.toDouble()
                // Smooth fast attack + natural marimba/water-drop decay
                val attack = (t / 0.008).coerceIn(0.0, 1.0)
                val decay = exp(-t * 6.5)
                // Gentle pitch bend upward at attack mimics a liquid droplet "bloop"
                val dropletPitch = freq * (1.0 + 0.025 * exp(-t * 45.0))
                val fundamental = sin(2.0 * PI * dropletPitch * t)
                val harmonic2 = 0.28 * sin(2.0 * PI * (dropletPitch * 2.0) * t) * exp(-t * 10.0)
                val harmonic3 = 0.10 * sin(2.0 * PI * (dropletPitch * 3.0) * t) * exp(-t * 14.0)
                mixBuffer[frameIdx] += 0.42 * attack * decay * (fundamental + harmonic2 + harmonic3)
            }
        }

        val out = ShortArray(frameCount * channels)
        for (frame in 0 until frameCount) {
            val sample = (mixBuffer[frame].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).roundToInt().toShort()
            for (ch in 0 until channels) {
                out[frame * channels + ch] = sample
            }
        }
        return out
    }

    private fun generateSingleDropPcm(
        frequencyHz: Double,
        durationSec: Double,
        amplitude: Double,
        sampleRate: Int,
        channels: Int,
    ): ShortArray {
        val frameCount = (sampleRate * durationSec).toInt()
        val out = ShortArray(frameCount * channels)
        for (i in 0 until frameCount) {
            val t = i.toDouble() / sampleRate.toDouble()
            val attack = (t / 0.006).coerceIn(0.0, 1.0)
            val decay = exp(-t * 7.5)
            val value = amplitude * attack * decay * (
                sin(2.0 * PI * frequencyHz * t) +
                    0.22 * sin(2.0 * PI * frequencyHz * 2.0 * t)
                )
            val sample = (value.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).roundToInt().toShort()
            for (ch in 0 until channels) {
                out[i * channels + ch] = sample
            }
        }
        return out
    }

    fun readWavFile(file: File): WavAudio? {
        if (!file.exists() || file.length() < 44) return null
        val bytes = file.readBytes()
        if (bytes.size < 44) return null
        val header = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (header != "RIFF" || wave != "WAVE") return null

        var pos = 12
        var sampleRate = DEFAULT_SAMPLE_RATE
        var channels = DEFAULT_CHANNELS
        var bitsPerSample = BITS_PER_SAMPLE
        var dataOffset = -1
        var dataSize = 0

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(pos + 4)
            val chunkDataStart = pos + 8
            if (chunkSize < 0 || chunkDataStart + chunkSize > bytes.size) break

            when (chunkId) {
                "fmt " -> if (chunkSize >= 16) {
                    val audioFormat = buf.getShort(chunkDataStart).toInt() and 0xFFFF
                    if (audioFormat != 1) return null // PCM only
                    channels = buf.getShort(chunkDataStart + 2).toInt() and 0xFFFF
                    sampleRate = buf.getInt(chunkDataStart + 4)
                    bitsPerSample = buf.getShort(chunkDataStart + 14).toInt() and 0xFFFF
                }
                "data" -> {
                    dataOffset = chunkDataStart
                    dataSize = chunkSize
                    break
                }
            }
            pos = chunkDataStart + chunkSize + (chunkSize % 2)
        }

        if (dataOffset < 0 || bitsPerSample != 16 || channels <= 0 || sampleRate <= 0) return null
        val sampleCount = dataSize / 2
        val samples = ShortArray(sampleCount)
        val dataBuf = ByteBuffer.wrap(bytes, dataOffset, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            samples[i] = dataBuf.short
        }
        return WavAudio(sampleRate = sampleRate, channels = channels, pcmSamples = samples)
    }

    fun writeWavFile(
        outputFile: File,
        sampleRate: Int,
        channels: Int,
        pcmSamples: ShortArray,
    ) {
        outputFile.parentFile?.mkdirs()
        val byteRate = sampleRate * channels * (BITS_PER_SAMPLE / 8)
        val blockAlign = channels * (BITS_PER_SAMPLE / 8)
        val dataSize = pcmSamples.size * 2
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // Subchunk1Size for PCM
            putShort(1.toShort()) // AudioFormat = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(BITS_PER_SAMPLE.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())

        val sampleBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcmSamples) {
            sampleBuf.putShort(s)
        }
        out.write(sampleBuf.array())

        RandomAccessFile(outputFile, "rw").use { raf ->
            raf.setLength(0L)
            raf.write(out.toByteArray())
        }
    }
}
