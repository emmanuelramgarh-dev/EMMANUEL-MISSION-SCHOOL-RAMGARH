package com.example.portal

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.R
import com.example.connect.SchoolConnectTabContent
import com.example.connect.rememberSchoolConnectViewModel
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.AcademicNavyDeep
import com.example.ui.theme.ScholarlyGold
import com.example.ui.theme.ScholarlyGoldBright
import com.example.ui.theme.WarmIvory
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalScreen(
    viewModel: PortalViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val connectViewModel = rememberSchoolConnectViewModel()
    val unreadAlertCount by connectViewModel.totalUnreadCount.collectAsStateWithLifecycle()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingExportFile by remember { mutableStateOf<SavedPortalFile?>(null) }
    val pendingDownloads = remember { mutableStateMapOf<Long, PendingPortalDownload>() }

    val resolveFileCallback: (Array<Uri>?) -> Unit = remember {
        { uris ->
            pendingFileCallback?.onReceiveValue(uris)
            pendingFileCallback = null
        }
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        resolveFileCallback(uri?.let { arrayOf(it) })
    }

    val multiplePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        resolveFileCallback(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val singleDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        resolveFileCallback(uri?.let { arrayOf(it) })
    }

    val multipleDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        resolveFileCallback(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val saveCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destinationUri ->
        val fileToExport = pendingExportFile
        pendingExportFile = null
        if (destinationUri != null && fileToExport != null) {
            viewModel.exportSavedFile(
                context = context,
                file = fileToExport,
                destinationUri = destinationUri,
                successMessage = context.getString(R.string.export_saved_message, fileToExport.name),
                failedMessage = context.getString(R.string.export_failed_message)
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshSavedFiles(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PortalEvent.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = if (event.actionLabel != null) {
                            SnackbarDuration.Long
                        } else {
                            SnackbarDuration.Short
                        }
                    )
                    if (result == SnackbarResult.ActionPerformed && event.fileUriToOpen != null) {
                        val opened = PortalStorageManager.openSavedFile(
                            context = context,
                            uriString = event.fileUriToOpen,
                            mimeType = event.fileMimeTypeToOpen.orEmpty()
                        )
                        if (!opened) {
                            viewModel.emitMessage(context.getString(R.string.open_file_error_message))
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val completedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                val pending = pendingDownloads.remove(completedId)
                if (pending != null && pending.stagedFile.exists()) {
                    viewModel.importCompletedDownload(
                        context = context,
                        stagedFile = pending.stagedFile,
                        mimeType = pending.mimeType,
                        savedMessage = { name -> context.getString(R.string.download_saved_message, name) },
                        openLabel = context.getString(R.string.action_open),
                        failedMessage = context.getString(R.string.download_failed_message)
                    )
                } else if (completedId != -1L) {
                    viewModel.refreshSavedFiles(context)
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
        }
    }

    BackHandler(enabled = uiState.selectedTab != PortalTab.PORTAL || uiState.canGoBack) {
        if (uiState.selectedTab != PortalTab.PORTAL) {
            viewModel.selectTab(PortalTab.PORTAL)
        } else {
            webViewRef?.goBack()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail) {
                    PortalBottomNavigationBar(
                        selectedTab = uiState.selectedTab,
                        unreadAlertCount = unreadAlertCount,
                        savedFilesCount = uiState.savedFiles.size,
                        onSelectTab = { tab -> viewModel.selectTab(tab, context) }
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = AcademicNavy,
                        contentColor = WarmIvory,
                        actionColor = ScholarlyGoldBright
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    PortalSideNavigationRail(
                        selectedTab = uiState.selectedTab,
                        unreadAlertCount = unreadAlertCount,
                        savedFilesCount = uiState.savedFiles.size,
                        onSelectTab = { tab -> viewModel.selectTab(tab, context) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("portal_webview_container"),
                factory = { viewContext ->
                    val webView = WebView(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        configurePortalWebView(this)
                        addJavascriptInterface(
                            PortalBlobBridge(viewContext, viewModel),
                            "PortalBlobBridge"
                        )
                        webViewClient = PortalWebViewClient(
                            context = viewContext,
                            viewModel = viewModel,
                            onExternalLinkFailed = {
                                viewModel.emitMessage(
                                    viewContext.getString(R.string.external_link_error_message)
                                )
                            }
                        )
                        webChromeClient = PortalWebChromeClient(
                            context = viewContext,
                            viewModel = viewModel,
                            onLoadUrlInMainView = { targetUrl ->
                                loadUrl(targetUrl)
                            },
                            onLaunchFileChooser = { callback, uploadRequest ->
                                pendingFileCallback?.onReceiveValue(null)
                                pendingFileCallback = callback

                                try {
                                    when {
                                        uploadRequest.isMediaOnly() && uploadRequest.allowMultiple -> {
                                            val mediaType = when {
                                                uploadRequest.isImageOnly() ->
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                uploadRequest.isVideoOnly() ->
                                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                                else ->
                                                    ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                            }
                                            multiplePhotoPicker.launch(PickVisualMediaRequest(mediaType))
                                        }
                                        uploadRequest.isMediaOnly() -> {
                                            val mediaType = when {
                                                uploadRequest.isImageOnly() ->
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                uploadRequest.isVideoOnly() ->
                                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                                else ->
                                                    ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                            }
                                            singlePhotoPicker.launch(PickVisualMediaRequest(mediaType))
                                        }
                                        uploadRequest.allowMultiple -> {
                                            multipleDocumentPicker.launch(uploadRequest.documentMimeTypes())
                                        }
                                        else -> {
                                            singleDocumentPicker.launch(uploadRequest.documentMimeTypes())
                                        }
                                    }
                                } catch (_: Exception) {
                                    pendingFileCallback?.onReceiveValue(null)
                                    pendingFileCallback = null
                                    viewModel.emitMessage(
                                        viewContext.getString(R.string.file_upload_error_message)
                                    )
                                }
                            },
                            onExternalLinkFailed = {
                                viewModel.emitMessage(
                                    viewContext.getString(R.string.external_link_error_message)
                                )
                            }
                        )
                        setDownloadListener { downloadUrl, userAgent, contentDisposition, mimeType, _ ->
                            enqueuePortalDownload(
                                context = viewContext,
                                webView = this,
                                url = downloadUrl,
                                userAgent = userAgent,
                                contentDisposition = contentDisposition,
                                mimeType = mimeType,
                                viewModel = viewModel,
                                onDownloadQueued = { downloadId, pending ->
                                    pendingDownloads[downloadId] = pending
                                }
                            )
                        }
                        loadUrl(PortalConfig.PORTAL_URL)
                    }

                    webViewRef = webView

                    SwipeRefreshLayout(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setColorSchemeColors(
                            AcademicNavy.toArgb(),
                            ScholarlyGold.toArgb()
                        )
                        setProgressBackgroundColorSchemeColor(WarmIvory.toArgb())
                        setOnChildScrollUpCallback { _, _ ->
                            webView.canScrollVertically(-1)
                        }
                        setOnRefreshListener {
                            viewModel.onRefreshTriggered()
                            val current = webView.url
                            if (current.isNullOrBlank()) {
                                webView.loadUrl(PortalConfig.PORTAL_URL)
                            } else {
                                webView.reload()
                            }
                        }
                        addView(webView)
                    }
                },
                update = { swipeRefreshLayout ->
                    val targetVisibility = if (uiState.selectedTab == PortalTab.PORTAL) View.VISIBLE else View.GONE
                    if (swipeRefreshLayout.visibility != targetVisibility) {
                        swipeRefreshLayout.visibility = targetVisibility
                    }
                    if (swipeRefreshLayout.isRefreshing != uiState.isRefreshing) {
                        swipeRefreshLayout.isRefreshing = uiState.isRefreshing
                    }
                }
            )

            // Slim gold progress indicator pinned to the top edge during navigation
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.selectedTab == PortalTab.PORTAL &&
                    uiState.isLoading && !uiState.isInitialLoad && !uiState.isRefreshing && uiState.error == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                LinearProgressIndicator(
                    progress = { (uiState.progress / 100f).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .testTag("portal_progress_bar"),
                    color = ScholarlyGold,
                    trackColor = AcademicNavy.copy(alpha = 0.14f)
                )
            }

            // Offline / connection error recovery card
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.selectedTab == PortalTab.PORTAL && uiState.error != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                OfflineRetryOverlay(
                    errorDescription = uiState.error?.description.orEmpty(),
                    onRetry = {
                        viewModel.onRetryTriggered()
                        val target = webViewRef
                        if (target != null) {
                            val failing = uiState.error?.failingUrl
                            if (!failing.isNullOrBlank() && target.url.isNullOrBlank()) {
                                target.loadUrl(failing)
                            } else if (target.url.isNullOrBlank()) {
                                target.loadUrl(PortalConfig.PORTAL_URL)
                            } else {
                                target.reload()
                            }
                        }
                    }
                )
            }

            // Initial branded launch overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.selectedTab == PortalTab.PORTAL && uiState.isInitialLoad && uiState.error == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                InitialPortalLoadingOverlay(progress = uiState.progress)
            }

            if (uiState.selectedTab == PortalTab.CONNECT) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SchoolConnectTabContent(
                        targetRole = uiState.pendingConnectRole,
                        connectViewModel = connectViewModel,
                        onTargetRoleApplied = { viewModel.clearPendingConnectRole() },
                        onShowMessage = { msg -> viewModel.emitMessage(msg) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (uiState.selectedTab == PortalTab.HOLIDAYS) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HolidaysSheetContent(
                        searchQuery = uiState.holidaySearchQuery,
                        selectedFilter = uiState.selectedHolidayFilter,
                        onSearchQueryChange = { viewModel.onHolidaySearchQueryChanged(it) },
                        onFilterSelected = { viewModel.onHolidayFilterSelected(it) },
                        onClose = { viewModel.selectTab(PortalTab.PORTAL) },
                        modifier = Modifier.fillMaxSize(),
                        showCloseButton = false
                    )
                }
            }

            if (uiState.selectedTab == PortalTab.FILES) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SavedFilesSheetContent(
                        folderHint = PortalStorageManager.getDisplayFolderPath(),
                        files = uiState.savedFiles,
                        onOpenFile = { file ->
                            val opened = PortalStorageManager.openSavedFile(
                                context = context,
                                uriString = file.uriString,
                                mimeType = file.mimeType
                            )
                            if (!opened) {
                                viewModel.emitMessage(context.getString(R.string.open_file_error_message))
                            }
                        },
                        onSaveCopy = { file ->
                            pendingExportFile = file
                            saveCopyLauncher.launch(file.name)
                        },
                        onShareFile = { file ->
                            PortalStorageManager.shareSavedFile(context, file)
                        },
                        onDeleteFile = { file ->
                            viewModel.deleteSavedFile(
                                context = context,
                                file = file,
                                deletedMessage = context.getString(R.string.file_deleted_message, file.name)
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
                }
            }
        }
    }
}

private data class PortalNavDestination(
    val tab: PortalTab,
    val labelResId: Int,
    val icon: ImageVector,
    val testTag: String
)

private val portalNavDestinations = listOf(
    PortalNavDestination(
        tab = PortalTab.PORTAL,
        labelResId = R.string.nav_tab_portal,
        icon = Icons.Rounded.School,
        testTag = "nav_tab_portal"
    ),
    PortalNavDestination(
        tab = PortalTab.CONNECT,
        labelResId = R.string.nav_tab_connect,
        icon = Icons.Rounded.NotificationsActive,
        testTag = "nav_tab_connect"
    ),
    PortalNavDestination(
        tab = PortalTab.HOLIDAYS,
        labelResId = R.string.nav_tab_holidays,
        icon = Icons.Rounded.CalendarMonth,
        testTag = "nav_tab_holidays"
    ),
    PortalNavDestination(
        tab = PortalTab.FILES,
        labelResId = R.string.nav_tab_files,
        icon = Icons.Rounded.FolderOpen,
        testTag = "nav_tab_files"
    )
)

@Composable
private fun PortalBottomNavigationBar(
    selectedTab: PortalTab,
    unreadAlertCount: Int,
    savedFilesCount: Int,
    onSelectTab: (PortalTab) -> Unit
) {
    NavigationBar(
        containerColor = AcademicNavyDeep,
        contentColor = WarmIvory,
        windowInsets = NavigationBarDefaults.windowInsets
    ) {
        portalNavDestinations.forEach { dest ->
            val badgeCount = when (dest.tab) {
                PortalTab.CONNECT -> unreadAlertCount
                PortalTab.FILES -> savedFilesCount
                else -> 0
            }
            val labelText = stringResource(dest.labelResId)
            NavigationBarItem(
                selected = selectedTab == dest.tab,
                onClick = { onSelectTab(dest.tab) },
                modifier = Modifier.testTag(dest.testTag),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ScholarlyGoldBright,
                    selectedTextColor = ScholarlyGoldBright,
                    indicatorColor = ScholarlyGold.copy(alpha = 0.24f),
                    unselectedIconColor = WarmIvory.copy(alpha = 0.72f),
                    unselectedTextColor = WarmIvory.copy(alpha = 0.72f)
                ),
                icon = {
                    PortalNavIconWithBadge(
                        icon = dest.icon,
                        contentDescription = labelText,
                        badgeCount = badgeCount
                    )
                },
                label = {
                    Text(
                        text = labelText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
private fun PortalSideNavigationRail(
    selectedTab: PortalTab,
    unreadAlertCount: Int,
    savedFilesCount: Int,
    onSelectTab: (PortalTab) -> Unit
) {
    NavigationRail(
        containerColor = AcademicNavyDeep,
        contentColor = WarmIvory
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        portalNavDestinations.forEach { dest ->
            val badgeCount = when (dest.tab) {
                PortalTab.CONNECT -> unreadAlertCount
                PortalTab.FILES -> savedFilesCount
                else -> 0
            }
            val labelText = stringResource(dest.labelResId)
            NavigationRailItem(
                selected = selectedTab == dest.tab,
                onClick = { onSelectTab(dest.tab) },
                modifier = Modifier.testTag(dest.testTag),
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ScholarlyGoldBright,
                    selectedTextColor = ScholarlyGoldBright,
                    indicatorColor = ScholarlyGold.copy(alpha = 0.24f),
                    unselectedIconColor = WarmIvory.copy(alpha = 0.72f),
                    unselectedTextColor = WarmIvory.copy(alpha = 0.72f)
                ),
                icon = {
                    PortalNavIconWithBadge(
                        icon = dest.icon,
                        contentDescription = labelText,
                        badgeCount = badgeCount
                    )
                },
                label = {
                    Text(
                        text = labelText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
private fun PortalNavIconWithBadge(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int
) {
    BadgedBox(
        badge = {
            if (badgeCount > 0) {
                Badge(
                    containerColor = ScholarlyGoldBright,
                    contentColor = AcademicNavyDeep
                ) {
                    Text(text = badgeCount.toString())
                }
            }
        }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription
        )
    }
}

@Composable
private fun SavedFilesSheetContent(
    folderHint: String,
    files: List<SavedPortalFile>,
    onOpenFile: (SavedPortalFile) -> Unit,
    onSaveCopy: (SavedPortalFile) -> Unit,
    onShareFile: (SavedPortalFile) -> Unit,
    onDeleteFile: (SavedPortalFile) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 12.dp)
            .testTag("saved_files_sheet")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = CircleShape,
                color = AcademicNavy,
                modifier = Modifier
                    .size(42.dp)
                    .border(1.5.dp, ScholarlyGold, CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = ScholarlyGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.saved_files_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.saved_files_folder_hint, folderHint),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (files.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = AcademicNavy,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.saved_files_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.saved_files_empty_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(files, key = { it.id }) { file ->
                    SavedFileItemCard(
                        file = file,
                        onOpen = { onOpenFile(file) },
                        onSaveCopy = { onSaveCopy(file) },
                        onShare = { onShareFile(file) },
                        onDelete = { onDeleteFile(file) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedFileItemCard(
    file: SavedPortalFile,
    onOpen: () -> Unit,
    onSaveCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val fileIcon = when {
        file.mimeType.contains("pdf") -> Icons.Rounded.PictureAsPdf
        file.mimeType.startsWith("image/") -> Icons.Rounded.Image
        else -> Icons.Rounded.Description
    }
    val formattedDate = remember(file.lastModifiedMillis) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(file.lastModifiedMillis))
    }

    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_file_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AcademicNavy,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = fileIcon,
                        contentDescription = null,
                        tint = ScholarlyGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${PortalStorageManager.formatFileSize(file.sizeBytes)} · $formattedDate",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onSaveCopy) {
                Icon(
                    imageVector = Icons.Rounded.SaveAlt,
                    contentDescription = stringResource(R.string.cd_save_copy_file, file.name),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.cd_share_file, file.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_file, file.name),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun InitialPortalLoadingOverlay(
    progress: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(AcademicNavyDeep, AcademicNavy)
                )
            )
            .testTag("initial_loading_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.school_logo),
                contentDescription = stringResource(R.string.cd_school_emblem),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(124.dp)
                    .clip(RoundedCornerShape(24.dp))
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.school_name_full),
                style = MaterialTheme.typography.headlineSmall,
                color = WarmIvory,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.portal_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = ScholarlyGoldBright,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.08f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = ScholarlyGoldBright,
                trackColor = WarmIvory.copy(alpha = 0.16f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.loading_portal_message),
                style = MaterialTheme.typography.labelMedium,
                color = WarmIvory.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OfflineRetryOverlay(
    errorDescription: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("offline_retry_screen"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 420.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = AcademicNavy,
                    modifier = Modifier
                        .size(72.dp)
                        .border(2.dp, ScholarlyGold, CircleShape)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = stringResource(R.string.cd_offline_icon),
                            tint = ScholarlyGoldBright,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(R.string.offline_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.offline_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (errorDescription.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            shape = MaterialTheme.shapes.small
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.offline_detail_label, errorDescription),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("retry_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademicNavy,
                        contentColor = WarmIvory
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_retry_button),
                        tint = ScholarlyGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
