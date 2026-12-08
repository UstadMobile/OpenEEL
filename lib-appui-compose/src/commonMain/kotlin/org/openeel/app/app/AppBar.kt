package org.openeel.app.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.savedstate.read
import com.ustadmobile.libcache.connectivitymonitor.ConnectivityMonitor
import com.ustadmobile.libuicompose.theme.appBarSelectionModeBackgroundColor
import com.ustadmobile.libuicompose.theme.appBarSelectionModeContentColor
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.openeel.app.components.OpenEelPersonAvatar
import org.openeel.app.components.uiTextStringResource
import org.openeel.app.util.ext.toImageVector
import org.openeel.datalayer.db.school.ext.fullName
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationQueue
import org.openeel.datalayer.school.opds.crawlpublications.CrawlPublicationQueueItemStatusEnum
import org.openeel.datalayer.school.writequeue.RemoteWriteQueue
import org.openeel.lib.xapi.remotewritequeue.XapiRemoteWriteQueue
import org.openeel.shared.domain.account.AppAccountManager
import org.openeel.shared.generated.resources.Res
import org.openeel.shared.generated.resources.back
import org.openeel.shared.generated.resources.more_options
import org.openeel.shared.generated.resources.search
import org.openeel.shared.generated.resources.settings
import org.openeel.shared.navigation.ARG_FOCUS_SEARCH
import org.openeel.shared.util.ext.isLoading
import org.openeel.shared.viewmodel.app.appstate.AppActionButton
import org.openeel.shared.viewmodel.app.appstate.AppBarColors
import org.openeel.shared.viewmodel.app.appstate.AppUiState
import org.openeel.shared.viewmodel.app.appstate.LoadingUiState


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenEelAppBar(
    compactHeader: Boolean,
    appUiState: AppUiState,
    navController: NavController,
    onProfileClick: () -> Unit = {},
    topLevelItems: List<TopNavigationItem>,
) {
    val currentBackStack by navController.currentBackStack.collectAsState()
    val currentEntry = currentBackStack.lastOrNull()
    val currentRoute = currentEntry?.destination?.route
    val isRootDest = remember(currentRoute) {
        topLevelItems.any { it.routeName == currentRoute }
    }

    val canGoBack = appUiState.showBackButton ?: !isRootDest && currentBackStack.size > 1

    val showUserAccountIcon = appUiState.userAccountIconVisible ?: !appUiState.actionBarButtonState.visible

    val accountManager: AppAccountManager = koinInject()
    val activeAccount by accountManager.selectedAccountAndPersonFlow.collectAsState(null)
    val activeSessionVal = activeAccount?.session

    /*
     * Automated end-to-end test need to wait for pending writes to be saved to the server before
     * clearing the app state.
     */
    val koin = getKoin()
    val writeQueueSizeFlow: Flow<Int> = remember(activeSessionVal?.account?.scopeId) {
        if(activeSessionVal != null) {
            val scope = koin.getScope(activeSessionVal.account.scopeId)
            scope.get<RemoteWriteQueue>().queueSizeAsFlow().combine(
                flow = scope.get<XapiRemoteWriteQueue>().queueSizeAsFlow()
            ) { queueSize, xapiQueueSize ->
                queueSize + xapiQueueSize
            }.combine(
                flow = scope.get<CrawlPublicationQueue>().countByStatusAsFlow(
                    jobId = CrawlPublicationQueue.ALL_JOBS,
                    statuses = CrawlPublicationQueueItemStatusEnum.NON_FINAL_STATUSES,
                )
            ) { queueSize, crawlQueueSize ->
                queueSize + crawlQueueSize
            }.map {
                Napier.d("SyncState: queue size = $it")
                if(it > 0) 1 else 0
            }.distinctUntilChanged()
        }else{
            flowOf(0)
        }
    }

    val connectivityStateFlow = remember {
        koin.get<ConnectivityMonitor>().statusFlow
    }

    val pendingWriteCount by writeQueueSizeFlow.collectAsState(1)
    val connectivityState by connectivityStateFlow.collectAsState()

    var searchActive by remember(currentEntry) {
        mutableStateOf(false)
    }

    var searchHasFocus by remember(currentEntry) {
        mutableStateOf(false)
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(currentEntry) {
        searchActive = currentEntry?.arguments?.read {
            contains(ARG_FOCUS_SEARCH) && getBoolean(ARG_FOCUS_SEARCH)
        } == true
    }

    var showOverflowMenu by remember { mutableStateOf(false) }

    val overflowActions = appUiState.actions.filter {
        it.display == AppActionButton.Companion.ActionButtonDisplay.OVERFLOW_MENU
    }
    val iconActions = appUiState.actions.filter {
        it.display == AppActionButton.Companion.ActionButtonDisplay.ICON
    }

    Box(
        contentAlignment = Alignment.BottomCenter
    ) {
        TopAppBar(
            title = {
                Row {
                    Text(
                        text = appUiState.title?.let { uiTextStringResource(it) } ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("app_title").weight(1f),
                    )

                    Column {
                        /*
                         * Used by Maestro end-to-end tests to wait for sync to complete (e.g. before
                         * enabling airplane mode and/or before clearing/resetting).
                         *
                         * Note: size needs to be 8.dp or higher for this to work reliably.
                         */
                        Spacer(
                            Modifier.size(16.dp)
                                .testTag(if(pendingWriteCount == 0) "sync_complete" else "sync_pending")
                        )

                        /*
                         * Used by Maestro end-to-end tests to wait for a connection to be available or
                         * disconnected after setting airplane mode.
                         *
                         * Note: size needs to be 8.dp or higher for this to work reliably.
                         */
                        Spacer(
                            Modifier.size(16.dp)
                                .testTag(
                                    if(connectivityState.isConnected)
                                        "connectivity_connected"
                                    else
                                        "connectivity_disconnected"
                                )
                        )
                    }
                }
            },
            navigationIcon = {
                if (canGoBack) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.back)
                        )
                    }
                }
            },
            actions = {
                if(appUiState.searchState.visible) {
                    if(!compactHeader || searchActive) {
                        // Wait for the field to be composed, including delayed app UI state updates.
                        LaunchedEffect(currentEntry, searchActive) {
                            if(searchActive)
                                focusRequester.requestFocus()
                        }

                        OutlinedTextField(
                            modifier = Modifier.testTag("search_box")
                                .focusRequester(focusRequester)
                                .let {
                                    if(compactHeader || searchHasFocus) {
                                        it.width(320.dp)
                                    }else {
                                        it.width(192.dp)
                                    }
                                }
                                .onFocusChanged {
                                    searchHasFocus = it.hasFocus
                                },
                            singleLine = true,
                            leadingIcon = {
                                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if(searchActive) {
                                    IconButton(
                                        modifier = Modifier.testTag("close_search_button"),
                                        onClick = {
                                            appUiState.searchState.onSearchTextChanged("")
                                            searchActive = false
                                        }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "")
                                    }
                                }
                            },
                            value = appUiState.searchState.searchText,
                            placeholder = {
                                Text(text = stringResource(resource = Res.string.search))
                            },
                            onValueChange = appUiState.searchState.onSearchTextChanged,
                        )
                    }else {
                        IconButton(
                            modifier = Modifier.testTag("expand_search_icon_button"),
                            onClick = {
                                searchActive = true
                            }
                        ) {
                            Icon(Icons.Default.Search, contentDescription =
                                stringResource(Res.string.search)
                            )
                        }
                    }
                }

                if(appUiState.actionBarButtonState.visible) {
                    Button(
                        onClick = appUiState.actionBarButtonState.onClick,
                        enabled = appUiState.actionBarButtonState.enabled ?: !appUiState.isLoading,
                        modifier = Modifier.testTag("action_bar_button"),
                    ) {
                        Text(
                            text = appUiState.actionBarButtonState.text?.let {
                                uiTextStringResource(it)
                            } ?: ""
                        )
                    }
                }

                iconActions.forEach { action ->
                    IconButton(
                        onClick = action.onClick,
                        modifier = Modifier.testTag("action_${action.id}"),
                    ) {
                        Icon(
                            imageVector = action.icon.toImageVector(),
                            contentDescription = uiTextStringResource(action.contentDescription),
                        )
                    }
                }

                if (appUiState.settingsIconVisible == true) {
                    IconButton(
                        onClick = appUiState.onClickSettings ?: {},
                        modifier = Modifier.testTag("Settings")
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(Res.string.settings)
                        )
                    }
                }
                if(showUserAccountIcon) {
                    activeAccount?.also {
                        IconButton(
                            onClick = onProfileClick,
                            modifier = Modifier.testTag("user_account_icon"),
                        ) {
                            OpenEelPersonAvatar(name = it.person.fullName())
                        }
                    }
                }

                if (overflowActions.isNotEmpty()) {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("more_options"),
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringResource(Res.string.more_options)
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            overflowActions.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(uiTextStringResource(action.text)) },
                                    onClick = {
                                        action.onClick()
                                        showOverflowMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            colors = if(appUiState.appBarColors == AppBarColors.STANDARD) {
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            }else {
                val contentColor = MaterialTheme.colorScheme.appBarSelectionModeContentColor
                TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.appBarSelectionModeBackgroundColor,
                    titleContentColor = contentColor,
                    navigationIconContentColor = contentColor,
                    actionIconContentColor = contentColor,
                )
            },
        )

        if(appUiState.loadingState.loadingState == LoadingUiState.State.INDETERMINATE) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
                    .height(2.dp)
                    .testTag("appbar_progress_bar")
            )
        }
    }


}