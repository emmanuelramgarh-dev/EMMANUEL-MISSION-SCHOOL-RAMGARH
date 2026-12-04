package com.example

import com.example.portal.PortalConfig
import com.example.portal.PortalFileUploadRequest
import com.example.portal.PortalStorageManager
import com.example.portal.PortalViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ExampleUnitTest {

    @Test
    fun fileUploadRequest_classifiesMediaAndDocumentMimeTypes() {
        val imageOnly = PortalFileUploadRequest(arrayOf("image/jpeg", "image/png"), allowMultiple = false)
        assertTrue(imageOnly.isMediaOnly())
        assertTrue(imageOnly.isImageOnly())
        assertFalse(imageOnly.isVideoOnly())

        val mixedDocs = PortalFileUploadRequest(arrayOf("application/pdf", "image/*"), allowMultiple = true)
        assertFalse(mixedDocs.isMediaOnly())
        assertEquals(2, mixedDocs.documentMimeTypes().size)
    }

    @Test
    fun portalViewModel_transitionsThroughLoadErrorAndRetry() {
        val vm = PortalViewModel()
        assertTrue(vm.uiState.value.isInitialLoad)

        vm.onProgressChanged(90)
        assertFalse(vm.uiState.value.isInitialLoad)

        vm.onMainFrameError(-2, "ERR_INTERNET_DISCONNECTED", PortalConfig.PORTAL_URL)
        assertNotNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)

        vm.onRetryTriggered()
        assertNull(vm.uiState.value.error)
        assertTrue(vm.uiState.value.isLoading)

        vm.onPageFinished(PortalConfig.PORTAL_URL, canGoBack = true)
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.canGoBack)
    }

    @Test
    fun portalStorageManager_sanitizesAndDeduplicatesFileNames() {
        val tempDir = Files.createTempDirectory("portal_test").toFile()
        try {
            assertEquals("notice.pdf", PortalStorageManager.sanitizeFileName("../folder/notice.pdf"))
            File(tempDir, "circular.pdf").writeText("first")
            assertEquals("circular (1).pdf", PortalStorageManager.uniqueFileName(tempDir, "circular.pdf"))
            assertEquals("circular (1).pdf", PortalStorageManager.uniqueFileNameFromSet(setOf("Circular.pdf"), "circular.pdf"))
            assertEquals("2.0 MB", PortalStorageManager.formatFileSize(2L * 1024L * 1024L))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun portalConfig_keepsPortalHostInAppAndRoutesExternalOut() {
        assertTrue(PortalConfig.isPortalParts("https", PortalConfig.PORTAL_HOST))
        assertFalse(PortalConfig.isPortalParts("https", "accounts.google.com"))
        assertFalse(PortalConfig.isPortalParts("https", "www.google.com"))
        assertFalse(PortalConfig.isPortalParts("mailto", "emmanuel.ramgarh@gmail.com"))
    }

    @Test
    fun holidaysCatalog_containsAllSession2026_27EntriesAndFiltersCleanly() {
        assertEquals(50, com.example.portal.HolidaysCatalog.events.size)
        val diwaliResults = com.example.portal.HolidaysCatalog.filterEvents(
            query = "Diwali",
            filter = com.example.portal.HolidayFilter.HOLIDAYS
        )
        assertEquals(1, diwaliResults.size)
        assertEquals("04/11/26", diwaliResults.first().dateText)

        val ptmResults = com.example.portal.HolidaysCatalog.filterEvents(
            query = "PTM",
            filter = com.example.portal.HolidayFilter.EXAMS_PTM
        )
        assertEquals(5, ptmResults.size)
    }

    @Test
    fun schoolConnectModels_validateTextAndEnumFallbacks() {
        assertEquals("Aarav Verma", com.example.connect.SchoolValidation.cleanText("  Aarav   Verma  "))
        assertTrue(com.example.connect.SchoolValidation.isValidContact(""))
        assertTrue(com.example.connect.SchoolValidation.isValidContact("9876543210"))
        assertFalse(com.example.connect.SchoolValidation.isValidContact("ab"))

        assertEquals(com.example.connect.PortalRole.TEACHER, com.example.connect.PortalRole.fromWire("TEACHER"))
        assertEquals(com.example.connect.PortalRole.TEACHER, com.example.connect.PortalRole.fromWire("UNKNOWN_ROLE"))
        assertEquals(
            com.example.connect.ComplaintDirection.TEACHER_TO_PRINCIPAL,
            com.example.connect.ComplaintDirection.fromWire("TEACHER_TO_PRINCIPAL")
        )
        assertEquals(
            com.example.connect.PortalRole.PRINCIPAL,
            com.example.connect.ComplaintDirection.TEACHER_TO_PRINCIPAL.receiverRole
        )
        assertEquals(com.example.connect.ComplaintStatus.OPEN, com.example.connect.ComplaintStatus.fromWire("BAD_STATUS"))
    }

    @Test
    fun portalViewModel_switchesPrimaryTabsAndRoutesNotificationRole() {
        val vm = PortalViewModel()
        assertEquals(com.example.portal.PortalTab.PORTAL, vm.uiState.value.selectedTab)

        vm.selectTab(com.example.portal.PortalTab.HOLIDAYS)
        assertEquals(com.example.portal.PortalTab.HOLIDAYS, vm.uiState.value.selectedTab)

        vm.openConnectSheet(com.example.connect.PortalRole.PARENT)
        assertEquals(com.example.portal.PortalTab.CONNECT, vm.uiState.value.selectedTab)
        assertEquals(com.example.connect.PortalRole.PARENT, vm.uiState.value.pendingConnectRole)

        vm.clearPendingConnectRole()
        assertNull(vm.uiState.value.pendingConnectRole)

        vm.selectTab(com.example.portal.PortalTab.PORTAL)
        assertEquals(com.example.portal.PortalTab.PORTAL, vm.uiState.value.selectedTab)
    }
}
