package ru.haraev.localllmchat.feature.chat.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.haraev.localllmchat.feature.chat.domain.model.ChatMessage
import ru.haraev.localllmchat.feature.chat.domain.model.Sender
import ru.haraev.localllmchat.feature.chat.domain.repository.ChatRepository
import ru.haraev.localllmchat.feature.chat.domain.usecase.SendMessageUseCase
import ru.haraev.localllmchat.feature.chat.domain.usecase.StopGenerationUseCase
import ru.haraev.localllmchat.feature.chat.presentation.mvi.ChatEffect
import ru.haraev.localllmchat.feature.chat.presentation.mvi.ChatIntent
import ru.haraev.localllmchat.feature.chat.presentation.mvi.ChatState
import java.util.UUID

class ChatViewModel @AssistedInject constructor(
    @Assisted("modelPath") private val modelPath: String,
    @Assisted("modelName") private val modelName: String,
    private val sendMessageUseCase: SendMessageUseCase,
    private val stopGenerationUseCase: StopGenerationUseCase,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ChatState(modelName = modelName))
    val state: StateFlow<ChatState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<ChatEffect>()
    val effect: SharedFlow<ChatEffect> = _effect.asSharedFlow()

    private var generationJob: Job? = null

    init {
        loadModel()
    }

    fun handleIntent(intent: ChatIntent) {
        when (intent) {
            is ChatIntent.UpdateInput -> _state.update { it.copy(inputText = intent.text) }
            is ChatIntent.SendMessage -> sendMessage()
            is ChatIntent.StopGeneration -> stopGeneration()
            is ChatIntent.RetryLoadModel -> loadModel()
        }
    }

    private fun loadModel() {
        viewModelScope.launch {
            _state.update { it.copy(isModelLoading = true, error = null) }
            try {
                if (!chatRepository.isModelLoaded()) {
                    chatRepository.loadModel(modelPath)
                }
                _state.update { it.copy(isModelLoading = false) }
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isModelLoading = false,
                        error = e.message ?: "Failed to load model"
                    )
                }
            }
        }
    }

    private fun sendMessage() {
        val text = _state.value.inputText.trim()
        if (text.isEmpty() || _state.value.isGenerating) return

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = text,
            sender = Sender.USER
        )

        val botMessageId = UUID.randomUUID().toString()
        val botMessage = ChatMessage(
            id = botMessageId,
            text = "",
            sender = Sender.BOT,
            isGenerating = true
        )

        val historyBeforeSend = _state.value.messages

        _state.update {
            it.copy(
                messages = it.messages + userMessage + botMessage,
                inputText = "",
                isGenerating = true
            )
        }

        viewModelScope.launch {
            _effect.emit(ChatEffect.ScrollToBottom)
        }

        generationJob = viewModelScope.launch {
            sendMessageUseCase(text, historyBeforeSend)
                .catch { e ->
                    _state.update { state ->
                        val updated = state.messages.map { msg ->
                            if (msg.id == botMessageId) {
                                msg.copy(
                                    text = msg.text.ifEmpty { "Error: ${e.message}" },
                                    isGenerating = false
                                )
                            } else msg
                        }
                        state.copy(messages = updated, isGenerating = false)
                    }
                }
                .onCompletion {
                    _state.update { state ->
                        val updated = state.messages.map { msg ->
                            if (msg.id == botMessageId) msg.copy(isGenerating = false)
                            else msg
                        }
                        state.copy(messages = updated, isGenerating = false)
                    }
                }
                .collect { token ->
                    _state.update { state ->
                        val updated = state.messages.map { msg ->
                            if (msg.id == botMessageId) msg.copy(text = msg.text + token)
                            else msg
                        }
                        state.copy(messages = updated)
                    }
                    _effect.emit(ChatEffect.ScrollToBottom)
                }
        }
    }

    private fun stopGeneration() {
        stopGenerationUseCase()
        generationJob?.cancel()
        generationJob = null
    }

    override fun onCleared() {
        super.onCleared()
        runBlocking {
            chatRepository.releaseModel()
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("modelPath") modelPath: String,
            @Assisted("modelName") modelName: String
        ): ChatViewModel
    }

    companion object {
        fun provideFactory(
            assistedFactory: Factory,
            modelPath: String,
            modelName: String
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return assistedFactory.create(modelPath, modelName) as T
            }
        }
    }
}
