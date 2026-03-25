package ru.haraev.localllmchat.feature.model_selection.presentation.mvi

import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel

sealed interface ModelSelectionIntent {
    data object LoadModels : ModelSelectionIntent
    data object Refresh : ModelSelectionIntent
    data class DownloadModel(val model: LlmModel) : ModelSelectionIntent
    data object CancelDownload : ModelSelectionIntent
    data class DeleteModel(val model: LlmModel) : ModelSelectionIntent
    data class OpenChat(val model: LlmModel) : ModelSelectionIntent
}
