package com.manojpundir.quark.player.audio.eq

import com.manojpundir.quark.data.audio.eq.EqAudioEffect
import com.manojpundir.quark.data.audio.eq.EqBand
import com.manojpundir.quark.data.audio.eq.EqFilterMath
import com.manojpundir.quark.data.audio.eq.EqFilterType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time audio effects stage sitting after the equalizer and spatializer, before the soft
 * limiter. Supports tonal voicing presets (Club, Open-Air, Folk, Lounge), Lo-fi tape/vinyl,
 * Slow + Reverb, DJ Wash Out (coupled rising HPF + reverb wash with a clean bass-drop release),
 * stereo quadrature Flanger, and stereo ping-pong Echo.
 *
 * Delay buffers are allocated lazily only when an effect that needs them is selected, and zeroed
 * on flush. Zero allocations happen per audio frame during processing.
 * Off is an exact pass-through, and transitions glide smoothly to prevent clicks.
 */
internal class AudioEffectStage(
    private val sampleRate: Int,
    private val channelCount: Int,
) {
    private var requestedEffect: EqAudioEffect = EqAudioEffect.OFF
    private var activeEffect: EqAudioEffect = EqAudioEffect.OFF
    private var wet = 0.0
    private var targetWet = 0.0
    private var wetStep = 0.0
    private var wetRampFrames = 0

    // Voicing biquads and gain for the active effect
    private var biquads: Array<EffectBiquad> = emptyArray()
    private var voicingGain = 1.0

    // Wash Out state: sweeps from 0 -> 1 over ~2.2s; dropping to OFF restores bass in ~40ms while
    // letting the reverb tail fade over ~350ms.
    private var washProgress = 0.0
    private var washDropping = false
    private var washTail = 0.0
    private var washTailStep = 0.0
    private var washTailFrames = 0
    private var washControlCounter = 0
    private var washHpf: EffectBiquad? = null

    // Shared stereo reverb tank (allocated lazily)
    private var reverb: StereoReverb? = null

    // Stereo ping-pong echo (allocated lazily)
    private var echo: StereoEcho? = null

    // Stereo quadrature flanger (allocated lazily)
    private var flanger: StereoFlanger? = null

    // Lo-fi wow/flutter wobble + gated crackle (allocated lazily)
    private var lofiWow: LofiWow? = null
    private var crackleSeed = 0x12345678L
    private var crackleEnv = 0.0
    private var crackleLp = 0.0
    private val crackleEnvCoeff = coeffForSeconds(0.08)

    // Lounge soft-knee loudness leveling compressor
    private var compEnv = 0.0
    private val compAttack = coeffForSeconds(0.015)
    private val compRelease = coeffForSeconds(0.160)

    private val isMonoOrStereo = channelCount in 1..2
    private val dryFrame = DoubleArray(channelCount.coerceAtLeast(1))

    /** Nothing is active or fading out, so the caller can bypass this stage entirely. */
    val isIdle: Boolean
        get() =
            activeEffect == EqAudioEffect.OFF &&
                requestedEffect == EqAudioEffect.OFF &&
                wetRampFrames == 0 &&
                !washDropping &&
                wet == 0.0

    fun setTarget(
        effect: EqAudioEffect,
        immediate: Boolean = false,
    ) {
        if (effect == requestedEffect) return
        requestedEffect = effect

        if (immediate) {
            activateEffect(effect)
            wet = if (effect == EqAudioEffect.OFF) 0.0 else 1.0
            targetWet = wet
            wetRampFrames = 0
            washDropping = false
            washTail = 0.0
            washTailFrames = 0
            if (effect == EqAudioEffect.WASH_OUT) washProgress = 1.0
            return
        }

        if (activeEffect == EqAudioEffect.OFF) {
            activateEffect(effect)
            wet = 0.0
            rampWet(target = 1.0, seconds = FADE_IN_SECONDS)
            return
        }

        // Special DJ bass-drop exit for Wash Out -> OFF
        if (activeEffect == EqAudioEffect.WASH_OUT && effect == EqAudioEffect.OFF) {
            washDropping = true
            washTail = (washProgress * WASH_MAX_REVERB_WET).coerceAtLeast(0.0)
            washTailFrames = framesFor(WASH_TAIL_DROP_SECONDS)
            washTailStep = if (washTailFrames > 0) -washTail / washTailFrames else 0.0
            rampWet(target = 0.0, seconds = WASH_BASS_DROP_SECONDS)
            return
        }

        // Fade the active effect out cleanly; once wet hits 0, stepTransition switches to requestedEffect.
        washDropping = false
        rampWet(target = 0.0, seconds = FADE_OUT_SECONDS)
    }

    fun clearHistory() {
        biquads.forEach { it.clearHistory() }
        washHpf?.clearHistory()
        reverb?.clear()
        echo?.clear()
        flanger?.clear()
        lofiWow?.clear()
        compEnv = 0.0
        crackleEnv = 0.0
        crackleLp = 0.0
        if (activeEffect == EqAudioEffect.WASH_OUT) {
            washProgress = 0.0
            washControlCounter = 0
            updateWashHpf(0.0)
        }
    }

    fun process(frame: DoubleArray) {
        if (isIdle) return
        if (washDropping) {
            processWashDrop(frame)
            return
        }

        val currentWet = wet
        for (c in 0 until channelCount) {
            dryFrame[c] = frame[c]
        }

        when (activeEffect) {
            EqAudioEffect.OFF -> Unit

            EqAudioEffect.CLUB -> processClub(frame)

            EqAudioEffect.OPEN_AIR -> processOpenAir(frame)

            EqAudioEffect.FOLK -> processVoicingOnly(frame)

            EqAudioEffect.LOUNGE -> processLounge(frame)

            EqAudioEffect.LOFI -> processLofi(frame)

            EqAudioEffect.SLOW_REVERB -> processSlowReverb(frame)

            EqAudioEffect.WASH_OUT -> processWashOut(frame)

            EqAudioEffect.FLANGER -> processFlanger(frame)

            EqAudioEffect.ECHO -> processEcho(frame)
        }

        if (activeEffect != EqAudioEffect.OFF && currentWet < 1.0) {
            val dryAmt = 1.0 - currentWet
            for (c in 0 until channelCount) {
                frame[c] = dryFrame[c] * dryAmt + frame[c] * currentWet
            }
        }

        stepWetRamp()
    }

    private fun processWashDrop(frame: DoubleArray) {
        // Dry heavy bass returns cleanly over WASH_BASS_DROP_SECONDS while reverb tail floats down.
        val dryReturn = 1.0 - wet
        val hpfMix = wet
        val tailAmt = washTail
        val tank = reverb

        if (isMonoOrStereo) {
            val inL = frame[0]
            val inR = if (channelCount == 2) frame[1] else inL
            val hpf = washHpf
            val filtL = hpf?.process(inL, 0) ?: inL
            val filtR = if (channelCount == 2) hpf?.process(inR, 1) ?: inR else filtL
            var revL = 0.0
            var revR = 0.0
            if (tank != null && tailAmt > 0.0001) {
                tank.setFeedback(0.84)
                tank.process(0.0, 0.0)
                revL = tank.outL * tailAmt
                revR = tank.outR * tailAmt
            }
            val baseL = inL * dryReturn + filtL * hpfMix
            val baseR = inR * dryReturn + filtR * hpfMix
            frame[0] = baseL + revL
            if (channelCount == 2) frame[1] = baseR + revR
        }

        if (wetRampFrames > 0) {
            wetRampFrames--
            wet = if (wetRampFrames == 0) targetWet else wet + wetStep
        }
        if (washTailFrames > 0) {
            washTailFrames--
            washTail = if (washTailFrames == 0) 0.0 else (washTail + washTailStep).coerceAtLeast(0.0)
        }
        if (wetRampFrames == 0 && washTailFrames == 0) {
            washDropping = false
            washProgress = 0.0
            if (requestedEffect == EqAudioEffect.OFF) {
                activeEffect = EqAudioEffect.OFF
                biquads = emptyArray()
                voicingGain = 1.0
                clearHistory()
            } else {
                activateEffect(requestedEffect)
                wet = 0.0
                rampWet(target = 1.0, seconds = FADE_IN_SECONDS)
            }
        }
    }

    private fun processVoicingOnly(frame: DoubleArray) {
        val stages = biquads
        val g = voicingGain
        for (c in 0 until channelCount) {
            var x = frame[c]
            for (s in stages) x = s.process(x, c)
            frame[c] = x * g
        }
    }

    private fun processClub(frame: DoubleArray) {
        val stages = biquads
        val g = voicingGain
        for (c in 0 until channelCount) {
            var x = frame[c]
            for (s in stages) x = s.process(x, c)
            // Subtle punchy bus saturation to keep sub/kick tight
            frame[c] = tanh(x * g * CLUB_DRIVE) * CLUB_DRIVE_NORM
        }
    }

    private fun processOpenAir(frame: DoubleArray) {
        processVoicingOnly(frame)
        if (!isMonoOrStereo) return
        val tank = reverb ?: return
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL
        tank.process(inL, inR)
        frame[0] = inL * 0.94 + tank.outL * OPEN_AIR_AMBIENCE
        if (channelCount == 2) frame[1] = inR * 0.94 + tank.outR * OPEN_AIR_AMBIENCE
    }

    private fun processLounge(frame: DoubleArray) {
        processVoicingOnly(frame)
        var peak = 0.0
        for (c in 0 until channelCount) {
            val a = abs(frame[c])
            if (a > peak) peak = a
        }
        val coeff = if (peak > compEnv) compAttack else compRelease
        compEnv += coeff * (peak - compEnv)
        val gain =
            if (compEnv > LOUNGE_THRESHOLD) {
                val compressed = LOUNGE_THRESHOLD + (compEnv - LOUNGE_THRESHOLD) / LOUNGE_RATIO
                (compressed / compEnv) * LOUNGE_MAKEUP
            } else {
                LOUNGE_MAKEUP
            }
        for (c in 0 until channelCount) {
            frame[c] *= gain
        }
    }

    private fun processLofi(frame: DoubleArray) {
        processVoicingOnly(frame)
        if (!isMonoOrStereo) return
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL

        // Tape warmth soft saturation
        var l = tanh(inL * LOFI_DRIVE) * LOFI_DRIVE_NORM
        var r = tanh(inR * LOFI_DRIVE) * LOFI_DRIVE_NORM

        // Subtle wow/flutter pitch wobble
        lofiWow?.let { wow ->
            wow.process(l, r)
            l = wow.outL
            r = wow.outR
        }

        // Gentle signal-gated vinyl crackle & hiss so silence stays quiet
        val level = (abs(l) + abs(r)) * 0.5
        crackleEnv += crackleEnvCoeff * (level - crackleEnv)
        val gate = (crackleEnv * 18.0).coerceIn(0.0, 1.0)
        if (gate > 0.001) {
            val noise = nextNoise()
            crackleLp += 0.14 * (noise - crackleLp)
            val hiss = crackleLp * LOFI_HISS_LEVEL * gate
            val pop = if (abs(noise) > 0.9993) noise * LOFI_POP_LEVEL * gate else 0.0
            l += hiss + pop
            r += hiss * 0.92 + pop * 0.85
        }

        frame[0] = l
        if (channelCount == 2) frame[1] = r
    }

    private fun processSlowReverb(frame: DoubleArray) {
        processVoicingOnly(frame)
        if (!isMonoOrStereo) return
        val tank = reverb ?: return
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL
        tank.process(inL, inR)
        frame[0] = inL * SLOW_REVERB_DRY + tank.outL * SLOW_REVERB_WET
        if (channelCount == 2) frame[1] = inR * SLOW_REVERB_DRY + tank.outR * SLOW_REVERB_WET
    }

    private fun processWashOut(frame: DoubleArray) {
        if (!isMonoOrStereo) return
        // Sweep wash up from 0 -> 1 over WASH_SWEEP_SECONDS, then float at 1.0.
        if (washProgress < 1.0) {
            washProgress = (washProgress + washSweepStep).coerceAtMost(1.0)
        }
        val shaped = washProgress * washProgress * (3.0 - 2.0 * washProgress) // smoothstep
        if (++washControlCounter >= WASH_CONTROL_INTERVAL) {
            washControlCounter = 0
            updateWashHpf(shaped)
            reverb?.setFeedback(WASH_BASE_FEEDBACK + (WASH_MAX_FEEDBACK - WASH_BASE_FEEDBACK) * shaped)
        }

        val hpf = washHpf
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL
        val filtL = hpf?.process(inL, 0) ?: inL
        val filtR = if (channelCount == 2) hpf?.process(inR, 1) ?: inR else filtL

        val tank = reverb ?: return
        tank.process(filtL, filtR)

        val dryLevel = 1.0 - (1.0 - WASH_MIN_DRY) * shaped
        val wetLevel = WASH_MAX_REVERB_WET * shaped
        frame[0] = filtL * dryLevel + tank.outL * wetLevel
        if (channelCount == 2) frame[1] = filtR * dryLevel + tank.outR * wetLevel
    }

    private fun processFlanger(frame: DoubleArray) {
        if (!isMonoOrStereo) return
        val fl = flanger ?: return
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL
        fl.process(inL, inR)
        frame[0] = inL * FLANGER_DRY + fl.outL * FLANGER_WET
        if (channelCount == 2) frame[1] = inR * FLANGER_DRY + fl.outR * FLANGER_WET
    }

    private fun processEcho(frame: DoubleArray) {
        if (!isMonoOrStereo) return
        val delay = echo ?: return
        val inL = frame[0]
        val inR = if (channelCount == 2) frame[1] else inL
        delay.process(inL, inR)
        frame[0] = inL * ECHO_DRY + delay.outL * ECHO_WET
        if (channelCount == 2) frame[1] = inR * ECHO_DRY + delay.outR * ECHO_WET
    }

    private fun activateEffect(effect: EqAudioEffect) {
        activeEffect = effect
        washDropping = false
        washTail = 0.0
        washTailFrames = 0
        compEnv = 0.0
        crackleEnv = 0.0
        crackleLp = 0.0

        val (bands, gainDb) = voicingFor(effect)
        val valid = bands.filterNot { EqFilterMath.isBypassed(it, sampleRate) }
        val coeff = DoubleArray(EqFilterMath.COEFFICIENTS_PER_SECTION)
        biquads =
            Array(valid.size) { i ->
                EqFilterMath.design(valid[i], sampleRate, coeff, 0)
                EffectBiquad(channelCount).also { it.set(coeff) }
            }
        voicingGain = 10.0.pow(gainDb / 20.0)

        when (effect) {
            EqAudioEffect.OPEN_AIR -> {
                val tank = ensureReverb()
                tank.clear()
                tank.configure(feedback = 0.52, damping = 0.28, wetHighPassHz = 250.0)
            }

            EqAudioEffect.SLOW_REVERB -> {
                val tank = ensureReverb()
                tank.clear()
                tank.configure(feedback = 0.87, damping = 0.36, wetHighPassHz = 180.0)
            }

            EqAudioEffect.WASH_OUT -> {
                val tank = ensureReverb()
                tank.clear()
                tank.configure(feedback = WASH_BASE_FEEDBACK, damping = 0.26, wetHighPassHz = 220.0)
                washProgress = 0.0
                washControlCounter = 0
                if (washHpf == null) washHpf = EffectBiquad(channelCount)
                washHpf?.clearHistory()
                updateWashHpf(0.0)
            }

            EqAudioEffect.ECHO -> {
                ensureEcho().clear()
            }

            EqAudioEffect.FLANGER -> {
                ensureFlanger().clear()
            }

            EqAudioEffect.LOFI -> {
                ensureLofiWow().clear()
            }

            else -> Unit
        }
    }

    private fun updateWashHpf(shaped: Double) {
        val cutoff = WASH_HPF_START_HZ * (WASH_HPF_END_HZ / WASH_HPF_START_HZ).pow(shaped)
        val coeff = DoubleArray(EqFilterMath.COEFFICIENTS_PER_SECTION)
        val band = EqBand(frequency = cutoff.coerceAtMost(sampleRate * 0.45), q = WASH_HPF_Q, type = EqFilterType.HIGH_PASS)
        EqFilterMath.design(band, sampleRate, coeff, 0)
        washHpf?.set(coeff)
    }

    private fun rampWet(
        target: Double,
        seconds: Double,
    ) {
        targetWet = target
        val frames = framesFor(seconds)
        if (frames <= 0) {
            wet = target
            wetRampFrames = 0
            return
        }
        wetStep = (target - wet) / frames
        wetRampFrames = frames
    }

    private fun stepWetRamp() {
        if (wetRampFrames == 0) return
        wetRampFrames--
        if (wetRampFrames > 0) {
            wet += wetStep
            return
        }
        wet = targetWet
        if (wet == 0.0) {
            if (requestedEffect == EqAudioEffect.OFF) {
                activeEffect = EqAudioEffect.OFF
                biquads = emptyArray()
                voicingGain = 1.0
                clearHistory()
            } else {
                activateEffect(requestedEffect)
                wet = 0.0
                rampWet(target = 1.0, seconds = FADE_IN_SECONDS)
            }
        }
    }

    private fun ensureReverb(): StereoReverb = reverb ?: StereoReverb(sampleRate).also { reverb = it }

    private fun ensureEcho(): StereoEcho = echo ?: StereoEcho(sampleRate).also { echo = it }

    private fun ensureFlanger(): StereoFlanger = flanger ?: StereoFlanger(sampleRate).also { flanger = it }

    private fun ensureLofiWow(): LofiWow = lofiWow ?: LofiWow(sampleRate).also { lofiWow = it }

    private fun framesFor(seconds: Double): Int = (sampleRate * seconds).roundToInt().coerceAtLeast(1)

    private fun coeffForSeconds(seconds: Double): Double = 1.0 - exp(-1.0 / (sampleRate * seconds).coerceAtLeast(1.0))

    private val washSweepStep = 1.0 / (sampleRate * WASH_SWEEP_SECONDS).coerceAtLeast(1.0)

    private fun nextNoise(): Double {
        var x = crackleSeed
        x = x xor (x shl 13)
        x = x xor (x shr 17)
        x = x xor (x shl 5)
        crackleSeed = x
        return ((x and 0xFFFFFFL) / 8_388_608.0) - 1.0
    }

    private companion object {
        const val FADE_IN_SECONDS = 0.06
        const val FADE_OUT_SECONDS = 0.07

        // Club
        const val CLUB_DRIVE = 1.15
        val CLUB_DRIVE_NORM = 1.0 / tanh(CLUB_DRIVE)

        // Open-Air
        const val OPEN_AIR_AMBIENCE = 0.12

        // Lounge compressor
        const val LOUNGE_THRESHOLD = 0.28
        const val LOUNGE_RATIO = 2.2
        const val LOUNGE_MAKEUP = 1.18

        // Lo-fi
        const val LOFI_DRIVE = 1.45
        val LOFI_DRIVE_NORM = 1.0 / tanh(LOFI_DRIVE)
        const val LOFI_HISS_LEVEL = 0.0055
        const val LOFI_POP_LEVEL = 0.06

        // Slow + Reverb
        const val SLOW_REVERB_DRY = 0.78
        const val SLOW_REVERB_WET = 0.44

        // Wash Out
        const val WASH_SWEEP_SECONDS = 2.2
        const val WASH_BASS_DROP_SECONDS = 0.045
        const val WASH_TAIL_DROP_SECONDS = 0.36
        const val WASH_CONTROL_INTERVAL = 64
        const val WASH_HPF_START_HZ = 40.0
        const val WASH_HPF_END_HZ = 950.0
        const val WASH_HPF_Q = 1.15
        const val WASH_BASE_FEEDBACK = 0.62
        const val WASH_MAX_FEEDBACK = 0.89
        const val WASH_MIN_DRY = 0.56
        const val WASH_MAX_REVERB_WET = 0.76

        // Flanger
        const val FLANGER_DRY = 0.55
        const val FLANGER_WET = 0.55

        // Echo
        const val ECHO_DRY = 0.92
        const val ECHO_WET = 0.42

        fun voicingFor(effect: EqAudioEffect): Pair<List<EqBand>, Double> =
            when (effect) {
                EqAudioEffect.CLUB -> {
                    listOf(
                        EqBand(30.0, 0.0, 0.707, EqFilterType.HIGH_PASS),
                        EqBand(65.0, 4.5, 0.85, EqFilterType.LOW_SHELF),
                        EqBand(115.0, 3.0, 1.6, EqFilterType.PEAK),
                        EqBand(310.0, -3.0, 1.3, EqFilterType.PEAK),
                        EqBand(8_500.0, 2.5, 0.707, EqFilterType.HIGH_SHELF),
                    ) to -4.0
                }

                EqAudioEffect.OPEN_AIR -> {
                    listOf(
                        EqBand(50.0, 0.0, 0.707, EqFilterType.HIGH_PASS),
                        EqBand(210.0, -3.5, 1.2, EqFilterType.PEAK),
                        EqBand(2_400.0, 3.5, 1.1, EqFilterType.PEAK),
                        EqBand(5_000.0, 3.0, 1.2, EqFilterType.PEAK),
                        EqBand(10_000.0, 2.5, 0.707, EqFilterType.HIGH_SHELF),
                    ) to -3.0
                }

                EqAudioEffect.FOLK -> {
                    listOf(
                        EqBand(65.0, 0.0, 0.707, EqFilterType.HIGH_PASS),
                        EqBand(220.0, 1.5, 1.0, EqFilterType.PEAK),
                        EqBand(1_100.0, 3.0, 1.1, EqFilterType.PEAK),
                        EqBand(2_800.0, 2.5, 1.2, EqFilterType.PEAK),
                        EqBand(7_500.0, -3.5, 0.707, EqFilterType.HIGH_SHELF),
                        EqBand(15_000.0, 0.0, 0.707, EqFilterType.LOW_PASS),
                    ) to -2.5
                }

                EqAudioEffect.LOUNGE -> {
                    listOf(
                        EqBand(85.0, 4.5, 0.707, EqFilterType.LOW_SHELF),
                        EqBand(240.0, 1.5, 0.9, EqFilterType.PEAK),
                        EqBand(3_400.0, -3.0, 1.1, EqFilterType.PEAK),
                        EqBand(8_000.0, -3.5, 0.707, EqFilterType.HIGH_SHELF),
                    ) to -2.0
                }

                EqAudioEffect.LOFI -> {
                    listOf(
                        EqBand(110.0, 0.0, 0.707, EqFilterType.HIGH_PASS),
                        EqBand(450.0, 2.5, 0.9, EqFilterType.PEAK),
                        EqBand(3_200.0, 0.0, 0.85, EqFilterType.LOW_PASS),
                        EqBand(5_200.0, 0.0, 0.707, EqFilterType.LOW_PASS),
                    ) to -1.5
                }

                EqAudioEffect.SLOW_REVERB -> {
                    listOf(
                        EqBand(9_000.0, -1.5, 0.707, EqFilterType.HIGH_SHELF),
                    ) to -1.0
                }

                else -> {
                    emptyList<EqBand>() to 0.0
                }
            }
    }
}

