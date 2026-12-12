package com.voxdrive.ai.conversation

import com.voxdrive.ai.nlu.RuleBasedFrenchParser
import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.VoxIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val step1 = engine.handle("Envoie un message à Pierre", ConversationContext())
        assertTrue(step1 is ConversationStep.AskInput)
        val step2 = engine.handle("Je serai là dans une heure", ConversationContext())
        assertTrue(step2 is ConversationStep.Confirm)
        val summary = (step2 as ConversationStep.Confirm).summary
        assertTrue(summary.lowercase().contains("pierre"))
        val step3 = engine.handle("Oui", ConversationContext())
        assertTrue(step3 is ConversationStep.Execute)
        val intent = (step3 as ConversationStep.Execute).intent
        assertTrue(intent is VoxIntent.SendMessage)
        intent as VoxIntent.SendMessage
        assertEquals("pierre", intent.recipient!!.lowercase())
        assertEquals("Je serai là dans une heure", intent.content)
    }

    @Test
    fun `full message flow with channel`() {
        engine.handle("Envoie un message", ConversationContext())
        val step = engine.handle("Sophie", ConversationContext())
        assertTrue(step is ConversationStep.AskInput)
        val confirm = engine.handle("J'arrive dans quinze minutes", ConversationContext())
        assertTrue(confirm is ConversationStep.Confirm)
        val exec = engine.handle("Oui", ConversationContext())
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("sophie", intent.recipient!!.lowercase())
    }

    @Test
    fun `cancellation clears pending state`() {
        engine.handle("Envoie un message à Pierre", ConversationContext())
        val step = engine.handle("Annule", ConversationContext())
        assertTrue(step is ConversationStep.Speak)
        val next = engine.handle("Oui", ConversationContext())
        assertTrue(next is ConversationStep.Speak)
    }

    @Test
    fun `correction removes last word`() {
        engine.handle("Envoie un message à Pierre", ConversationContext())
        engine.handle("Je serai là dans une heure demain", ConversationContext())
        val corrected = engine.handle("Annule le dernier mot", ConversationContext())
        assertTrue(corrected is ConversationStep.Speak)
        val exec = engine.handle("Oui", ConversationContext())
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("Je serai là dans une heure", intent.content)
    }

    @Test
    fun `reply uses last sender from context`() {
        val context = ConversationContext(lastSender = "Jacques", lastChannel = Channel.WHATSAPP)
        val step = engine.handle("Réponds-lui que je la rappelle dans dix minutes", context)
        val exec = engine.handle("Oui", context)
        assertTrue(exec is ConversationStep.Execute)
        val intent = (exec as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertEquals("Jacques", intent.recipient)
        assertEquals(Channel.WHATSAPP, intent.channel)
    }

    @Test
    fun `driving mode defers long content when not stopped`() {
        val context = ConversationContext(driving = true, vehicleStopped = false)
        engine.handle("Envoie un message à Pierre", context)
        val step = engine.handle(
            "Voici un très long message que je ne devrais certainement pas dicter en conduisant car il dépasse largement la limite de longueur autorisée pour un envoi sécurisé au volant",
            context,
        )
        assertTrue(step is ConversationStep.Speak)
    }

    @Test
    fun `unknown command is answered with explanation`() {
        val step = engine.handle("Quel temps fera-t-il demain", ConversationContext())
        assertTrue(step is ConversationStep.Speak)
    }


    @Test
    fun `reformulate rewrites the pending draft`() {
        engine.handle("envoie un message a pierre", ConversationContext())
        engine.handle("je suis en retard", ConversationContext())
        val step = engine.handle("reformule de maniere professionnelle", ConversationContext())
        assertTrue(step is ConversationStep.Speak)
        assertTrue((step as ConversationStep.Speak).text.contains("Bonjour"))
        val confirm = engine.handle("oui", ConversationContext())
        assertTrue(confirm is ConversationStep.Execute)
        val intent = (confirm as ConversationStep.Execute).intent as VoxIntent.SendMessage
        assertTrue(intent.content!!.startsWith("Bonjour"))
    }

    @Test
    fun `translate resolves the pending draft content`() {
        engine.handle("envoie un message a pierre", ConversationContext())
        engine.handle("je serai la dans une heure", ConversationContext())
        val step = engine.handle("traduis ce message en anglais", ConversationContext())
        assertTrue(step is ConversationStep.Execute)
        val intent = (step as ConversationStep.Execute).intent as VoxIntent.TranslateDraft
        assertEquals("je serai la dans une heure", intent.content)
    }

    @Test
    fun `ambiguity resolver maps follow-up to a call`() {
        val engine = ConversationEngine(RuleBasedFrenchParser()) { answer ->
            if (answer == "le premier") "Sophie Dupont" else null
        }
        val confirm = engine.handle("le premier", ConversationContext())
        assertTrue(confirm is ConversationStep.Confirm)
        val step = engine.handle("oui", ConversationContext())
        assertTrue(step is ConversationStep.Execute)
        assertEquals("sophie dupont", ((step as ConversationStep.Execute).intent as VoxIntent.CallContact).name)
    }
}
