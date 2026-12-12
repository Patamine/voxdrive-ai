package com.voxdrive.ai.conversation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextRefinerTest {

    @Test
    fun `adds capital and final punctuation by default`() {
        assertEquals("J'arrive dans 15 minutes.", TextRefiner.refine("j'arrive dans 15 minutes", null))
    }

    @Test
    fun `professional style wraps the content`() {
        val result = TextRefiner.refine("j'arrive dans 15 minutes", "professionnel")
        assertTrue(result.startsWith("Bonjour,"))
        assertTrue(result.endsWith("Cordialement."))
        assertTrue(result.contains("J'arrive dans 15 minutes."))
    }

    @Test
    fun `short style keeps only the first sentence`() {
        val result = TextRefiner.refine("Je suis en route. J'arrive vers midi. Bonne journée.", "plus court")
        assertEquals("Je suis en route.", result)
    }

    @Test
    fun `polite style adds a closing formula`() {
        val result = TextRefiner.refine("Peux-tu m'apporter le colis", "plus poli")
        assertTrue(result.contains("s'il vous plaît") || result.contains("Merci"))
    }
}
