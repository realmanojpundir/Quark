package com.manojpundir.quark.player.audio.eq

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.data.audio.eq.EqAudioEffect
import com.manojpundir.quark.data.audio.eq.EqProcessingSpec
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

class AudioEffectStageTest {
    private val rate = 48_000

    private fun spec(effect: EqAudioEffect) =
        EqProcessingSpec(
            enabled = false,
            preampDb = 0.0,
            bands = emptyList(),
            audioEffect = effect,
        )

    @Test
    fun `off is an exact pass through`() {
        val samples = sine(440.0, 2_000)
        assertThat(processor(spec(EqAudioEffect.OFF)).run(samples)).isEqualTo(samples)
    }

    @Test
    fun `club boosts sub bass relative to muddy mid range`() {
        val subGain = steadyGain(EqAudioEffect.CLUB, 65.0)
        val mudGain = steadyGain(EqAudioEffect.CLUB, 310.0)
        assertThat(subGain).isGreaterThan(mudGain * 1.5)
    }

    @Test
    fun `open air controls low mid boom and lifts vocal clarity`() {
        val boomGain = steadyGain(EqAudioEffect.OPEN_AIR, 210.0)
        val vocalGain = steadyGain(EqAudioEffect.OPEN_AIR, 2_400.0)
        assertThat(vocalGain).isGreaterThan(boomGain * 1.6)
    }

    @Test
    fun `folk puts vocals forward and cuts boomy sub and harsh highs`() {
        val subGain = steadyGain(EqAudioEffect.FOLK, 35.0)
        val vocalGain = steadyGain(EqAudioEffect.FOLK, 1_100.0)
        val harshHighGain = steadyGain(EqAudioEffect.FOLK, 12_000.0)
        assertThat(vocalGain).isGreaterThan(subGain * 1.4)
        assertThat(vocalGain).isGreaterThan(harshHighGain * 1.4)
    }

    @Test
    fun `lounge stays warm and reduces harsh treble`() {
        val lowGain = steadyGain(EqAudioEffect.LOUNGE, 85.0)
        val trebleGain = steadyGain(EqAudioEffect.LOUNGE, 8_000.0)
        assertThat(lowGain).isGreaterThan(trebleGain * 1.7)
    }

    @Test
    fun `lofi strongly rolls off high frequencies compared to warm mids`() {
        val midGain = steadyGain(EqAudioEffect.LOFI, 450.0)
        val highGain = steadyGain(EqAudioEffect.LOFI, 8_000.0)
        assertThat(midGain).isGreaterThan(highGain * 3.0)
    }

    @Test
    fun `slow plus reverb slows tempo and creates a sustained reverb tail`() {
        assertThat(EqAudioEffect.SLOW_REVERB.speedMultiplier).isLessThan(1.0f)

        val eq = processor(spec(EqAudioEffect.SLOW_REVERB))
        // Feed a burst then silence and check that the reverb tail rings on.
        eq.run(sine(440.0, 12_000, amplitude = 0.4))
        val tail = eq.run(ShortArray(24_000 * 2))
        val tailRms = rms(tail.copyOfRange(8_000, tail.size))
        assertThat(tailRms).isGreaterThan(80.0)
    }

    @Test
    fun `wash out sweeps high pass up and builds reverb then restores bass when turned off`() {
        val eq = processor(spec(EqAudioEffect.WASH_OUT))
        val bassInput = sine(60.0, rate * 3, amplitude = 0.35)
        val out = eq.run(bassInput)

        // Compare early bass RMS vs fully swept wash-out bass RMS.
        val earlyRms = rms(out.copyOfRange(2_000, 10_000))
        val lateRms = rms(out.copyOfRange(out.size - 16_000, out.size))
        assertThat(lateRms).isLessThan(earlyRms * 0.55)

        // Feed a mid-frequency vocal-range burst to confirm the Wash Out reverb tail rings on.
        eq.run(sine(800.0, 12_000, amplitude = 0.35))
        val washTail = eq.run(ShortArray(16_000 * 2))
        assertThat(rms(washTail)).isGreaterThan(30.0)

        // Turn Wash Out OFF -> heavy bass returns cleanly.
        eq.setSpec(spec(EqAudioEffect.OFF))
        val dropped = eq.run(sine(60.0, rate, amplitude = 0.35))
        val droppedRms = rms(dropped.copyOfRange(dropped.size - 16_000, dropped.size))
        assertThat(droppedRms).isGreaterThan(lateRms * 1.6)
    }

