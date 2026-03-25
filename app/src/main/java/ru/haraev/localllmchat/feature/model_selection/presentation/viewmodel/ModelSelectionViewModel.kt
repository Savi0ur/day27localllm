package ru.haraev.localllmchat.feature.model_selection.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel
import ru.haraev.localllmchat.feature.model_selection.domain.repository.DownloadProgress
import ru.haraev.localllmchat.feature.model_selection.domain.usecase.CancelDownloadUseCase
import ru.haraev.localllmchat.feature.model_selection.domain.usecase.DeleteModelUseCase
import ru.haraev.localllmchat.feature.model_selection.domain.usecase.DownloadModelUseCase
import ru.haraev.localllmchat.feature.model_selection.domain.usecase.GetDownloadedModelsUseCase
import ru.haraev.localllmchat.feature.model_selection.domain.usecase.GetModelsUseCase
import ru.haraev.localllmchat.feature.model_selection.presentation.mvi.ModelSelectionEffect
import ru.haraev.localllmchat.feature.model_selection.presentation.mvi.ModelSelectionIntent
import ru.haraev.localllmchat.feature.model_selection.presentation.mvi.ModelSelectionState
import ru.haraev.localllmchat.feature.model_selection.presentation.mvi.ModelSelectionState.ScreenState
import javax.inject.Inject

class ModelSelectionViewModel @Inject constructor(
    private val getModelsUseCase: GetModelsUseCase,
    private val getDownloadedModelsUseCase: GetDownloadedModelsUseCase,
    private val downloadModelUseCase: DownloadModelUseCase,
    private val cancelDownloadUseCase: CancelDownloadUseCase,
    private val deleteModelUseCase: DeleteModelUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ModelSelectionState())
    val state: StateFlow<ModelSelectionState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<ModelSelectionEffect>()
    val effect: SharedFlow<ModelSelectionEffect> = _effect.asSharedFlow()

    private var downloadObserveJob: Job? = null

    init {
        handleIntent(ModelSelectionIntent.LoadModels)
    }

    fun handleIntent(intent: ModelSelectionIntent) {
        when (intent) {
            is ModelSelectionIntent.LoadModels -> loadModels()
            is ModelSelectionIntent.Refresh -> refresh()
            is ModelSelectionIntent.DownloadModel -> downloadModel(intent.model)
            is ModelSelectionIntent.CancelDownload -> cancelDownload()
            is ModelSelectionIntent.DeleteModel -> deleteModel(intent.model)
            is ModelSelectionIntent.OpenChat -> openChat(intent.model)
        }
    }

    private fun loadModels() {
        viewModelScope.launch {
            _state.update { it.copy(screenState = ScreenState.Loading) }
            try {
                val models = getModelsUseCase()
                val downloaded = models.filter { it.isDownloaded }
                val available = models.filter { !it.isDownloaded }

                if (models.isEmpty()) {
                    _state.update {
                        it.copy(
                            screenState = ScreenState.Empty,
                            downloadedModels = emptyList(),
                            availableModels = emptyList()
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            screenState = ScreenState.Content,
                            downloadedModels = downloaded,
                            availableModels = available
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val downloadedOnly = getDownloadedModelsUseCase()
                _state.update {
                    it.copy(
                        screenState = if (downloadedOnly.isEmpty()) {
                            ScreenState.Error(e.message ?: "Failed to load models")
                        } else {
                            ScreenState.Content
                        },
                        downloadedModels = downloadedOnly,
                        availableModels = emptyList()
                    )
                }
            }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            try {
                val models = getModelsUseCase()
                val downloaded = models.filter { it.isDownloaded }
                val available = models.filter { !it.isDownloaded }
                _state.update {
                    it.copy(
                        screenState = if (models.isEmpty()) ScreenState.Empty else ScreenState.Content,
                        downloadedModels = downloaded,
                        availableModels = available,
                        isRefreshing = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(isRefreshing = false) }
                _effect.emit(ModelSelectionEffect.ShowError(e.message ?: "Refresh failed"))
            }
        }
    }

    private fun downloadModel(model: LlmModel) {
        if (downloadObserveJob?.isActive == true) return

        _state.update { it.copy(downloadingModelId = model.id, downloadProgress = 0f) }

        downloadObserveJob = viewModelScope.launch {
            downloadModelUseCase(model)
                .collect { progress ->
                    when (progress) {
                        is DownloadProgress.Downloading -> {
                            val fraction = if (progress.totalBytes > 0) {
                                progress.bytesRead.toFloat() / progress.totalBytes.toFloat()
                            } else 0f
                            _state.update { it.copy(downloadProgress = fraction) }
                        }
                        is DownloadProgress.Completed -> {
                            _state.update { it.copy(downloadingModelId = null, downloadProgress = 0f) }
                            _effect.emit(ModelSelectionEffect.ShowMessage("Download complete"))
                            loadModels()
                        }
                        is DownloadProgress.Failed -> {
                            _state.update { it.copy(downloadingModelId = null, downloadProgress = 0f) }
                            _effect.emit(
                                ModelSelectionEffect.ShowError(
                                    progress.error.message ?: "Download failed"
                                )
                            )
                        }
                    }
                }
        }
    }

    private fun cancelDownload() {
        cancelDownloadUseCase()
        downloadObserveJob?.cancel()
        downloadObserveJob = null
        _state.update { it.copy(downloadingModelId = null, downloadProgress = 0f) }
    }

    private fun deleteModel(model: LlmModel) {
        viewModelScope.launch {
            try {
                deleteModelUseCase(model)
                _effect.emit(ModelSelectionEffect.ShowMessage("Model deleted"))
                loadModels()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _effect.emit(ModelSelectionEffect.ShowError(e.message ?: "Delete failed"))
            }
        }
    }

    private fun openChat(model: LlmModel) {
        val path = model.localPath ?: return
        viewModelScope.launch {
            _effect.emit(ModelSelectionEffect.NavigateToChat(path, model.name))
        }
    }
}
