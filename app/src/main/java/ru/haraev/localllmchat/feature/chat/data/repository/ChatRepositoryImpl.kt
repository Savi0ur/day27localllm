package ru.haraev.localllmchat.feature.chat.data.repository

import kotlinx.coroutines.flow.Flow
import ru.haraev.localllmchat.feature.chat.data.inference.MediaPipeLlmInference
import ru.haraev.localllmchat.feature.chat.domain.model.ChatMessage
import ru.haraev.localllmchat.feature.chat.domain.model.Sender
import ru.haraev.localllmchat.feature.chat.domain.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val inference: MediaPipeLlmInference
) : ChatRepository {

    override suspend fun loadModel(modelPath: String) {
        inference.loadModel(modelPath)
    }

    override fun sendMessage(prompt: String, history: List<ChatMessage>): Flow<String> {
        val fullPrompt = buildPrompt(prompt, history)
        return inference.generateResponseStream(fullPrompt)
    }

    override fun stopGeneration() {
        inference.stopGeneration()
    }

    override suspend fun releaseModel() {
        inference.release()
    }

    override fun isModelLoaded(): Boolean = inference.isLoaded()

    private fun buildPrompt(currentMessage: String, history: List<ChatMessage>): String {
        val sb = StringBuilder()
        for (message in history) {
            when (message.sender) {
                Sender.USER -> sb.append("User: ${message.text}\n")
                Sender.BOT -> sb.append("Assistant: ${message.text}\n")
            }
        }
        sb.append("User: $currentMessage\nAssistant:")
        return sb.toString()
    }
}
