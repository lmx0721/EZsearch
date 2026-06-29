package com.ezsearch.browser.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ezsearch.browser.R

@Composable
fun ThemeSelectorDialog(
    currentMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_theme)) },
        text = {
            Column {
                ThemeMode.entries.forEach { mode ->
                    val label = when (mode) {
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        ThemeMode.MATERIAL_YOU -> stringResource(R.string.theme_material_you)
                        ThemeMode.OCEAN -> stringResource(R.string.theme_ocean)
                        ThemeMode.FOREST -> stringResource(R.string.theme_forest)
                        ThemeMode.SUNSET -> stringResource(R.string.theme_sunset)
                        ThemeMode.MIDNIGHT -> stringResource(R.string.theme_midnight)
                        ThemeMode.ROSE -> stringResource(R.string.theme_rose)
                        ThemeMode.MINT -> stringResource(R.string.theme_mint)
                        ThemeMode.LAVENDER -> stringResource(R.string.theme_lavender)
                        ThemeMode.SKY -> stringResource(R.string.theme_sky)
                        ThemeMode.AMBER -> stringResource(R.string.theme_amber)
                    }
                    ListItem(
                        headlineContent = { Text(label) },
                        trailingContent = {
                            if (mode == currentMode) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = stringResource(R.string.selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        modifier = Modifier.clickable {
                            onSelectMode(mode)
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
