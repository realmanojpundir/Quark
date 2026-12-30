package com.manojpundir.quark.ui.screens.notifications

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manojpundir.quark.R
import com.manojpundir.quark.data.account.isFromAccount
import com.manojpundir.quark.data.local.entity.NotificationEntity
import com.manojpundir.quark.ui.components.shared.QuarkFilterChip
import com.manojpundir.quark.ui.components.shared.QuarkSpinner

/** Whose notifications the inbox shows while an account is signed in. */
internal enum class InboxOrigin(
    @param:StringRes val labelRes: Int,
) {
    ALL(R.string.group_all),
    FLOW(R.string.app_name),
    YOUTUBE(R.string.auth_inbox_youtube),
}

/**
 * Quark's own notifications and the account's in one list, newest first. A new upload both tell about keeps Quark's row,
 * which names the video and its channel.
 */
internal fun mergeInbox(
    own: List<NotificationEntity>,
    account: List<NotificationEntity>,
    origin: InboxOrigin,
): List<NotificationEntity> =
    when (origin) {
        InboxOrigin.FLOW -> {
            own
        }

        InboxOrigin.YOUTUBE -> {
            account
        }

        InboxOrigin.ALL -> {
            val told = own.mapTo(HashSet()) { it.videoId }
            (own + account.filter { it.videoId.isBlank() || it.videoId !in told }).sortedByDescending { it.timestamp }
        }
    }

@Composable
internal fun InboxOriginChips(
    selected: InboxOrigin,
    onSelect: (InboxOrigin) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InboxOrigin.entries.forEach { origin ->
            QuarkFilterChip(label = stringResource(origin.labelRes), selected = origin == selected, onClick = { onSelect(origin) })
        }
    }
}

/** The end of the account's list while there is more of it: on its way, or not answered. */
@Composable
internal fun AccountInboxFooter(
    failed: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (failed) {
            Text(
                text = stringResource(R.string.auth_inbox_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        } else {
            QuarkSpinner()
        }
    }
}
