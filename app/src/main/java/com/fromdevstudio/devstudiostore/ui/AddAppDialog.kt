package com.fromdevstudio.devstudiostore.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fromdevstudio.devstudiostore.R
import com.fromdevstudio.devstudiostore.data.AppModel
import com.fromdevstudio.devstudiostore.data.GitHubApiService
import kotlinx.coroutines.launch

import androidx.compose.ui.Modifier
@Composable
fun AddAppDialog(github: GitHubApiService, onDismiss: () -> Unit, onAdd: (AppModel) -> Unit, onError: (String) -> Unit) {
    var url by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text(stringResource(R.string.add_github_release)) },
        text = { Column {
            Text(stringResource(R.string.paste_release_url))
            OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), placeholder = { Text("https://github.com/owner/repo/releases/tag/v1.0") }, singleLine = true)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        } },
        confirmButton = { TextButton(enabled = !busy && url.isNotBlank(), onClick = {
            scope.launch { busy = true; runCatching { val ref = github.parseReleaseUrl(url); val release = github.fetch(url); AppModel(
                id = "github:${ref.owner}/${ref.repo}/${ref.tag}", name = release.name, owner = ref.owner, repo = ref.repo,
                tag = ref.tag, version = release.version, notes = release.notes, description = release.notes,
                apkUrl = release.apkUrl, author = release.author, downloads = release.downloads, source = "GitHub", apkSize = release.size, verified = true
            ) }.onSuccess(onAdd).onFailure { onError(it.message ?: "Unable to add release") }; busy = false }
        }) { Text(stringResource(R.string.add)) } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } })
}
