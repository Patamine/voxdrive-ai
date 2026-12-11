package com.voxdrive.voice.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * État par défaut : détection de mot-clé non configurée. L'application reste
 * activable par la notification permanente, le bouton à l'écran, le kit
 * mains libres Bluetooth et le mode conduite automatique.
 */
@Singleton
class UnavailableWakeWordDetector @Inject constructor() : WakeWordDetector {

    private val _detected = MutableStateFlow<String?>(null)
    override val detected: StateFlow<String?> = _detected.asStateFlow()

    override val isAvailable: Boolean = false

    override fun start(keyword: String) {
        _detected.value = null
    }

    override fun stop() {
        _detected.value = null
    }
}
