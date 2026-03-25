package ru.haraev.localllmchat.feature.chat.di

import dagger.Binds
import dagger.Module
import ru.haraev.localllmchat.feature.chat.data.repository.ChatRepositoryImpl
import ru.haraev.localllmchat.feature.chat.domain.repository.ChatRepository

@Module
abstract class ChatModule {

    @Binds
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository
}
