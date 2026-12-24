package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Release
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    private val apk = "https://github.com/GaziAshiq/BangBangBuddy/releases/download/v1.0.10/BangBangBuddy-1.0.10.apk"

    private fun reply(tag: String, vararg urls: String) =
        """{"tag_name":"$tag","draft":false,"assets":[${urls.joinToString { """{"name":"x","browser_download_url":"$it"}""" }}]}"""

    @Test fun readsTheNewestRelease() = assertEquals(Release("1.0.10", apk), Release.parse(reply("v1.0.10", apk)))

    @Test fun comparesVersionsAsNumbers() {
        val release = Release("1.0.10", apk)
        assertTrue(release.isNewerThan("1.0.9"))
        assertTrue(Release("1.1", apk).isNewerThan("1.0.10"))
        assertFalse(release.isNewerThan("1.0.10"))
        assertFalse(release.isNewerThan("1.1"))
        assertFalse(Release("1.1", apk).isNewerThan("1.1.0"))
        assertFalse(release.isNewerThan("dev"))
    }

    @Test fun ignoresRepliesItCannotUse() {
        assertNull("no APK yet", Release.parse(reply("v1.0.10")))
        assertNull("APK from somewhere else", Release.parse(reply("v1.0.10", "https://example.com/BangBangBuddy.apk")))
        assertNull("not a version", Release.parse(reply("beta", apk)))
        assertNull("not a release", Release.parse("""{"message":"Not Found"}"""))
        assertNull("not JSON", Release.parse("<html>"))
    }
}