private class EffectBiquad(
    channels: Int,
) {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0
    private var x1l = 0.0
    private var x2l = 0.0
    private var y1l = 0.0
    private var y2l = 0.0
    private var x1r = 0.0
    private var x2r = 0.0
    private var y1r = 0.0
    private var y2r = 0.0
    private val more = DoubleArray((channels - 2).coerceAtLeast(0) * 4)

    fun set(design: DoubleArray) {
        b0 = design[0]
        b1 = design[1]
        b2 = design[2]
        a1 = design[3]
        a2 = design[4]
    }

    fun clearHistory() {
        x1l = 0.0
        x2l = 0.0
        y1l = 0.0
        y2l = 0.0
        x1r = 0.0
        x2r = 0.0
        y1r = 0.0
        y2r = 0.0
        more.fill(0.0)
    }

    fun process(
        x: Double,
        channel: Int,
    ): Double =
        when (channel) {
            0 -> {
                val y = b0 * x + b1 * x1l + b2 * x2l - a1 * y1l - a2 * y2l
                x2l = x1l
                x1l = x
                y2l = y1l
                y1l = y
                y
            }

            1 -> {
                val y = b0 * x + b1 * x1r + b2 * x2r - a1 * y1r - a2 * y2r
                x2r = x1r
                x1r = x
                y2r = y1r
                y1r = y
                y
            }

            else -> {
                val s = (channel - 2) * 4
                val y = b0 * x + b1 * more[s] + b2 * more[s + 1] - a1 * more[s + 2] - a2 * more[s + 3]
                more[s + 1] = more[s]
                more[s] = x
                more[s + 3] = more[s + 2]
                more[s + 2] = y
                y
            }
        }
}

