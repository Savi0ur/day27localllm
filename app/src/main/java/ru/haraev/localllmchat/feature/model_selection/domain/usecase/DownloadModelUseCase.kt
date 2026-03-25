package ru.haraev.localllmchat.feature.model_selection.domain.usecase

import kotlinx.coroutines.flow.Flow
import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel
import ru.haraev.localllmchat.feature.model_selection.domain.repository.DownloadProgress
import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import javax.inject.Inject

class DownloadModelUseCase @Inject constructor(
    private val repository: ModelRepository
) {
    operator fun invoke(model: LlmModel): Flow<DownloadProgress> =
        repository.downloadModel(model)
}
