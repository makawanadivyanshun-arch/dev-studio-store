package com.fromdevstudio.devstudiostore.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.fromdevstudio.devstudiostore.R
import com.fromdevstudio.devstudiostore.data.PreferencesManager
import com.fromdevstudio.devstudiostore.download.ApkDownloader
import com.fromdevstudio.devstudiostore.download.ApkInstaller
import kotlinx.coroutines.launch

import androidx.compose.ui.Modifier
@Composable
fun SettingsScreen(downloader: ApkDownloader, installer: ApkInstaller, dark: Boolean, onThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { PreferencesManager(context) }
    val scope = rememberCoroutineScope()
    val language by preferences.language.collectAsState(initial = "en")
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.language))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("en" to "English", "gu" to "ગુજરાતી", "hi" to "हिन्दी").forEachIndexed { index, pair ->
                SegmentedButton(selected = language == pair.first, onClick = {
                    scope.launch {
                        preferences.setLanguage(pair.first)
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(pair.first))
                    }
                }, shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(pair.second) }
            }
        }
        Text(stringResource(R.string.glass_theme))
        Switch(checked = dark, onCheckedChange = onThemeChange)
        Text("${stringResource(R.string.download_location)}: ${context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)?.absolutePath ?: context.filesDir.absolutePath}")
        Text("${stringResource(R.string.install_permission)}: ${if (installer.canInstallUnknownApps()) stringResource(R.string.allowed) else stringResource(R.string.not_allowed)}")
        Button(onClick = { runCatching { installer.openInstallPermissionSettings() }.onFailure { message = it.message ?: "Unable to open settings" } }) { Text(stringResource(R.string.open_permission_settings)) }
        OutlinedButton(onClick = { message = if (downloader.clearCache()) context.getString(R.string.cache_cleared) else context.getString(R.string.cache_failed) }) { Text(stringResource(R.string.clear_cache)) }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.weight(1f))
    }
}
