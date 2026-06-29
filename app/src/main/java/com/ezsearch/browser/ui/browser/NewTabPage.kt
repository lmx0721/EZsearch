package com.ezsearch.browser.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezsearch.browser.R
import com.ezsearch.browser.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlin.math.*

enum class NewTabPageStyle(val labelKey: Int) {
    MODERN(R.string.home_style_modern),
    CLASSIC(R.string.home_style_classic),
    MINIMAL(R.string.home_style_minimal),
    BANNER(R.string.home_style_banner),
    PLANET(R.string.home_style_planet)
}

data class QuickLink(
    val title: String,
    val url: String,
    val icon: ImageVector = Icons.Filled.Public,
    val color: Color = Color(0xFF636466)
)

@Composable
fun NewTabPage(
    engines: Flow<List<SearchEngine>>,
    onSearchSubmit: (String) -> Unit,
    isIncognito: Boolean = false,
    style: NewTabPageStyle = NewTabPageStyle.MODERN,
    customLinks: List<QuickLink> = emptyList(),
    onSearchBarFocus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val links = customLinks
    when (style) {
        NewTabPageStyle.MODERN -> ModernHome(engines, isIncognito, onSearchBarFocus, modifier)
        NewTabPageStyle.CLASSIC -> ClassicHome(engines, onSearchSubmit, isIncognito, links, onSearchBarFocus, modifier)
        NewTabPageStyle.MINIMAL -> MinimalHome(engines, isIncognito, onSearchBarFocus, modifier)
        NewTabPageStyle.BANNER -> BannerHome(engines, onSearchSubmit, isIncognito, links, onSearchBarFocus, modifier)
        NewTabPageStyle.PLANET -> PlanetHome(engines, onSearchSubmit, isIncognito, links, onSearchBarFocus, modifier)
    }
}

// ==================== MODERN ====================
@Composable
private fun ModernHome(
    engines: Flow<List<SearchEngine>>, isIncognito: Boolean, onSearchBarFocus: () -> Unit, modifier: Modifier
) {
    val enginesList by engines.collectAsState(initial = emptyList())
    val defaultEngine = enginesList.find { it.isDefault } ?: enginesList.firstOrNull()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bgGradient = if (isDark) listOf(Color(0xFF0D1117), Color(0xFF161B22), Color(0xFF0D1117))
    else listOf(Color(0xFFF0F4FF), Color(0xFFE8EEFF), Color(0xFFF5F0FF))

    Column(modifier = modifier.fillMaxSize().background(Brush.verticalGradient(bgGradient)),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Surface(modifier = Modifier.size(80.dp).clickable { onSearchBarFocus() }, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 6.dp) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Search, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("EZsearch", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 3.sp), color = MaterialTheme.colorScheme.primary)
        if (defaultEngine != null) Text(engineDisplayName(defaultEngine), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), modifier = Modifier.padding(top = 8.dp))
        if (isIncognito) { Spacer(modifier = Modifier.height(16.dp)); Text(stringResource(R.string.incognito_mode), color = Color(0xFFB388FF), style = MaterialTheme.typography.labelMedium) }
    }
}

