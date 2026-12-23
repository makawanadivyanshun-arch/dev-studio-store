package com.fromdevstudio.devstudiostore.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fromdevstudio.devstudiostore.R
import com.fromdevstudio.devstudiostore.data.CatalogRepository
import com.fromdevstudio.devstudiostore.data.GitHubApiService
import com.fromdevstudio.devstudiostore.data.AppModel
import com.fromdevstudio.devstudiostore.ui.components.GlassCard
import kotlinx.coroutines.launch

import androidx.compose.ui.Modifier
@Composable
fun HomeScreen(catalog: CatalogRepository, onSelect: (AppModel) -> Unit) {
    var apps by remember { mutableStateOf<List<AppModel>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val categories = listOf("all" to R.string.all, "tools" to R.string.tools, "games" to R.string.games, "productivity" to R.string.productivity, "internet" to R.string.internet, "reading" to R.string.reading)
    fun refresh(force: Boolean = false) { scope.launch { loading = true; error = ""; runCatching { catalog.load(force) }.onSuccess { apps = it }.onFailure { error = it.message ?: "Catalog unavailable" }; loading = false } }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.discover_apps), style = MaterialTheme.typography.headlineMedium)
            Row { TextButton(onClick = { showAdd = true }) { Text(stringResource(R.string.add)) }; TextButton(onClick = { refresh(true) }) { Text(stringResource(R.string.refresh)) } }
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.search_hint)) }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.padding(vertical = 10.dp)) {
            categories.forEach { (key, resource) -> FilterChip(selected = category.equals(key, true) || (key == "all" && category == "All"), onClick = { category = if (key == "all") "All" else key }, label = { Text(stringResource(resource)) }) }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        val shown = catalog.filter(apps, query, category)
        if (!loading && shown.isEmpty()) Text(stringResource(R.string.no_apps), Modifier.padding(20.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { app ->
                GlassCard(Modifier.clickable { onSelect(app) }) {
                    Column {
                        Text(app.name, style = MaterialTheme.typography.titleMedium)
                        Text("${app.source} • ${app.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(app.description.ifBlank { app.notes }, maxLines = 2)
                        Text("${app.version}  ↓ ${app.downloads}  •  ${app.views} views  •  ★ ${"%.1f".format(app.rating)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            item { Spacer(Modifier.height(76.dp)) }
        }
    }
    if (showAdd) AddAppDialog(GitHubApiService(), onDismiss = { showAdd = false }, onAdd = { apps = catalog.mergeAndRank(listOf(it) + apps); showAdd = false }, onError = { error = it })
}
