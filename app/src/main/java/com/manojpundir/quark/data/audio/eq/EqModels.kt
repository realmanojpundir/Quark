package com.manojpundir.quark.data.audio.eq

import kotlinx.serialization.Serializable

@Serializable
enum class EqFilterType(
    val apoCode: String,
) {
    PEAK("PK"),
    LOW_SHELF("LSC"),
    HIGH_SHELF("HSC"),
    LOW_PASS("LPQ"),
    HIGH_PASS("HPQ"),
    ;

    val hasGain: Boolean
        get() = this == PEAK || this == LOW_SHELF || this == HIGH_SHELF
}

@Serializable
data class EqBand(
    val frequency: Double,
    val gain: Double = 0.0,
    val q: Double = EqLimits.DEFAULT_PEAK_Q,
    val type: EqFilterType = EqFilterType.PEAK,
    val enabled: Boolean = true,
)

@Serializable
data class EqCurve(
    val preamp: Double = 0.0,
    val bands: List<EqBand> = emptyList(),
)

@Serializable
enum class EqMode {
    PARAMETRIC,
    GRAPHIC,
}

@Serializable
data class EqPreset(
    val id: String,
    val name: String,
    val curve: EqCurve,
    val mode: EqMode = EqMode.PARAMETRIC,
    val imported: Boolean = false,
)

/** How strongly stereo is widened. Stored by name. */
@Serializable
enum class EqSpatialSound {
    OFF,
    LOW,
    MEDIUM,
    HIGH,
}

/**
 * Real-time audio effects applied after the equalizer. Stored by name.
 * [speedMultiplier] and [pitchMultiplier] are applied non-destructively via ExoPlayer's playback
 * parameters so turning an effect off restores the user's own speed and pitch.
 */
@Serializable
enum class EqAudioEffect(
    val speedMultiplier: Float = 1.0f,
    val pitchMultiplier: Float = 1.0f,
) {
    OFF,
    CLUB,
    OPEN_AIR,
    FOLK,
    LOUNGE,
    LOFI,
    SLOW_REVERB(speedMultiplier = 0.85f, pitchMultiplier = 0.94f),
    WASH_OUT,
    FLANGER,
    ECHO,
    ;

    val isActive: Boolean
        get() = this != OFF
}

/** The curve a mode is playing, and the preset it started from; null once that preset is gone. */
@Serializable
data class EqWorkingCopy(
    val presetId: String?,
    val curve: EqCurve,
)

@Serializable
data class EqState(
    val version: Int = CURRENT_VERSION,
    val enabled: Boolean = true,
    val mode: EqMode = EqMode.PARAMETRIC,
    val parametric: EqWorkingCopy = EqWorkingCopy(BuiltInEqPresets.FLAT_ID, EqCurve()),
    val graphic: EqWorkingCopy = EqWorkingCopy(null, GraphicEq.flatCurve()),
    val autoPreamp: Boolean = true,
    val bassBoost: Double = 0.0,
    val spatialSound: EqSpatialSound = EqSpatialSound.OFF,
    val audioEffect: EqAudioEffect = EqAudioEffect.OFF,
    val userPresets: List<EqPreset> = emptyList(),
) {
    val active: EqWorkingCopy
        get() = if (mode == EqMode.PARAMETRIC) parametric else graphic

    companion object {
        const val CURRENT_VERSION = 1
    }
}

/** What the audio processors run: already resolved for bypass, bass boost, auto preamp and effect. */
data class EqProcessingSpec(
    val enabled: Boolean,
    val preampDb: Double,
    val bands: List<EqBand>,
    val spatialSound: EqSpatialSound = EqSpatialSound.OFF,
    val audioEffect: EqAudioEffect = EqAudioEffect.OFF,
) {
    companion object {
        val OFF = EqProcessingSpec(enabled = false, preampDb = 0.0, bands = emptyList())
    }
}
