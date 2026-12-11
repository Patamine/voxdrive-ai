package com.voxdrive.feature.driving

import com.voxdrive.core.data.SettingsRepository
import com.voxdrive.core.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mode conduite : activé manuellement ou automatiquement à la connexion à
 * un véhicule Bluetooth enregistré (détection dans l'application). Il
 * réduit les interactions longues, filtre les notifications et délègue
 * la lecture des messages prioritaires.
 */
@Singleton
class DrivingModeManager @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    private val _driving = MutableStateFlow(false)
    val driving: StateFlow<Boolean> = _driving.asStateFlow()

    private val _vehicleStopped = MutableStateFlow(true)
    val vehicleStopped: StateFlow<Boolean> = _vehicleStopped.asStateFlow()

    private val _settings = MutableStateFlow(UserSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun start(scope: CoroutineScope) {
        scope.launch {
            settingsRepository.settings.collect { _settings.value = it }
        }
        _driving.value = _settings.value.drivingModeEnabled
    }

    fun setDriving(active: Boolean) {
        _driving.value = active
    }

    fun setVehicleStopped(stopped: Boolean) {
        _vehicleStopped.value = stopped
    }

    suspend fun registerVehicle(address: String) {
        settingsRepository.registerBluetoothDevice(address)
    }

    fun shouldAutoReply(): Boolean = _driving.value && _settings.value.autoReplyEnabled

    fun autoReplyText(): String = _settings.value.autoReplyText

    fun isPrioritySender(sender: String): Boolean =
        _settings.value.priorityContacts.any { priority ->
            sender.contains(priority, ignoreCase = true)
        }
}
