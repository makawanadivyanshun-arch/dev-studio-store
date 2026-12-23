package com.fromdevstudio.devstudiostore.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fromdevstudio.devstudiostore.R
import com.fromdevstudio.devstudiostore.data.AppModel
import com.fromdevstudio.devstudiostore.data.SupabaseRepository
import com.fromdevstudio.devstudiostore.data.UserReview
import com.fromdevstudio.devstudiostore.download.ApkDownloader
import com.fromdevstudio.devstudiostore.download.ApkInstaller
import com.fromdevstudio.devstudiostore.download.DownloadState
import com.fromdevstudio.devstudiostore.ui.components.GlassCard
import kotlinx.coroutines.launch

import androidx.compose.ui.Modifier
@Composable
fun AppDetailScreen(app: AppModel, supabase: SupabaseRepository, downloader: ApkDownloader, installer: ApkInstaller, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloadState by downloader.state.collectAsState()
    var file by remember { mutableStateOf<java.io.File?>(null) }
    var status by remember { mutableStateOf("") }
    var reviews by remember { mutableStateOf<List<UserReview>>(emptyList()) }
    var author by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var rating by remember { mutableIntStateOf(5) }
    LaunchedEffect(app.id) { runCatching { supabase.incrementViews(app.id); supabase.reviews(app.id) }.onSuccess { reviews = it }.onFailure { status = it.message ?: context.getString(R.string.reviews_unavailable) } }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard {
                    Text(app.name, style = MaterialTheme.typography.headlineMedium)
                    Text("${app.source} • ${app.author}", color = MaterialTheme.colorScheme.primary)
                    Text("${stringResource(R.string.version)} ${app.version}")
                    Text("${app.downloads} ${stringResource(R.string.downloads)} • ${app.views} ${stringResource(R.string.views)} • ★ ${app.rating}")
                    Spacer(Modifier.height(8.dp)); Text(app.description.ifBlank { app.notes })
                    Button(onClick = { scope.launch { status = context.getString(R.string.loading); runCatching { downloader.download(app.apkUrl, "${app.id.substringAfterLast('/').take(35)}.apk", app.sha256) }.onSuccess { file = it; status = context.getString(R.string.download_complete); runCatching { supabase.recordDownload(app.id) } }.onFailure { status = it.message ?: context.getString(R.string.download_failed) } } }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.download_apk)) }
                    when (val state = downloadState) {
                        is DownloadState.Downloading -> {
                            if (state.percent >= 0) LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("${state.received / 1024} KB / ${if (state.total > 0) state.total / 1024 else "?"} KB • ${state.bytesPerSecond / 1024} KB/s • ${stringResource(R.string.eta_label)} ${state.etaSeconds ?: "—"} s")
                            Row { TextButton(onClick = downloader::pause) { Text(stringResource(R.string.pause)) }; TextButton(onClick = downloader::resume) { Text(stringResource(R.string.resume)) }; TextButton(onClick = downloader::cancel) { Text(stringResource(R.string.cancel_download)) } }
                        }
                        is DownloadState.Paused -> Text(stringResource(R.string.download_paused))
                        is DownloadState.Failed -> Text(state.message)
                        is DownloadState.Cancelled -> Text(stringResource(R.string.download_cancelled))
                        else -> Unit
                    }
                    Text(status)
                    file?.let { apk -> Button(onClick = { runCatching { installer.install(apk, app.sha256, app.packageName.takeIf { it.isNotBlank() }) }.onFailure { status = it.message ?: context.getString(R.string.install_failed) } }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.install_apk)) } }
                }
            }
            item {
                GlassCard {
                    Text(stringResource(R.string.reviews), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.review_storage_note))
                    OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.your_name)) }, singleLine = true)
                    Row { (1..5).forEach { value -> TextButton(onClick = { rating = value }) { Text(if (value <= rating) "★" else "☆") } } }
                    OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.your_review)) })
                    Button(onClick = { scope.launch { status = context.getString(R.string.submitting_review); runCatching { supabase.submitReview(app.id, author, rating, comment); supabase.reviews(app.id) }.onSuccess { reviews = it; comment = ""; status = context.getString(R.string.review_submitted) }.onFailure { status = it.message ?: context.getString(R.string.review_failed) } } }, enabled = author.isNotBlank() && comment.isNotBlank()) { Text(stringResource(R.string.submit_review)) }
                    Text(status)
                    reviews.forEach { review -> Text("★ ${review.rating}  ${review.author}\n${review.comment}", Modifier.padding(vertical = 6.dp)) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
