package com.manojpundir.quark.ui.screens.settings.appearance.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manojpundir.quark.R
import com.manojpundir.quark.data.local.LyricsBackgroundStyle
import com.manojpundir.quark.data.local.LyricsGlow
import com.manojpundir.quark.ui.components.musicplayer.lyrics.LyricsAlignments
import com.manojpundir.quark.ui.components.musicplayer.lyrics.lyricsAlignmentLabel
import com.manojpundir.quark.ui.components.musicplayer.lyrics.lyricsAnimationLabel
import com.manojpundir.quark.ui.components.musicplayer.lyrics.lyricsBackgroundLabel
import com.manojpundir.quark.ui.components.musicplayer.lyrics.lyricsColourLabel
import com.manojpundir.quark.ui.components.musicplayer.lyrics.lyricsGlowLabel
import com.manojpundir.quark.ui.components.settings.SettingsListScope
import com.manojpundir.quark.ui.components.settings.choice
import com.manojpundir.quark.ui.components.settings.switch
import com.manojpundir.quark.ui.components.settings.toggleGroup
import com.manojpundir.quark.ui.components.shared.QuarkToggleOption
import com.manojpundir.quark.ui.screens.settings.index.PlayerAppearanceIndex

/** The choices the lyrics group offers, resolved once per screen. */
@Immutable
internal class LyricsLookOptions(
    val glow: List<QuarkToggleOption<LyricsGlow>>,
    val background: List<QuarkToggleOption<LyricsBackgroundStyle>>,
    val alignment: List<QuarkToggleOption<String>>,
)

@Composable
internal fun rememberLyricsLookOptions(): LyricsLookOptions =
    LyricsLookOptions(
        glow = LyricsGlow.entries.map { QuarkToggleOption(it, stringResource(lyricsGlowLabel(it))) },
        background = LyricsBackgroundStyle.entries.map { QuarkToggleOption(it, stringResource(lyricsBackgroundLabel(it))) },
        alignment = LyricsAlignments.map { QuarkToggleOption(it, stringResource(lyricsAlignmentLabel(it))) },
    )

/** How synced lyrics look and move, beside the music player's other looks. */
internal fun SettingsListScope.lyricsLookGroup(
    viewModel: PlayerAppearanceViewModel,
    options: LyricsLookOptions,
    onAnimationClick: () -> Unit,
    onColourClick: () -> Unit,
) = group(key = "player_appearance.lyrics", header = R.string.settings_section_lyrics) {
    choice(PlayerAppearanceIndex.lyricsAnimation, onClick = onAnimationClick) {
        val style by viewModel.lyricsAnimationStyle.collectAsStateWithLifecycle()
        stringResource(lyricsAnimationLabel(style))
    }
    choice(PlayerAppearanceIndex.lyricsColour, onClick = onColourClick) {
        val colour by viewModel.lyricsColour.collectAsStateWithLifecycle()
        stringResource(lyricsColourLabel(colour))
    }
    toggleGroup(PlayerAppearanceIndex.lyricsGlow, options.glow, viewModel.lyricsGlow, viewModel::setLyricsGlow)
    switch(PlayerAppearanceIndex.lyricsBlurOtherLines, viewModel.lyricsBlurOtherLines, viewModel::setLyricsBlurOtherLines)
    toggleGroup(PlayerAppearanceIndex.lyricsBackground, options.background, viewModel.lyricsBackground, viewModel::setLyricsBackground)
    toggleGroup(PlayerAppearanceIndex.lyricsAlignment, options.alignment, viewModel.lyricsTextAlign, viewModel::setLyricsTextAlign)
}
