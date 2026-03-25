package ru.haraev.localllmchat.di

import android.content.Context
import dagger.BindsInstance
import dagger.Component
import ru.haraev.localllmchat.feature.chat.di.ChatModule
import ru.haraev.localllmchat.feature.chat.presentation.viewmodel.ChatViewModel
import ru.haraev.localllmchat.feature.model_selection.di.ModelSelectionModule
import javax.inject.Singleton

@Singleton
@Component(
    modules = [
        AppModule::class,
        NetworkModule::class,
        ModelSelectionModule::class,
        ChatModule::class
    ]
)
interface AppComponent {

    fun viewModelFactory(): ViewModelFactory
    fun chatViewModelFactory(): ChatViewModel.Factory

    @Component.Factory
    interface Factory {
        fun create(@BindsInstance context: Context): AppComponent
    }
}
