package com.fromdevstudio.devstudiostore

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.fromdevstudio.devstudiostore.data.CatalogRepository
import com.fromdevstudio.devstudiostore.data.FDroidRepository
import com.fromdevstudio.devstudiostore.data.GitHubApiService
import com.fromdevstudio.devstudiostore.data.PreferencesManager
import com.fromdevstudio.devstudiostore.data.SupabaseRepository
import com.fromdevstudio.devstudiostore.download.ApkDownloader
import com.fromdevstudio.devstudiostore.download.ApkInstaller
import com.fromdevstudio.devstudiostore.ui.AboutScreen
import com.fromdevstudio.devstudiostore.ui.AppDetailScreen
import com.fromdevstudio.devstudiostore.ui.HomeScreen
import com.fromdevstudio.devstudiostore.ui.SettingsScreen
import com.fromdevstudio.devstudiostore.ui.theme.WaterGlassTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = PreferencesManager(this)
        lifecycleScope.launch {
            val language = runCatching { preferences.language.first() }.getOrDefault("en")
            val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            if (current != language) AppCompatDelegate.setApplicationLocales(androidx.core.os.LocaleListCompat.forLanguageTags(language))
        }
        val github = GitHubApiService()
        val supabase = SupabaseRepository()
        val downloader = ApkDownloader(this)
        val installer = ApkInstaller(this)
        val catalog = CatalogRepository(FDroidRepository(cacheDir), github, supabase)
        val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            var glass by androidx.compose.runtime.remember { mutableStateOf(true) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                glass = runCatching { preferences.glassEnabled.first() }.getOrDefault(true)
            }
            WaterGlassTheme(glassEnabled = glass) {
                var selected by remember { mutableStateOf<com.fromdevstudio.devstudiostore.data.AppModel?>(null) }
                var tab by remember { mutableStateOf("home") }
                Scaffold(bottomBar = {
                    NavigationBar {
                        listOf("home", "settings", "about").forEach { destination ->
                            NavigationBarItem(
                                selected = tab == destination,
                                onClick = { tab = destination; selected = null },
                                icon = { Icon(when (destination) { "home" -> Icons.Default.Home; "settings" -> Icons.Default.Settings; else -> Icons.Default.Info }, contentDescription = destination) },
                                label = { Text(getString(when (destination) { "home" -> R.string.home; "settings" -> R.string.settings; else -> R.string.about })) }
                            )
                        }
                    }
                }) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) {
                        val currentSelected = selected
                        when {
                            currentSelected != null -> AppDetailScreen(currentSelected, supabase, downloader, installer) { selected = null }
                            tab == "home" -> HomeScreen(catalog) { selected = it }
                            tab == "settings" -> SettingsScreen(downloader, installer, glass, { enabled -> glass = enabled; lifecycleScope.launch { preferences.setGlass(enabled) } })
                            else -> AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
