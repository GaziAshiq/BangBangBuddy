package io.github.gaziashiq.buddy

import io.github.gaziashiq.buddy.data.Feedback
import io.github.gaziashiq.buddy.data.Feedback.Kind
import java.net.URI
import java.net.URLDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackTest {
    private fun part(link: String, name: String) =
        URLDecoder.decode(link.substringAfter("?").split("&").first { it.startsWith("$name=") }.substringAfter("="), "UTF-8")

    @Test fun saysWhatItIsAboutAndKeepsTheWords() {
        val feedback = Feedback(Kind.MISTAKE, " Skill 2 ভুল & 50% + \"পুরনো\"\nঠিক করো ", "Fanny, Skills", "BangBangBuddy 1.2.0")
        val body = "Skill 2 ভুল & 50% + \"পুরনো\"\nঠিক করো\n\nAbout: Fanny, Skills\nBangBangBuddy 1.2.0"
        assertEquals("Mistake: Fanny, Skills", feedback.subject)
        assertEquals(body, feedback.text)
        val email = feedback.email("a@b.c")
        assertTrue(email.startsWith("mailto:a@b.c?"))
        assertTrue("email apps show a plus as a plus", '+' !in email)
        assertEquals(body, part(email, "body").replace("\r\n", "\n"))
        assertEquals(body, part(feedback.issue()!!, "body"))
        URI(email); URI(feedback.issue()!!)
    }

    @Test fun leavesOutWhatThePlayerLeavesOut() = assertEquals("Add dark mode", Feedback(Kind.IDEA, "Add dark mode", null, null).text)

    @Test fun longTextDoesNotGoIntoALink() {
        val feedback = Feedback(Kind.IDEA, "ক".repeat(1000), null, null)
        assertNull(feedback.issue())
        assertEquals("Idea", part(feedback.emptyIssue(), "title"))
    }
}