    @Test
    fun `flanger modulates signal level over time`() {
        val eq = processor(spec(EqAudioEffect.FLANGER))
        val input = sine(1_000.0, rate * 2, amplitude = 0.3)
        val output = eq.run(input)

        val chunkSize = 4_800 * 2
        val chunkRms =
            (output.size / chunkSize - 2).let { count ->
                (2 until count + 2).map { idx ->
                    rms(output.copyOfRange(idx * chunkSize, (idx + 1) * chunkSize))
                }
            }
        val spread = chunkRms.max() - chunkRms.min()
        assertThat(spread).isGreaterThan(500.0)
    }

    @Test
    fun `echo creates a distinct repeating peak around 360ms`() {
        val eq = processor(spec(EqAudioEffect.ECHO))
        val totalFrames = rate
        val samples = ShortArray(totalFrames * 2)
        // 5ms impulse burst near the start
        for (i in 0 until 240) {
            val s = (0.5 * 32_767 * sin(2 * PI * 800.0 * i / rate)).toInt().toShort()
            samples[i * 2] = s
            samples[i * 2 + 1] = s
        }
        val output = eq.run(samples)

        // Silence between 150ms..250ms should be near zero; echo around 350ms..400ms should ring.
        val gapStart = (0.15 * rate).toInt() * 2
        val gapEnd = (0.25 * rate).toInt() * 2
        val echoStart = (0.355 * rate).toInt() * 2
        val echoEnd = (0.39 * rate).toInt() * 2

        val gapRms = rms(output.copyOfRange(gapStart, gapEnd))
        val echoRms = rms(output.copyOfRange(echoStart, echoEnd))
        assertThat(echoRms).isGreaterThan(gapRms * 10.0 + 200.0)
    }

    @Test
    fun `every effect handles full scale input without overflow or silence`() {
        val input = sine(440.0, 24_000, amplitude = 0.98)
        for (effect in EqAudioEffect.entries) {
            val eq = processor(spec(effect))
            val out = eq.run(input)
            assertThat(out).hasLength(input.size)
            assertThat(rms(out)).isGreaterThan(500.0)
        }
    }

    @Test
    fun `turning an effect off returns to exact pass through`() {
        val eq = processor(spec(EqAudioEffect.ECHO))
        eq.run(sine(440.0, 12_000))
        eq.setSpec(spec(EqAudioEffect.OFF))
        eq.run(sine(440.0, 12_000, start = 12_000))
        val tail = sine(440.0, 2_000, start = 24_000)
        assertThat(eq.run(tail)).isEqualTo(tail)
    }

    @Test
    fun `effects work on mono streams without crashing`() {
        val input = sine(440.0, 8_000, channels = 1, amplitude = 0.3)
        for (effect in EqAudioEffect.entries) {
            val eq = processor(spec(effect), channels = 1)
            val out = eq.run(input)
            assertThat(out).hasLength(input.size)
        }
    }

    private fun steadyGain(
        effect: EqAudioEffect,
        frequency: Double,
    ): Double {
        val eq = processor(spec(effect))
        val input = sine(frequency, 24_000, amplitude = 0.25)
        val out = eq.run(input)
        val inRms = rms(input.copyOfRange(input.size - 16_000, input.size))
        val outRms = rms(out.copyOfRange(out.size - 16_000, out.size))
        return outRms / inRms
    }

    private fun rms(samples: ShortArray): Double =
        sqrt(samples.sumOf { it.toDouble() * it.toDouble() } / samples.size.coerceAtLeast(1))

    private fun processor(
        spec: EqProcessingSpec,
        channels: Int = 2,
    ) = EqualizerAudioProcessor().apply {
        setSpec(spec)
        configure(AudioProcessor.AudioFormat(rate, channels, C.ENCODING_PCM_16BIT))
        flush(AudioProcessor.StreamMetadata.DEFAULT)
    }

    private fun sine(
        frequency: Double,
        frames: Int,
        channels: Int = 2,
        amplitude: Double = 0.2,
        start: Int = 0,
    ): ShortArray =
        ShortArray(frames * channels) { i ->
            val frame = start + i / channels
            (amplitude * 32_767 * sin(2 * PI * frequency * frame / rate)).toInt().toShort()
        }

    private fun EqualizerAudioProcessor.run(samples: ShortArray): ShortArray {
        val input = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.nativeOrder())
        samples.forEach(input::putShort)
        input.flip()
        queueInput(input)
        val output = getOutput()
        return ShortArray(output.remaining() / 2) { output.getShort() }
    }
}
