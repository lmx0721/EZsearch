package com.ezsearch.browser.ui.settings

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezsearch.browser.R
import com.ezsearch.browser.data.model.SearchEngine
import com.ezsearch.browser.data.repository.QuickLinkEntry
import com.ezsearch.browser.data.repository.QuickLinkManager
import com.ezsearch.browser.ui.browser.NewTabPageStyle
import com.ezsearch.browser.ui.locale.LocaleManager
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.local.entity.PasswordEntity
import com.ezsearch.browser.ui.theme.AppIcon

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    engines: List<SearchEngine>,
    currentDefaultEngineId: String,
    onSelectDefaultEngine: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearCookies: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onClearAllStorage: () -> Unit = {},
    onClearStorageForOrigin: (String) -> Unit = {},
    onGetStorageOrigins: ((List<com.ezsearch.browser.engine.WebViewManager.CacheInfo>) -> Unit) -> Unit = {},
    onGetTotalCacheSize: () -> Long = { 0L },
    onThemeSelect: () -> Unit,
    onBack: () -> Unit,
    currentLanguage: String,
    onLanguageChanged: (String) -> Unit,
    currentHomeStyle: NewTabPageStyle,
    onHomeStyleChanged: (NewTabPageStyle) -> Unit,
    quickLinkManager: QuickLinkManager? = null,
    downloads: List<DownloadEntity> = emptyList(),
    onDeleteDownload: (Long) -> Unit = {},
    onDeleteDownloadFile: (Long) -> Unit = {},
    onRenameDownload: (Long, String) -> Unit = { _, _ -> },
    onClearAllDownloads: () -> Unit = {},
    onOpenDownload: (String) -> Unit = {},
    savedPasswords: List<PasswordEntity> = emptyList(),
    onDeletePassword: (Long) -> Unit = {},
    onClearAllPasswords: () -> Unit = {},
    blockedTrackers: Long = 0,
    sessionBlocked: Long = 0,
    textZoom: Int = 100,
    onTextZoomChanged: (Int) -> Unit = {},
    currentAppIcon: AppIcon = AppIcon.THEME,
    onAppIconChanged: (AppIcon) -> Unit = {}
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showHomeStyleDialog by remember { mutableStateOf(false) }
    var showEngineDialog by remember { mutableStateOf(false) }
    var showQuickLinkDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearCookiesDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearAllStorageDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var editingLinkIndex by remember { mutableStateOf(-1) }
    var editTitle by remember { mutableStateOf("") }
    var editUrl by remember { mutableStateOf("") }
    var cacheInfoList by remember { mutableStateOf<List<com.ezsearch.browser.engine.WebViewManager.CacheInfo>>(emptyList()) }
    var totalCacheSize by remember { mutableStateOf(0L) }
    var showCacheDetail by remember { mutableStateOf(false) }
    var downloadsExpanded by remember { mutableStateOf(false) }

    // Download long-press menu & rename dialog
    var showDownloadMenu by remember { mutableStateOf<Long?>(null) }
    var showRenameDialog by remember { mutableStateOf<Long?>(null) }
    var renameText by remember { mutableStateOf("") }
    val customLinks = remember { quickLinkManager?.getAllLinks()?.toMutableList() ?: mutableListOf() }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            // ===== Search Section =====
            item { SectionLabel(stringResource(R.string.search_engine_section)) }

            item {
                val currentEngine = engines.find { it.id == currentDefaultEngineId }
                SettingsRow(
                    icon = Icons.Filled.Search,
                    title = stringResource(R.string.default_search_engine),
                    subtitle = engineDisplayName(currentEngine),
                    onClick = { showEngineDialog = true }
                )
            }

            // ===== Downloads Section =====
            item { SectionLabel(stringResource(R.string.downloads_section)) }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    if (downloads.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.no_downloads),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    } else {
                        Column {
                            downloads.take(if (downloadsExpanded) downloads.size else 5).forEachIndexed { index, download ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (download.status == 1 && download.filePath.isNotBlank()) {
                                                    onOpenDownload(download.filePath)
                                                }
                                            },
                                            onLongClick = { showDownloadMenu = download.id }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            download.fileName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val statusText = when (download.status) {
                                                0 -> stringResource(R.string.download_status_downloading)
                                                1 -> stringResource(R.string.download_status_completed)
                                                else -> stringResource(R.string.download_status_failed)
                                            }
                                            val statusColor = when (download.status) {
                                                0 -> Color(0xFF1A73E8)
                                                1 -> Color(0xFF34A853)
                                                else -> Color(0xFFEA4335)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = statusColor.copy(alpha = 0.1f)
                                            ) {
                                                Text(
                                                    statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statusColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                formatDownloadTime(download.createdAt),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                            )
                                        }
                                    }
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.more_options),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                if (index < downloads.take(if (downloadsExpanded) downloads.size else 5).size - 1) {
                                    Divider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                    )
                                }
                            }

                            if (downloads.size > 5) {
                                TextButton(
                                    onClick = { downloadsExpanded = !downloadsExpanded },
                                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                                ) {
                                    Text(
                                        if (downloadsExpanded) stringResource(R.string.collapse_downloads)
                                        else stringResource(R.string.show_all_downloads, downloads.size)
                                    )
                                }
                            }

                            TextButton(
                                onClick = { onClearAllDownloads() },
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.clear_all_downloads),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // ===== Appearance Section (merged) =====
            item { SectionLabel(stringResource(R.string.appearance_section)) }

            item {
                val homeStyleLabel = stringResource(currentHomeStyle.labelKey)
                SettingsRow(
                    icon = Icons.Filled.Home,
                    title = stringResource(R.string.home_style),
                    subtitle = homeStyleLabel,
                    onClick = { showHomeStyleDialog = true }
                )
            }

            item {
                SettingsRow(
                    icon = Icons.Filled.Palette,
                    title = stringResource(R.string.theme),
                    subtitle = stringResource(R.string.choose_color_theme),
                    onClick = { onThemeSelect() }
                )
            }

            item {
                SettingsRow(
                    icon = Icons.Filled.Diamond,
                    title = stringResource(R.string.app_icon),
                    subtitle = currentAppIcon.label,
                    onClick = { showAppIconDialog = true }
                )
            }

            // ===== Language Section =====
            item { SectionLabel(stringResource(R.string.language_section)) }

            item {
                val langName = when (currentLanguage) {
                    LocaleManager.LANG_EN -> stringResource(R.string.english)
                    else -> stringResource(R.string.chinese)
                }
                SettingsRow(
                    icon = Icons.Filled.Language,
                    title = stringResource(R.string.language),
                    subtitle = langName,
                    onClick = { showLanguageDialog = true }
                )
            }

            // ===== Data Section =====
            item { SectionLabel(stringResource(R.string.data_section)) }

            item {
                SettingsRow(
                    icon = Icons.Filled.Delete,
                    title = stringResource(R.string.clear_history),
                    subtitle = stringResource(R.string.clear_history_desc),
                    onClick = { showClearHistoryDialog = true },
                    isDestructive = true
                )
            }

            item {
                SettingsRow(
                    icon = Icons.Filled.DeleteForever,
                    title = stringResource(R.string.clear_cookies),
                    subtitle = stringResource(R.string.clear_cookies_desc),
                    onClick = { showClearCookiesDialog = true },
                    isDestructive = true
                )
            }

            // Cache management section
            item {
                SettingsRow(
                    icon = Icons.Filled.Storage,
                    title = stringResource(R.string.cache_management),
                    subtitle = stringResource(R.string.cache_management_desc),
                    onClick = {
                        totalCacheSize = onGetTotalCacheSize()
                        onGetStorageOrigins { cacheInfoList = it }
                        showCacheDetail = true
                    }
                )
            }

            // ===== Quick Links Section =====
            if (quickLinkManager != null) {
                item { SectionLabel(stringResource(R.string.quick_links_section)) }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column {
                            customLinks.forEachIndexed { index, link ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            editingLinkIndex = index
                                            editTitle = link.title
                                            editUrl = link.url
                                            showQuickLinkDialog = true
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(link.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(link.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = {
                                            quickLinkManager.removeLink(index)
                                            customLinks.removeAt(index)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Close, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (index < customLinks.size - 1) {
                                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                }
                            }

                            TextButton(
                                onClick = {
                                    editingLinkIndex = -1
                                    editTitle = ""
                                    editUrl = ""
                                    showQuickLinkDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.add_quick_link))
                            }
                        }
                    }
                }
            }


            // ===== Privacy Report Section =====
            item { SectionLabel(stringResource(R.string.privacy_report)) }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatItem(
                                label = stringResource(R.string.blocked_trackers),
                                value = "$blockedTrackers",
                                color = Color(0xFF34A853)
                            )
                            StatItem(
                                label = stringResource(R.string.session_blocked),
                                value = "$sessionBlocked",
                                color = Color(0xFF1A73E8)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.privacy_protected),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF34A853),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.privacy_report_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            // ===== Passwords Section =====
            if (savedPasswords.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.saved_passwords)) }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column {
                            savedPasswords.take(20).forEachIndexed { index, pwd ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(pwd.domain, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(pwd.username, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onDeletePassword(pwd.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (index < savedPasswords.take(20).size - 1) {
                                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                }
                            }
                            TextButton(
                                onClick = { onClearAllPasswords() },
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.clear_all_passwords), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // ===== Text Size =====
            item { SectionLabel(stringResource(R.string.text_size)) }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.text_zoom_level, "$textZoom%"), style = MaterialTheme.typography.bodyLarge)
                        Slider(
                            value = textZoom.toFloat(),
                            onValueChange = { onTextZoomChanged(it.toInt()) },
                            valueRange = 50f..200f,
                            steps = 14,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("50%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            Text("200%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    }
                }
            }

            // ===== Privacy DNS =====
            item { SectionLabel(stringResource(R.string.privacy_dns)) }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.privacy_dns_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
                                    context.startActivity(intent)
                                } catch (e: Exception) { e.printStackTrace() }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.open_network_settings)) }
                    }
                }
            }

            // ===== About =====
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.version),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ===== DIALOGS (outside LazyColumn) =====

    // Download long-press menu dialog
    showDownloadMenu?.let { downloadId ->
        val download = downloads.find { it.id == downloadId }
        if (download != null) {
            AlertDialog(
                onDismissRequest = { showDownloadMenu = null },
                title = { Text(download.fileName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    Column {
                        if (download.status == 1) {
                            Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onOpenDownload(download.filePath) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.OpenInNew, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(stringResource(R.string.open_file), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; renameText = download.fileName; showRenameDialog = download.id }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(stringResource(R.string.rename), style = MaterialTheme.typography.bodyLarge)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onDeleteDownload(download.id) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Clear, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(stringResource(R.string.delete_record), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onDeleteDownloadFile(download.id) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(stringResource(R.string.delete_file), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                                Text(stringResource(R.string.delete_file_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showDownloadMenu = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
    }

    // Rename dialog
    showRenameDialog?.let { downloadId ->
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text(stringResource(R.string.rename_download), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.file_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) { onRenameDownload(downloadId, renameText) }
                    showRenameDialog = null
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Language dialog
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.choose_language), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    listOf(
                        Pair(LocaleManager.LANG_ZH, stringResource(R.string.chinese)),
                        Pair(LocaleManager.LANG_EN, stringResource(R.string.english))
                    ).forEach { (code, name) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (code != currentLanguage) {
                                    onLanguageChanged(code)
                                    (context as? Activity)?.recreate()
                                }
                                showLanguageDialog = false
                            }.padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (code == currentLanguage) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Home style dialog
    if (showHomeStyleDialog) {
        AlertDialog(
            onDismissRequest = { showHomeStyleDialog = false },
            title = { Text(stringResource(R.string.choose_home_style), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    NewTabPageStyle.entries.forEach { style ->
                        val label = stringResource(style.labelKey)
                        val desc = when (style) {
                            NewTabPageStyle.MODERN -> stringResource(R.string.home_style_modern_desc)
                            NewTabPageStyle.CLASSIC -> stringResource(R.string.home_style_classic_desc)
                            NewTabPageStyle.MINIMAL -> stringResource(R.string.home_style_minimal_desc)
                            NewTabPageStyle.BANNER -> stringResource(R.string.home_style_banner_desc)
                            NewTabPageStyle.PLANET -> stringResource(R.string.home_style_planet_desc)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onHomeStyleChanged(style); showHomeStyleDialog = false }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            if (style == currentHomeStyle) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHomeStyleDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Search engine dialog
    if (showEngineDialog) {
        AlertDialog(
            onDismissRequest = { showEngineDialog = false },
            title = { Text(stringResource(R.string.choose_search_engine), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    engines.forEach { engine ->
                        val isSelected = engine.id == currentDefaultEngineId
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectDefaultEngine(engine.id); showEngineDialog = false }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(engineDisplayName(engine), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(engine.searchUrl.take(50), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEngineDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Add/Edit quick link dialog
    if (showQuickLinkDialog && quickLinkManager != null) {
        val isEditing = editingLinkIndex >= 0
        AlertDialog(
            onDismissRequest = { showQuickLinkDialog = false },
            title = { Text(if (isEditing) stringResource(R.string.edit_quick_link) else stringResource(R.string.add_quick_link), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Name") }, placeholder = { Text("e.g. My Site") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editUrl, onValueChange = { editUrl = it }, label = { Text("URL") }, placeholder = { Text("https://...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (editTitle.isNotBlank() && editUrl.isNotBlank()) {
                        if (isEditing) { quickLinkManager.updateLink(editingLinkIndex, editTitle, editUrl); customLinks[editingLinkIndex] = QuickLinkEntry(editTitle, editUrl) }
                        else { quickLinkManager.addLink(editTitle, editUrl); customLinks.add(QuickLinkEntry(editTitle, editUrl)) }
                    }
                    showQuickLinkDialog = false
                }) { Text(if (isEditing) stringResource(R.string.save) else stringResource(R.string.add)) }
            },
            dismissButton = { TextButton(onClick = { showQuickLinkDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Clear history confirmation dialog
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.clear_history_title), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = { Text(stringResource(R.string.clear_history_message)) },
            confirmButton = { TextButton(onClick = { onClearHistory(); showClearHistoryDialog = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { showClearHistoryDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Clear cookies confirmation dialog
    if (showClearCookiesDialog) {
        AlertDialog(
            onDismissRequest = { showClearCookiesDialog = false },
            title = { Text(stringResource(R.string.clear_cookies_title), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = { Text(stringResource(R.string.clear_cookies_message)) },
            confirmButton = { TextButton(onClick = { onClearCookies(); showClearCookiesDialog = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { showClearCookiesDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Clear cache confirmation dialog
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(stringResource(R.string.clear_cache_title), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = { Text(stringResource(R.string.clear_cache_message)) },
            confirmButton = { TextButton(onClick = { onClearCache(); showClearCacheDialog = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { showClearCacheDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Clear all storage confirmation dialog
    if (showClearAllStorageDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllStorageDialog = false },
            title = { Text(stringResource(R.string.clear_all_storage), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = { Text(stringResource(R.string.clear_all_storage_message)) },
            confirmButton = { TextButton(onClick = { onClearAllStorage(); showClearAllStorageDialog = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { showClearAllStorageDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Cache detail dialog
    if (showCacheDetail) {
        AlertDialog(
            onDismissRequest = { showCacheDetail = false },
            title = { Text(stringResource(R.string.cache_management), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                LazyColumn(
                    modifier = Modifier.height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(R.string.total_cache_size, formatCacheSize(totalCacheSize)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { showClearCacheDialog = true; showCacheDetail = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.clear_cache), style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = { showClearAllStorageDialog = true; showCacheDetail = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.clear_all_storage), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    item {
                        Text(
                            stringResource(R.string.site_storage),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    if (cacheInfoList.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.no_site_storage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    } else {
                        items(cacheInfoList, key = { it.origin }) { info ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(info.domain, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatCacheSize(info.storageSize), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                IconButton(
                                    onClick = {
                                        onClearStorageForOrigin(info.origin)
                                        onGetStorageOrigins { cacheInfoList = it }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCacheDetail = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    // App Icon picker dialog
    if (showAppIconDialog) {
        AlertDialog(
            onDismissRequest = { showAppIconDialog = false },
            title = { Text(stringResource(R.string.choose_app_icon), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                LazyColumn(modifier = Modifier.height(400.dp)) {
                    items(AppIcon.entries) { icon ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAppIconChanged(icon)
                                    showAppIconDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon == AppIcon.THEME) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                )
                            } else {
                                val drawableId = context.resources.getIdentifier(
                                    icon.drawableName, "drawable", context.packageName
                                )
                                if (drawableId != 0) {
                                    Image(
                                        painter = androidx.compose.ui.res.painterResource(drawableId),
                                        contentDescription = icon.label,
                                        modifier = Modifier.size(32.dp)
                                    )
                                } else {
                                    Box(modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                icon.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (icon == currentAppIcon) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAppIconDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

private fun formatCacheSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = size.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.size - 1) {
        value /= 1024
        unitIndex++
    }
    return "%.1f %s".format(value, units[unitIndex])
}

private fun engineDisplayName(engine: SearchEngine?): String {
    if (engine == null) return "Baidu"
    val locale = java.util.Locale.getDefault().language
    if (locale == "zh") {
        return when (engine.id) {
            "baidu" -> "百度"
            "google" -> "Google"
            "bing" -> "必应"
            "yahoo" -> "Yahoo"
            "yandex" -> "Yandex"
            else -> engine.name
        }
    }
    return engine.name
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.padding(top = 8.dp, start = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                else MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (isDestructive) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                    color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
        }
    }
}

private fun formatDownloadTime(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}

@Composable
private fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}
