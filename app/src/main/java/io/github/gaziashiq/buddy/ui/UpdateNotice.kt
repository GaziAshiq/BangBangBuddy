package io.github.gaziashiq.buddy.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.gaziashiq.buddy.R
import io.github.gaziashiq.buddy.data.Release

/** A strip above the tabs that stays until the player updates or closes it. */
@Composable
fun UpdateNotice(release: Release, onClose: () -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().background(Palette.Raised).heightIn(min = 52.dp).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            tr("Version ${release.version} is out", "নতুন version ${release.version} এসেছে"),
            style = Type.Label, color = Palette.Moonlight,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        TextButton({ download(context, release) }) { Text(tr("Download", "Download করো"), style = Type.Label) }
        IconButton(onClose) { AppIcon(R.drawable.ic_close, tr("Close notice", "Notice বন্ধ করো"), Palette.Haze, 20.dp) }
    }
}

/** The browser downloads the APK, and the player opens it from there. */
fun download(context: Context, release: Release) = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.url)))
} catch (_: ActivityNotFoundException) {
    Toast.makeText(context, release.url, Toast.LENGTH_LONG).show()
}
