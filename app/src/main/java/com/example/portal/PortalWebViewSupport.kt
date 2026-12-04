package com.example.portal

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.Message
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import com.example.R
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

data class PortalFileUploadRequest(
    val acceptTypes: Array<String>,
    val allowMultiple: Boolean
) {
    fun isMediaOnly(): Boolean {
        val cleaned = acceptTypes
            .flatMap { it.split(",") }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return false
        return cleaned.all { type ->
            type.startsWith("image/") || type.startsWith("video/")
        }
    }

    fun isImageOnly(): Boolean {
        val cleaned = acceptTypes
            .flatMap { it.split(",") }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        return cleaned.isNotEmpty() && cleaned.all { it.startsWith("image/") }
    }

    fun isVideoOnly(): Boolean {
        val cleaned = acceptTypes
            .flatMap { it.split(",") }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        return cleaned.isNotEmpty() && cleaned.all { it.startsWith("video/") }
    }

    fun documentMimeTypes(): Array<String> {
        val cleaned = acceptTypes
            .flatMap { it.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("/") }
        return if (cleaned.isEmpty()) arrayOf("*/*") else cleaned.toTypedArray()
    }
}

class PortalWebViewClient(
    private val context: Context,
    private val viewModel: PortalViewModel,
    private val onExternalLinkFailed: () -> Unit
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return false
        if (PortalConfig.isPortalUrl(uri)) {
            return false
        }
        val opened = openExternalUri(context, uri)
        if (!opened) {
            onExternalLinkFailed()
        }
        return true
    }

    override fun onPageStarted(
        view: WebView?,
        url: String?,
        favicon: Bitmap?
    ) {
        super.onPageStarted(view, url, favicon)
        viewModel.onPageStarted(url, view?.canGoBack() == true)
    }

    override fun onPageCommitVisible(view: WebView?, url: String?) {
        super.onPageCommitVisible(view, url)
        if (view != null && url != null && PortalConfig.isPortalUrl(url.toUri())) {
            injectSignInBannerHider(view)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        CookieManager.getInstance().flush()
        if (view != null && url != null && PortalConfig.isPortalUrl(url.toUri())) {
            injectSignInBannerHider(view)
        }
        viewModel.onPageFinished(url, view?.canGoBack() == true)
    }

    private fun injectSignInBannerHider(webView: WebView) {
        val script = """
            (function() {
                if (window.__emsHideGoogleSignInInstalled) {
                    if (window.__emsHideGoogleSignInNow) window.__emsHideGoogleSignInNow();
                    return;
                }
                window.__emsHideGoogleSignInInstalled = true;

                function isProtectedContainer(el) {
                    if (!el || !el.tagName) return true;
                    var tag = el.tagName.toUpperCase();
                    if (tag === 'HTML' || tag === 'BODY' || tag === 'MAIN' || tag === 'HEADER' || tag === 'NAV' || tag === 'FORM') return true;
                    if (el.id === 'root' || el.id === 'app' || el.id === '__next') return true;
                    if (el.querySelector && el.querySelector('input, form, textarea, select')) return true;
                    var controls = el.querySelectorAll ? el.querySelectorAll('button, [role="button"], a') : [];
                    if (controls.length > 1) return true;
                    return false;
                }

                function hideSignInPrompts() {
                    var root = document.body || document.documentElement;
                    if (!root) return;

                    var buttons = root.querySelectorAll('button, [role="button"], a');
                    for (var i = 0; i < buttons.length; i++) {
                        var btn = buttons[i];
                        var btnText = (btn.innerText || btn.textContent || '').toLowerCase().trim();
                        if ((btnText === 'sign in with google' || btnText === 'continue with google' ||
                             (btnText.indexOf('sign in with google') !== -1 && btnText.length < 48) ||
                             (btnText.indexOf('continue with google') !== -1 && btnText.length < 48)) &&
                            !isProtectedContainer(btn)) {
                            btn.style.setProperty('display', 'none', 'important');
                        }
                    }

                    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null);
                    var textParents = [];
                    var node;
                    while ((node = walker.nextNode())) {
                        var text = (node.nodeValue || '').toLowerCase().trim();
                        if (text.indexOf('school data across all devices') !== -1 ||
                            text.indexOf('sign in with google to access') !== -1) {
                            if (node.parentElement) textParents.push(node.parentElement);
                        }
                    }

                    textParents.forEach(function(startEl) {
                        var target = startEl;
                        var current = startEl;
                        for (var j = 0; j < 3 && current && current.parentElement; j++) {
                            var parent = current.parentElement;
                            if (isProtectedContainer(parent)) break;
                            var parentText = (parent.innerText || '').trim();
                            if (parentText.length > 220) break;
                            var lower = parentText.toLowerCase();
                            if (lower.indexOf('school data across all devices') !== -1 ||
                                lower.indexOf('sign in with google to access') !== -1) {
                                target = parent;
                            }
                            current = parent;
                        }
                        if (target && !isProtectedContainer(target)) {
                            target.style.setProperty('display', 'none', 'important');
                        }
                    });
                }

                window.__emsHideGoogleSignInNow = hideSignInPrompts;
                hideSignInPrompts();

                if (typeof MutationObserver !== 'undefined') {
                    var observer = new MutationObserver(function() {
                        hideSignInPrompts();
                    });
                    observer.observe(document.documentElement, { childList: true, subtree: true });
                }

                var origPushState = history.pushState;
                history.pushState = function() {
                    var ret = origPushState.apply(this, arguments);
                    setTimeout(hideSignInPrompts, 60);
                    return ret;
                };
                window.addEventListener('popstate', function() {
                    setTimeout(hideSignInPrompts, 60);
                });
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true && error != null) {
            val code = error.errorCode
            val desc = error.description?.toString().orEmpty().ifBlank { "Network error" }
            if (code != ERROR_UNSUPPORTED_SCHEME && !desc.contains("ERR_ABORTED", ignoreCase = true)) {
                viewModel.onMainFrameError(
                    errorCode = code,
                    description = desc,
                    failingUrl = request.url?.toString() ?: PortalConfig.PORTAL_URL
                )
            }
        }
    }
}

class PortalWebChromeClient(
    private val context: Context,
    private val viewModel: PortalViewModel,
    private val onLoadUrlInMainView: (String) -> Unit,
    private val onLaunchFileChooser: (ValueCallback<Array<Uri>>, PortalFileUploadRequest) -> Unit,
    private val onExternalLinkFailed: () -> Unit
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        viewModel.onProgressChanged(newProgress)
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        if (filePathCallback == null) return false
        val acceptTypes = fileChooserParams?.acceptTypes ?: emptyArray()
        val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
        onLaunchFileChooser(
            filePathCallback,
            PortalFileUploadRequest(acceptTypes = acceptTypes, allowMultiple = allowMultiple)
        )
        return true
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        val hitTestUrl = view?.hitTestResult?.extra
        if (!hitTestUrl.isNullOrBlank()) {
            val uri = hitTestUrl.toUri()
            if (PortalConfig.isPortalUrl(uri)) {
                onLoadUrlInMainView(hitTestUrl)
            } else if (!openExternalUri(context, uri)) {
                onExternalLinkFailed()
            }
            return false
        }

        val tempWebView = WebView(context).apply {
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    innerView: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return true
                    if (PortalConfig.isPortalUrl(uri)) {
                        onLoadUrlInMainView(uri.toString())
                    } else if (!openExternalUri(context, uri)) {
                        onExternalLinkFailed()
                    }
                    innerView?.destroy()
                    return true
                }
            }
        }
        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
        transport.webView = tempWebView
        resultMsg.sendToTarget()
        return true
    }
}

class PortalBlobBridge(
    private val context: Context,
    private val viewModel: PortalViewModel
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @JavascriptInterface
    fun onBlobData(dataUrl: String, fileName: String) {
        val appContext = context.applicationContext
        ioExecutor.execute {
            val savedFile = PortalStorageManager.saveDataUriToDeviceDownloads(
                context = appContext,
                dataUri = dataUrl,
                suggestedFileName = fileName
            )
            if (savedFile != null) {
                viewModel.refreshSavedFiles(appContext)
                viewModel.emitMessage(
                    message = appContext.getString(R.string.download_saved_message, savedFile.name),
                    actionLabel = appContext.getString(R.string.action_open),
                    fileUriToOpen = savedFile.uriString,
                    fileMimeTypeToOpen = savedFile.mimeType
                )
            } else {
                viewModel.emitMessage(appContext.getString(R.string.download_failed_message))
            }
        }
    }
}

data class PendingPortalDownload(
    val stagedFile: File,
    val mimeType: String
)

fun enqueuePortalDownload(
    context: Context,
    webView: WebView,
    url: String,
    userAgent: String,
    contentDisposition: String,
    mimeType: String,
    viewModel: PortalViewModel,
    onDownloadQueued: (downloadId: Long, pendingDownload: PendingPortalDownload) -> Unit
) {
    val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        .ifBlank { "portal_document.pdf" }

    if (url.startsWith("data:", ignoreCase = true)) {
        val saved = PortalStorageManager.saveDataUriToDeviceDownloads(context, url, guessedName)
        if (saved != null) {
            viewModel.refreshSavedFiles(context)
            viewModel.emitMessage(
                message = context.getString(R.string.download_saved_message, saved.name),
                actionLabel = context.getString(R.string.action_open),
                fileUriToOpen = saved.uriString,
                fileMimeTypeToOpen = saved.mimeType
            )
        } else {
            viewModel.emitMessage(context.getString(R.string.download_failed_message))
        }
        return
    }

    if (url.startsWith("blob:", ignoreCase = true)) {
        val quotedUrl = JSONObject.quote(url)
        val quotedName = JSONObject.quote(guessedName)
        val script = """
            (function() {
                fetch($quotedUrl)
                    .then(function(res) { return res.blob(); })
                    .then(function(blob) {
                        var reader = new FileReader();
                        reader.onloadend = function() {
                            if (window.PortalBlobBridge && reader.result) {
                                window.PortalBlobBridge.onBlobData(reader.result, $quotedName);
                            }
                        };
                        reader.readAsDataURL(blob);
                    })
                    .catch(function() {});
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
        viewModel.emitMessage(context.getString(R.string.download_started_message, guessedName))
        return
    }

    val uri = runCatching { url.toUri() }.getOrNull()
    val scheme = uri?.scheme?.lowercase()
    if (uri == null || (scheme != "http" && scheme != "https")) {
        if (uri == null || !openExternalUri(context, uri)) {
            viewModel.emitMessage(context.getString(R.string.download_failed_message))
        }
        return
    }

    try {
        val stagingDir = PortalStorageManager.getStagingDownloadsDir(context)
        val uniqueName = PortalStorageManager.uniqueFileName(stagingDir, guessedName)
        val stagedFile = File(stagingDir, uniqueName)

        val request = DownloadManager.Request(uri).apply {
            setMimeType(mimeType)
            val cookies = CookieManager.getInstance().getCookie(url)
            if (!cookies.isNullOrBlank()) {
                addRequestHeader("Cookie", cookies)
            }
            addRequestHeader("User-Agent", userAgent)
            setTitle(uniqueName)
            setDescription(context.getString(R.string.school_name_full))
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                "${PortalStorageManager.STAGING_FOLDER_NAME}/$uniqueName"
            )
        }
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (downloadManager != null) {
            val id = downloadManager.enqueue(request)
            onDownloadQueued(id, PendingPortalDownload(stagedFile, mimeType))
            viewModel.emitMessage(context.getString(R.string.download_started_message, uniqueName))
        } else {
            viewModel.emitMessage(context.getString(R.string.download_failed_message))
        }
    } catch (_: Exception) {
        viewModel.emitMessage(context.getString(R.string.download_failed_message))
    }
}

fun openExternalUri(context: Context, uri: Uri): Boolean {
    return try {
        val scheme = uri.scheme?.lowercase()
        val intent = if (scheme == "intent") {
            Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = null
                selector = null
            }
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun configurePortalWebView(webView: WebView) {
    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(webView, true)
    }

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        loadsImagesAutomatically = true
        loadWithOverviewMode = true
        useWideViewPort = true
        builtInZoomControls = true
        displayZoomControls = false
        setSupportZoom(true)
        allowFileAccess = false
        allowContentAccess = true
        setSupportMultipleWindows(true)
        javaScriptCanOpenWindowsAutomatically = true
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        cacheMode = WebSettings.LOAD_DEFAULT
    }
}
