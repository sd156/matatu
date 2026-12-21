package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.SoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundCue {
    CARD_TAP,
    CARD_PLAY,
    CARD_DRAW,
    DECK_TAP,
    DECK_SHUFFLE,
    DEAL_CASCADE,
    POWER_ACTION,
    PENALTY,
    CUT_CALL,
    VICTORY,
    DEFEAT,
    INVALID
}

object SoundManager {

    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun play(cue: SoundCue, pack: SoundPack, enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            runCatching {
                val samples = synthesize(cue, pack)
                playPcm(samples)
            }
        }
    }

    private fun synthesize(cue: SoundCue, pack: SoundPack): ShortArray {
        return when (pack) {
            SoundPack.CLASSIC_FELT -> when (cue) {
                SoundCue.CARD_TAP -> noiseClick(durationMs = 45, cutoff = 0.35, gain = 0.42)
                SoundCue.CARD_PLAY -> mix(
                    noiseBurst(durationMs = 85, decay = 28.0, gain = 0.48),
                    tone(175.0, 95.0, durationMs = 70, decay = 32.0, gain = 0.25)
                )
                SoundCue.CARD_DRAW -> noiseBurst(durationMs = 110, decay = 14.0, gain = 0.32)
                SoundCue.DECK_TAP -> mix(
                    noiseClick(durationMs = 38, cutoff = 0.48, gain = 0.50),
                    tone(140.0, 88.0, durationMs = 55, decay = 36.0, gain = 0.34)
                )
                SoundCue.DECK_SHUFFLE -> riffleShuffle(clicks = 14, spacingMs = 24, gain = 0.44, seed = 101)
                SoundCue.DEAL_CASCADE -> dealTicks(cards = 6, spacingMs = 68, cutoff = 0.42, gain = 0.36)
                SoundCue.POWER_ACTION -> chord(listOf(523.25, 659.25, 783.99), durationMs = 260, decay = 7.5, gain = 0.28)
                SoundCue.PENALTY -> sequence(
                    tone(150.0, 72.0, durationMs = 130, decay = 14.0, gain = 0.52),
                    tone(120.0, 58.0, durationMs = 160, decay = 12.0, gain = 0.55)
                )
                SoundCue.CUT_CALL -> arpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteMs = 75, tailMs = 280, gain = 0.32)
                SoundCue.VICTORY -> arpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), noteMs = 85, tailMs = 380, gain = 0.34)
                SoundCue.DEFEAT -> arpeggio(listOf(392.0, 349.23, 311.13, 261.63), noteMs = 110, tailMs = 320, gain = 0.28)
                SoundCue.INVALID -> tone(180.0, 140.0, durationMs = 95, decay = 22.0, gain = 0.32)
            }

            SoundPack.KAMPALA_DRUMS -> when (cue) {
                SoundCue.CARD_TAP -> marimbaNote(440.0, durationMs = 75, gain = 0.36)
                SoundCue.CARD_PLAY -> mix(
                    drumHit(startFreq = 165.0, endFreq = 82.0, durationMs = 120, decay = 16.0, gain = 0.56),
                    noiseBurst(durationMs = 42, decay = 40.0, gain = 0.25)
                )
                SoundCue.CARD_DRAW -> mix(
                    drumHit(startFreq = 260.0, endFreq = 175.0, durationMs = 80, decay = 24.0, gain = 0.32),
                    noiseBurst(durationMs = 60, decay = 22.0, gain = 0.22)
                )
                SoundCue.DECK_TAP -> mix(
                    drumHit(startFreq = 195.0, endFreq = 105.0, durationMs = 85, decay = 22.0, gain = 0.44),
                    noiseClick(durationMs = 34, cutoff = 0.44, gain = 0.32)
                )
                SoundCue.DECK_SHUFFLE -> mix(
                    riffleShuffle(clicks = 15, spacingMs = 22, gain = 0.40, seed = 202),
                    sequence(
                        drumHit(175.0, 95.0, durationMs = 95, decay = 18.0, gain = 0.28),
                        drumHit(145.0, 80.0, durationMs = 110, decay = 16.0, gain = 0.24)
                    )
                )
                SoundCue.DEAL_CASCADE -> mix(
                    dealTicks(cards = 6, spacingMs = 66, cutoff = 0.38, gain = 0.30),
                    arpeggio(listOf(330.0, 392.0, 440.0, 493.88), noteMs = 65, tailMs = 120, gain = 0.14)
                )
                SoundCue.POWER_ACTION -> arpeggio(listOf(392.0, 493.88, 587.33), noteMs = 58, tailMs = 220, gain = 0.36)
                SoundCue.PENALTY -> sequence(
                    drumHit(140.0, 58.0, durationMs = 135, decay = 11.0, gain = 0.62),
                    drumHit(115.0, 48.0, durationMs = 175, decay = 9.5, gain = 0.66)
                )
                SoundCue.CUT_CALL -> sequence(
                    drumHit(180.0, 90.0, durationMs = 95, decay = 18.0, gain = 0.48),
                    arpeggio(listOf(440.0, 554.37, 659.25, 880.0), noteMs = 68, tailMs = 290, gain = 0.34)
                )
                SoundCue.VICTORY -> arpeggio(listOf(392.0, 493.88, 587.33, 783.99, 987.77), noteMs = 80, tailMs = 420, gain = 0.36)
                SoundCue.DEFEAT -> sequence(
                    drumHit(160.0, 95.0, durationMs = 140, decay = 12.0, gain = 0.42),
                    marimbaNote(261.63, durationMs = 240, gain = 0.28)
                )
                SoundCue.INVALID -> drumHit(110.0, 75.0, durationMs = 95, decay = 20.0, gain = 0.42)
            }

            SoundPack.ELECTRIC_LOUNGE -> when (cue) {
                SoundCue.CARD_TAP -> synthPing(880.0, durationMs = 55, decay = 38.0, gain = 0.24)
                SoundCue.CARD_PLAY -> mix(
                    synthPing(520.0, durationMs = 75, decay = 26.0, gain = 0.25),
                    noiseClick(durationMs = 35, cutoff = 0.6, gain = 0.22)
                )
                SoundCue.CARD_DRAW -> tone(380.0, 620.0, durationMs = 85, decay = 18.0, gain = 0.22)
                SoundCue.DECK_TAP -> mix(
                    synthPing(360.0, durationMs = 60, decay = 30.0, gain = 0.26),
                    noiseClick(durationMs = 28, cutoff = 0.58, gain = 0.22)
                )
                SoundCue.DECK_SHUFFLE -> mix(
                    riffleShuffle(clicks = 14, spacingMs = 20, gain = 0.30, seed = 303),
                    arpeggio(listOf(523.25, 659.25, 783.99, 987.77), noteMs = 55, tailMs = 160, gain = 0.14)
                )
                SoundCue.DEAL_CASCADE -> arpeggio(listOf(523.25, 587.33, 659.25, 783.99), noteMs = 58, tailMs = 120, gain = 0.20)
                SoundCue.POWER_ACTION -> chord(listOf(587.33, 739.99, 880.0, 1108.73), durationMs = 300, decay = 6.5, gain = 0.24)
                SoundCue.PENALTY -> sequence(
                    tone(260.0, 110.0, durationMs = 115, decay = 14.0, gain = 0.38),
                    tone(200.0, 82.0, durationMs = 145, decay = 12.0, gain = 0.42)
                )
                SoundCue.CUT_CALL -> arpeggio(listOf(587.33, 739.99, 880.0, 1174.66), noteMs = 62, tailMs = 320, gain = 0.26)
                SoundCue.VICTORY -> arpeggio(listOf(587.33, 739.99, 880.0, 1174.66, 1479.98), noteMs = 75, tailMs = 420, gain = 0.28)
                SoundCue.DEFEAT -> arpeggio(listOf(440.0, 392.0, 329.63, 246.94), noteMs = 100, tailMs = 300, gain = 0.24)
                SoundCue.INVALID -> tone(240.0, 180.0, durationMs = 85, decay = 24.0, gain = 0.25)
            }

            SoundPack.WOODBLOCK_STUDIO -> when (cue) {
                SoundCue.CARD_TAP -> marimbaNote(720.0, durationMs = 55, gain = 0.30)
                SoundCue.CARD_PLAY -> mix(
                    marimbaNote(310.0, durationMs = 75, gain = 0.38),
                    noiseClick(durationMs = 30, cutoff = 0.52, gain = 0.34)
                )
                SoundCue.CARD_DRAW -> mix(
                    noiseBurst(durationMs = 95, decay = 16.0, gain = 0.30),
                    marimbaNote(480.0, durationMs = 52, gain = 0.16)
                )
                SoundCue.DECK_TAP -> mix(
                    marimbaNote(250.0, durationMs = 68, gain = 0.42),
                    noiseClick(durationMs = 32, cutoff = 0.50, gain = 0.38)
                )
                SoundCue.DECK_SHUFFLE -> riffleShuffle(clicks = 16, spacingMs = 19, gain = 0.46, seed = 404)
                SoundCue.DEAL_CASCADE -> dealTicks(cards = 6, spacingMs = 62, cutoff = 0.52, gain = 0.42)
                SoundCue.POWER_ACTION -> arpeggio(listOf(440.0, 554.37, 659.25), noteMs = 50, tailMs = 180, gain = 0.30)
                SoundCue.PENALTY -> sequence(
                    marimbaNote(196.0, durationMs = 100, gain = 0.48),
                    marimbaNote(146.83, durationMs = 140, gain = 0.50)
                )
                SoundCue.CUT_CALL -> arpeggio(listOf(493.88, 622.25, 739.99, 987.77), noteMs = 65, tailMs = 260, gain = 0.30)
                SoundCue.VICTORY -> arpeggio(listOf(493.88, 622.25, 739.99, 987.77, 1244.51), noteMs = 72, tailMs = 340, gain = 0.32)
                SoundCue.DEFEAT -> arpeggio(listOf(349.23, 311.13, 277.18, 220.0), noteMs = 98, tailMs = 260, gain = 0.26)
                SoundCue.INVALID -> marimbaNote(200.0, durationMs = 70, gain = 0.34)
            }
        }
    }

    private fun riffleShuffle(clicks: Int, spacingMs: Int, gain: Double, seed: Int): ShortArray {
        val rng = Random(seed)
        val stepSamples = (SAMPLE_RATE * spacingMs) / 1000
        val clickLen = (SAMPLE_RATE * 26) / 1000
        val tailLen = (SAMPLE_RATE * 90) / 1000
        val total = clicks * stepSamples + tailLen
        val out = ShortArray(total)

        // Part 1: Rapid deck riffle flutter
        for (c in 0 until clicks) {
            val jitter = rng.nextInt(-35, 35)
            val start = (c * stepSamples + jitter).coerceIn(0, total - clickLen - 1)
            val localGain = gain * (0.65 + 0.35 * sin(c.toDouble() / clicks * PI))
            var prev = 0.0
            for (i in 0 until clickLen) {
                val t = i.toDouble() / SAMPLE_RATE
                val raw = (rng.nextDouble() * 2.0) - 1.0
                val filtered = prev * 0.42 + raw * 0.58
                prev = filtered
                val env = exp(-95.0 * t) * attack(i, 10)
                val add = (filtered * env * localGain * Short.MAX_VALUE).toInt()
                val idx = start + i
                out[idx] = (out[idx].toInt() + add).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        // Part 2: Subtle soft bridge settle thump
        val settleStart = (total - tailLen).coerceAtLeast(0)
        for (i in 0 until minOf(tailLen, total - settleStart)) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = sin(2.0 * PI * 140.0 * t) * exp(-28.0 * t)
            val add = (wave * gain * 0.35 * Short.MAX_VALUE).toInt()
            val idx = settleStart + i
            out[idx] = (out[idx].toInt() + add).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun dealTicks(cards: Int, spacingMs: Int, cutoff: Double, gain: Double): ShortArray {
        val rng = Random(77)
        val step = (SAMPLE_RATE * spacingMs) / 1000
        val tickLen = (SAMPLE_RATE * 58) / 1000
        val total = cards * step + tickLen
        val out = ShortArray(total)
        for (c in 0 until cards) {
            val start = c * step
            var prev = 0.0
            val cardGain = gain * (0.85 + 0.15 * (c % 2))
            for (i in 0 until tickLen) {
                val t = i.toDouble() / SAMPLE_RATE
                val raw = (rng.nextDouble() * 2.0) - 1.0
                val filtered = prev * (1.0 - cutoff) + raw * cutoff
                prev = filtered
                val env = exp(-36.0 * t) * attack(i, 16)
                val add = (filtered * env * cardGain * Short.MAX_VALUE).toInt()
                val idx = start + i
                out[idx] = (out[idx].toInt() + add).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val byteBufferSize = maxOf(
            samples.size * 2,
            AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        )

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteBufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 45L
            Thread.sleep(sleepMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun tone(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        decay: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-decay * t) * attack(i, 40)
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun drumHit(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        decay: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val drop = exp(-22.0 * t)
            val freq = endFreq + (startFreq - endFreq) * drop
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val body = sin(phase) + 0.25 * sin(phase * 2.0)
            val env = exp(-decay * t) * attack(i, 25)
            out[i] = (body * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun marimbaNote(freq: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 3.0 * t) * exp(-25.0 * t)
            val env = exp(-14.0 * t) * attack(i, 30)
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthPing(freq: Double, durationMs: Int, decay: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = sin(2.0 * PI * freq * t) + 0.2 * sin(2.0 * PI * freq * 2.0 * t)
            val env = exp(-decay * t) * attack(i, 20)
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun noiseBurst(durationMs: Int, decay: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val raw = (rng.nextDouble() * 2.0) - 1.0
            val smoothed = prev * 0.55 + raw * 0.45
            prev = smoothed
            val env = exp(-decay * t) * attack(i, 25)
            out[i] = (smoothed * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun noiseClick(durationMs: Int, cutoff: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(99)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val raw = (rng.nextDouble() * 2.0) - 1.0
            val filtered = prev * (1.0 - cutoff) + raw * cutoff
            prev = filtered
            val env = exp(-48.0 * t) * attack(i, 12)
            out[i] = (filtered * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun chord(freqs: List<Double>, durationMs: Int, decay: Double, gain: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val inv = 1.0 / freqs.size
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t)
            }
            val env = exp(-decay * t) * attack(i, 60)
            out[i] = (sum * inv * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun arpeggio(freqs: List<Double>, noteMs: Int, tailMs: Int, gain: Double): ShortArray {
        val step = (SAMPLE_RATE * noteMs) / 1000
        val tail = (SAMPLE_RATE * tailMs) / 1000
        val total = step * freqs.size + tail
        val out = ShortArray(total)
        freqs.forEachIndexed { idx, freq ->
            val start = idx * step
            val len = minOf(total - start, tail + step)
            for (i in 0 until len) {
                val t = i.toDouble() / SAMPLE_RATE
                val wave = sin(2.0 * PI * freq * t) + 0.18 * sin(2.0 * PI * freq * 2.0 * t)
                val env = exp(-7.5 * t) * attack(i, 35)
                val sample = out[start + i].toInt() + (wave * env * gain * Short.MAX_VALUE).toInt()
                out[start + i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun mix(a: ShortArray, b: ShortArray): ShortArray {
        val len = maxOf(a.size, b.size)
        val out = ShortArray(len)
        for (i in 0 until len) {
            val sa = if (i < a.size) a[i].toInt() else 0
            val sb = if (i < b.size) b[i].toInt() else 0
            out[i] = (sa + sb).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun sequence(a: ShortArray, b: ShortArray): ShortArray {
        val out = ShortArray(a.size + b.size)
        a.copyInto(out, 0)
        b.copyInto(out, a.size)
        return out
    }

    private fun attack(sampleIndex: Int, rampSamples: Int): Double {
        return if (sampleIndex < rampSamples) sampleIndex.toDouble() / rampSamples else 1.0
    }
}
