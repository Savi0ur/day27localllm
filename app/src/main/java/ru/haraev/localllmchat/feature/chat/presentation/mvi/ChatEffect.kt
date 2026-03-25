package ru.haraev.localllmchat.feature.chat.presentation.mvi

sealed interface ChatEffect {
    data object ScrollToBottom : ChatEffect
    data class ShowError(val message: String) : ChatEffect
}
