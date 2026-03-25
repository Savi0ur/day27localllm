package ru.haraev.localllmchat.feature.chat.domain.model

data class ChatMessage(
    val id: String,
    val text: String,
    val sender: Sender,
    val isGenerating: Boolean = false
)

enum class Sender {
    USER, BOT
}
