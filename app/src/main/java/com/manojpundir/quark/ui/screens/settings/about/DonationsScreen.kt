package com.manojpundir.quark.ui.screens.settings.about

import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.donation.UPI_ID
import com.manojpundir.quark.ui.components.donation.UPI_PAYEE_NAME
import com.manojpundir.quark.ui.components.donation.UPI_PAYMENT_URI
import com.manojpundir.quark.ui.components.settings.SettingsPage
import com.manojpundir.quark.utils.copyPlainText
import kotlinx.coroutines.launch

private val HeaderPadding = 20.dp
private val HeaderSpacing = 12.dp
private val HeroIconSize = 48.dp

/** Ways to support the project via UPI: styled QR code, direct UPI app launch, and one-tap ID copy. */
@Composable
fun DonationsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipLabel = stringResource(R.string.donation_upi_clip_label)
    val copiedMessage = stringResource(R.string.donation_upi_copied_toast)
    val noUpiAppMessage = stringResource(R.string.donation_upi_no_app_toast)

    SettingsPage(
        title = stringResource(R.string.support_donations_title),
        onBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
    ) {
        item("donations.header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = HeaderPadding, bottom = HeaderSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HeaderSpacing),
            ) {
                Icon(
                    Icons.Outlined.VolunteerActivism,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(HeroIconSize),
                )
                Text(
                    text = stringResource(R.string.support_quark_dev_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.support_quark_dev_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item("donations.upi.qr") {
            UpiQrCard(
                payeeName = UPI_PAYEE_NAME,
                upiUri = UPI_PAYMENT_URI,
            )
        }
        item("donations.upi.pay") {
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, UPI_PAYMENT_URI.toUri())
                    runCatching { context.startActivity(intent) }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar(noUpiAppMessage) }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = HeaderSpacing),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(
                    Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.donation_upi_pay_button))
            }
        }
        group(key = "donations.upi", header = R.string.donations_upi, footer = R.string.thank_you_support_message) {
            row("donations.upi.id") { shape ->
                UpiIdRow(
                    upiId = UPI_ID,
                    shape = shape,
                    copyLabel = clipLabel,
                    onCopy = {
                        scope.launch {
                            clipboard.copyPlainText(clipLabel, UPI_ID)
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpiIdRow(
    upiId: String,
    shape: Shape,
    copyLabel: String,
    onCopy: () -> Unit,
) {
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        onClick = onCopy,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        supportingContent = { Text(upiId, maxLines = 1, overflow = TextOverflow.MiddleEllipsis) },
        trailingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = copyLabel) },
        overlineContent = { Text(stringResource(R.string.donation_upi_clip_label)) },
    ) {
        Text(stringResource(R.string.donations_upi))
    }
}