/**
 * Schroeder/Freeverb-inspired stereo reverb: 4 parallel damped comb filters and 2 series allpass
 * diffusers per channel, with slight L/R delay offsets for wide natural stereo decay.
 */
private class StereoReverb(
    private val sampleRate: Int,
) {
    private val combsL = COMB_MS.map { CombFilter((sampleRate * it / 1000.0).roundToInt().coerceAtLeast(16)) }.toTypedArray()
    private val combsR =
        COMB_MS.map { CombFilter((sampleRate * (it + STEREO_OFFSET_MS) / 1000.0).roundToInt().coerceAtLeast(16)) }.toTypedArray()
    private val allpassL = ALLPASS_MS.map { AllpassFilter((sampleRate * it / 1000.0).roundToInt().coerceAtLeast(8)) }.toTypedArray()
    private val allpassR =
        ALLPASS_MS.map { AllpassFilter((sampleRate * (it + ALLPASS_OFFSET_MS) / 1000.0).roundToInt().coerceAtLeast(8)) }.toTypedArray()

    private var wetHpCoeff = 1.0 - exp(-2.0 * PI * 180.0 / sampleRate)
    private var wetHpStateL = 0.0
    private var wetHpStateR = 0.0

    var outL = 0.0
        private set
    var outR = 0.0
        private set

    fun configure(
        feedback: Double,
        damping: Double,
        wetHighPassHz: Double,
    ) {
        setFeedback(feedback)
        for (c in combsL) c.damping = damping
        for (c in combsR) c.damping = damping
        wetHpCoeff = 1.0 - exp(-2.0 * PI * wetHighPassHz / sampleRate)
    }

    fun setFeedback(feedback: Double) {
        val fb = feedback.coerceIn(0.0, 0.94)
        for (c in combsL) c.feedback = fb
        for (c in combsR) c.feedback = fb
    }

    fun clear() {
        for (c in combsL) c.clear()
        for (c in combsR) c.clear()
        for (a in allpassL) a.clear()
        for (a in allpassR) a.clear()
        wetHpStateL = 0.0
        wetHpStateR = 0.0
        outL = 0.0
        outR = 0.0
    }

    fun process(
        left: Double,
        right: Double,
    ) {
        val input = (left + right) * 0.25
        var accL = 0.0
        var accR = 0.0
        for (i in combsL.indices) {
            accL += combsL[i].process(input + left * 0.1)
            accR += combsR[i].process(input + right * 0.1)
        }
        var diffL = accL * 0.5
        var diffR = accR * 0.5
        for (i in allpassL.indices) {
            diffL = allpassL[i].process(diffL)
            diffR = allpassR[i].process(diffR)
        }
        wetHpStateL += wetHpCoeff * (diffL - wetHpStateL)
        wetHpStateR += wetHpCoeff * (diffR - wetHpStateR)
        outL = diffL - wetHpStateL
        outR = diffR - wetHpStateR
    }

    private companion object {
        val COMB_MS = doubleArrayOf(29.7, 37.1, 41.1, 43.7)
        val ALLPASS_MS = doubleArrayOf(5.0, 1.7)
        const val STEREO_OFFSET_MS = 0.85
        const val ALLPASS_OFFSET_MS = 0.45
    }
}

