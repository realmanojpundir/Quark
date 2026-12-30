package com.manojpundir.quark.auth.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.manojpundir.quark.ui.components.shared.ChannelAvatarImage

/** The account's or a channel's picture, round, through Quark's own avatar loader and its fallbacks. */
@Composable
internal fun AccountAvatar(
    url: String?,
    size: Dp,
) {
    ChannelAvatarImage(url = url, contentDescription = null, modifier = Modifier.size(size).clip(CircleShape))
}
