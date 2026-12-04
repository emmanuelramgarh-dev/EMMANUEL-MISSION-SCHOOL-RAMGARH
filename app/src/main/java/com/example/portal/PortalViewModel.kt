package com.example.portal

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.connect.PortalRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class PortalTab {
    PORTAL,
    CONNECT,
    HOLIDAYS,
    FILES
}

data class PortalError(
    val errorCode: Int,
    val description: String,
    val failingUrl: String
)

data class PortalUiState(
    val selectedTab: PortalTab = PortalTab.PORTAL,
    val isInitialLoad: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoading: Boolean = true,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val currentUrl: String = PortalConfig.PORTAL_URL,
    val error: PortalError? = null,
    val savedFiles: List<SavedPortalFile> = emptyList(),
    val isSavedFilesSheetOpen: Boolean = false,
    val isHolidaysSheetOpen: Boolean = false,
    val isConnectSheetOpen: Boolean = false,
    val pendingConnectRole: PortalRole? = null,
    val holidaySearchQuery: String = "",
    val selectedHolidayFilter: HolidayFilter = HolidayFilter.ALL
)

sealed interface PortalEvent {
    data class ShowMessage(
        val message: String,
        val actionLabel: String? = null,
        val fileUriToOpen: String? = null,
        val fileMimeTypeToOpen: String? = null
    ) : PortalEvent
}

class PortalViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PortalUiState())
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PortalEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<PortalEvent> = _events.asSharedFlow()

    fun onPageStarted(url: String?, canGoBack: Boolean) {
        _uiState.update { state ->
            state.copy(
                isLoading = true,
                progress = if (state.progress in 1..15) state.progress else 10,
                canGoBack = canGoBack,
                currentUrl = url ?: state.currentUrl,
                error = null
            )
        }
    }

    fun onProgressChanged(newProgress: Int) {
        val clamped = newProgress.coerceIn(0, 100)
        _uiState.update { state ->
            val finishedInitial = state.isInitialLoad && clamped >= 85 && state.error == null
            state.copy(
                progress = clamped,
                isInitialLoad = if (finishedInitial) false else state.isInitialLoad,
                isLoading = clamped < 100,
                isRefreshing = if (clamped >= 100) false else state.isRefreshing
            )
        }
    }

    fun onPageFinished(url: String?, canGoBack: Boolean) {
        _uiState.update { state ->
            state.copy(
                isInitialLoad = false,
                isRefreshing = false,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                currentUrl = url ?: state.currentUrl
            )
        }
    }

    fun onMainFrameError(errorCode: Int, description: String, failingUrl: String) {
        _uiState.update { state ->
            state.copy(
                isInitialLoad = false,
                isRefreshing = false,
                isLoading = false,
                progress = 0,
                error = PortalError(
                    errorCode = errorCode,
                    description = description,
                    failingUrl = failingUrl
                )
            )
        }
    }

    fun onRefreshTriggered() {
        _uiState.update { state ->
            state.copy(
                isRefreshing = true,
                isLoading = true,
                error = null
            )
        }
    }

    fun onRetryTriggered() {
        _uiState.update { state ->
            state.copy(
                isLoading = true,
                progress = 10,
                error = null
            )
        }
    }

    fun refreshSavedFiles(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val files = withContext(Dispatchers.IO) {
                PortalStorageManager.listSavedFiles(appContext)
            }
            _uiState.update { state -> state.copy(savedFiles = files) }
        }
    }

    fun importCompletedDownload(
        context: Context,
        stagedFile: File,
        mimeType: String,
        savedMessage: (String) -> String,
        openLabel: String,
        failedMessage: String
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val savedFile = withContext(Dispatchers.IO) {
                PortalStorageManager.importStagedFileToDeviceDownloads(
                    context = appContext,
                    stagedFile = stagedFile,
                    mimeType = mimeType
                )
            }
            val files = withContext(Dispatchers.IO) {
                PortalStorageManager.listSavedFiles(appContext)
            }
            _uiState.update { state -> state.copy(savedFiles = files) }
            if (savedFile != null) {
                emitMessage(
                    message = savedMessage(savedFile.name),
                    actionLabel = openLabel,
                    fileUriToOpen = savedFile.uriString,
                    fileMimeTypeToOpen = savedFile.mimeType
                )
            } else {
                emitMessage(failedMessage)
            }
        }
    }

    fun exportSavedFile(
        context: Context,
        file: SavedPortalFile,
        destinationUri: Uri,
        successMessage: String,
        failedMessage: String
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                PortalStorageManager.copySavedFileToUri(appContext, file.uriString, destinationUri)
            }
            emitMessage(if (copied) successMessage else failedMessage)
        }
    }

    fun selectTab(tab: PortalTab, context: Context? = null) {
        if (tab == PortalTab.FILES && context != null) {
            refreshSavedFiles(context)
        }
        _uiState.update { state -> state.copy(selectedTab = tab) }
    }

    fun openSavedFilesSheet(context: Context) {
        refreshSavedFiles(context)
        _uiState.update { state -> state.copy(selectedTab = PortalTab.FILES) }
    }

    fun closeSavedFilesSheet() {
        _uiState.update { state -> state.copy(selectedTab = PortalTab.PORTAL, isSavedFilesSheetOpen = false) }
    }

    fun openHolidaysSheet() {
        _uiState.update { state -> state.copy(selectedTab = PortalTab.HOLIDAYS) }
    }

    fun closeHolidaysSheet() {
        _uiState.update { state -> state.copy(selectedTab = PortalTab.PORTAL, isHolidaysSheetOpen = false) }
    }

    fun openConnectSheet(targetRole: PortalRole? = null) {
        _uiState.update { state ->
            state.copy(
                selectedTab = PortalTab.CONNECT,
                pendingConnectRole = targetRole ?: state.pendingConnectRole
            )
        }
    }

    fun clearPendingConnectRole() {
        _uiState.update { state -> state.copy(pendingConnectRole = null) }
    }

    fun closeConnectSheet() {
        _uiState.update { state -> state.copy(selectedTab = PortalTab.PORTAL, isConnectSheetOpen = false) }
    }

    fun onHolidaySearchQueryChanged(query: String) {
        _uiState.update { state -> state.copy(holidaySearchQuery = query) }
    }

    fun onHolidayFilterSelected(filter: HolidayFilter) {
        _uiState.update { state -> state.copy(selectedHolidayFilter = filter) }
    }

    fun deleteSavedFile(context: Context, file: SavedPortalFile, deletedMessage: String) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                PortalStorageManager.deleteSavedFile(appContext, file)
            }
            if (deleted) {
                val updated = withContext(Dispatchers.IO) {
                    PortalStorageManager.listSavedFiles(appContext)
                }
                _uiState.update { state -> state.copy(savedFiles = updated) }
                emitMessage(deletedMessage)
            }
        }
    }

    fun emitMessage(
        message: String,
        actionLabel: String? = null,
        fileUriToOpen: String? = null,
        fileMimeTypeToOpen: String? = null
    ) {
        _events.tryEmit(
            PortalEvent.ShowMessage(
                message = message,
                actionLabel = actionLabel,
                fileUriToOpen = fileUriToOpen,
                fileMimeTypeToOpen = fileMimeTypeToOpen
            )
        )
    }
}
