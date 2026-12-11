package com.voxdrive.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class HistoryEntry(
    val utterance: String,
    val intentName: String,
    val outcome: String,
    val timestamp: Long,
)

@Singleton
class HistoryRepository @Inject constructor(
    private val database: VoxDatabase,
    private val settingsRepository: SettingsRepository,
) {
    private val dao = database.commandHistoryDao()

    fun observeRecent(): Flow<List<HistoryEntry>> =
        dao.observeRecent().map { list -> list.map { HistoryEntry(it.utterance, it.intentName, it.outcome, it.timestamp) } }

    suspend fun record(utterance: String, intentName: String, outcome: String) {
        val keep = runCatching { settingsRepository.settings.first().keepHistory }.getOrNull() ?: true
        if (keep) {
            dao.insert(CommandHistoryEntity(utterance = utterance, intentName = intentName, outcome = outcome, timestamp = System.currentTimeMillis()))
        }
    }

    suspend fun clearAll() = dao.clearAll()
}