// ==================== CLASSIC ====================
@Composable
private fun ClassicHome(
    engines: Flow<List<SearchEngine>>, onSearchSubmit: (String) -> Unit, isIncognito: Boolean, links: List<QuickLink>, onSearchBarFocus: () -> Unit, modifier: Modifier
) {
    val enginesList by engines.collectAsState(initial = emptyList())
    val defaultEngine = enginesList.find { it.isDefault } ?: enginesList.firstOrNull()
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(48.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onSearchBarFocus() }) {
            Text("EZsearch", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp), color = MaterialTheme.colorScheme.primary)
            if (defaultEngine != null) Text(engineDisplayName(defaultEngine), style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 4.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.padding(top = 4.dp))
        }
        if (isIncognito) { Spacer(modifier = Modifier.height(12.dp)); Text(stringResource(R.string.incognito_mode), style = MaterialTheme.typography.bodySmall, color = Color(0xFFBBBBBB)) }
        Spacer(modifier = Modifier.height(36.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
            items(links) { link -> QuickLinkItem(link, { onSearchSubmit(link.url) }) }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun QuickLinkItem(link: QuickLink, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(4.dp)) {
        Surface(modifier = Modifier.size(48.dp), shape = RoundedCornerShape(14.dp), color = link.color.copy(alpha = 0.12f)) {
            Box(contentAlignment = Alignment.Center) { Icon(link.icon, link.title, tint = link.color, modifier = Modifier.size(24.dp)) }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(link.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), maxLines = 1)
    }
}

// ==================== BANNER ====================
@Composable
private fun BannerHome(
    engines: Flow<List<SearchEngine>>, onSearchSubmit: (String) -> Unit, isIncognito: Boolean, links: List<QuickLink>, onSearchBarFocus: () -> Unit, modifier: Modifier
) {
    val enginesList by engines.collectAsState(initial = emptyList())
    val defaultEngine = enginesList.find { it.isDefault } ?: enginesList.firstOrNull()
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(modifier = Modifier.fillMaxWidth().clickable { onSearchBarFocus() }, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)) {
            Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(20.dp))
                Text("EZsearch", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp), color = primary)
                if (defaultEngine != null) Text(engineDisplayName(defaultEngine), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.padding(top = 4.dp))
                if (isIncognito) { Spacer(modifier = Modifier.height(8.dp)); Text(stringResource(R.string.incognito_mode), style = MaterialTheme.typography.labelSmall, color = Color(0xFFBBBBBB)) }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp), userScrollEnabled = false) {
            items(links) { link -> QuickLinkItem(link, { onSearchSubmit(link.url) }) }
        }
    }
}

// ==================== PLANET ====================
@Composable
private fun PlanetHome(
    engines: Flow<List<SearchEngine>>, onSearchSubmit: (String) -> Unit, isIncognito: Boolean, links: List<QuickLink>, onSearchBarFocus: () -> Unit, modifier: Modifier
) {
    val enginesList by engines.collectAsState(initial = emptyList())
    val defaultEngine = enginesList.find { it.isDefault } ?: enginesList.firstOrNull()
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Surface(modifier = Modifier.size(140.dp).clickable { onSearchBarFocus() }, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 12.dp) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Search, null, modifier = Modifier.size(48.dp), tint = primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("EZsearch", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = primary)
                    if (defaultEngine != null) Text(engineDisplayName(defaultEngine), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
                }
            }
        }
        links.take(6).forEachIndexed { index, link ->
            val angle = (index * 60.0 + 30) * Math.PI / 180
            Box(modifier = Modifier.offset(x = (100.dp * cos(angle).toFloat()).coerceIn((-200).dp, 200.dp), y = (100.dp * sin(angle).toFloat()).coerceIn((-200).dp, 200.dp)).size(36.dp).clip(CircleShape).background(primary.copy(alpha = 0.15f)).clickable { onSearchSubmit(link.url) }, contentAlignment = Alignment.Center) {
                Text(link.title.take(1), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = primary)
            }
        }
        if (isIncognito) Text(stringResource(R.string.incognito_mode), style = MaterialTheme.typography.labelSmall, color = Color(0xFFB388FF).copy(alpha = 0.6f), modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp))
    }
}

// ==================== MINIMAL ====================
@Composable
private fun MinimalHome(
    engines: Flow<List<SearchEngine>>, isIncognito: Boolean, onSearchBarFocus: () -> Unit, modifier: Modifier
) {
    val enginesList by engines.collectAsState(initial = emptyList())
    val defaultEngine = enginesList.find { it.isDefault } ?: enginesList.firstOrNull()
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Filled.Search, null, modifier = Modifier.size(64.dp).clickable { onSearchBarFocus() }, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        Spacer(modifier = Modifier.height(16.dp))
        Text("EZsearch", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Light, letterSpacing = 6.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
        if (defaultEngine != null) Text(engineDisplayName(defaultEngine), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f), modifier = Modifier.padding(top = 8.dp))
        if (isIncognito) { Spacer(modifier = Modifier.height(16.dp)); Text(stringResource(R.string.incognito_mode), style = MaterialTheme.typography.labelMedium, color = Color(0xFFB388FF).copy(alpha = 0.6f)) }
    }
}

private fun engineDisplayName(engine: SearchEngine): String {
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

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
