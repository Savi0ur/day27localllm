package ru.haraev.localllmchat.feature.chat.domain.usecase

import kotlinx.coroutines.flow.Flow
import ru.haraev.localllmchat.feature.chat.domain.model.ChatMessage
import ru.haraev.localllmchat.feature.chat.domain.repository.ChatRepository
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    operator fun invoke(prompt: String, history: List<ChatMessage>): Flow<String> =
        repository.sendMessage(prompt, history)
}