private class CombFilter(
    size: Int,
) {
    private val buffer = DoubleArray(size)
    private var index = 0
    private var filterStore = 0.0
    var feedback = 0.84
    var damping = 0.32

    fun clear() {
        buffer.fill(0.0)
        index = 0
        filterStore = 0.0
    }

    fun process(input: Double): Double {
        val output = buffer[index]
        filterStore = output * (1.0 - damping) + filterStore * damping
        buffer[index] = input + filterStore * feedback
        if (++index >= buffer.size) index = 0
        return output
    }
}

private class AllpassFilter(
    size: Int,
) {
    private val buffer = DoubleArray(size)
    private var index = 0

    fun clear() {
        buffer.fill(0.0)
        index = 0
    }

    fun process(input: Double): Double {
        val buffered = buffer[index]
        val output = -input + buffered
        buffer[index] = input + buffered * 0.5
        if (++index >= buffer.size) index = 0
        return output
    }
}

/** Stereo ping-pong echo with warm loop filtering so repeats sit naturally behind the vocal. */
private class StereoEcho(
    sampleRate: Int,
) {
    private val delaySamples = (sampleRate * DELAY_SECONDS).roundToInt().coerceAtLeast(1)
    private val bufL = DoubleArray(delaySamples)
    private val bufR = DoubleArray(delaySamples)
    private var index = 0

    private val lpCoeff = 1.0 - exp(-2.0 * PI * 4_200.0 / sampleRate)
    private val hpCoeff = 1.0 - exp(-2.0 * PI * 140.0 / sampleRate)
    private var lpL = 0.0
    private var lpR = 0.0
    private var hpL = 0.0
    private var hpR = 0.0

    var outL = 0.0
        private set
    var outR = 0.0
        private set

    fun clear() {
        bufL.fill(0.0)
        bufR.fill(0.0)
        index = 0
        lpL = 0.0
        lpR = 0.0
        hpL = 0.0
        hpR = 0.0
        outL = 0.0
        outR = 0.0
    }

    fun process(
        left: Double,
        right: Double,
    ) {
        val delayedL = bufL[index]
        val delayedR = bufR[index]

        lpL += lpCoeff * (delayedL - lpL)
        lpR += lpCoeff * (delayedR - lpR)
        hpL += hpCoeff * (lpL - hpL)
        hpR += hpCoeff * (lpR - hpR)
        val filtL = lpL - hpL
        val filtR = lpR - hpR

        // Gentle ping-pong cross-feedback so repeats bounce softly between ears
        bufL[index] = (left + filtL * SAME_FEEDBACK + filtR * CROSS_FEEDBACK).coerceIn(-2.0, 2.0)
        bufR[index] = (right + filtR * SAME_FEEDBACK + filtL * CROSS_FEEDBACK).coerceIn(-2.0, 2.0)
        if (++index >= delaySamples) index = 0

        outL = filtL
        outR = filtR
    }

    private companion object {
        const val DELAY_SECONDS = 0.36
        const val SAME_FEEDBACK = 0.28
        const val CROSS_FEEDBACK = 0.20
    }
}

