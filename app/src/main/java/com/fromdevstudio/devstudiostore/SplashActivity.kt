package com.fromdevstudio.devstudiostore

import android.content.Intent
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.fromdevstudio.devstudiostore.ui.theme.WaterGlassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WaterGlassTheme { SplashContent() } }
        lifecycleScope.launch {
            delay(1600)
            startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            finish()
        }
    }
}

@Composable
private fun SplashContent() {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(painter = painterResource(R.drawable.studio_logo), contentDescription = "From Dev Studio logo", modifier = Modifier.size(148.dp))
            Spacer(Modifier.height(22.dp))
            Text("Dev Studio Store", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("From Dev Studio", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text("Created by મકવાણા દિવ્યાંશુ")
            Spacer(Modifier.height(20.dp))
            Text(androidx.compose.ui.res.stringResource(R.string.splash_tagline), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
