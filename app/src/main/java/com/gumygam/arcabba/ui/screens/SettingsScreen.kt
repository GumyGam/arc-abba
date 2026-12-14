package com.gumygam.arcabba.ui.screens

import com.gumygam.arcabba.ui.i18n.AppLanguage
import com.gumygam.arcabba.ui.i18n.LocalStrings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.gumygam.arcabba.data.Settings
import com.gumygam.arcabba.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    version: String,
    onBack: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val st = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(st.settings) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, st.back) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Section(st.language)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    // Language names stay in their own language so they are recognisable from either UI.
                    val langs = listOf(AppLanguage.SYSTEM to st.languageSystem, AppLanguage.EN to "English", AppLanguage.HE to "עברית")
                    langs.forEachIndexed { i, (l, label) ->
                        SegmentedButton(
                            selected = settings.language == l,
                            onClick = { onChange { it.copy(language = l) } },
                            shape = SegmentedButtonDefaults.itemShape(i, langs.size),
                        ) { Text(label) }
                    }
                }
                HorizontalDivider()
                Section(st.theme)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val modes = listOf(ThemeMode.SYSTEM to st.themeSystem, ThemeMode.DARK to st.themeDark, ThemeMode.LIGHT to st.themeLight)
                    modes.forEachIndexed { i, (m, label) ->
                        SegmentedButton(
                            selected = settings.theme == m,
                            onClick = { onChange { it.copy(theme = m) } },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                        ) { Text(label) }
                    }
                }
                HorizontalDivider()
                Section(st.display)
                SwitchRow(st.symbols, settings.symbols) { v -> onChange { it.copy(symbols = v) } }
                Text(st.symbolsHelp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                Section(st.sudoku)
                SwitchRow(st.mistakeLimit, settings.sudokuMistakeLimit) { v -> onChange { it.copy(sudokuMistakeLimit = v) } }
                Text(st.mistakeLimitHelp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SwitchRow(st.autoRemoveNotes, settings.sudokuAutoRemoveNotes) { v -> onChange { it.copy(sudokuAutoRemoveNotes = v) } }
                HorizontalDivider()
                Section(st.feel)
                SwitchRow(st.sound, settings.sound) { v -> onChange { it.copy(sound = v) } }
                SwitchRow(st.haptics, settings.haptics) { v -> onChange { it.copy(haptics = v) } }
                HorizontalDivider()
                Section(st.puzzles)
                SwitchRow(st.answerSized, settings.answerSized) { v ->
                    onChange { it.copy(answerSized = v) }
                }
                Text(
                    st.answerSizedHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                Section(st.progress)
                Text(
                    st.progressHelp,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.FileUpload, null); Text("  " + st.exportProgress)
                }
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.FileDownload, null); Text("  " + st.importProgress)
                }
                HorizontalDivider()
                Section(st.about)
                Text("ARC-Abba $version", style = MaterialTheme.typography.titleMedium)
                Text(
                    st.credits,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    st.orderNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title.uppercase(LocalStrings.current.locale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}
