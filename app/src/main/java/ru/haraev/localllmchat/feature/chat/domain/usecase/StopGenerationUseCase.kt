package ru.haraev.localllmchat.feature.chat.domain.usecase

import ru.haraev.localllmchat.feature.chat.domain.repository.ChatRepository
import javax.inject.Inject

class StopGenerationUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    operator fun invoke() = repository.stopGeneration()
}
