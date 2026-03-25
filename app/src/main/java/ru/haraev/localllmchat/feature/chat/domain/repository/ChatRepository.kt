package ru.haraev.localllmchat.feature.chat.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.haraev.localllmchat.feature.chat.domain.model.ChatMessage

interface ChatRepository {
    suspend fun loadModel(modelPath: String)
    fun sendMessage(prompt: String, history: List<ChatMessage>): Flow<String>
    fun stopGeneration()
    suspend fun releaseModel()
    fun isModelLoaded(): Boolean
}
