package com.voxdrive.ai.conversation

import com.voxdrive.ai.nlu.RuleBasedFrenchParser
import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.VoxIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test

class ConversationEngineTest {

    private lateinit var engine: ConversationEngine

    @Before
    fun setUp() {
        engine = ConversationEngine(RuleBasedFrenchParser())
    }

    @Test
    fun `multi-turn message flow`() {
        val step1 = runBlocking { engine.handle("Envoie un message à Pierre", ConversationContext()) }
        assertTrue(step1 is ConversationStep.AskInput)
        val step2 = runBlocking { engine.handle("Je serai là dans une heure", ConversationContext()) }
        assertTrue(step2 is ConversationStep.Confirm)
        val summary = (step2 as ConversationStep.Confirm).summary
        assertTrue(summary.lowercase().contains("pierre"))
        val step3 = runBlocking { engine.handle("Oui", ConversationContext()) }
        assertTrue(step3 is ConversationStep.Execute)
        val intent = (step3 as ConversationStep.Execute).intent
        assertTrue(intent is VoxIntent.SendMessage)
        intent as VoxIntent.SendMessage
        assertEquals("pierre", intent.recipient!!.lowercase())
        assertEquals("Je serai là dans une heure", intent.content)
    }

    @Test
    fun `full message flow with channel`() {
        runBlocking { engine.handle("Envoie un message", ConversationContext()) }
        val step = runBlocking { engine.handle("Sophie", ConversationContext()) }
        assertTrue(step is ConversationStep.AskInput)
        val confirm = runBlocking { engine.handle("J'arrive dans quinze minutes", ConversationContext()) }
        assertTrue(confirm is ConversationStep.Confirm)
        val exec = runBlocking { engine.handle("Oui", ConversationContext()) }
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("sophie", intent.recipient!!.lowercase())
    }

    @Test
    fun `cancellation clears pending state`() {
        runBlocking { engine.handle("Envoie un message à Pierre", ConversationContext()) }
        val step = runBlocking { engine.handle("Annule", ConversationContext()) }
        assertTrue(step is ConversationStep.Speak)
        val next = runBlocking { engine.handle("Oui", ConversationContext()) }
        assertTrue(next is ConversationStep.Speak)
    }

    @Test
    fun `correction removes last word`() {
        runBlocking { engine.handle("Envoie un message à Pierre", ConversationContext()) }
        runBlocking { engine.handle("Je serai là dans une heure demain", ConversationContext()) }
        val corrected = runBlocking { engine.handle("Annule le dernier mot", ConversationContext()) }
        assertTrue(corrected is ConversationStep.Speak)
        val exec = runBlocking { engine.handle("Oui", ConversationContext()) }
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("Je serai là dans une heure", intent.content)
    }

    @Test
    fun `reply uses last sender from context`() {
        val context = ConversationContext(lastSender = "Jacques", lastChannel = Channel.WHATSAPP)
        val step = runBlocking { engine.handle("Réponds-lui que je la rappelle dans dix minutes", context) }
        val exec = runBlocking { engine.handle("Oui", context) }
        assertTrue(exec is ConversationStep.Execute)
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("Jacques", intent.recipient)
        assertEquals(Channel.WHATSAPP, intent.channel)
    }

    @Test
    fun `driving mode defers long content when not stopped`() {
        val context = ConversationContext(driving = true, vehicleStopped = false)
        runBlocking { engine.handle("Envoie un message à Pierre", context) }
        val step = runBlocking {
            engine.handle(
                "Voici un très long message que je ne devrais certainement pas dicter en conduisant car il dépasse largement la limite de longueur autorisée pour un envoi sécurisé au volant",
                context,
            )
        }
        assertTrue(step is ConversationStep.Speak)
    }

    @Test
    fun `unknown command is answered with explanation`() {
        val step = runBlocking { engine.handle("Quel temps fera-t-il demain", ConversationContext()) }
        assertTrue(step is ConversationStep.Speak)
    }


    @Test
    fun `reformulate rewrites the pending draft`() {
        runBlocking { engine.handle("envoie un message a pierre", ConversationContext()) }
        runBlocking { engine.handle("je suis en retard", ConversationContext()) }
        val step = runBlocking { engine.handle("reformule de maniere professionnelle", ConversationContext()) }
        assertTrue(step is ConversationStep.Speak)
        assertTrue((step as ConversationStep.Speak).text.contains("Bonjour"))
        val confirm = runBlocking { engine.handle("oui", ConversationContext()) }
        assertTrue(confirm is ConversationStep.Execute)
        val intent = (confirm as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertTrue(intent.content!!.startsWith("Bonjour"))
    }

    @Test
    fun `translate resolves the pending draft content`() {
        runBlocking { engine.handle("envoie un message a pierre", ConversationContext()) }
        runBlocking { engine.handle("je serai la dans une heure", ConversationContext()) }
        val step = runBlocking { engine.handle("traduis ce message en anglais", ConversationContext()) }
        assertTrue(step is ConversationStep.Execute)
        val intent = (step as ConversationStep.Execute).intent as VoxIntent.TranslateDraft
        assertEquals("je serai la dans une heure", intent.content)
    }

    @Test
    fun `ambiguity resolver maps follow-up to a call`() {
        val engine = ConversationEngine(
            RuleBasedFrenchParser(),
            ambiguityResolver = { answer -> if (answer == "le premier") "Sophie Dupont" else null },
        )
        val confirm = runBlocking { engine.handle("le premier", ConversationContext()) }
        assertTrue(confirm is ConversationStep.Confirm)
        val step = runBlocking { engine.handle("oui", ConversationContext()) }
        assertTrue(step is ConversationStep.Execute)
        assertEquals("sophie dupont", ((step as ConversationStep.Execute).intent as VoxIntent.CallContact).name)
    }
}
