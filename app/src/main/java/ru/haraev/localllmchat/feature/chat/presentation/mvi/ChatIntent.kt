package ru.haraev.localllmchat.feature.chat.presentation.mvi

sealed interface ChatIntent {
    data class UpdateInput(val text: String) : ChatIntent
    data object SendMessage : ChatIntent
    data object StopGeneration : ChatIntent
    data object RetryLoadModel : ChatIntent
}
