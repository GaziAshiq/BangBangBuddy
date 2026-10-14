package com.drafteye.mlbb.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade

enum class PortraitShape { Circle, RoundedSquare }

/**
 * Renders a hero portrait from Coil 3. Callers size via [modifier]
 * (e.g. `Modifier.size(48.dp)` or `Modifier.fillMaxWidth().aspectRatio(16f/9f)`).
 * Missing / empty URLs fall back to a tinted person icon.
 */
@Composable
fun HeroPortrait(
    url: String?,
    modifier: Modifier = Modifier,
    shape: PortraitShape = PortraitShape.Circle,
    contentDescription: String? = null,
) {
    val clipShape: Shape = when (shape) {
        PortraitShape.Circle -> CircleShape
        PortraitShape.RoundedSquare -> RoundedCornerShape(12.dp)
    }
    val bg = MaterialTheme.colorScheme.surfaceVariant
    val fg = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.clip(clipShape).background(bg),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Icon(Icons.Outlined.Person, contentDescription, tint = fg)
        } else {
            val request = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build()
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
