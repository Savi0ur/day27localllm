package ru.haraev.localllmchat.feature.model_selection.di

import androidx.lifecycle.ViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap
import ru.haraev.localllmchat.di.ViewModelKey
import ru.haraev.localllmchat.feature.model_selection.data.repository.ModelRepositoryImpl
import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import ru.haraev.localllmchat.feature.model_selection.presentation.viewmodel.ModelSelectionViewModel

@Module
abstract class ModelSelectionModule {

    @Binds
    abstract fun bindModelRepository(impl: ModelRepositoryImpl): ModelRepository

    @Binds
    @IntoMap
    @ViewModelKey(ModelSelectionViewModel::class)
    abstract fun bindModelSelectionViewModel(vm: ModelSelectionViewModel): ViewModel
}
