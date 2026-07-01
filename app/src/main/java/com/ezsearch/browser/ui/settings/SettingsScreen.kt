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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ezsearch.browser.ui.browser.BrowserViewModel
import com.ezsearch.browser.ui.browser.NewTabPageStyle
import com.ezsearch.browser.ui.locale.LocaleManager
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.local.entity.KeywordCloudEntity
import com.ezsearch.browser.data.local.entity.PasswordEntity
import com.ezsearch.browser.data.local.entity.ProxyConfigEntity
import com.ezsearch.browser.ui.theme.AppIcon
import com.ezsearch.browser.ui.theme.SettingsUiStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
    onAppIconChanged: (AppIcon) -> Unit = {},
    currentSettingsUiStyle: SettingsUiStyle = SettingsUiStyle.CARD,
    onSettingsUiStyleChanged: (SettingsUiStyle) -> Unit = {},
    viewModel: BrowserViewModel? = null,
    onUserAgentClick: () -> Unit = {}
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
    var showUiStyleDialog by remember { mutableStateOf(false) }
    var editingLinkIndex by remember { mutableStateOf(-1) }
    var editTitle by remember { mutableStateOf("") }
    var editUrl by remember { mutableStateOf("") }
    var cacheInfoList by remember { mutableStateOf<List<com.ezsearch.browser.engine.WebViewManager.CacheInfo>>(emptyList()) }
    var totalCacheSize by remember { mutableStateOf(0L) }
    var showCacheDetail by remember { mutableStateOf(false) }
    var downloadsExpanded by remember { mutableStateOf(false) }

    var showDownloadMenu by remember { mutableStateOf<Long?>(null) }
    var showRenameDialog by remember { mutableStateOf<Long?>(null) }
    var renameText by remember { mutableStateOf("") }

    var showProxyDialog by remember { mutableStateOf(false) }
    var proxyEditName by remember { mutableStateOf("") }
    var proxyEditServer by remember { mutableStateOf("") }
    var proxyEditType by remember { mutableStateOf("socks5") }
    var proxyEditSubscription by remember { mutableStateOf("") }
    var showSubscriptionImportDialog by remember { mutableStateOf(false) }
    var subscriptionUrl by remember { mutableStateOf("") }
    var showKeywordCloudDialog by remember { mutableStateOf(false) }
    var keywordCloudSource by remember { mutableStateOf("url") }
    var pendingDeleteSubscriptionNodes by remember { mutableStateOf<List<ProxyConfigEntity>?>(null) }

    val customLinks = remember { quickLinkManager?.getAllLinks()?.toMutableList() ?: mutableListOf() }
    val context = LocalContext.current
    val style = currentSettingsUiStyle

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onBackground)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = if (style == SettingsUiStyle.COMPACT) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (style == SettingsUiStyle.COMPACT) 4.dp else if (style == SettingsUiStyle.MINIMAL) 6.dp else 10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            // ===== Browsing =====
            item { StyledSectionHeader(icon = Icons.Filled.Language, title = stringResource(R.string.search_engine_section), style = style) }
            item {
                val currentEngine = engines.find { it.id == currentDefaultEngineId }
                StyledSettingsRow(icon = Icons.Filled.Search, title = stringResource(R.string.default_search_engine), subtitle = engineDisplayName(currentEngine), onClick = { showEngineDialog = true }, style = style)
            }
            if (viewModel != null) {
                item {
                    val currentUA = com.ezsearch.browser.engine.UserAgentManager.PRESET_AGENTS.find { it.id == viewModel.userAgentManager.currentUaId }
                    StyledSettingsRow(icon = Icons.Filled.Smartphone, title = stringResource(R.string.user_agent), subtitle = currentUA?.label ?: "Android", onClick = { onUserAgentClick() }, style = style)
                }
            }

            // ===== Downloads =====
            item { StyledSectionHeader(icon = Icons.Filled.Download, title = stringResource(R.string.downloads_section), style = style) }
            item {
                StyledCard(style = style) {
                    if (downloads.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.no_downloads), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                        }
                    } else {
                        Column {
                            downloads.take(if (downloadsExpanded) downloads.size else 5).forEachIndexed { index, download ->
                                Row(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { if (download.status == 1 && download.filePath.isNotBlank()) onOpenDownload(download.filePath) }, onLongClick = { showDownloadMenu = download.id }).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(download.fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            val statusText = when (download.status) { 0 -> stringResource(R.string.download_status_downloading); 1 -> stringResource(R.string.download_status_completed); else -> stringResource(R.string.download_status_failed) }
                                            val statusColor = when (download.status) { 0 -> Color(0xFF1A73E8); 1 -> Color(0xFF34A853); else -> Color(0xFFEA4335) }
                                            Surface(shape = RoundedCornerShape(4.dp), color = statusColor.copy(alpha = 0.1f)) { Text(statusText, style = MaterialTheme.typography.labelSmall, color = statusColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(formatDownloadTime(download.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                        }
                                    }
                                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                                }
                                if (index < downloads.take(if (downloadsExpanded) downloads.size else 5).size - 1) Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            }
                            if (downloads.size > 5) {
                                TextButton(onClick = { downloadsExpanded = !downloadsExpanded }, modifier = Modifier.fillMaxWidth().padding(8.dp)) { Text(if (downloadsExpanded) stringResource(R.string.collapse_downloads) else stringResource(R.string.show_all_downloads, downloads.size)) }
                            }
                            TextButton(onClick = { onClearAllDownloads() }, modifier = Modifier.fillMaxWidth().padding(8.dp)) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp)); Spacer(modifier = Modifier.width(6.dp)); Text(stringResource(R.string.clear_all_downloads), color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            // ===== Appearance =====
            item { StyledSectionHeader(icon = Icons.Filled.Palette, title = stringResource(R.string.appearance_section), style = style) }
            item {
                val uiStyleLabel = when (style) {
                    SettingsUiStyle.CARD -> stringResource(R.string.settings_ui_style_card)
                    SettingsUiStyle.COMPACT -> stringResource(R.string.settings_ui_style_compact)
                    SettingsUiStyle.ROUNDED -> stringResource(R.string.settings_ui_style_rounded)
                    SettingsUiStyle.MINIMAL -> stringResource(R.string.settings_ui_style_minimal)
                }
                StyledSettingsRow(icon = Icons.Filled.DesignServices, title = stringResource(R.string.settings_ui_style), subtitle = uiStyleLabel, onClick = { showUiStyleDialog = true }, style = style)
            }
            item {
                val homeStyleLabel = stringResource(currentHomeStyle.labelKey)
                StyledSettingsRow(icon = Icons.Filled.Home, title = stringResource(R.string.home_style), subtitle = homeStyleLabel, onClick = { showHomeStyleDialog = true }, style = style)
            }
            item { StyledSettingsRow(icon = Icons.Filled.InvertColors, title = stringResource(R.string.theme), subtitle = stringResource(R.string.choose_color_theme), onClick = { onThemeSelect() }, style = style) }
            item { StyledSettingsRow(icon = Icons.Filled.Diamond, title = stringResource(R.string.app_icon), subtitle = currentAppIcon.label, onClick = { showAppIconDialog = true }, style = style) }
            item {
                StyledCard(style = style) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.text_size), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) {
                                Text("$textZoom%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Slider(value = textZoom.toFloat(), onValueChange = { onTextZoomChanged(it.toInt()) }, valueRange = 50f..200f, steps = 14, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("50%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)); Text("200%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) }
                    }
                }
            }

            // ===== Saving =====
            if (viewModel != null) {
                item { StyledSectionHeader(icon = Icons.Filled.DataSaverOn, title = stringResource(R.string.save_data_section), style = style) }
                item {
                    var isSaveDataMode by remember { mutableStateOf(viewModel.saveDataManager.isSaveDataMode) }
                    var blockImages by remember { mutableStateOf(viewModel.saveDataManager.blockImages) }
                    StyledCard(style = style) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.save_data_mode), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(stringResource(R.string.save_data_mode_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Switch(checked = isSaveDataMode, onCheckedChange = { checked ->
                                    isSaveDataMode = checked
                                    if (checked != viewModel.saveDataManager.isSaveDataMode) viewModel.toggleSaveDataMode()
                                })
                            }
                            if (isSaveDataMode) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.block_images), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = blockImages, onCheckedChange = { checked ->
                                        blockImages = checked
                                        if (checked != viewModel.saveDataManager.blockImages) viewModel.toggleBlockImages()
                                    })
                                }
                            }
                        }
                    }
                }
            }

            // ===== Privacy & Security =====
            item { StyledSectionHeader(icon = Icons.Filled.Security, title = stringResource(R.string.privacy_report), style = style) }
            if (viewModel != null) {
                item {
                    StyledCard(style = style) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatItem(label = stringResource(R.string.blocked_ads), value = "$blockedTrackers", color = Color(0xFF34A853))
                                StatItem(label = stringResource(R.string.blocked_trackers_count), value = "$sessionBlocked", color = Color(0xFF1A73E8))
                                StatItem(label = stringResource(R.string.blocked_requests), value = "${blockedTrackers + sessionBlocked}", color = Color(0xFFEA4335))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val level = when {
                                blockedTrackers > 1000 -> stringResource(R.string.protection_level_high)
                                blockedTrackers > 100 -> stringResource(R.string.protection_level_medium)
                                else -> stringResource(R.string.protection_level_low)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                Text(stringResource(R.string.privacy_protection_level) + ": ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                Text(level, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF34A853))
                            }
                        }
                    }
                }
                item {
                    var isAdvProtection by remember { mutableStateOf(viewModel.advancedProtectionManager.isAdvancedProtectionEnabled) }
                    StyledCard(
                        style = style,
                        modifier = Modifier.clickable { viewModel.toggleAdvancedProtection(); isAdvProtection = !isAdvProtection }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.advanced_protection), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(stringResource(R.string.advanced_protection_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            Switch(checked = isAdvProtection, onCheckedChange = { checked ->
                                isAdvProtection = checked
                                if (checked != viewModel.advancedProtectionManager.isAdvancedProtectionEnabled) viewModel.toggleAdvancedProtection()
                            })
                        }
                    }
                }
            }
            item {
                StyledCard(style = style) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            try { val intent = android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS); context.startActivity(intent) } catch (e: Exception) { e.printStackTrace() }
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Dns, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.privacy_dns), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(stringResource(R.string.privacy_dns_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
                    }
                }
            }

            // ===== Proxy =====
            if (viewModel != null) {
                item { StyledSectionHeader(icon = Icons.Filled.Router, title = stringResource(R.string.proxy_section), style = style) }
                item {
                    val proxyConfigs by viewModel.proxyConfigs.collectAsState()
                    val manualNodes = proxyConfigs.filter { it.subscriptionUrl.isBlank() }
                    val subscriptionGroups = proxyConfigs.filter { it.subscriptionUrl.isNotBlank() }
                        .groupBy { it.subscriptionUrl }

                    StyledCard(style = style) {
                        Column {
                            if (proxyConfigs.isEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text(stringResource(R.string.proxy_no_configs), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                }
                            }

                            subscriptionGroups.forEach { (url, nodes) ->
                                var groupExpanded by remember { mutableStateOf(false) }
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { groupExpanded = !groupExpanded }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CloudDone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(extractSubscriptionName(url), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("${nodes.size} nodes · " + (nodes.find { it.isEnabled }?.let { simplifyNodeName(it.name) } ?: stringResource(R.string.proxy_no_configs)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1)
                                        }
                                        IconButton(onClick = { pendingDeleteSubscriptionNodes = nodes }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.DeleteSweep, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            if (groupExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (groupExpanded) {
                                        nodes.forEachIndexed { index, node ->
                                            Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.3f))
                                                .clickable { if (!node.isEnabled) viewModel.enableProxy(node.id) else viewModel.disableProxy() }
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(simplifyNodeName(node.name), style = MaterialTheme.typography.bodyMedium, fontWeight = if (node.isEnabled) FontWeight.SemiBold else FontWeight.Normal, color = if (node.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                                Switch(
                                                    checked = node.isEnabled,
                                                    onCheckedChange = { checked ->
                                                        if (checked) viewModel.enableProxy(node.id)
                                                        else viewModel.disableProxy()
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                            if (index < nodes.size - 1) Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                                        }
                                        Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                                    }
                                }
                            }

                            manualNodes.forEachIndexed { index, config ->
                                Row(modifier = Modifier.fillMaxWidth().clickable { if (!config.isEnabled) viewModel.enableProxy(config.id) else viewModel.disableProxy() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(simplifyNodeName(config.name), style = MaterialTheme.typography.bodyMedium, fontWeight = if (config.isEnabled) FontWeight.SemiBold else FontWeight.Normal, color = if (config.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = config.isEnabled,
                                        onCheckedChange = { checked ->
                                            if (checked) viewModel.enableProxy(config.id)
                                            else viewModel.disableProxy()
                                        },
                                        modifier = Modifier.size(36.dp)
                                    )
                                    IconButton(onClick = { viewModel.deleteProxyConfig(config.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Close, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (index < manualNodes.size - 1) Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            }

                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { proxyEditName = ""; proxyEditServer = ""; proxyEditType = "socks5"; showProxyDialog = true }) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)); Spacer(modifier = Modifier.width(4.dp)); Text(stringResource(R.string.proxy_add_config), style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = { subscriptionUrl = ""; showSubscriptionImportDialog = true }) {
                                    Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp)); Spacer(modifier = Modifier.width(4.dp)); Text(stringResource(R.string.proxy_import_subscription), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (proxyConfigs.isNotEmpty()) {
                                TextButton(onClick = { proxyConfigs.forEach { viewModel.deleteProxyConfig(it.id) } }, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                                    Icon(Icons.Default.DeleteForever, null, modifier = Modifier.size(14.dp)); Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.clear_all_downloads), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // ===== Keyword Cloud =====
            if (viewModel != null) {
                item { StyledSectionHeader(icon = Icons.Filled.Cloud, title = stringResource(R.string.keyword_cloud_section), style = style) }
                item {
                    StyledCard(
                        style = style,
                        modifier = Modifier.clickable { keywordCloudSource = "url"; viewModel.loadKeywordCloud("url"); showKeywordCloudDialog = true }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.keyword_cloud), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(stringResource(R.string.keyword_cloud_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // ===== Language =====
            item { StyledSectionHeader(icon = Icons.Filled.Translate, title = stringResource(R.string.language_section), style = style) }
            item {
                val langName = when (currentLanguage) { LocaleManager.LANG_EN -> stringResource(R.string.english); else -> stringResource(R.string.chinese) }
                StyledSettingsRow(icon = Icons.Filled.Language, title = stringResource(R.string.language), subtitle = langName, onClick = { showLanguageDialog = true }, style = style)
            }

            // ===== Quick Links =====
            if (quickLinkManager != null) {
                item { StyledSectionHeader(icon = Icons.Filled.Link, title = stringResource(R.string.quick_links_section), style = style) }
                item {
                    StyledCard(style = style) {
                        Column {
                            customLinks.forEachIndexed { index, link ->
                                Row(modifier = Modifier.fillMaxWidth().clickable { editingLinkIndex = index; editTitle = link.title; editUrl = link.url; showQuickLinkDialog = true }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) { Text(link.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium); Text(link.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1) }
                                    IconButton(onClick = { quickLinkManager.removeLink(index); customLinks.removeAt(index) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(18.dp)) }
                                }
                                if (index < customLinks.size - 1) Divider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            }
                            TextButton(onClick = { editingLinkIndex = -1; editTitle = ""; editUrl = ""; showQuickLinkDialog = true }, modifier = Modifier.fillMaxWidth().padding(8.dp)) { Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(6.dp)); Text(stringResource(R.string.add_quick_link)) }
                        }
                    }
                }
            }

            // ===== Data =====
            item { StyledSectionHeader(icon = Icons.Filled.DeleteSweep, title = stringResource(R.string.data_section), style = style) }
            item { StyledSettingsRow(icon = Icons.Filled.Delete, title = stringResource(R.string.clear_history), subtitle = stringResource(R.string.clear_history_desc), onClick = { showClearHistoryDialog = true }, isDestructive = true, style = style) }
            item { StyledSettingsRow(icon = Icons.Filled.DeleteForever, title = stringResource(R.string.clear_cookies), subtitle = stringResource(R.string.clear_cookies_desc), onClick = { showClearCookiesDialog = true }, isDestructive = true, style = style) }
            item {
                StyledSettingsRow(icon = Icons.Filled.Storage, title = stringResource(R.string.cache_management), subtitle = stringResource(R.string.cache_management_desc), onClick = { totalCacheSize = onGetTotalCacheSize(); onGetStorageOrigins { cacheInfoList = it }; showCacheDetail = true }, style = style)
            }

            // ===== About =====
            item { Spacer(modifier = Modifier.height(16.dp)); Text(text = stringResource(R.string.version), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center); Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // ===== UI Style dialog =====
    if (showUiStyleDialog) {
        AlertDialog(
            onDismissRequest = { showUiStyleDialog = false },
            title = { Text(stringResource(R.string.settings_ui_style), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    SettingsUiStyle.entries.forEach { s ->
                        val label = when (s) {
                            SettingsUiStyle.CARD -> stringResource(R.string.settings_ui_style_card)
                            SettingsUiStyle.COMPACT -> stringResource(R.string.settings_ui_style_compact)
                            SettingsUiStyle.ROUNDED -> stringResource(R.string.settings_ui_style_rounded)
                            SettingsUiStyle.MINIMAL -> stringResource(R.string.settings_ui_style_minimal)
                        }
                        val desc = when (s) {
                            SettingsUiStyle.CARD -> stringResource(R.string.settings_ui_style_card_desc)
                            SettingsUiStyle.COMPACT -> stringResource(R.string.settings_ui_style_compact_desc)
                            SettingsUiStyle.ROUNDED -> stringResource(R.string.settings_ui_style_rounded_desc)
                            SettingsUiStyle.MINIMAL -> stringResource(R.string.settings_ui_style_minimal_desc)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSettingsUiStyleChanged(s); showUiStyleDialog = false }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            if (s == style) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUiStyleDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Delete subscription confirmation dialog
    pendingDeleteSubscriptionNodes?.let { nodes ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSubscriptionNodes = null },
            title = { Text(stringResource(R.string.confirm), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = { Text(stringResource(R.string.proxy_delete_subscription_confirm, nodes.size)) },
            confirmButton = {
                TextButton(onClick = {
                    nodes.forEach { viewModel?.deleteProxyConfig(it.id) }
                    pendingDeleteSubscriptionNodes = null
                }) { Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteSubscriptionNodes = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Proxy config dialog
    if (showProxyDialog && viewModel != null) {
        AlertDialog(
            onDismissRequest = { showProxyDialog = false },
            title = { Text(stringResource(R.string.proxy_add_config), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = proxyEditName, onValueChange = { proxyEditName = it }, label = { Text(stringResource(R.string.proxy_settings)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = proxyEditServer, onValueChange = { proxyEditServer = it }, label = { Text(stringResource(R.string.proxy_server)) }, placeholder = { Text("127.0.0.1:7890") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.proxy_type), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            TextButton(onClick = { expanded = true }) { Text(proxyEditType.uppercase()) }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                listOf("socks5", "http", "https").forEach { type ->
                                    DropdownMenuItem(text = { Text(type.uppercase()) }, onClick = { proxyEditType = type; expanded = false })
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (proxyEditName.isNotBlank()) {
                        viewModel.addProxyConfig(ProxyConfigEntity(name = proxyEditName, serverAddress = proxyEditServer, proxyType = proxyEditType))
                        showProxyDialog = false
                    }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showProxyDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Subscription import dialog
    if (showSubscriptionImportDialog && viewModel != null) {
        var importing by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSubscriptionImportDialog = false },
            title = { Text(stringResource(R.string.proxy_import_subscription), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    Text(stringResource(R.string.proxy_import_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = subscriptionUrl, onValueChange = { subscriptionUrl = it }, label = { Text("Clash Subscription URL") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !importing)
                    if (importing) { Spacer(modifier = Modifier.height(8.dp)); LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                TextButton(enabled = subscriptionUrl.isNotBlank() && !importing, onClick = {
                    importing = true
                    viewModel.importProxySubscription(subscriptionUrl) { count ->
                        importing = false
                        showSubscriptionImportDialog = false
                    }
                }) { Text(if (importing) stringResource(R.string.proxy_importing) else stringResource(R.string.confirm)) }
            },
            dismissButton = { TextButton(onClick = { showSubscriptionImportDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Keyword Cloud dialog
    if (showKeywordCloudDialog && viewModel != null) {
        val keywordList by viewModel.keywordCloud.collectAsState()
        AlertDialog(
            onDismissRequest = { showKeywordCloudDialog = false },
            title = { Text(stringResource(R.string.keyword_cloud), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = keywordCloudSource == "url", onClick = { keywordCloudSource = "url"; viewModel.loadKeywordCloud("url") }, label = { Text(stringResource(R.string.keyword_cloud_url_source), style = MaterialTheme.typography.labelSmall) })
                        FilterChip(selected = keywordCloudSource == "tab", onClick = { keywordCloudSource = "tab"; viewModel.loadKeywordCloud("tab") }, label = { Text(stringResource(R.string.keyword_cloud_tab_source), style = MaterialTheme.typography.labelSmall) })
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (keywordList.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.CloudQueue, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(stringResource(R.string.keyword_cloud_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                            }
                        }
                    } else {
                        val maxCount = keywordList.maxOf { it.count }.coerceAtLeast(1)
                        val bubbleColors = listOf(
                            Color(0xFF1A73E8), Color(0xFF34A853), Color(0xFFEA4335),
                            Color(0xFFFBBC04), Color(0xFF8E24AA), Color(0xFF00ACC1),
                            Color(0xFFE91E63), Color(0xFFFF6F00), Color(0xFF43A047),
                            Color(0xFF7C4DFF)
                        )
                        Box(modifier = Modifier.height(320.dp).fillMaxWidth()) {
                            androidx.compose.foundation.layout.FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                keywordList.forEachIndexed { index, kw ->
                                    val ratio = kw.count.toFloat() / maxCount
                                    val colorIndex = index % bubbleColors.size
                                    val bgColor = bubbleColors[colorIndex].copy(alpha = 0.12f + (0.13f * ratio))
                                    val fontSize = (11 + (10 * ratio)).sp
                                    val hPad = (8 + (8 * ratio)).dp
                                    val vPad = (4 + (4 * ratio)).dp
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = bgColor,
                                        modifier = Modifier.clickable { }
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = hPad, vertical = vPad), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                            Text(
                                                kw.keyword,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = fontSize,
                                                    fontWeight = if (ratio > 0.5f) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = bubbleColors[colorIndex]
                                            )
                                            if (ratio > 0.3f) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    "${kw.count}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (fontSize.value * 0.7f).sp),
                                                    color = bubbleColors[colorIndex].copy(alpha = 0.5f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showKeywordCloudDialog = false }) { Text(stringResource(R.string.close)) } }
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
                    listOf(Pair(LocaleManager.LANG_ZH, stringResource(R.string.chinese)), Pair(LocaleManager.LANG_EN, stringResource(R.string.english))).forEach { (code, name) ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { if (code != currentLanguage) { onLanguageChanged(code); (context as? Activity)?.recreate() }; showLanguageDialog = false }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (code == currentLanguage) { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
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
                    NewTabPageStyle.entries.forEach { hStyle ->
                        val label = stringResource(hStyle.labelKey)
                        val desc = when (hStyle) { NewTabPageStyle.MODERN -> stringResource(R.string.home_style_modern_desc); NewTabPageStyle.CLASSIC -> stringResource(R.string.home_style_classic_desc); NewTabPageStyle.MINIMAL -> stringResource(R.string.home_style_minimal_desc); NewTabPageStyle.BANNER -> stringResource(R.string.home_style_banner_desc); NewTabPageStyle.PLANET -> stringResource(R.string.home_style_planet_desc) }
                        Row(modifier = Modifier.fillMaxWidth().clickable { onHomeStyleChanged(hStyle); showHomeStyleDialog = false }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium); Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
                            if (hStyle == currentHomeStyle) { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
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
                        Row(modifier = Modifier.fillMaxWidth().clickable { onSelectDefaultEngine(engine.id); showEngineDialog = false }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) { Text(engineDisplayName(engine), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium); Text(engine.searchUrl.take(50), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), maxLines = 1) }
                            if (isSelected) { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEngineDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Quick link dialog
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

    // Clear dialogs
    if (showClearHistoryDialog) { ConfirmDialog(title = stringResource(R.string.clear_history_title), message = stringResource(R.string.clear_history_message), onConfirm = { onClearHistory(); showClearHistoryDialog = false }, onDismiss = { showClearHistoryDialog = false }) }
    if (showClearCookiesDialog) { ConfirmDialog(title = stringResource(R.string.clear_cookies_title), message = stringResource(R.string.clear_cookies_message), onConfirm = { onClearCookies(); showClearCookiesDialog = false }, onDismiss = { showClearCookiesDialog = false }) }
    if (showClearCacheDialog) { ConfirmDialog(title = stringResource(R.string.clear_cache_title), message = stringResource(R.string.clear_cache_message), onConfirm = { onClearCache(); showClearCacheDialog = false }, onDismiss = { showClearCacheDialog = false }) }
    if (showClearAllStorageDialog) { ConfirmDialog(title = stringResource(R.string.clear_all_storage), message = stringResource(R.string.clear_all_storage_message), onConfirm = { onClearAllStorage(); showClearAllStorageDialog = false }, onDismiss = { showClearAllStorageDialog = false }) }

    // Download menu dialog
    showDownloadMenu?.let { downloadId ->
        val download = downloads.find { it.id == downloadId }
        if (download != null) {
            AlertDialog(
                onDismissRequest = { showDownloadMenu = null },
                title = { Text(download.fileName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(20.dp),
                text = {
                    Column {
                        if (download.status == 1) { Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onOpenDownload(download.filePath) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.OpenInNew, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Spacer(modifier = Modifier.width(12.dp)); Text(stringResource(R.string.open_file), style = MaterialTheme.typography.bodyLarge) } }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; renameText = download.fileName; showRenameDialog = download.id }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)); Spacer(modifier = Modifier.width(12.dp)); Text(stringResource(R.string.rename), style = MaterialTheme.typography.bodyLarge) }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onDeleteDownload(download.id) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Clear, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)); Spacer(modifier = Modifier.width(12.dp)); Text(stringResource(R.string.delete_record), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error) }
                        Row(modifier = Modifier.fillMaxWidth().clickable { showDownloadMenu = null; onDeleteDownloadFile(download.id) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)); Spacer(modifier = Modifier.width(12.dp)); Column { Text(stringResource(R.string.delete_file), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error); Text(stringResource(R.string.delete_file_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) } }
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
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text(stringResource(R.string.file_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { if (renameText.isNotBlank()) { onRenameDownload(downloadId, renameText) }; showRenameDialog = null }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { showRenameDialog = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // Cache detail dialog
    if (showCacheDetail) {
        AlertDialog(
            onDismissRequest = { showCacheDetail = false },
            title = { Text(stringResource(R.string.cache_management), fontWeight = FontWeight.SemiBold) },
            shape = RoundedCornerShape(20.dp),
            text = {
                LazyColumn(modifier = Modifier.height(400.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item { Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(R.string.total_cache_size, formatCacheSize(totalCacheSize)), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) } }
                    item { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { TextButton(onClick = { showClearCacheDialog = true; showCacheDetail = false }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.clear_cache), style = MaterialTheme.typography.labelSmall) }; TextButton(onClick = { showClearAllStorageDialog = true; showCacheDetail = false }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.clear_all_storage), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error) } } }
                    item { Text(stringResource(R.string.site_storage), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) }
                    if (cacheInfoList.isEmpty()) { item { Text(stringResource(R.string.no_site_storage), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) } }
                    else { items(cacheInfoList, key = { it.origin }) { info -> Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text(info.domain, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(formatCacheSize(info.storageSize), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }; IconButton(onClick = { onClearStorageForOrigin(info.origin); onGetStorageOrigins { cacheInfoList = it } }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(16.dp)) } } } }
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
                        Row(modifier = Modifier.fillMaxWidth().clickable { onAppIconChanged(icon); showAppIconDialog = false }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (icon == AppIcon.THEME) { Box(modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) }
                            else { val drawableId = context.resources.getIdentifier(icon.drawableName, "drawable", context.packageName); if (drawableId != 0) { Image(painter = androidx.compose.ui.res.painterResource(drawableId), contentDescription = icon.label, modifier = Modifier.size(32.dp)) } else { Box(modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))) } }
                            Spacer(modifier = Modifier.width(12.dp)); Text(icon.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (icon == currentAppIcon) { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAppIconDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

// ===================== Multi-style Components =====================

@Composable
private fun StyledSectionHeader(icon: ImageVector, title: String, style: SettingsUiStyle) {
    when (style) {
        SettingsUiStyle.CARD -> {
            Row(
                modifier = Modifier.padding(top = 12.dp, start = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title.uppercase(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            }
        }
        SettingsUiStyle.COMPACT -> {
            Row(
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, bottom = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(title.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp), color = MaterialTheme.colorScheme.primary)
            }
        }
        SettingsUiStyle.ROUNDED -> {
            Row(
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        SettingsUiStyle.MINIMAL -> {
            Row(
                modifier = Modifier.padding(top = 16.dp, start = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun StyledSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    style: SettingsUiStyle,
    isDestructive: Boolean = false
) {
    when (style) {
        SettingsUiStyle.CARD -> {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)), modifier = Modifier.clickable(onClick = onClick)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(modifier = Modifier.size(40.dp), shape = CircleShape, color = if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primaryContainer) { Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) } }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
                }
            }
        }
        SettingsUiStyle.COMPACT -> {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface); Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
            }
        }
        SettingsUiStyle.ROUNDED -> {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
                shape = RoundedCornerShape(24.dp),
                color = if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.08f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(modifier = Modifier.size(36.dp), shape = RoundedCornerShape(12.dp), color = if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)) { Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) } }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)) {
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(16.dp).padding(2.dp))
                    }
                }
            }
        }
        SettingsUiStyle.MINIMAL -> {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface); if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), modifier = Modifier.size(18.dp))
            }
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.06f))
        }
    }
}

@Composable
private fun StyledCard(
    style: SettingsUiStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    when (style) {
        SettingsUiStyle.CARD -> {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = modifier
            ) { content() }
        }
        SettingsUiStyle.COMPACT -> {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                modifier = modifier
            ) { content() }
        }
        SettingsUiStyle.ROUNDED -> {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                modifier = modifier
            ) { content() }
        }
        SettingsUiStyle.MINIMAL -> {
            Column(modifier = modifier) { content() }
        }
    }
}

// ===================== Utility Composables =====================

@Composable
private fun ConfirmDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        shape = RoundedCornerShape(20.dp),
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

private fun extractSubscriptionName(url: String): String {
    return try {
        val host = java.net.URI(url).host ?: url
        host.removePrefix("www.")
    } catch (_: Exception) {
        url.take(30)
    }
}

private fun simplifyNodeName(name: String): String {
    // Remove common suffix patterns like " | server:port", " (server:port)", " - server:port", "@server:port"
    return name
        .split("|", "(", " - ", "@", "——", "——")[0]
        .trim()
        .take(20)
}

private fun formatCacheSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = size.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.size - 1) { value /= 1024; unitIndex++ }
    return "%.1f %s".format(value, units[unitIndex])
}

private fun engineDisplayName(engine: SearchEngine?): String {
    if (engine == null) return "Baidu"
    val locale = java.util.Locale.getDefault().language
    if (locale == "zh") {
        return when (engine.id) { "baidu" -> "百度"; "google" -> "Google"; "bing" -> "必应"; "yahoo" -> "Yahoo"; "yandex" -> "Yandex"; else -> engine.name }
    }
    return engine.name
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
