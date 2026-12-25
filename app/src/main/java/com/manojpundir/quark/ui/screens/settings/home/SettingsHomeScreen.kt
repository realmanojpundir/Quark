package com.manojpundir.quark.ui.screens.settings.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.settings.SettingEntry
import com.manojpundir.quark.ui.components.settings.SettingsDestination
import com.manojpundir.quark.ui.components.settings.SettingsPage
import com.manojpundir.quark.ui.components.settings.SettingsTarget
import com.manojpundir.quark.ui.components.shared.QuarkAlertDialog
import com.manojpundir.quark.ui.components.shared.QuarkChoice
import com.manojpundir.quark.ui.components.shared.QuarkChoiceDialog
import com.manojpundir.quark.ui.components.shared.QuarkSearchField
import com.manojpundir.quark.ui.screens.settings.index.SettingsSearch

private val SearchFieldBottomPadding = 8.dp

/**
 * The settings list: search, the persona card, Deep Quark, and one row per settings page grouped
 * the way people look for them. Beside a detail pane, [selected] marks the page open next to it.
 */
@Composable
internal fun SettingsHomeScreen(
    selected: SettingsDestination?,
    onOpen: (SettingsTarget) -> Unit,
    onOpenDonations: () -> Unit,
    onOpenUpdate: () -> Unit,
    onBack: () -> Unit,
    selectedRowFocus: FocusRequester? = null,
    viewModel: SettingsHomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val DeepQuark by viewModel.DeepQuark.collectAsStateWithLifecycle()
    val persona by viewModel.persona.collectAsStateWithLifecycle()
    val updateCheck by viewModel.updateCheck.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val query = viewModel.query
    var highlight by remember { mutableStateOf<String?>(null) }
    var showDurationDialog by rememberSaveable { mutableStateOf(false) }

    val checkingLabel = stringResource(R.string.checking_for_updates)
    val searchable = rememberSearchableSettings()
    LifecycleResumeEffect(selected) {
        viewModel.refreshPersona()
        onPauseOrDispose {}
    }
    val results = remember(query, searchable) { SettingsSearch.search(query, searchable) }

    UpdateCheckFeedback(
        state = updateCheck,
        snackbarHostState = snackbarHostState,
        onConsumed = viewModel::consumeUpdateCheck,
    )

    val onResultClick: (SettingEntry) -> Unit = { entry ->
        val action = SettingsSearchResultAction.of(entry)
        if (!action.keepsQuery) viewModel.updateQuery("")
        when (action) {
            SettingsSearchResultAction.OpenDonations -> onOpenDonations()
            SettingsSearchResultAction.CheckForUpdates -> viewModel.checkForUpdates()
            is SettingsSearchResultAction.OpenPage -> onOpen(SettingsTarget(action.page))
            is SettingsSearchResultAction.Highlight -> highlight = action.key
            is SettingsSearchResultAction.OpenTarget -> onOpen(action.target)
        }
    }

    SettingsPage(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        highlight = highlight,
        snackbarHostState = snackbarHostState,
        header = {
            QuarkSearchField(
                query = query,
                onQueryChange = viewModel::updateQuery,
                placeholder = stringResource(R.string.ui_search_settings),
                onClear = { viewModel.updateQuery("") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = SearchFieldBottomPadding),
            )
        },
    ) {
        if (query.isNotBlank()) {
            searchResults(query = query, results = results, onResultClick = onResultClick)
        } else {
            homeContent(
                state =
                    SettingsHomeState(
                        selected = selected,
                        persona = persona,
                        DeepQuark = DeepQuark,
                        updateCheckingLabel = checkingLabel.takeIf { updateCheck == UpdateCheckState.Checking },
                        selectedRowFocus = selectedRowFocus,
                    ),
                actions =
                    SettingsHomeActions(
                        onOpen = onOpen,
                        onOpenDonations = onOpenDonations,
                        onDeepQuarkChange = viewModel::setDeepQuarkEnabled,
                        onDurationClick = { showDurationDialog = true },
                        onSaveHistoryChange = viewModel::setDeepQuarkSaveToHistory,
                        onScrobbleChange = viewModel::setDeepQuarkScrobble,
                        onShowOnSearchChange = viewModel::setDeepQuarkOnSearch,
                        onCheckForUpdates = viewModel::checkForUpdates,
                    ),
            )
        }
    }

    if (showDurationDialog) {
        QuarkChoiceDialog(
            title = stringResource(R.string.deep_quark_dialog_title),
            description = stringResource(R.string.deep_quark_dialog_body),
            icon = Icons.Outlined.Timer,
            options = DeepQuarkDurations.map { QuarkChoice(it, DeepQuarkDurationLabel(it)) },
            selected = DeepQuark.expireHours,
            onSelect = viewModel::setDeepQuarkExpireHours,
            onDismiss = { showDurationDialog = false },
        )
    }

    LaunchedEffect(updateCheck) {
        if (updateCheck is UpdateCheckState.Available) {
            viewModel.consumeUpdateCheck()
            onOpenUpdate()
        }
    }
}

@Composable
private fun UpdateCheckFeedback(
    state: UpdateCheckState,
    snackbarHostState: SnackbarHostState,
    onConsumed: () -> Unit,
) {
    val upToDate = stringResource(R.string.quark_is_up_to_date)
    val failed = stringResource(R.string.update_check_failed)
    LaunchedEffect(state) {
        val message =
            when (state) {
                UpdateCheckState.UpToDate -> upToDate
                UpdateCheckState.Failed -> failed
                else -> return@LaunchedEffect
            }
        // Consuming first would change this effect's key and cancel it before the snackbar shows.
        try {
            snackbarHostState.showSnackbar(message)
        } finally {
            onConsumed()
        }
    }
}
