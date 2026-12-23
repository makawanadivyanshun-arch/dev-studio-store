package com.fromdevstudio.devstudiostore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fromdevstudio.devstudiostore.ui.theme.LocalGlassEnabled

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val glassEnabled = LocalGlassEnabled.current
    val shape = RoundedCornerShape(20.dp)
    val fill = if (glassEnabled) Color.White.copy(alpha = 0.085f) else Color(0xFF101E30)
    Column(
        modifier = modifier.fillMaxWidth()
            .background(fill, shape)
            .border(1.dp, if (glassEnabled) Color(0x5520D9F3) else Color(0x333F6680), shape)
            .padding(16.dp),
        content = content
    )
}