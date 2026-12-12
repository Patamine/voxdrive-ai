package com.voxdrive.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "voxdrive_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val wakeWord = stringPreferencesKey("wake_word")
        val wakeWordEnabled = booleanPreferencesKey("wake_word_enabled")
        val drivingMode = booleanPreferencesKey("driving_mode")
        val autoReplyEnabled = booleanPreferencesKey("auto_reply_enabled")
        val autoReplyText = stringPreferencesKey("auto_reply_text")
        val cloudAiConsent = booleanPreferencesKey("cloud_ai_consent")
        val keepHistory = booleanPreferencesKey("keep_history")
        val speechRate = floatPreferencesKey("speech_rate")
        val priorityContacts = stringSetPreferencesKey("priority_contacts")
        val favoriteContacts = stringSetPreferencesKey("favorite_contacts")
        val registeredBtDevices = stringSetPreferencesKey("registered_bt_devices")
        val language = stringPreferencesKey("language")
        val homeAddress = stringPreferencesKey("home_address")
        val workAddress = stringPreferencesKey("work_address")
        val customCommands = stringSetPreferencesKey("custom_commands")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            wakeWord = prefs[Keys.wakeWord] ?: "Hey Vox",
            wakeWordEnabled = prefs[Keys.wakeWordEnabled] ?: false,
            drivingModeEnabled = prefs[Keys.drivingMode] ?: false,
            autoReplyEnabled = prefs[Keys.autoReplyEnabled] ?: false,
            autoReplyText = prefs[Keys.autoReplyText]
                ?: "Je suis actuellement au volant. Je vous répondrai dès que possible.",
            cloudAiConsent = prefs[Keys.cloudAiConsent] ?: false,
            keepHistory = prefs[Keys.keepHistory] ?: true,
            speechRate = prefs[Keys.speechRate] ?: 1.0f,
            priorityContacts = prefs[Keys.priorityContacts] ?: emptySet(),
            favoriteContacts = prefs[Keys.favoriteContacts] ?: emptySet(),
            registeredBluetoothDevices = prefs[Keys.registeredBtDevices] ?: emptySet(),
            languageTag = prefs[Keys.language] ?: "fr-FR",
            homeAddress = prefs[Keys.homeAddress] ?: "",
            workAddress = prefs[Keys.workAddress] ?: "",
            customCommands = (prefs[Keys.customCommands] ?: emptySet())
                .mapNotNull { entry ->
                    entry.split(">", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
                }
                .toMap(),
        )
    }

    suspend fun setWakeWord(value: String) = edit { it[Keys.wakeWord] = value }
    suspend fun setWakeWordEnabled(value: Boolean) = edit { it[Keys.wakeWordEnabled] = value }
    suspend fun setDrivingMode(value: Boolean) = edit { it[Keys.drivingMode] = value }
    suspend fun setAutoReplyEnabled(value: Boolean) = edit { it[Keys.autoReplyEnabled] = value }
    suspend fun setAutoReplyText(value: String) = edit { it[Keys.autoReplyText] = value }
    suspend fun setCloudAiConsent(value: Boolean) = edit { it[Keys.cloudAiConsent] = value }
    suspend fun setKeepHistory(value: Boolean) = edit { it[Keys.keepHistory] = value }
    suspend fun setSpeechRate(value: Float) = edit { it[Keys.speechRate] = value }
    suspend fun setPriorityContacts(value: Set<String>) = edit { it[Keys.priorityContacts] = value }
    suspend fun setFavoriteContacts(value: Set<String>) = edit { it[Keys.favoriteContacts] = value }
    suspend fun registerBluetoothDevice(address: String) =
        edit { it[Keys.registeredBtDevices] = (it[Keys.registeredBtDevices] ?: emptySet()) + address }
    suspend fun setLanguage(value: String) = edit { it[Keys.language] = value }
    suspend fun setHomeAddress(value: String) = edit { it[Keys.homeAddress] = value }
    suspend fun setWorkAddress(value: String) = edit { it[Keys.workAddress] = value }
    suspend fun addCustomCommand(trigger: String, action: String) {
        edit { prefs ->
            val current = prefs[Keys.customCommands] ?: emptySet()
            prefs[Keys.customCommands] = current + "$trigger>$action"
        }
    }
    suspend fun removeCustomCommand(trigger: String) {
        edit { prefs ->
            val current = prefs[Keys.customCommands] ?: emptySet()
            prefs[Keys.customCommands] = current.filterNot { it.startsWith("$trigger>") }.toSet()
        }
    }

    suspend fun addNickname(contactName: String, nickname: String) {
        edit { prefs ->
            val current = prefs[Keys.favoriteContacts] ?: emptySet()
            prefs[Keys.favoriteContacts] = current + "$nickname>$contactName"
        }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }
}
