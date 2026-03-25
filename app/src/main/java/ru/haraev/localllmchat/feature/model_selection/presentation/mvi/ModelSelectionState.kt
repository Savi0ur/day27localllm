package ru.haraev.localllmchat.feature.model_selection.presentation.mvi

import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel

data class ModelSelectionState(
    val screenState: ScreenState = ScreenState.Loading,
    val downloadedModels: List<LlmModel> = emptyList(),
    val availableModels: List<LlmModel> = emptyList(),
    val downloadingModelId: String? = null,
    val downloadProgress: Float = 0f,
    val isRefreshing: Boolean = false
) {
    sealed interface ScreenState {
        data object Loading : ScreenState
        data object Content : ScreenState
        data class Error(val message: String) : ScreenState
        data object Empty : ScreenState
    }
}
