package com.voxdrive.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voxdrive.app.voice.VoxVoiceService
import com.voxdrive.app.voice.VoiceOrchestrator
import com.voxdrive.core.data.SettingsRepository
import com.voxdrive.core.model.AssistantState
import com.voxdrive.core.permissions.CapabilityInspector
import com.voxdrive.core.permissions.CapabilityReport
import com.voxdrive.core.permissions.PermissionChecker
import com.voxdrive.core.permissions.VoxPermission
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    application: Application,
    private val orchestrator: VoiceOrchestrator,
    private val settingsRepository: SettingsRepository,
    private val callController: com.voxdrive.feature.telephony.CallController,
) : AndroidViewModel(application) {

    val state: StateFlow<AssistantState> = orchestrator.state
    val transcript: StateFlow<String> = orchestrator.transcript
    val response: StateFlow<String> = orchestrator.response

    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, com.voxdrive.core.data.UserSettings())

    private val _capabilities = MutableStateFlow<CapabilityReport?>(null)
    val capabilities: StateFlow<CapabilityReport?> = _capabilities.asStateFlow()

    init {
        orchestrator.start(viewModelScope)
    }

    fun micGranted(): Boolean =
        PermissionChecker.isGranted(getApplication(), VoxPermission.MICROPHONE)

    fun refreshCapabilities() {
        _capabilities.value = CapabilityInspector.inspect(getApplication())
    }

    fun dialerRoleRequestIntent(): android.content.Intent? = callController.createDialerRoleRequestIntent()

    fun startService() {
        val context = getApplication<Application>()
        context.startForegroundService(
            android.content.Intent(context, VoxVoiceService::class.java),
        )
    }

    fun listen() {
        if (!micGranted()) return
        startService()
        orchestrator.startListening()
    }

    fun stopListening() = orchestrator.stopListening()

    fun stopService() {
        val context = getApplication<Application>()
        context.startService(
            android.content.Intent(context, VoxVoiceService::class.java)
                .setAction(VoxVoiceService.ACTION_STOP),
        )
    }

    fun setDriving(on: Boolean) {
        viewModelScope.launch { settingsRepository.setDrivingMode(on) }
    }

    fun setWakeWordEnabled(on: Boolean) {
        viewModelScope.launch { settingsRepository.setWakeWordEnabled(on) }
    }

    fun setCloudAiConsent(on: Boolean) {
        viewModelScope.launch { settingsRepository.setCloudAiConsent(on) }
    }

    fun setAutoReply(on: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoReplyEnabled(on) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsRepository.setSpeechRate(rate) }
    }

    fun addCustomCommand(trigger: String, action: String) {
        if (trigger.isBlank() || action.isBlank()) return
        viewModelScope.launch { settingsRepository.addCustomCommand(trigger.trim().lowercase(), action.trim()) }
    }

    fun removeCustomCommand(trigger: String) {
        viewModelScope.launch { settingsRepository.removeCustomCommand(trigger) }
    }

    fun clearHistory() {
        viewModelScope.launch { settingsRepository.setKeepHistory(true) }
    }
}
