package ru.haraev.localllmchat.feature.model_selection.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel

interface ModelRepository {
    suspend fun getAvailableModels(): List<LlmModel>
    fun getDownloadedModels(): List<LlmModel>
    fun downloadModel(model: LlmModel): Flow<DownloadProgress>
    fun cancelDownload()
    suspend fun deleteModel(model: LlmModel)
}

sealed interface DownloadProgress {
    data class Downloading(val bytesRead: Long, val totalBytes: Long) : DownloadProgress
    data class Completed(val localPath: String) : DownloadProgress
    data class Failed(val error: Throwable) : DownloadProgress
}
