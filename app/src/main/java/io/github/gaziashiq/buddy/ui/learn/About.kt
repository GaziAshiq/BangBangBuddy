package io.github.gaziashiq.buddy.ui.learn

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gaziashiq.buddy.data.Updates
import io.github.gaziashiq.buddy.ui.DEVELOPER
import io.github.gaziashiq.buddy.ui.EMAIL
import io.github.gaziashiq.buddy.ui.LocalFeedback
import io.github.gaziashiq.buddy.ui.Palette
import io.github.gaziashiq.buddy.ui.PortraitShape
import io.github.gaziashiq.buddy.ui.Type
import io.github.gaziashiq.buddy.ui.download
import io.github.gaziashiq.buddy.ui.openLink
import io.github.gaziashiq.buddy.ui.tr
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PROFILES = listOf(
    "GitHub" to "https://github.com/GaziAshiq",
    "Instagram" to "https://www.instagram.com/gazi__ashiq/",
    "X (Twitter)" to "https://x.com/gazi__ashiq",
)

/** Feedback, sharing the app, who made it, and who did not. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun About(updates: Updates, onShare: () -> Unit, counting: (@Composable () -> Unit)?) {
    val context = LocalContext.current
    val feedback = LocalFeedback.current
    val update by updates.available.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading(tr("Tell us what you think", "মতামত দাও"))
        Text(
            tr("Found a problem or a mistake, or have an idea? Write to $DEVELOPER.", "কোনো সমস্যা বা ভুল পেয়েছ, নাকি নতুন আইডিয়া আছে? $DEVELOPER-কে জানাও।"),
            style = Type.Text, color = Palette.Haze,
        )
        Button({ feedback(null) }, Modifier.heightIn(min = 50.dp), shape = PortraitShape) {
            Text(tr("Write feedback", "মতামত লেখো"), style = Type.Label)
        }
        Heading(tr("Share with friends", "বন্ধুদের সাথে share করো"))
        Text(
            tr(
                "Sends the app itself, so Quick Share works without internet. Your friend opens the file to install it, and needs internet the first time they use the app.",
                "App-টাই পাঠানো হয়, তাই Quick Share-এ internet লাগে না। বন্ধু file-টা খুলে install করবে, তবে প্রথমবার app চালাতে তার internet লাগবে।",
            ),
            style = Type.Text, color = Palette.Haze,
        )
        Button(onShare, Modifier.heightIn(min = 50.dp), shape = PortraitShape) {
            Text(tr("Share app", "App share করো"), style = Type.Label)
        }
        counting?.let {
            Heading(tr("Anonymous count", "কতজন চালায়, তার হিসাব"))
            it()
        }
        Heading(tr("About", "App সম্পর্কে"))
        Text("Version ${updates.installed}", style = Type.Text, color = Palette.Moonlight)
        update?.let { Go(tr("Download version ${it.version}", "Version ${it.version} download করো")) { download(context, it) } }
        Text(tr("Developed by $DEVELOPER", "বানিয়েছে $DEVELOPER"), style = Type.Text, color = Palette.Moonlight)
        Contact(EMAIL, tr("Write an email", "Email লেখো")) { openLink(context, "mailto:$EMAIL?subject=BangBangBuddy", EMAIL) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            PROFILES.forEach { (name, url) -> Contact(name, tr("Open $name", "$name খোলো")) { openLink(context, url) } }
        }
        Text(
            tr(
                "BangBangBuddy is a free fan app. It is not made, checked or supported by Moonton. " +
                    "Heroes, items, names and pictures belong to Moonton.",
                "BangBangBuddy একটা free fan app। এটা Moonton-এর বানানো বা approve করা না। " +
                    "Hero, item, নাম আর ছবি সবই Moonton-এর।",
            ),
            style = Type.Small, color = Palette.Haze,
        )
    }
}

@Composable
private fun Contact(text: String, action: String, onClick: () -> Unit) = Text(
    text, style = Type.Label, color = Palette.Sunrise,
    modifier = Modifier.clip(PortraitShape).clickable(onClickLabel = action, role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp).padding(vertical = 14.dp),
)

/** Opens Android's share menu with this app's own APK. Further taps are ignored until the file is ready. */
@Composable
internal fun rememberShareApp(): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val failed = tr("Could not prepare the app. Free some space, then try again.", "App share করা গেল না। Phone-এ একটু জায়গা খালি করে আবার চেষ্টা করো।")
    var busy by remember { mutableStateOf(false) }
    return {
        if (!busy) {
            busy = true
            scope.launch {
                try {
                    context.startActivity(shareIntent(context, withContext(Dispatchers.IO) { copyOfApp(context) }))
                } catch (_: IOException) {
                    Toast.makeText(context, failed, Toast.LENGTH_LONG).show()
                } finally {
                    busy = false
                }
            }
        }
    }
}

/** Android names the installed file `base.apk` and keeps it where other apps may not look. */
private fun copyOfApp(context: Context): File {
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    val folder = File(context.cacheDir, "share").apply { mkdirs() }
    val copy = File(folder, "BangBangBuddy-$version.apk")
    folder.listFiles()?.filter { it != copy }?.forEach { it.delete() }
    return File(context.applicationInfo.sourceDir).copyTo(copy, overwrite = true)
}

private fun shareIntent(context: Context, app: File): Intent {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", app)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/vnd.android.package-archive")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(app.name, uri)
    return Intent.createChooser(send, null)
}
