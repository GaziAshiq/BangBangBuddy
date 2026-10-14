package com.drafteye.mlbb.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.drafteye.mlbb.core.model.Tier

@Composable
fun TierBadge(tier: Tier, modifier: Modifier = Modifier) {
    val (bg, fg) = tierPalette(tier)
    Box(
        modifier = modifier.size(28.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tier.name,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = fg,
        )
    }
}

private fun tierPalette(tier: Tier): Pair<Color, Color> = when (tier) {
    Tier.S -> Color(0xFFE85D75) to Color.White
    Tier.A -> Color(0xFFF2A33A) to Color.Black
    Tier.B -> Color(0xFF5B8DEF) to Color.White
    Tier.C -> Color(0xFF7B8FA1) to Color.White
    Tier.D -> Color(0xFF4A5468) to Color.White
}
