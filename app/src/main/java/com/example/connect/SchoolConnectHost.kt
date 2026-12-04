package com.example.connect

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

@Composable
fun rememberSchoolConnectViewModel(): SchoolConnectViewModel =
    viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                SchoolConnectViewModel(SchoolConnectRepository(app))
            }
        }
    )

@Composable
fun SchoolConnectTabContent(
    targetRole: PortalRole?,
    connectViewModel: SchoolConnectViewModel,
    onTargetRoleApplied: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(targetRole) {
        if (targetRole != null) {
            connectViewModel.selectRole(targetRole)
            onTargetRoleApplied()
        }
    }

    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(SchoolNotificationHelper.hasNotificationPermission(context))
    }
    var hasPromptedPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || SchoolNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            SchoolNotificationHelper.ensureNotificationChannel(context)
            onShowMessage("Device notifications enabled for School Connect.")
        } else {
            onShowMessage("Notification permission denied. Alerts still appear in School Connect.")
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPromptedPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SchoolNotificationHelper.hasNotificationPermission(context)
        ) {
            hasPromptedPermission = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    SchoolConnectSheetContent(
        viewModel = connectViewModel,
        hasNotificationPermission = hasNotificationPermission,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                hasNotificationPermission = true
            }
        },
        onNotifyFeedback = onShowMessage,
        onClose = {},
        modifier = modifier,
        showCloseButton = false
    )
}
