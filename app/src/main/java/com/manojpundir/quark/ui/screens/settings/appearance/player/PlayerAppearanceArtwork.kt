package com.manojpundir.quark.ui.screens.settings.appearance.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.manojpundir.quark.R
import com.manojpundir.quark.data.music.artwork.ArtworkLoopQuality
import com.manojpundir.quark.data.music.artwork.ArtworkSource
import com.manojpundir.quark.data.music.artwork.MusicVideoArtworkLength
import com.manojpundir.quark.data.music.artwork.MusicVideoArtworkOptions
import com.manojpundir.quark.data.music.artwork.MusicVideoArtworkQuality
import com.manojpundir.quark.data.music.artwork.RankedArtworkSource
import com.manojpundir.quark.data.music.artwork.enabledSources
import com.manojpundir.quark.ui.components.settings.SettingsGroupScope
import com.manojpundir.quark.ui.components.settings.nav
import com.manojpundir.quark.ui.components.settings.switch
import com.manojpundir.quark.ui.components.settings.toggleGroup
import com.manojpundir.quark.ui.components.shared.QuarkToggleOption
import com.manojpundir.quark.ui.screens.settings.index.PlayerAppearanceIndex

/** The choices the animated artwork rows offer, resolved once per screen. */
@Immutable
internal class ArtworkOptions(
    val quality: List<QuarkToggleOption<ArtworkLoopQuality>>,
    val videoQuality: List<QuarkToggleOption<MusicVideoArtworkQuality>>,
    val videoLength: List<QuarkToggleOption<MusicVideoArtworkLength>>,
    val fullVideoCost: String,
)

@Composable
internal fun rememberArtworkOptions(): ArtworkOptions =
    ArtworkOptions(
        quality = ArtworkLoopQuality.entries.map { QuarkToggleOption(it, stringResource(artworkQualityLabel(it))) },
        videoQuality =
            MusicVideoArtworkQuality.entries.map {
                QuarkToggleOption(it, stringResource(R.string.quality_badge_height_template, it.maxHeight))
            },
        videoLength =
            listOf(
                QuarkToggleOption(
                    MusicVideoArtworkLength.SHORT_CLIPS,
                    stringResource(R.string.player_appearance_music_video_artwork_short_clips),
                ),
                QuarkToggleOption(
                    MusicVideoArtworkLength.FULL_VIDEO,
                    stringResource(R.string.player_appearance_music_video_artwork_full_video),
                ),
            ),
        fullVideoCost = stringResource(R.string.player_appearance_music_video_artwork_full_video_cost),
    )

internal fun artworkSourceLabel(source: ArtworkSource): Int =
    when (source) {
        ArtworkSource.APPLE_MUSIC -> R.string.player_appearance_animated_artwork_source_apple
        ArtworkSource.SPOTIFY_CANVAS -> R.string.player_appearance_animated_artwork_source_canvas
        ArtworkSource.MUSIC_VIDEO -> R.string.player_appearance_animated_artwork_source_music_video
    }

internal fun artworkSourceDescription(source: ArtworkSource): Int =
    when (source) {
        ArtworkSource.APPLE_MUSIC -> R.string.player_appearance_animated_artwork_source_apple_desc
        ArtworkSource.SPOTIFY_CANVAS -> R.string.player_appearance_animated_artwork_source_canvas_desc
        ArtworkSource.MUSIC_VIDEO -> R.string.player_appearance_animated_artwork_source_music_video_desc
    }

private fun artworkQualityLabel(quality: ArtworkLoopQuality): Int =
    when (quality) {
        ArtworkLoopQuality.AUTO -> R.string.player_appearance_animated_artwork_quality_auto
        ArtworkLoopQuality.LOW -> R.string.player_appearance_animated_artwork_quality_low
        ArtworkLoopQuality.MEDIUM -> R.string.player_appearance_animated_artwork_quality_medium
        ArtworkLoopQuality.HIGH -> R.string.player_appearance_animated_artwork_quality_high
    }

/**
 * The animated artwork switch and, while it is on, the ranked sources and how loops are fetched. A Canvas comes
 * in one size, so quality only shows while Apple Music's loops can play, and music video rows while music
 * videos are one of the sources. Full video says what it costs, since it downloads the whole video.
 */
internal fun SettingsGroupScope.animatedArtworkRows(
    viewModel: PlayerAppearanceViewModel,
    enabled: Boolean,
    sources: List<RankedArtworkSource>,
    musicVideo: MusicVideoArtworkOptions,
    options: ArtworkOptions,
    onOpenSources: () -> Unit,
) {
    switch(PlayerAppearanceIndex.animatedArtwork, enabled, viewModel::setAnimatedArtwork)
    if (!enabled) return
    nav(
        PlayerAppearanceIndex.animatedArtworkSources,
        onClick = onOpenSources,
        valueText = {
            sources.enabledSources
                .map { stringResource(artworkSourceLabel(it)) }
                .ifEmpty { listOf(stringResource(R.string.player_appearance_animated_artwork_sources_none)) }
                .joinToString(", ")
        },
    )
    if (ArtworkSource.MUSIC_VIDEO in sources.enabledSources) {
        toggleGroup(
            PlayerAppearanceIndex.musicVideoArtworkQuality,
            options.videoQuality,
            musicVideo.quality,
            viewModel::setMusicVideoArtworkQuality,
        )
        toggleGroup(
            PlayerAppearanceIndex.musicVideoArtworkLength,
            options.videoLength,
            musicVideo.length,
            viewModel::setMusicVideoArtworkLength,
            summary = options.fullVideoCost.takeIf { musicVideo.length == MusicVideoArtworkLength.FULL_VIDEO },
        )
    }
    if (ArtworkSource.APPLE_MUSIC in sources.enabledSources) {
        toggleGroup(
            PlayerAppearanceIndex.animatedArtworkQuality,
            options.quality,
            viewModel.animatedArtworkQuality,
            viewModel::setAnimatedArtworkQuality,
        )
    }
    switch(PlayerAppearanceIndex.animatedArtworkWifiOnly, viewModel.animatedArtworkWifiOnly, viewModel::setAnimatedArtworkWifiOnly)
}
