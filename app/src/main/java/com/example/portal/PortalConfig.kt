package com.example.portal

import android.net.Uri
import java.util.Locale

object PortalConfig {
    const val PORTAL_URL = "https://emmanuel-mission-school-portal-622211775525.asia-southeast1.run.app/"
    const val PORTAL_HOST = "emmanuel-mission-school-portal-622211775525.asia-southeast1.run.app"

    fun isPortalUrl(uri: Uri?): Boolean {
        if (uri == null) return false
        return isPortalParts(uri.scheme, uri.host)
    }

    fun isPortalParts(scheme: String?, host: String?): Boolean {
        val cleanScheme = scheme?.lowercase(Locale.US) ?: return false
        if (cleanScheme != "http" && cleanScheme != "https") return false
        val cleanHost = host?.lowercase(Locale.US) ?: return false
        return cleanHost == PORTAL_HOST || cleanHost.endsWith(".$PORTAL_HOST")
    }
}
