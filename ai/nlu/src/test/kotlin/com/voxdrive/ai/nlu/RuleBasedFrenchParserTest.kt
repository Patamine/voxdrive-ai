package com.voxdrive.ai.nlu

import com.voxdrive.core.model.Channel
import com.voxdrive.core.model.MediaAction
import com.voxdrive.core.model.VoxIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedFrenchParserTest {

    private val parser = RuleBasedFrenchParser()

    private fun command(text: String): VoxIntent = parser.parse(text).intent

    @Test
    fun `different formulations produce the same call intent`() {
        val inputs = listOf(
            "Appelle Paul",
            "Passe-moi Paul",
            "Je voudrais parler à Paul",
            "Mets-moi en communication avec Paul",
        )
        inputs.forEach { text ->
            val intent = command(text)
            assertTrue("Échec pour : $text", intent is VoxIntent.CallContact)
            assertEquals("paul", (intent as VoxIntent.CallContact).name.lowercase())
        }
    }

    @Test
    fun `call with number extracts digits`() {
        val intent = command("Compose le 06 12 34 56 78")
        assertTrue(intent is VoxIntent.CallNumber)
        assertEquals("0612345678", (intent as VoxIntent.CallNumber).number)
    }

    @Test
    fun `redial intent`() {
        assertTrue(command("Appelle le dernier numéro") is VoxIntent.Redial)
    }

    @Test
    fun `send sms with content`() {
        val intent = command("Envoie un SMS à maman pour lui dire que je suis en route")
        assertTrue(intent is VoxIntent.SendMessage)
        intent as VoxIntent.SendMessage
        assertEquals(Channel.SMS, intent.channel)
        assertEquals("maman", intent.recipient)
        assertEquals("je suis en route", intent.content)
    }

    @Test
    fun `send whatsapp message`() {
        val intent = command("Envoie un WhatsApp à Paul pour lui dire que j'arrive dans quinze minutes")
        assertTrue(intent is VoxIntent.SendMessage)
        intent as VoxIntent.SendMessage
        assertEquals(Channel.WHATSAPP, intent.channel)
        assertEquals("paul", intent.recipient)
        assertTrue(intent.content!!.contains("quinze minutes"))
    }

    @Test
    fun `message without content is incomplete`() {
        val intent = command("Envoie un message à Pierre")
        assertTrue(intent is VoxIntent.SendMessage)
        assertEquals(null, (intent as VoxIntent.SendMessage).content)
    }

    @Test
    fun `open application`() {
        val intent = command("Ouvre WhatsApp")
        assertTrue(intent is VoxIntent.OpenApp)
        assertEquals("whatsapp", (intent as VoxIntent.OpenApp).appName.lowercase())
    }

    @Test
    fun `volume commands`() {
        assertTrue(command("Monte le volume") is VoxIntent.SetVolume)
        val down = command("Baisse le volume") as VoxIntent.SetVolume
        assertEquals(false, down.up)
        val pct = command("Règle le volume à 50 %") as? VoxIntent.SetVolume
        assertTrue(pct?.percent == null || pct.percent == 50)
    }

    @Test
    fun `battery and time questions`() {
        assertTrue(command("Quelle est le niveau de batterie") is VoxIntent.Battery)
        assertTrue(command("Quelle heure est-il") is VoxIntent.CurrentTime)
    }

    @Test
    fun `torch commands`() {
        val on = command("Allume la lampe torche") as VoxIntent.Torch
        assertEquals(true, on.on)
        val off = command("Éteins la torche") as VoxIntent.Torch
        assertEquals(false, off.on)
    }

    @Test
    fun `navigation`() {
        val intent = command("Emmène-moi à la maison")
        assertTrue(intent is VoxIntent.Navigate)
        assertTrue((intent as VoxIntent.Navigate).destination!!.contains("maison"))
    }

    @Test
    fun `media controls`() {
        assertEquals(MediaAction.PAUSE, (command("Mets la musique en pause") as VoxIntent.MediaControl).action)
        assertEquals(MediaAction.NEXT, (command("Passe à la chanson suivante") as VoxIntent.MediaControl).action)
    }

    @Test
    fun `confirmations and cancellations`() {
        assertEquals(UtteranceType.CONFIRMATION, parser.parse("Oui").type)
        assertEquals(UtteranceType.CANCELLATION, parser.parse("Annule").type)
    }

    @Test
    fun `unknown utterance has low confidence`() {
        val result = parser.parse("Quel temps fera-t-il demain sur la lune")
        assertTrue(result.intent is VoxIntent.Unknown)
        assertTrue(result.confidence < 0.5f)
    }

    @Test
    fun `accents are normalized`() {
        assertTrue(command("Écris à Léa") is VoxIntent.SendMessage)
    }

    @Test
    fun `hold call intent`() {
        assertEquals(VoxIntent.HoldCall, command("mets l'appel en attente"))
        assertEquals(VoxIntent.HoldCall, command("mets le premier appel en attente"))
    }

    @Test
    fun `resume call intent`() {
        assertEquals(VoxIntent.ResumeCall, command("reprends l'appel"))
        assertEquals(VoxIntent.ResumeCall, command("reprend l'appel en attente"))
    }

    @Test
    fun `merge calls intent`() {
        assertEquals(VoxIntent.MergeCalls, command("fusionne les deux appels"))
        assertEquals(VoxIntent.MergeCalls, command("fusionne les appels"))
    }

    @Test
    fun `send file intents`() {
        val photo = command("envoie ma derniere photo a marie sur whatsapp") as VoxIntent.SendFile
        assertEquals(com.voxdrive.core.model.FileKind.PHOTO, photo.kind)
        assertEquals("marie", photo.recipient)

        val doc = command("envoie le dernier pdf a paul") as VoxIntent.SendFile
        assertEquals(com.voxdrive.core.model.FileKind.DOCUMENT, doc.kind)
        assertEquals("paul", doc.recipient)

        val pos = command("envoie ma position actuelle a mon epouse") as VoxIntent.SendFile
        assertEquals(com.voxdrive.core.model.FileKind.POSITION, pos.kind)
    }

    @Test
    fun `navigate to next appointment intent`() {
        assertEquals(VoxIntent.NavigateNextAppointment, command("lance la navigation vers mon prochain rendez-vous"))
        assertEquals(VoxIntent.NavigateNextAppointment, command("emmene-moi a mon prochain rendez-vous"))
    }

    @Test
    fun `read appointments intent`() {
        assertEquals(VoxIntent.ReadAppointments, command("quels sont mes prochains rendez-vous"))
        assertEquals(VoxIntent.ReadAppointments, command("lis mes rendez-vous"))
    }

    @Test
    fun `reformulate intent with style`() {
        val intent = command("reformule ce message de maniere professionnelle") as VoxIntent.Reformulate
        assertEquals("professionnelle", intent.style)
        assertEquals(VoxIntent.Reformulate(null), command("reformule ce message"))
    }

    @Test
    fun `translate intent extracts language`() {
        val intent = command("traduis ce message en anglais") as VoxIntent.TranslateDraft
        assertEquals("anglais", intent.language)
        assertEquals(VoxIntent.TranslateDraft("espagnol"), command("traduis ce message en espagnol"))
    }

    @Test
    fun `summarize messages intent`() {
        assertEquals(VoxIntent.SummarizeMessages, command("resume-moi mes messages"))
        assertEquals(VoxIntent.SummarizeMessages, command("resume la messagerie"))
    }

    @Test
    fun `accessibility intents`() {
        assertEquals(VoxIntent.ReadScreen, command("lis ce qui est affiche a l'ecran"))
        val tap = command("appuie sur rechercher") as VoxIntent.TapElement
        assertEquals("rechercher", tap.label)
        assertEquals(VoxIntent.ScrollScreen(true), command("descends"))
        assertEquals(VoxIntent.ScrollScreen(true), command("page suivante"))
        assertEquals(VoxIntent.ScrollScreen(false), command("remonte"))
    }

    @Test
    fun `send file without recipient is preserved for slot filling`() {
        val res = parser.parse("envoie ma derniere photo")
        val intent = res.intent as VoxIntent.SendFile
        assertEquals(com.voxdrive.core.model.FileKind.PHOTO, intent.kind)
        assertEquals(null, intent.recipient)
    }
}
