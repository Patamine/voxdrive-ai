package com.voxdrive.ai.conversation

import org.junit.Assert.assertTrue
import org.junit.Test

class MessageSummarizerTest {

    @Test
    fun `empty list gives an honest answer`() {
        assertTrue(MessageSummarizer.summarize(emptyList()).contains("aucun message"))
    }

    @Test
    fun `groups by sender and includes the latest text`() {
        val summary = MessageSummarizer.summarize(
            listOf(
                MessageSummarizer.Message("Paul", "Salut"),
                MessageSummarizer.Message("Sophie", "Je suis en route"),
                MessageSummarizer.Message("Paul", "On se voit demain ?"),
            ),
        )
        assertTrue(summary.contains("Paul (2 messages)"))
        assertTrue(summary.contains("Sophie"))
        assertTrue(summary.contains("On se voit demain"))
    }
}
