package ru.haraev.localllmchat.feature.chat.presentation.mvi

import ru.haraev.localllmchat.feature.chat.domain.model.ChatMessage

data class ChatState(
    val modelName: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isModelLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val error: String? = null
)
