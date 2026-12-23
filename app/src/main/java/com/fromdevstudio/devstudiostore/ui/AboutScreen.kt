package com.fromdevstudio.devstudiostore.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.fromdevstudio.devstudiostore.R
import com.fromdevstudio.devstudiostore.ui.components.GlassCard

import androidx.compose.ui.Modifier
@Composable
fun AboutScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val links = listOf(
        "Website" to "https://makawanadivyanshun-arch.github.io/FromDevstudiowebsite/",
        "YouTube" to "https://youtube.com/@fromdevstudio?si=NkSv5BJ7vMk9rzYK",
        "Instagram" to "https://www.instagram.com/fromdevstudio?gwpx=MWU0Z3pweHZobHlzNA==",
        "Facebook" to "https://www.facebook.com/share/19on3ZC8Xh/",
        "Telegram" to "https://t.me/FromDevstudio",
        "GitHub" to "https://github.com/makawanadivyanshun-arch"
    )
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.about_this_app), style = MaterialTheme.typography.headlineMedium)
        GlassCard {
            Text("Dev Studio Store", style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.discover_tagline))
            Text("From Dev Studio", color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.created_by))
        }
        links.forEach { (label, url) ->
            OutlinedButton(onClick = {
                val opened = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.isSuccess
                if (!opened) clipboard.setText(AnnotatedString(url))
            }, modifier = Modifier.fillMaxWidth()) { Text("$label • ${stringResource(R.string.open_copy_link)}") }
        }
        Text(stringResource(R.string.source_disclaimer), style = MaterialTheme.typography.bodySmall)
    }
}
