package com.manojpundir.quark.ui.components.videoplayer.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manojpundir.quark.data.audio.eq.EqAudioEffect
import com.manojpundir.quark.ui.components.equalizer.LocalEqualizerState
import com.manojpundir.quark.ui.components.equalizer.descriptionRes
import com.manojpundir.quark.ui.components.equalizer.labelRes
import com.manojpundir.quark.ui.components.shared.QuarkRowGroup
import com.manojpundir.quark.ui.components.shared.QuarkSelectionRow
import com.manojpundir.quark.ui.components.shared.quarkRowGroupShape
import com.manojpundir.quark.ui.screens.equalizer.EqualizerViewModel

/**
 * The Effects sub-page in Player Settings. Tapping a row keeps the sheet open so listeners can
 * audition presets live and turn Wash Out off cleanly for the bass drop.
 */
@Composable
internal fun PlayerSettingsEffectsPanel(
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayerSettingsEffectsPage(
        selectedEffect = state.audioEffect,
        onEffectSelected = viewModel::setAudioEffect,
        modifier = modifier,
    )
}

@Composable
internal fun PlayerSettingsEffectsPage(
    selectedEffect: EqAudioEffect,
    onEffectSelected: (EqAudioEffect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effects = EqAudioEffect.entries
    QuarkRowGroup(modifier = modifier) {
        effects.forEachIndexed { index, effect ->
            QuarkSelectionRow(
                leadingIcon = effect.icon,
                title = stringResource(effect.labelRes),
                supportingText = stringResource(effect.descriptionRes),
                selected = effect == selectedEffect,
                shape = quarkRowGroupShape(index, effects.size),
                onClick = { onEffectSelected(effect) },
            )
        }
    }
}

/** For the Audio Effects summary row; reads [LocalEqualizerState] so tests need no Hilt graph. */
@Composable
internal fun audioEffectSummary(fallback: EqAudioEffect? = null): String? {
    val effect =
        fallback ?: run {
            val flow = LocalEqualizerState.current ?: return null
            val state by flow.collectAsStateWithLifecycle()
            state.audioEffect
        }
    return stringResource(effect.labelRes)
}

private val EqAudioEffect.icon: ImageVector
    get() =
        when (this) {
            EqAudioEffect.OFF -> Icons.Rounded.Block
            EqAudioEffect.CLUB -> Icons.Rounded.Speaker
            EqAudioEffect.OPEN_AIR -> Icons.Rounded.Air
            EqAudioEffect.FOLK -> Icons.Rounded.MusicNote
            EqAudioEffect.LOUNGE -> Icons.Rounded.Weekend
            EqAudioEffect.LOFI -> Icons.Rounded.Radio
            EqAudioEffect.SLOW_REVERB -> Icons.Rounded.SlowMotionVideo
            EqAudioEffect.WASH_OUT -> Icons.Rounded.Waves
            EqAudioEffect.FLANGER -> Icons.Rounded.AutoAwesome
            EqAudioEffect.ECHO -> Icons.Rounded.SurroundSound
        }
