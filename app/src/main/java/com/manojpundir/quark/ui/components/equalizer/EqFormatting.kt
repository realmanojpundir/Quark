package com.manojpundir.quark.ui.components.equalizer

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.manojpundir.quark.R
import com.manojpundir.quark.data.audio.eq.BuiltInEqPresets
import com.manojpundir.quark.data.audio.eq.EqAudioEffect
import com.manojpundir.quark.data.audio.eq.EqFilterType
import com.manojpundir.quark.data.audio.eq.EqMode
import com.manojpundir.quark.data.audio.eq.EqState
import com.manojpundir.quark.data.audio.eq.GraphicEq
import com.manojpundir.quark.data.audio.eq.userPreset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MINUS = '−'
private const val KILO = 1_000.0

@get:StringRes
internal val EqFilterType.labelRes: Int
    get() =
        when (this) {
            EqFilterType.PEAK -> R.string.eq_type_peak
            EqFilterType.LOW_SHELF -> R.string.eq_type_low_shelf
            EqFilterType.HIGH_SHELF -> R.string.eq_type_high_shelf
            EqFilterType.LOW_PASS -> R.string.eq_type_low_pass
            EqFilterType.HIGH_PASS -> R.string.eq_type_high_pass
        }

@get:DrawableRes
internal val EqFilterType.iconRes: Int
    get() =
        when (this) {
            EqFilterType.PEAK -> R.drawable.ic_eq_peak
            EqFilterType.LOW_SHELF -> R.drawable.ic_eq_low_shelf
            EqFilterType.HIGH_SHELF -> R.drawable.ic_eq_high_shelf
            EqFilterType.LOW_PASS -> R.drawable.ic_eq_low_pass
            EqFilterType.HIGH_PASS -> R.drawable.ic_eq_high_pass
        }

/** 910 Hz, 3 kHz, 3.6 kHz. */
@Composable
internal fun formatFrequency(hz: Double): String =
    if (hz >= KILO) {
        val khz = hz / KILO
        val text = if (abs(khz - khz.roundToInt()) < 0.05) khz.roundToInt().toString() else String.format(Locale.getDefault(), "%.1f", khz)
        "$text ${stringResource(R.string.eq_unit_khz)}"
    } else {
        "${hz.roundToInt()} ${stringResource(R.string.eq_unit_hz)}"
    }

/** Graph axis labels: 100, 1k, 10k. */
internal fun formatFrequencyShort(hz: Double): String = if (hz >= KILO) "${(hz / KILO).roundToInt()}k" else hz.roundToInt().toString()

/** +9.0 dB, −2.5 dB, with a true minus sign. */
@Composable
internal fun formatGain(db: Double): String = "${signedNumber(db, 1)} ${stringResource(R.string.eq_unit_db)}"

internal fun signedNumber(
    value: Double,
    decimals: Int,
): String {
    val magnitude = String.format(Locale.getDefault(), "%.${decimals}f", abs(value))
    return when {
        magnitude.all { it == '0' || !it.isDigit() } -> magnitude
        value > 0 -> "+$magnitude"
        else -> "$MINUS$magnitude"
    }
}

internal fun formatQ(q: Double): String = String.format(Locale.getDefault(), "%.2f", q)

/** Parses what a person typed: a comma or a point as the decimal mark, a true or hyphen minus. */
internal fun parseTypedNumber(text: String): Double? =
    text
        .trim()
        .replace(MINUS, '-')
        .removePrefix("+")
        .replace(',', '.')
        .toDoubleOrNull()
        ?.takeIf { it.isFinite() }

/** The name the header shows for whatever the active mode is playing. */
@Composable
internal fun activePresetName(state: EqState): String {
    val id = state.active.presetId
    BuiltInEqPresets.byId(id)?.let { return stringResource(it.nameRes) }
    state.userPreset(id)?.let { return it.name }
    val flat =
        if (state.mode == EqMode.PARAMETRIC) {
            state.active.curve.bands
                .isEmpty()
        } else {
            state.active.curve == GraphicEq.flatCurve()
        }
    return stringResource(if (flat) R.string.eq_preset_flat else R.string.eq_not_saved)
}

@get:StringRes
internal val EqAudioEffect.labelRes: Int
    get() =
        when (this) {
            EqAudioEffect.OFF -> R.string.off
            EqAudioEffect.CLUB -> R.string.audio_effect_club
            EqAudioEffect.OPEN_AIR -> R.string.audio_effect_open_air
            EqAudioEffect.FOLK -> R.string.audio_effect_folk
            EqAudioEffect.LOUNGE -> R.string.audio_effect_lounge
            EqAudioEffect.LOFI -> R.string.audio_effect_lofi
            EqAudioEffect.SLOW_REVERB -> R.string.audio_effect_slow_reverb
            EqAudioEffect.WASH_OUT -> R.string.audio_effect_wash_out
            EqAudioEffect.FLANGER -> R.string.audio_effect_flanger
            EqAudioEffect.ECHO -> R.string.audio_effect_echo
        }

@get:StringRes
internal val EqAudioEffect.descriptionRes: Int
    get() =
        when (this) {
            EqAudioEffect.OFF -> R.string.audio_effect_off_desc
            EqAudioEffect.CLUB -> R.string.audio_effect_club_desc
            EqAudioEffect.OPEN_AIR -> R.string.audio_effect_open_air_desc
            EqAudioEffect.FOLK -> R.string.audio_effect_folk_desc
            EqAudioEffect.LOUNGE -> R.string.audio_effect_lounge_desc
            EqAudioEffect.LOFI -> R.string.audio_effect_lofi_desc
            EqAudioEffect.SLOW_REVERB -> R.string.audio_effect_slow_reverb_desc
            EqAudioEffect.WASH_OUT -> R.string.audio_effect_wash_out_desc
            EqAudioEffect.FLANGER -> R.string.audio_effect_flanger_desc
            EqAudioEffect.ECHO -> R.string.audio_effect_echo_desc
        }
