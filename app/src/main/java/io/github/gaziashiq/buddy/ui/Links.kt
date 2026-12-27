package io.github.gaziashiq.buddy.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

const val DEVELOPER = "Gazi Ashiq"
const val EMAIL = "gaziashiq.dev@gmail.com"

/** Opens an address in its own app or the browser, or shows [address] when the phone has neither. */
fun openLink(context: Context, link: String, address: String = link) {
    val uri = Uri.parse(link)
    val action = if (uri.scheme == "mailto") Intent.ACTION_SENDTO else Intent.ACTION_VIEW
    try {
        context.startActivity(Intent(action, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, address, Toast.LENGTH_LONG).show()
    }
}
