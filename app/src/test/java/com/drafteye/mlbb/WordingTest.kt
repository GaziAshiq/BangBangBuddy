package com.drafteye.mlbb

import com.drafteye.mlbb.data.Dataset
import com.drafteye.mlbb.data.OfficialParser
import com.drafteye.mlbb.ui.signed
import com.drafteye.mlbb.ui.skillText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class WordingTest {
    @Test
    fun coloursMarkedText() {
        val text = skillText("Deals 300<font color=\"fba51f\"> (+0.5)</font> damage</font>.")
        assertEquals("Deals 300 (+0.5) damage.", text.text)
        assertEquals(1, text.spanStyles.size)
    }

    @Test
    fun noOfficialDescriptionLeaksMarkup() {
        val guides = OfficialParser.guides(File(SEED_DIR, "${Dataset.guides.key}.json").readText())
        guides.values.flatMap { it.forms.flatten() }.forEach { assertFalse(it.name, '<' in skillText(it.description).text) }
    }

    @Test
    fun signsChanges() {
        assertEquals("+1.3", signed(1.26))
        assertEquals("0.0", signed(-0.04))
        assertEquals("0.0", signed(0.0))
        assertEquals("\u22120.4", signed(-0.42))
    }
}
