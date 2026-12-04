package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.graphics.toArgb
import com.example.connect.SchoolNotificationHelper
import com.example.portal.PortalScreen
import com.example.portal.PortalViewModel
import com.example.ui.theme.AcademicNavyDeep
import com.example.ui.theme.EmmanuelPortalTheme

class MainActivity : ComponentActivity() {

    private val portalViewModel: PortalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SchoolNotificationHelper.ensureNotificationChannel(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AcademicNavyDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            EmmanuelPortalTheme {
                PortalScreen(viewModel = portalViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(SchoolNotificationHelper.EXTRA_OPEN_CONNECT, false) == true) {
            val rawRole = intent.getStringExtra(SchoolNotificationHelper.EXTRA_TARGET_ROLE)
            val targetRole = rawRole?.let { com.example.connect.PortalRole.fromWire(it) }
            portalViewModel.openConnectSheet(targetRole)
        }
    }
}
