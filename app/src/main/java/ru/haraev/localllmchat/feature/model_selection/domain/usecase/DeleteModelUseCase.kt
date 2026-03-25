package ru.haraev.localllmchat.feature.model_selection.domain.usecase

import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel
import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import javax.inject.Inject

class DeleteModelUseCase @Inject constructor(
    private val repository: ModelRepository
) {
    suspend operator fun invoke(model: LlmModel) = repository.deleteModel(model)
}
