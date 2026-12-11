package com.voxdrive.voice.engine

import kotlinx.coroutines.flow.StateFlow

/**
 * Détection locale du mot-clé. L'implémentation de référence s'appuie sur
 * Picovoice Porcupine (clé d'accès personnelle requise, voir docs/COSTS.md).
 * Tant qu'aucune clé n'est configurée, la détection reste désactivée et
 * l'assistant s'active par la notification, le bouton ou le Bluetooth.
 * Aucune compromission du verrouillage ni des indicateurs du micro n'est effectuée.
 */
interface WakeWordDetector {
    val detected: StateFlow<String?>

    val isAvailable: Boolean

    fun start(keyword: String)
    fun stop()
}
