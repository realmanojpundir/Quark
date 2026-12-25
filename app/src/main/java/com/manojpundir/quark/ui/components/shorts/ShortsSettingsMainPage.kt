package com.manojpundir.quark.ui.components.shorts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotInterested
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.shared.QuarkNavRow
import com.manojpundir.quark.ui.components.shared.QuarkRowGroup
import com.manojpundir.quark.ui.components.shared.QuarkSectionHeader
import com.manojpundir.quark.ui.components.shared.QuarkSwitchRow
import com.manojpundir.quark.ui.components.shared.quarkRowGroupShape
import com.manojpundir.quark.ui.components.shared.playbackSpeedLabel

private const val THIS_SHORT_ROWS = 5
private const val VIDEO_ROWS = 2
private const val PLAYBACK_ROWS = 2

/** The sheet's first page: what to do with this Short, then the player's settings by group. */
@Composable
internal fun ShortsSettingsMainPage(
    settings: ShortsReelSettings,
    onWantMore: () -> Unit,
    onNotInterested: () -> Unit,
    onBlockChannel: () -> Unit,
    onDownload: () -> Unit,
    onDescription: () -> Unit,
    onQuality: () -> Unit,
    onSpeed: () -> Unit,
    onPlaybackMode: () -> Unit,
    onAudio: () -> Unit,
    captionLabel: String,
    onCaptions: () -> Unit,
    onAmbientModeToggle: (Boolean) -> Unit,
) {
    QuarkSectionHeader(stringResource(R.string.shorts_settings_this_short))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Rounded.ThumbUp,
            title = stringResource(R.string.action_want_more),
            shape = quarkRowGroupShape(0, THIS_SHORT_ROWS),
            onClick = onWantMore,
        )
        QuarkNavRow(
            leadingIcon = Icons.Rounded.NotInterested,
            title = stringResource(R.string.action_not_interested),
            shape = quarkRowGroupShape(1, THIS_SHORT_ROWS),
            onClick = onNotInterested,
        )
        QuarkNavRow(
            leadingIcon = Icons.Rounded.Block,
            title = stringResource(R.string.dont_show_channel),
            supportingText = stringResource(R.string.dont_show_channel_desc),
            shape = quarkRowGroupShape(2, THIS_SHORT_ROWS),
            onClick = onBlockChannel,
        )
        QuarkNavRow(
            leadingIcon = Icons.Filled.Download,
            title = stringResource(R.string.download_video),
            shape = quarkRowGroupShape(3, THIS_SHORT_ROWS),
            onClick = onDownload,
        )
        QuarkNavRow(
            leadingIcon = Icons.Rounded.Description,
            title = stringResource(R.string.description),
            shape = quarkRowGroupShape(4, THIS_SHORT_ROWS),
            onClick = onDescription,
        )
    }

    QuarkSectionHeader(stringResource(R.string.video))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.HighQuality,
            title = stringResource(R.string.shorts_quality),
            shape = quarkRowGroupShape(0, VIDEO_ROWS),
            onClick = onQuality,
        )
        QuarkNavRow(
            leadingIcon = Icons.Filled.ClosedCaption,
            title = stringResource(R.string.captions),
            trailingText = captionLabel,
            shape = quarkRowGroupShape(1, VIDEO_ROWS),
            onClick = onCaptions,
        )
    }

    QuarkSectionHeader(stringResource(R.string.playback_header))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.Speed,
            title = stringResource(R.string.shorts_playback_speed),
            trailingText = playbackSpeedLabel(settings.playbackSpeed),
            shape = quarkRowGroupShape(0, PLAYBACK_ROWS),
            onClick = onSpeed,
        )
        QuarkNavRow(
            leadingIcon = Icons.Rounded.SwipeVertical,
            title = stringResource(R.string.shorts_playback_mode),
            supportingText = shortsModeLabel(settings.playbackMode, settings.autoScrollSeconds),
            shape = quarkRowGroupShape(1, PLAYBACK_ROWS),
            onClick = onPlaybackMode,
        )
    }

    QuarkSectionHeader(stringResource(R.string.audio_settings_title))
    QuarkRowGroup {
        QuarkNavRow(
            leadingIcon = Icons.Filled.AudioFile,
            title = stringResource(R.string.shorts_audio_track),
            shape = quarkRowGroupShape(0, 1),
            onClick = onAudio,
        )
    }

    QuarkSectionHeader(stringResource(R.string.player_settings_display))
    QuarkRowGroup {
        QuarkSwitchRow(
            leadingIcon = ImageVector.vectorResource(R.drawable.ic_ambient_mode),
            title = stringResource(R.string.player_settings_ambient_mode),
            checked = settings.ambientModeEnabled,
            shape = quarkRowGroupShape(0, 1),
            onCheckedChange = onAmbientModeToggle,
        )
    }
}
