package com.manojpundir.quark.ui.components.videoplayer.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled._360
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.manojpundir.quark.R
import com.manojpundir.quark.data.audio.eq.EqAudioEffect
import com.manojpundir.quark.player.EnhancedPlayerState
import com.manojpundir.quark.ui.components.equalizer.equalizerSummary
import com.manojpundir.quark.ui.components.shared.QuarkNavRow
import com.manojpundir.quark.ui.components.shared.QuarkRowGroup
import com.manojpundir.quark.ui.components.shared.QuarkSectionHeader
import com.manojpundir.quark.ui.components.shared.QuarkSwitchRow
import com.manojpundir.quark.ui.components.shared.quarkRowGroupShape
import com.manojpundir.quark.ui.components.shared.playbackSpeedLabel
import com.manojpundir.quark.utils.formatDurationMillis

private const val VIDEO_ROWS = 1
private const val PLAYBACK_ROWS = 3
private const val AUDIO_ROWS = 1
private const val CAPTION_ROWS = 2
private const val EFFECT_ROWS = 5
private const val DISPLAY_ROWS = 2

@Composable
internal fun PlayerSettingsMainPage(
    playerState: EnhancedPlayerState,
    autoplayEnabled: Boolean,
    subtitlesEnabled: Boolean,
    ambientModeEnabled: Boolean,
    onNavigateToPage: (PlayerSettingsPage) -> Unit,
    onShowSubtitleStyle: () -> Unit,
    onCastClick: () -> Unit,
    onPipClick: () -> Unit,
    onOpenInPlayer: (() -> Unit)?,
    onSleepTimerClick: () -> Unit,
    onLoopToggle: (Boolean) -> Unit,
    onAutoplayToggle: (Boolean) -> Unit,
    onSkipSilenceToggle: (Boolean) -> Unit,
    onVolumeNormalizationToggle: (Boolean) -> Unit,
    onAmbientModeToggle: (Boolean) -> Unit,
    onStableVolumeToggle: (Boolean) -> Unit = {},
    ambientGlowEnabled: Boolean? = null,
    onAmbientGlowToggle: (Boolean) -> Unit = {},
    zoomToFillEnabled: Boolean? = null,
    onZoomToFillToggle: (Boolean) -> Unit = {},
    sponsorBlockSegmentCount: Int = 0,
    sponsorBlockOffForVideo: Boolean = false,
    onSponsorBlockToggle: (off: Boolean) -> Unit = {},
    notePositionMs: Long? = null,
    onAddNote: () -> Unit = {},
    onStatsForNerds: () -> Unit = {},
    sphericalViewEnabled: Boolean? = null,
    onSphericalViewToggle: (Boolean) -> Unit = {},
    sphericalMotionEnabled: Boolean? = null,
    onSphericalMotionToggle: (Boolean) -> Unit = {},
    sphericalDragSpeed: Float? = null,
    onSaveFrame: (() -> Unit)? = null,
    selectedAudioEffect: EqAudioEffect? = null,
) {
    val videoRows = if (onSaveFrame != null) VIDEO_ROWS + 1 else VIDEO_ROWS
    val playbackRows = if (sponsorBlockSegmentCount > 0) PLAYBACK_ROWS + 1 else PLAYBACK_ROWS
    val qualityResolution =
        qualitySummaryResolution(
            currentQuality = playerState.currentQuality,
            currentQualityKey = playerState.currentQualityKey,
            effectiveQuality = playerState.effectiveQuality,
            options = playerState.availableQualities,
        )
    QuarkSectionHeader(stringResource(R.string.video))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.HighQuality,
            title = stringResource(R.string.quality),
            trailingText =
                when {
                    qualityResolution == null -> stringResource(R.string.quality_auto)
                    playerState.currentQuality == 0 -> stringResource(R.string.quality_auto_with_resolution, qualityResolution)
                    else -> qualityResolution
                },
            shape = quarkRowGroupShape(0, videoRows),
            onClick = { onNavigateToPage(PlayerSettingsPage.Quality) },
        )
        if (onSaveFrame != null) {
            QuarkNavRow(
                leadingIcon = Icons.Filled.PhotoCamera,
                title = stringResource(R.string.player_frame_save),
                shape = quarkRowGroupShape(1, videoRows),
                onClick = onSaveFrame,
            )
        }
    }

    QuarkSectionHeader(stringResource(R.string.playback_header))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.Speed,
            title = stringResource(R.string.playback_speed),
            trailingText = playbackSpeedLabel(playerState.playbackSpeed),
            shape = quarkRowGroupShape(0, playbackRows),
            onClick = { onNavigateToPage(PlayerSettingsPage.Speed) },
        )
        QuarkSwitchRow(
            leadingIcon = Icons.Rounded.Repeat,
            title = stringResource(R.string.loop_video),
            checked = playerState.isLooping,
            shape = quarkRowGroupShape(1, playbackRows),
            onCheckedChange = onLoopToggle,
        )
        QuarkSwitchRow(
            leadingIcon = Icons.Filled.SkipNext,
            title = stringResource(R.string.autoplay_next),
            checked = autoplayEnabled,
            enabled = !playerState.isLooping,
            shape = quarkRowGroupShape(2, playbackRows),
            onCheckedChange = onAutoplayToggle,
        )
        if (sponsorBlockSegmentCount > 0) {
            QuarkSwitchRow(
                leadingIcon = ImageVector.vectorResource(R.drawable.ic_block),
                title = stringResource(R.string.player_settings_sponsorblock_video),
                supportingText =
                    pluralStringResource(R.plurals.sb_video_segments, sponsorBlockSegmentCount, sponsorBlockSegmentCount),
                checked = !sponsorBlockOffForVideo,
                shape = quarkRowGroupShape(3, playbackRows),
                onCheckedChange = { on -> onSponsorBlockToggle(!on) },
            )
        }
    }

    if (notePositionMs != null) {
        QuarkSectionHeader(stringResource(R.string.note_title))
        QuarkRowGroup {
            QuarkNavRow(
                leadingIcon = Icons.Outlined.MoreTime,
                title = stringResource(R.string.note_at_time, formatDurationMillis(notePositionMs)),
                shape = quarkRowGroupShape(0, 1),
                onClick = onAddNote,
            )
        }
    }

    QuarkSectionHeader(stringResource(R.string.audio_settings_title))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.AudioFile,
            title = stringResource(R.string.audio_track),
            trailingText =
                audioTrackDisplayLabel(
                    playerState.availableAudioTracks.getOrNull(playerState.currentAudioTrack),
                    playerState.currentAudioTrack,
                ),
            shape = quarkRowGroupShape(0, AUDIO_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Audio) },
        )
    }

    QuarkSectionHeader(stringResource(R.string.captions))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.Subtitles,
            title = stringResource(R.string.filter_subtitles),
            trailingText =
                if (subtitlesEnabled) stringResource(R.string.on) else stringResource(R.string.off),
            shape = quarkRowGroupShape(0, CAPTION_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Subtitles) },
        )
        QuarkNavRow(
            leadingIcon = Icons.Filled.Tune,
            title = stringResource(R.string.subtitle_style),
            shape = quarkRowGroupShape(1, CAPTION_ROWS),
            onClick = onShowSubtitleStyle,
        )
    }

    QuarkSectionHeader(stringResource(R.string.player_settings_overlay_controls))
    val overlayRows = if (onOpenInPlayer != null) 4 else 3
    val afterCast = if (onOpenInPlayer != null) 1 else 0
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.Cast,
            title = stringResource(R.string.cast_to_tv),
            shape = quarkRowGroupShape(0, overlayRows),
            onClick = onCastClick,
        )
        onOpenInPlayer?.let { open ->
            QuarkNavRow(
                leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                title = stringResource(R.string.open_in_external_player),
                shape = quarkRowGroupShape(1, overlayRows),
                onClick = open,
            )
        }
        QuarkNavRow(
            leadingIcon = Icons.Filled.PictureInPicture,
            title = stringResource(R.string.pip_mode),
            shape = quarkRowGroupShape(1 + afterCast, overlayRows),
            onClick = onPipClick,
        )
        QuarkNavRow(
            leadingIcon = Icons.Filled.Bedtime,
            title = stringResource(R.string.sleep_timer),
            shape = quarkRowGroupShape(2 + afterCast, overlayRows),
            onClick = onSleepTimerClick,
        )
    }

    QuarkSectionHeader(stringResource(R.string.audio_effects))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.Equalizer,
            title = stringResource(R.string.equalizer),
            trailingText = equalizerSummary(),
            shape = quarkRowGroupShape(0, EFFECT_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Equalizer) },
        )
        QuarkNavRow(
            leadingIcon = Icons.Rounded.Waves,
            title = stringResource(R.string.audio_effects_effects),
            trailingText = audioEffectSummary(fallback = selectedAudioEffect),
            shape = quarkRowGroupShape(1, EFFECT_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Effects) },
        )
        QuarkSwitchRow(
            leadingIcon = Icons.Rounded.GraphicEq,
            title = stringResource(R.string.player_settings_skip_silence),
            checked = playerState.isSkipSilenceEnabled,
            shape = quarkRowGroupShape(2, EFFECT_ROWS),
            onCheckedChange = onSkipSilenceToggle,
        )
        QuarkSwitchRow(
            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
            title = stringResource(R.string.player_settings_normalize_volume),
            checked = playerState.isVolumeNormalizationEnabled,
            shape = quarkRowGroupShape(3, EFFECT_ROWS),
            onCheckedChange = onVolumeNormalizationToggle,
        )
        QuarkSwitchRow(
            leadingIcon = Icons.Rounded.Compress,
            title = stringResource(R.string.player_settings_stable_volume),
            supportingText =
                stringResource(R.string.player_settings_stable_volume_unavailable).takeUnless { playerState.isStableVolumeAvailable },
            checked = playerState.isStableVolumeEnabled,
            enabled = playerState.isStableVolumeAvailable,
            shape = quarkRowGroupShape(4, EFFECT_ROWS),
            onCheckedChange = onStableVolumeToggle,
        )
    }

    val glowRows = if (ambientGlowEnabled != null) 1 else 0
    val sphericalRows = listOfNotNull(sphericalViewEnabled, sphericalMotionEnabled, sphericalDragSpeed).size
    val zoomRows = if (zoomToFillEnabled != null) 1 else 0
    val displayRows = DISPLAY_ROWS + glowRows + sphericalRows + zoomRows
    QuarkSectionHeader(stringResource(R.string.player_settings_display))
    QuarkRowGroup {
        QuarkSwitchRow(
            leadingIcon = ImageVector.vectorResource(R.drawable.ic_ambient_mode),
            title = stringResource(R.string.player_settings_ambient_mode),
            supportingText = stringResource(R.string.player_settings_ambient_mode_subtitle).takeIf { ambientGlowEnabled != null },
            checked = ambientModeEnabled,
            shape = quarkRowGroupShape(0, displayRows),
            onCheckedChange = onAmbientModeToggle,
        )
        if (ambientGlowEnabled != null) {
            QuarkSwitchRow(
                leadingIcon = Icons.Filled.WbTwilight,
                title = stringResource(R.string.player_settings_ambient_glow),
                supportingText = stringResource(R.string.player_settings_ambient_glow_subtitle),
                checked = ambientGlowEnabled,
                shape = quarkRowGroupShape(1, displayRows),
                onCheckedChange = onAmbientGlowToggle,
            )
        }
        if (sphericalViewEnabled != null) {
            QuarkSwitchRow(
                leadingIcon = Icons.AutoMirrored.Filled._360,
                title = stringResource(R.string.player_settings_spherical_view),
                supportingText = stringResource(R.string.player_settings_spherical_view_summary),
                checked = sphericalViewEnabled,
                shape = quarkRowGroupShape(1 + glowRows, displayRows),
                onCheckedChange = onSphericalViewToggle,
            )
        }
        if (sphericalMotionEnabled != null) {
            QuarkSwitchRow(
                leadingIcon = Icons.Filled.ScreenRotation,
                title = stringResource(R.string.player_settings_spherical_motion),
                supportingText = stringResource(R.string.player_settings_spherical_motion_summary),
                checked = sphericalMotionEnabled,
                shape = quarkRowGroupShape(glowRows + 2, displayRows),
                onCheckedChange = onSphericalMotionToggle,
            )
        }
        if (sphericalDragSpeed != null) {
            QuarkNavRow(
                leadingIcon = Icons.Filled.Speed,
                title = stringResource(R.string.player_settings_spherical_drag_speed),
                trailingText = playbackSpeedLabel(sphericalDragSpeed),
                shape = quarkRowGroupShape(glowRows + sphericalRows, displayRows),
                onClick = { onNavigateToPage(PlayerSettingsPage.SphericalDragSpeed) },
            )
        }
        if (zoomToFillEnabled != null) {
            QuarkSwitchRow(
                leadingIcon = Icons.Rounded.ZoomIn,
                title = stringResource(R.string.player_settings_zoom_to_fill),
                supportingText = stringResource(R.string.player_fullscreen_zoom_to_fill_subtitle),
                checked = zoomToFillEnabled,
                shape = quarkRowGroupShape(displayRows - 2, displayRows),
                onCheckedChange = onZoomToFillToggle,
            )
        }
        QuarkNavRow(
            leadingIcon = Icons.Filled.QueryStats,
            title = stringResource(R.string.stats_for_nerds),
            shape = quarkRowGroupShape(displayRows - 1, displayRows),
            onClick = onStatsForNerds,
        )
    }
}
