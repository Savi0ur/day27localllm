package ru.haraev.localllmchat.feature.chat.data.inference

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class MediaPipeLlmInference @Inject constructor(
    private val context: Context,
    @param:Named("default") private val defaultDispatcher: CoroutineDispatcher
) {
    private var llmInference: LlmInference? = null
    private var currentSession: LlmInferenceSession? = null

    suspend fun loadModel(modelPath: String) = withContext(defaultDispatcher) {
        release()
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(2048)
            .setMaxTopK(64)
            .build()
        llmInference = LlmInference.createFromOptions(context, options)
    }

    fun generateResponseStream(prompt: String): Flow<String> = callbackFlow {
        val inference = llmInference
            ?: throw IllegalStateException("Model not loaded")

        val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
            .setTemperature(0.8f)
            .setTopK(40)
            .setRandomSeed(101)
            .build()

        currentSession?.close()
        val session = LlmInferenceSession.createFromOptions(inference, sessionOptions)
        currentSession = session

        session.addQueryChunk(prompt)
        session.generateResponseAsync { partialResult, done ->
            if (partialResult.isNotEmpty()) {
                trySend(partialResult)
            }
            if (done) {
                close()
            }
        }

        awaitClose {
            try {
                session.cancelGenerateResponseAsync()
            } catch (_: Exception) {
            }
        }
    }.flowOn(defaultDispatcher)

    fun stopGeneration() {
        try {
            currentSession?.cancelGenerateResponseAsync()
        } catch (_: Exception) {
        }
    }

    fun isLoaded(): Boolean = llmInference != null

    suspend fun release() = withContext(defaultDispatcher) {
        try {
            currentSession?.close()
        } catch (_: Exception) {
        }
        currentSession = null
        try {
            llmInference?.close()
        } catch (_: Exception) {
        }
        llmInference = null
    }
}
