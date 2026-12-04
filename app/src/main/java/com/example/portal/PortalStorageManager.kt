package com.example.portal

import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.util.Locale

data class SavedPortalFile(
    val id: String,
    val name: String,
    val uriString: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String
)

object PortalStorageManager {

    const val PUBLIC_FOLDER_NAME = "EmmanuelPortal"
    const val STAGING_FOLDER_NAME = "PortalFiles"

    fun getStagingDownloadsDir(context: Context): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.filesDir
        return File(baseDir, STAGING_FOLDER_NAME).apply {
            if (!exists()) {
                mkdirs()
            }
        }
    }

    fun getDisplayFolderPath(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "Downloads/$PUBLIC_FOLDER_NAME"
        } else {
            "App Downloads/$STAGING_FOLDER_NAME"
        }
    }

    fun sanitizeFileName(rawName: String, fallback: String = "portal_document.pdf"): String {
        val base = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "_")
            .trim()
        return if (base.isBlank() || base == "." || base == "..") fallback else base
    }

    fun uniqueFileName(directory: File, rawFileName: String): String {
        val sanitized = sanitizeFileName(rawFileName)
        val dotIndex = sanitized.lastIndexOf('.')
        val stem = if (dotIndex > 0) sanitized.substring(0, dotIndex) else sanitized
        val extension = if (dotIndex > 0) sanitized.substring(dotIndex) else ""

        var candidate = sanitized
        var counter = 1
        while (File(directory, candidate).exists()) {
            candidate = "$stem ($counter)$extension"
            counter++
        }
        return candidate
    }

    fun uniqueFileNameFromSet(existingNames: Set<String>, rawFileName: String): String {
        val sanitized = sanitizeFileName(rawFileName)
        val dotIndex = sanitized.lastIndexOf('.')
        val stem = if (dotIndex > 0) sanitized.substring(0, dotIndex) else sanitized
        val extension = if (dotIndex > 0) sanitized.substring(dotIndex) else ""

        val lowerExisting = existingNames.map { it.lowercase(Locale.US) }.toSet()
        var candidate = sanitized
        var counter = 1
        while (candidate.lowercase(Locale.US) in lowerExisting) {
            candidate = "$stem ($counter)$extension"
            counter++
        }
        return candidate
    }

    fun saveStreamToDeviceDownloads(
        context: Context,
        desiredFileName: String,
        mimeType: String,
        inputStream: InputStream
    ): SavedPortalFile? {
        val resolvedMime = normalizeMimeType(desiredFileName, mimeType)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveStreamToMediaStoreDownloads(context, desiredFileName, resolvedMime, inputStream)
        } else {
            saveStreamToLegacyDir(context, desiredFileName, resolvedMime, inputStream)
        }
    }

    fun importStagedFileToDeviceDownloads(
        context: Context,
        stagedFile: File,
        mimeType: String
    ): SavedPortalFile? {
        if (!stagedFile.exists() || stagedFile.length() <= 0L) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val saved = stagedFile.inputStream().use { input ->
                saveStreamToMediaStoreDownloads(
                    context = context,
                    desiredFileName = stagedFile.name,
                    mimeType = normalizeMimeType(stagedFile.name, mimeType),
                    inputStream = input
                )
            }
            if (saved != null) {
                runCatching { stagedFile.delete() }
            }
            saved
        } else {
            val uri = fileProviderUri(context, stagedFile)
            SavedPortalFile(
                id = stagedFile.absolutePath,
                name = stagedFile.name,
                uriString = uri.toString(),
                sizeBytes = stagedFile.length(),
                lastModifiedMillis = stagedFile.lastModified(),
                mimeType = resolveMimeType(stagedFile.name)
            )
        }
    }

    fun saveDataUriToDeviceDownloads(
        context: Context,
        dataUri: String,
        suggestedFileName: String
    ): SavedPortalFile? {
        if (!dataUri.startsWith("data:", ignoreCase = true)) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex <= 5) return null

        val metadata = dataUri.substring(5, commaIndex)
        val payload = dataUri.substring(commaIndex + 1)
        val isBase64 = metadata.split(';').any { it.equals("base64", ignoreCase = true) }
        val mimeType = metadata.substringBefore(';').ifBlank { "application/octet-stream" }

        val bytes = runCatching {
            if (isBase64) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
            }
        }.getOrNull() ?: return null

        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        val fileNameWithExt = if (suggestedFileName.contains('.')) {
            suggestedFileName
        } else if (!extension.isNullOrBlank()) {
            "$suggestedFileName.$extension"
        } else {
            suggestedFileName
        }

        return bytes.inputStream().use { input ->
            saveStreamToDeviceDownloads(context, fileNameWithExt, mimeType, input)
        }
    }

    fun listSavedFiles(context: Context): List<SavedPortalFile> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            listMediaStoreDownloads(context)
        } else {
            listLegacyDownloads(context)
        }
    }

    fun deleteSavedFile(context: Context, file: SavedPortalFile): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.contentResolver.delete(file.uriString.toUri(), null, null) > 0
            }.getOrDefault(false)
        } else {
            val dir = getStagingDownloadsDir(context)
            runCatching {
                val dirCanonical = dir.canonicalPath + File.separator
                val target = File(file.id)
                target.canonicalPath.startsWith(dirCanonical) && target.exists() && target.delete()
            }.getOrDefault(false)
        }
    }

    fun copySavedFileToUri(
        context: Context,
        sourceUriString: String,
        destinationUri: Uri
    ): Boolean {
        return runCatching {
            context.contentResolver.openInputStream(sourceUriString.toUri())?.use { input ->
                context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                    input.copyTo(output)
                    true
                } ?: false
            } ?: false
        }.getOrDefault(false)
    }

    fun openSavedFile(context: Context, uriString: String, mimeType: String): Boolean {
        return try {
            val uri = uriString.toUri()
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun shareSavedFile(context: Context, file: SavedPortalFile): Boolean {
        return try {
            val uri = file.uriString.toUri()
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = file.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, file.name).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resolveMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "pdf" -> "application/pdf"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "csv" -> "text/csv"
                else -> "*/*"
            }
    }

    private fun normalizeMimeType(fileName: String, rawMimeType: String): String {
        val cleaned = rawMimeType.substringBefore(';').trim()
        return if (cleaned.isBlank() || cleaned == "application/octet-stream") {
            resolveMimeType(fileName).let { if (it == "*/*") "application/octet-stream" else it }
        } else {
            cleaned
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveStreamToMediaStoreDownloads(
        context: Context,
        desiredFileName: String,
        mimeType: String,
        inputStream: InputStream
    ): SavedPortalFile? {
        val resolver = context.contentResolver
        val existingNames = listMediaStoreDownloads(context).map { it.name }.toSet()
        val finalName = uniqueFileNameFromSet(existingNames, desiredFileName)
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER_NAME"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            var bytesWritten = 0L
            resolver.openOutputStream(itemUri)?.use { output ->
                bytesWritten = inputStream.copyTo(output)
            } ?: run {
                resolver.delete(itemUri, null, null)
                return null
            }

            val completedValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, completedValues, null, null)

            SavedPortalFile(
                id = itemUri.toString(),
                name = finalName,
                uriString = itemUri.toString(),
                sizeBytes = bytesWritten,
                lastModifiedMillis = System.currentTimeMillis(),
                mimeType = resolveMimeType(finalName).let { if (it == "*/*") mimeType else it }
            )
        } catch (_: Exception) {
            runCatching { resolver.delete(itemUri, null, null) }
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun listMediaStoreDownloads(context: Context): List<SavedPortalFile> {
        val resolver = context.contentResolver
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.SIZE} > 0"
        val selectionArgs = arrayOf("%${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_FOLDER_NAME%")
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        val results = mutableListOf<SavedPortalFile>()
        runCatching {
            resolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val size = cursor.getLong(sizeCol)
                    val dateSec = cursor.getLong(dateCol)
                    val mime = cursor.getString(mimeCol)?.takeIf { it.isNotBlank() }
                        ?: resolveMimeType(name)
                    val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)

                    results.add(
                        SavedPortalFile(
                            id = uri.toString(),
                            name = name,
                            uriString = uri.toString(),
                            sizeBytes = size,
                            lastModifiedMillis = dateSec * 1000L,
                            mimeType = mime
                        )
                    )
                }
            }
        }
        return results
    }

    private fun saveStreamToLegacyDir(
        context: Context,
        desiredFileName: String,
        mimeType: String,
        inputStream: InputStream
    ): SavedPortalFile? {
        return runCatching {
            val dir = getStagingDownloadsDir(context)
            val finalName = uniqueFileName(dir, desiredFileName)
            val targetFile = File(dir, finalName)
            targetFile.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            val uri = fileProviderUri(context, targetFile)
            SavedPortalFile(
                id = targetFile.absolutePath,
                name = finalName,
                uriString = uri.toString(),
                sizeBytes = targetFile.length(),
                lastModifiedMillis = targetFile.lastModified(),
                mimeType = resolveMimeType(finalName).let { if (it == "*/*") mimeType else it }
            )
        }.getOrNull()
    }

    private fun listLegacyDownloads(context: Context): List<SavedPortalFile> {
        val dir = getStagingDownloadsDir(context)
        val files = dir.listFiles()?.filter { it.isFile && it.length() > 0L } ?: return emptyList()
        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                SavedPortalFile(
                    id = file.absolutePath,
                    name = file.name,
                    uriString = fileProviderUri(context, file).toString(),
                    sizeBytes = file.length(),
                    lastModifiedMillis = file.lastModified(),
                    mimeType = resolveMimeType(file.name)
                )
            }
    }

    private fun fileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
