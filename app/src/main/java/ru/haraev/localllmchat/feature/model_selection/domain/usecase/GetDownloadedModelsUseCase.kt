package ru.haraev.localllmchat.feature.model_selection.domain.usecase

import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel
import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import javax.inject.Inject

class GetDownloadedModelsUseCase @Inject constructor(
    private val repository: ModelRepository
) {
    operator fun invoke(): List<LlmModel> = repository.getDownloadedModels()
}