/** Stereo quadrature jet-plane flanger with linear-interpolated fractional delay and feedback. */
private class StereoFlanger(
    sampleRate: Int,
) {
    private val maxSamples = (sampleRate * MAX_DELAY_SECONDS).roundToInt().coerceAtLeast(8)
    private val bufL = DoubleArray(maxSamples + 2)
    private val bufR = DoubleArray(maxSamples + 2)
    private var writeIndex = 0
    private var phase = 0.0
    private val phaseStep = 2.0 * PI * LFO_HZ / sampleRate

    private val minSamples = sampleRate * MIN_DELAY_SECONDS
    private val rangeSamples = sampleRate * (SWEEP_MAX_SECONDS - MIN_DELAY_SECONDS)

    var outL = 0.0
        private set
    var outR = 0.0
        private set

    fun clear() {
        bufL.fill(0.0)
        bufR.fill(0.0)
        writeIndex = 0
        phase = 0.0
        outL = 0.0
        outR = 0.0
    }

    fun process(
        left: Double,
        right: Double,
    ) {
        val lfoL = 0.5 * (1.0 + sin(phase))
        val lfoR = 0.5 * (1.0 + sin(phase + PI * 0.5))
        phase += phaseStep
        if (phase >= 2.0 * PI) phase -= 2.0 * PI

        val delayL = minSamples + lfoL * rangeSamples
        val delayR = minSamples + lfoR * rangeSamples
        val wetL = readInterpolated(bufL, delayL)
        val wetR = readInterpolated(bufR, delayR)

        bufL[writeIndex] = (left + wetL * FEEDBACK).coerceIn(-2.0, 2.0)
        bufR[writeIndex] = (right + wetR * FEEDBACK).coerceIn(-2.0, 2.0)
        if (++writeIndex >= bufL.size) writeIndex = 0

        outL = wetL
        outR = wetR
    }

    private fun readInterpolated(
        buf: DoubleArray,
        delay: Double,
    ): Double {
        val size = buf.size
        var pos = writeIndex - delay
        while (pos < 0.0) pos += size
        val i0 = pos.toInt() % size
        val i1 = (i0 + 1) % size
        val frac = pos - pos.toInt()
        return buf[i0] + (buf[i1] - buf[i0]) * frac
    }

    private companion object {
        const val LFO_HZ = 0.28
        const val MIN_DELAY_SECONDS = 0.0005
        const val SWEEP_MAX_SECONDS = 0.0055
        const val MAX_DELAY_SECONDS = 0.008
        const val FEEDBACK = 0.68
    }
}

