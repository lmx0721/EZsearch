package com.ezsearch.browser.ui.browser

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.ezsearch.browser.R
import com.ezsearch.browser.ui.search.SearchBar
import com.ezsearch.browser.ui.settings.SettingsScreen
import com.ezsearch.browser.ui.tabs.TabSwitcher
import com.ezsearch.browser.ui.theme.ThemeSelectorDialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.SimpleDateFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel? = null
) {
    val vm = viewModel ?: runCatching { hiltViewModel<BrowserViewModel>() }.getOrNull()
    if (vm == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.error_init),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error
            )
        }
        return
    }

    val webViewState by vm.webViewState.collectAsState()
    val addressBarText by vm.addressBarText.collectAsState()
    val suggestions by vm.suggestions.collectAsState()
    val showSuggestions by vm.showSuggestions.collectAsState()
    val showNewTabPage by vm.showNewTabPage.collectAsState()
    val showTabSwitcher by vm.showTabSwitcher.collectAsState()
    val showSettings by vm.showSettings.collectAsState()
    val engines by vm.engines.collectAsState()
    val isIncognitoMode by vm.isIncognitoMode.collectAsState()
    val homePageStyle by vm.homePageStyle.collectAsState()
    val recentHistory by vm.recentHistory.collectAsState()
    val focusEvent by vm.focusAddressBarEvent.collectAsState()
    val pendingDownload by vm.pendingDownload.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val pendingPassword by vm.pendingPassword.collectAsState()
    val savedPasswords by vm.savedPasswords.collectAsState()
    val blockedTrackers by vm.blockedTrackers.collectAsState()
    val sessionBlocked by vm.sessionBlocked.collectAsState()
    val isDesktopMode by vm.isDesktopMode.collectAsState()
    val showSnifferDialog by vm.showSnifferDialog.collectAsState()
    val sniffedResources by vm.sniffedResources.collectAsState()
    val isRecording by vm.isRecording.collectAsState()
    val workflows by vm.workflows.collectAsState()
    val showWorkflowDialog by vm.showWorkflowDialog.collectAsState()
    val textZoom by vm.textZoom.collectAsState()
    val surfaceColor = MaterialTheme.colorScheme.background

    // Local state
    var showThemeDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showQRDialog by remember { mutableStateOf(false) }
    var showWorkflowNameDialog by remember { mutableStateOf(false) }
    var workflowNameInput by remember { mutableStateOf("") }
    var showWorkflowListDialog by remember { mutableStateOf(false) }

    // Watch for workflow dialog from ViewModel
    LaunchedEffect(showWorkflowDialog) {
        if (showWorkflowDialog) {
            showWorkflowNameDialog = true
        }
    }

    // Set WebView dark mode based on background luminance
    val bg = MaterialTheme.colorScheme.background
    val isDarkTheme = remember(bg) { (0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue) < 0.5f }
    LaunchedEffect(isDarkTheme) {
        vm.updateWebViewDarkMode(isDarkTheme)
    }

    BackHandler {
        when {
            showSettings -> vm.toggleSettings()
            showTabSwitcher -> vm.toggleTabSwitcher()
            webViewState.canGoBack -> vm.goBack()
            !showNewTabPage -> vm.goHome()
            else -> { /* let system handle exit */ }
        }
    }

    val progressBarColor = if (!isSystemInDarkTheme()) {
        Color(0xFF1A73E8)
    } else {
        Color(0xFF8AB4F8)
    }

    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, textZoom / 100f)) {
    Box(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
        // Password save dialog
        pendingPassword?.let { pwd ->
            AlertDialog(
                onDismissRequest = { vm.dismissSavePassword() },
                title = {
                    Text(
                        stringResource(R.string.save_password_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                shape = RoundedCornerShape(20.dp),
                text = {
                    Column {
                        Text(
                            stringResource(R.string.save_password_message, pwd.domain),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.username_label) + ": " + pwd.username,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { vm.confirmSavePassword() }) {
                        Text(stringResource(R.string.save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.dismissSavePassword() }) {
                        Text(stringResource(R.string.not_now))
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = showTabSwitcher,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
                TabSwitcher(
                    tabs = vm.tabManager.tabs,
                    currentTabIndex = vm.tabManager.currentTabIndex,
                    onTabSelected = { vm.onTabSelected(it) },
                    onTabClosed = { vm.onTabClosed(it) },
                    onNewTab = {
                        vm.onNewTab()
                        vm.toggleTabSwitcher()
                    },
                    onDismiss = { vm.toggleTabSwitcher() }
                )
            }
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
                SettingsScreen(
                    engines = engines,
                    currentDefaultEngineId = vm.getCurrentDefaultEngineId(),
                    onSelectDefaultEngine = { vm.onSelectDefaultEngine(it) },
                    onClearHistory = { vm.clearHistory() },
                    onClearCookies = { vm.clearCookies() },
                    onClearCache = { vm.clearCache() },
                    onClearAllStorage = { vm.clearAllStorage() },
                    onClearStorageForOrigin = { vm.clearStorageForOrigin(it) },
                    onGetStorageOrigins = { vm.getStorageOrigins(it) },
                    onGetTotalCacheSize = { vm.getTotalCacheSize() },
                    onThemeSelect = { showThemeDialog = true },
                    onBack = { vm.toggleSettings() },
                    currentLanguage = vm.currentLanguage,
                    onLanguageChanged = { vm.onLanguageChanged(it) },
                    currentHomeStyle = homePageStyle,
                    onHomeStyleChanged = { vm.onHomeStyleChanged(it) },
                    quickLinkManager = vm.quickLinkManager,
                    downloads = downloads,
                    onDeleteDownload = { vm.deleteDownloadRecord(it) },
                    onDeleteDownloadFile = { vm.deleteDownloadFile(it) },
                    onRenameDownload = { id, name -> vm.renameDownload(id, name) },
                    onClearAllDownloads = { vm.clearAllDownloads() },
                    onOpenDownload = { vm.openDownload(it) },
                    savedPasswords = savedPasswords,
                    onDeletePassword = { vm.deletePassword(it) },
                    onClearAllPasswords = { vm.clearAllPasswords() },
                    blockedTrackers = blockedTrackers,
                    sessionBlocked = sessionBlocked,
                    textZoom = textZoom,
                    onTextZoomChanged = { vm.setTextZoom(it) },
                    currentAppIcon = vm.themeManager.selectedIcon,
                    onAppIconChanged = { vm.themeManager.updateAppIconManually(it) }
                )
            }
        }

        if (showThemeDialog) {
            ThemeSelectorDialog(
                currentMode = vm.themeManager.themeMode,
                onSelectMode = { mode -> vm.themeManager.updateThemeMode(mode) },
                onDismiss = { showThemeDialog = false }
            )
        }

        // QR Code dialog
        if (showQRDialog) {
            val ctx = LocalContext.current
            var qrUrl by remember { mutableStateOf(webViewState.url.ifBlank { "about:blank" }) }
            val qrBitmap = remember(qrUrl) {
                generateQRCode(qrUrl, 512)
            }
            var qrSavedToast by remember { mutableStateOf(false) }
            LaunchedEffect(qrSavedToast) {
                if (qrSavedToast) {
                    Toast.makeText(ctx, ctx.getString(R.string.qr_saved), Toast.LENGTH_SHORT).show()
                    qrSavedToast = false
                }
            }
            AlertDialog(
                onDismissRequest = { showQRDialog = false },
                title = { Text(stringResource(R.string.qr_share), fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        qrBitmap?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "QR",
                                modifier = Modifier
                                    .size(240.dp)
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            saveQRToGallery(ctx, it)
                                            qrSavedToast = true
                                        }
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.qr_long_press_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = qrUrl,
                            onValueChange = { qrUrl = it },
                            label = { Text(stringResource(R.string.qr_url_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    Row {
                        TextButton(onClick = {
                            qrBitmap?.let { saveQRToGallery(ctx, it); qrSavedToast = true }
                        }) {
                            Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.save))
                        }
                        TextButton(onClick = { showQRDialog = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                }
            )
        }

        // Resource Sniffer dialog
        if (showSnifferDialog) {
            AlertDialog(
                onDismissRequest = { vm.dismissSnifferDialog() },
                title = { Text(stringResource(R.string.resource_sniffer), fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    if (sniffedResources.isEmpty()) {
                        Text(stringResource(R.string.no_resources_found))
                    } else {
                        LazyColumn(modifier = Modifier.height(400.dp)) {
                            itemsIndexed(sniffedResources) { _, res ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        when (res.type) {
                                            "image" -> Icons.Default.Image
                                            "video" -> Icons.Default.Videocam
                                            else -> Icons.Default.Audiotrack
                                        },
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            res.type.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            res.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val name = res.url.substringAfterLast("/").substringBefore("?")
                                            vm.downloadSniffedResource(res.url, name.ifBlank { "download" })
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Download, stringResource(R.string.download), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { vm.dismissSnifferDialog() }) { Text(stringResource(R.string.close)) } }
            )
        }

        // Workflow name dialog
        if (showWorkflowNameDialog) {
            AlertDialog(
                onDismissRequest = { showWorkflowNameDialog = false; vm.dismissWorkflowDialog() },
                title = { Text(stringResource(R.string.save_workflow), fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    OutlinedTextField(
                        value = workflowNameInput,
                        onValueChange = { workflowNameInput = it },
                        label = { Text(stringResource(R.string.workflow_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.saveWorkflow(workflowNameInput)
                        workflowNameInput = ""
                        showWorkflowNameDialog = false
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = {
                    TextButton(onClick = { showWorkflowNameDialog = false; vm.dismissWorkflowDialog() }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        // Workflow list dialog
        if (showWorkflowListDialog) {
            AlertDialog(
                onDismissRequest = { showWorkflowListDialog = false },
                title = { Text(stringResource(R.string.saved_workflows), fontWeight = FontWeight.SemiBold) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    if (workflows.isEmpty()) {
                        Text(stringResource(R.string.no_workflows))
                    } else {
                        LazyColumn(modifier = Modifier.height(400.dp)) {
                            itemsIndexed(workflows) { index, wf ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(wf.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${wf.steps.size} steps · ${SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(wf.createdAt))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                    IconButton(onClick = { vm.replayWorkflow(index); showWorkflowListDialog = false }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.PlayArrow, stringResource(R.string.replay), tint = Color(0xFF34A853), modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { vm.deleteWorkflow(index) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = Color(0xFFEA4335), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showWorkflowListDialog = false }) { Text(stringResource(R.string.close)) } }
            )
        }

        // Download confirmation dialog
        pendingDownload?.let { download ->
            AlertDialog(
                onDismissRequest = { vm.cancelDownload() },
                title = {
                    Text(
                        stringResource(R.string.download_confirm_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                shape = RoundedCornerShape(20.dp),
                text = {
                    Column {
                        Text(
                            stringResource(R.string.download_confirm_message, download.fileName),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            download.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (download.fileSize > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.download_file_size, formatFileSize(download.fileSize)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { vm.confirmDownload() }) {
                        Text(stringResource(R.string.download))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.cancelDownload() }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = !showTabSwitcher && !showSettings,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Scaffold(
                topBar = {
                    Column(
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        SearchBar(
                            text = addressBarText,
                            onTextChanged = { vm.onAddressBarTextChanged(it) },
                            onSubmit = { vm.onAddressBarSubmit(it) },
                            suggestions = suggestions,
                            showSuggestions = showSuggestions,
                            onSuggestionClick = { vm.onSuggestionClick(it) },
                            onDismissSuggestions = { vm.dismissSuggestions() },
                            historyItems = recentHistory,
                            onHistoryClick = { vm.onAddressBarSubmit(it.url) },
                            onHistoryDelete = { vm.deleteHistoryItem(it) },
                            onClearAllHistory = { vm.clearHistory() },
                            externalFocusTrigger = focusEvent,
                            isOnWebPage = !showNewTabPage
                        )

                        if (webViewState.isLoading) {
                            LinearProgressIndicator(
                                progress = webViewState.progress / 100f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = progressBarColor,
                                trackColor = Color.Transparent
                            )
                        }
                    }
                },
                bottomBar = {
                    Column {
                        // Recording indicator
                        if (isRecording) {
                            Surface(
                                color = Color(0xFFEA4335),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.FiberManualRecord,
                                        null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        stringResource(R.string.recording_workflow),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                        BottomAppBar(
                            containerColor = if (isIncognitoMode)
                                Color(0xFF303030)
                            else
                                MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .height(52.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isIncognitoMode) {
                                    Surface(
                                        color = Color(0xFF7C4DFF),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.incognito_label),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { vm.goBack() }, enabled = webViewState.canGoBack, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.ArrowBack, stringResource(R.string.back), tint = if (webViewState.canGoBack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.goForward() }, enabled = webViewState.canGoForward, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.ArrowForward, stringResource(R.string.forward), tint = if (webViewState.canGoForward) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.reload() }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.Refresh, stringResource(R.string.refresh), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.goHome() }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.Home, stringResource(R.string.home), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { vm.toggleTabSwitcher() }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Filled.Tab, stringResource(R.string.tabs), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                                }
                                if (isDesktopMode) {
                                    Text("PC", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1A73E8), fontWeight = FontWeight.Bold)
                                }
                                // Settings icon only on homepage; More menu only on webpages
                                if (showNewTabPage) {
                                    IconButton(onClick = { vm.toggleSettings() }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Filled.Settings, stringResource(R.string.settings), modifier = Modifier.size(18.dp))
                                    }
                                } else {
                                    Box {
                                        IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options), modifier = Modifier.size(18.dp))
                                        }
                                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                            DropdownMenuItem(text = { Text(stringResource(R.string.settings)) }, leadingIcon = { Icon(Icons.Default.Settings, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; vm.toggleSettings() })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.qr_share)) }, leadingIcon = { Icon(Icons.Default.QrCode, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; showQRDialog = true })
                                            DropdownMenuItem(text = { Text(if (isDesktopMode) stringResource(R.string.mobile_mode) else stringResource(R.string.desktop_mode)) }, leadingIcon = { Icon(Icons.Default.Computer, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; vm.toggleDesktopMode() })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.screenshot)) }, leadingIcon = { Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; captureAndSaveScreenshot(vm) })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.resource_sniffer)) }, leadingIcon = { Icon(Icons.Default.FindInPage, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; vm.triggerResourceSniffing() })
                                            DropdownMenuItem(text = { Text(if (isRecording) stringResource(R.string.stop_recording) else stringResource(R.string.start_recording)) }, leadingIcon = { Icon(Icons.Default.FiberManualRecord, null, tint = if (isRecording) Color.Red else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; vm.toggleRecording() })
                                            DropdownMenuItem(text = { Text(stringResource(R.string.saved_workflows)) }, leadingIcon = { Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp)) }, onClick = { showMoreMenu = false; showWorkflowListDialog = true })
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                containerColor = surfaceColor,
                modifier = Modifier.imePadding()
            ) { paddingValues ->
                Box(modifier = Modifier.padding(paddingValues)) {
                    var webView by remember { mutableStateOf<WebView?>(null) }

                    AndroidView(
                        factory = { ctx ->
                            val wv = vm.getOrCreateCurrentTab().apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                            webView = wv
                            wv
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (showNewTabPage) Modifier.alpha(0f) else Modifier
                            ),
                        update = { }
                    )

                    if (showNewTabPage) {
                        NewTabPage(
                            engines = vm.engines,
                            onSearchSubmit = { query -> vm.onAddressBarSubmit(query) },
                            isIncognito = isIncognitoMode,
                            style = homePageStyle,
                            customLinks = vm.customQuickLinks,
                            onSearchBarFocus = { vm.focusAddressBar() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
    } // CompositionLocalProvider close
}

private fun formatFileSize(size: Long): String {
    if (size <= 0) return "Unknown"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = size.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.size - 1) {
        value /= 1024
        unitIndex++
    }
    return "%.1f %s".format(value, units[unitIndex])
}

private fun generateQRCode(text: String, size: Int): Bitmap? {
    return try {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

private fun saveQRToGallery(context: android.content.Context, bitmap: Bitmap) {
    try {
        val fileName = "QR_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EZsearch")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            uri?.let {
                context.contentResolver.openOutputStream(it)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val file = java.io.File(dir, fileName)
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DATA, file.absolutePath)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.qr_save_failed), Toast.LENGTH_SHORT).show()
    }
}

private fun captureAndSaveScreenshot(vm: BrowserViewModel) {
    val wv = vm.tabManager.currentWebView ?: return
    try {
        val bitmap = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        wv.draw(canvas)
        vm.captureScreenshot(bitmap)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
