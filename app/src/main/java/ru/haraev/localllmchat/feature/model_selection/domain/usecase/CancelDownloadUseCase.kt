package ru.haraev.localllmchat.feature.model_selection.domain.usecase

import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import javax.inject.Inject

class CancelDownloadUseCase @Inject constructor(
    private val repository: ModelRepository
) {
    operator fun invoke() = repository.cancelDownload()
}