/** Subtle tape wow/flutter delay modulation for Lo-fi warmth. */
private class LofiWow(
    sampleRate: Int,
) {
    private val bufL = DoubleArray((sampleRate * 0.014).roundToInt().coerceAtLeast(16))
    private val bufR = DoubleArray(bufL.size)
    private var writeIndex = 0
    private var phase = 0.0
    private val phaseStep = 2.0 * PI * 0.55 / sampleRate
    private val centerDelay = sampleRate * 0.006
    private val depthSamples = sampleRate * 0.0011

    var outL = 0.0
        private set
    var outR = 0.0
        private set

    fun clear() {
        bufL.fill(0.0)
        bufR.fill(0.0)
        writeIndex = 0
        phase = 0.0
        outL = 0.0
        outR = 0.0
    }

    fun process(
        left: Double,
        right: Double,
    ) {
        bufL[writeIndex] = left
        bufR[writeIndex] = right
        val delay = centerDelay + sin(phase) * depthSamples
        phase += phaseStep
        if (phase >= 2.0 * PI) phase -= 2.0 * PI

        val size = bufL.size
        var pos = writeIndex - delay
        while (pos < 0.0) pos += size
        val i0 = pos.toInt() % size
        val i1 = (i0 + 1) % size
        val frac = pos - pos.toInt()
        outL = bufL[i0] + (bufL[i1] - bufL[i0]) * frac
        outR = bufR[i0] + (bufR[i1] - bufR[i0]) * frac
        if (++writeIndex >= size) writeIndex = 0
    }
}
