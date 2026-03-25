package ru.haraev.localllmchat.feature.model_selection.presentation.mvi

sealed interface ModelSelectionEffect {
    data class NavigateToChat(val modelPath: String, val modelName: String) : ModelSelectionEffect
    data class ShowError(val message: String) : ModelSelectionEffect
    data class ShowMessage(val message: String) : ModelSelectionEffect
}
