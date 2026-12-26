@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.manojpundir.quark.ui.screens.update

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manojpundir.quark.BuildConfig
import com.manojpundir.quark.R
import com.manojpundir.quark.data.update.AppRelease
import com.manojpundir.quark.data.update.AppVersions
import com.manojpundir.quark.ui.components.shared.QuarkActionButton
import com.manojpundir.quark.ui.components.shared.QuarkDialogDefaults
import com.manojpundir.quark.ui.components.shared.QuarkLogo
import com.manojpundir.quark.ui.components.shared.ignoreHeldOk
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val DialogMaxWidth = 440.dp
private val HeroBadgeSize = 52.dp
private val HeroLogoWidth = 24.dp
private val SectionSpacing = 12.dp
private val FactSpacing = 8.dp
private val StatusPadding = 12.dp
private val NotesMaxHeight = 280.dp
private val ActionSpacing = 10.dp
private const val PERCENT = 100

/**
 * In-place Material 3 Expressive update prompt shown when a newer GitHub release is available.
 * Offers direct Upgrade (downloading, verifying, and installing inside the dialog) and Skip
 * (persisting the skipped version so it stops prompting).
 */
@Composable
fun UpdateAvailableDialog(
    onDismiss: () -> Unit,
    onOpenFullDetails: () -> Unit,
    viewModel: UpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val release = state.release ?: return
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val isInstalling = state.stage is UpdateStage.Installing

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    BasicAlertDialog(
        onDismissRequest = { if (!isInstalling) onDismiss() },
        properties =
            DialogProperties(
                dismissOnBackPress = !isInstalling,
                dismissOnClickOutside = !isInstalling,
                usePlatformDefaultWidth = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .widthIn(max = DialogMaxWidth)
                    .fillMaxWidth()
                    .ignoreHeldOk(),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier.padding(top = QuarkDialogDefaults.ContentPadding, bottom = QuarkDialogDefaults.BottomPadding),
            ) {
                DialogHeader(
                    release = release,
                    enabled = !isInstalling,
                    onNotNow = onDismiss,
                    onOpenFullDetails = {
                        onDismiss()
                        onOpenFullDetails()
                    },
                    onOpenGitHub = { uriHandler.openUri(release.pageUrl) },
                    onStopOpeningAtLaunch = {
                        viewModel.stopOpeningAtLaunch()
                        Toast.makeText(context, R.string.update_page_launch_off_toast, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                )

                DialogFacts(
                    release = release,
                    modifier = Modifier.padding(start = QuarkDialogDefaults.ContentPadding, end = QuarkDialogDefaults.ContentPadding, top = SectionSpacing),
                )

                DialogStageBanner(
                    stage = state.stage,
                    modifier = Modifier.padding(horizontal = QuarkDialogDefaults.ContentPadding),
                )

                Column(
                    modifier = Modifier.fillMaxWidth().weight(weight = 1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(SectionSpacing),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = QuarkDialogDefaults.ContentPadding),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    DialogNotesSection(
                        state = state,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                DialogActions(
                    stage = state.stage,
                    hasApk = release.apk != null,
                    onSkipOrCancel = {
                        if (state.stage is UpdateStage.Downloading) {
                            viewModel.cancelDownload()
                        } else {
                            viewModel.skip()
                            onDismiss()
                        }
                    },
                    onUpgrade = {
                        if (release.apk == null) {
                            uriHandler.openUri(release.pageUrl)
                            return@DialogActions
                        }
                        val confirmation = if (state.stage == UpdateStage.Confirming) viewModel.confirmationIntent() else null
                        when {
                            state.stage == UpdateStage.NeedsPermission -> {
                                runCatching { context.startActivity(viewModel.installPermissionIntent()) }
                            }

                            confirmation != null -> {
                                runCatching { context.startActivity(confirmation) }.onFailure { viewModel.primaryAction() }
                            }

                            else -> {
                                viewModel.primaryAction()
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DialogHeader(
    release: AppRelease,
    enabled: Boolean,
    onNotNow: () -> Unit,
    onOpenFullDetails: () -> Unit,
    onOpenGitHub: () -> Unit,
    onStopOpeningAtLaunch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = QuarkDialogDefaults.ContentPadding, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = MaterialShapes.SoftBurst.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(HeroBadgeSize),
        ) {
            Box(contentAlignment = Alignment.Center) { QuarkLogo(Modifier.width(HeroLogoWidth)) }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.update_dialog_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.update_title, release.version),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        DialogOverflowMenu(
            enabled = enabled,
            onNotNow = onNotNow,
            onOpenFullDetails = onOpenFullDetails,
            onOpenGitHub = onOpenGitHub,
            onStopOpeningAtLaunch = onStopOpeningAtLaunch,
        )
    }
}

@Composable
private fun DialogFacts(
    release: AppRelease,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(FactSpacing),
        verticalArrangement = Arrangement.spacedBy(FactSpacing),
    ) {
        ReleaseFact(
            Icons.Outlined.SyncAlt,
            stringResource(
                R.string.update_version_change,
                AppVersions.installedLabel(BuildConfig.VERSION_NAME, BuildConfig.NIGHTLY_RUN),
                release.version,
            ),
        )
        release.apk?.sizeBytes?.takeIf { it > 0 }?.let {
            ReleaseFact(Icons.Outlined.Download, Formatter.formatShortFileSize(context, it))
        }
        release.publishedAt?.let {
            ReleaseFact(Icons.Outlined.CalendarToday, it.atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter))
        }
    }
}

@Composable
private fun DialogStageBanner(
    stage: UpdateStage,
    modifier: Modifier = Modifier,
) {
    val visible = stage != UpdateStage.Available && stage != UpdateStage.Ready
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(effectsSpec) + expandVertically(spatialSpec),
        exit = fadeOut(effectsSpec) + shrinkVertically(spatialSpec),
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
            contentKey = { it::class },
            label = "UpdateDialogStageBanner",
            modifier = Modifier.padding(top = SectionSpacing),
        ) { current ->
            when (current) {
                UpdateStage.Available, UpdateStage.Ready -> Unit
                is UpdateStage.Downloading -> ProgressBanner(R.string.update_dialog_background_hint, current.progress)
                UpdateStage.Verifying -> ProgressBanner(R.string.update_action_verifying, progress = null)
                is UpdateStage.Installing -> ProgressBanner(R.string.update_action_installing, current.progress)
                UpdateStage.NeedsPermission -> InfoBanner(Icons.Outlined.Shield, R.string.update_permission_notice, isError = false)
                UpdateStage.Confirming -> InfoBanner(Icons.Outlined.Shield, R.string.update_confirm_notice, isError = false)
                is UpdateStage.Failed -> InfoBanner(Icons.Outlined.ErrorOutline, current.reason.messageRes(), isError = true)
            }
        }
    }
}

@Composable
private fun ProgressBanner(
    messageRes: Int,
    progress: Float?,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(StatusPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Text(stringResource(messageRes), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun InfoBanner(
    icon: ImageVector,
    messageRes: Int,
    isError: Boolean,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(StatusPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null)
            Text(stringResource(messageRes), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DialogNotesSection(
    state: UpdateUiState,
    modifier: Modifier = Modifier,
) {
    val notes = state.notes
    val hasNotes = notes != null && (notes.intro.isNotEmpty() || notes.sections.isNotEmpty())
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.update_dialog_whats_new),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = QuarkDialogDefaults.ContentPadding),
        )
        if (hasNotes) {
            val noteItemColor = MaterialTheme.colorScheme.surfaceContainerHighest
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = NotesMaxHeight),
                contentPadding = PaddingValues(horizontal = QuarkDialogDefaults.ContentPadding, vertical = 4.dp),
            ) {
                releaseNotes(notes, itemContainerColor = noteItemColor)
            }
        } else {
            Text(
                text = stringResource(R.string.update_dialog_no_notes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = QuarkDialogDefaults.ContentPadding, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun DialogActions(
    stage: UpdateStage,
    hasApk: Boolean,
    onSkipOrCancel: () -> Unit,
    onUpgrade: () -> Unit,
) {
    val action = stage.dialogAction(hasApk)
    val fill =
        when (stage) {
            is UpdateStage.Downloading -> stage.progress ?: 0f
            is UpdateStage.Installing -> stage.progress ?: 0f
            else -> null
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = QuarkDialogDefaults.ContentPadding, end = QuarkDialogDefaults.ContentPadding, top = SectionSpacing),
        horizontalArrangement = Arrangement.spacedBy(ActionSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onSkipOrCancel,
            enabled = stage !is UpdateStage.Installing,
            modifier = Modifier.heightIn(min = ButtonDefaults.MediumContainerHeight),
        ) {
            Text(stringResource(if (stage is UpdateStage.Downloading) R.string.cancel else R.string.update_dialog_skip))
        }
        QuarkActionButton(
            text = action.label(),
            onClick = onUpgrade,
            enabled = action.enabled,
            leading = action.icon,
            progress = fill?.let { { it } },
            modifier = Modifier.weight(1f),
        )
    }
}

private class DialogAction(
    val labelRes: Int,
    val icon: ImageVector?,
    val enabled: Boolean = true,
    val percent: Int? = null,
) {
    @Composable
    fun label(): String = if (percent != null) stringResource(labelRes, percent) else stringResource(labelRes)
}

private fun UpdateStage.dialogAction(hasApk: Boolean): DialogAction {
    if (!hasApk) return DialogAction(R.string.update_dialog_upgrade, Icons.AutoMirrored.Outlined.OpenInNew)
    return when (this) {
        UpdateStage.Available -> {
            DialogAction(R.string.update_dialog_upgrade, Icons.Outlined.Download)
        }

        is UpdateStage.Downloading -> {
            progress?.let { DialogAction(R.string.update_action_downloading_percent, null, percent = (it * PERCENT).toInt()) }
                ?: DialogAction(R.string.update_action_downloading, null)
        }

        UpdateStage.Verifying -> {
            DialogAction(R.string.update_action_verifying, Icons.Outlined.VerifiedUser, enabled = false)
        }

        UpdateStage.NeedsPermission -> {
            DialogAction(R.string.update_action_allow, Icons.AutoMirrored.Outlined.OpenInNew)
        }

        UpdateStage.Ready -> {
            DialogAction(R.string.update_action_install, Icons.Outlined.InstallMobile)
        }

        UpdateStage.Confirming -> {
            DialogAction(R.string.update_action_finish, Icons.Outlined.InstallMobile)
        }

        is UpdateStage.Installing -> {
            DialogAction(R.string.update_action_installing, null, enabled = false)
        }

        is UpdateStage.Failed -> {
            DialogAction(R.string.action_retry, Icons.Outlined.Refresh)
        }
    }
}

@Composable
private fun DialogOverflowMenu(
    enabled: Boolean,
    onNotNow: () -> Unit,
    onOpenFullDetails: () -> Unit,
    onOpenGitHub: () -> Unit,
    onStopOpeningAtLaunch: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, enabled = enabled) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_not_now)) },
                leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                onClick = {
                    open = false
                    onNotNow()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_dialog_full_details)) },
                leadingIcon = { Icon(Icons.Outlined.OpenInFull, contentDescription = null) },
                onClick = {
                    open = false
                    onOpenFullDetails()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_open_github)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                onClick = {
                    open = false
                    onOpenGitHub()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_dont_open_at_launch)) },
                leadingIcon = { Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = null) },
                onClick = {
                    open = false
                    onStopOpeningAtLaunch()
                },
            )
        }
    }
}
