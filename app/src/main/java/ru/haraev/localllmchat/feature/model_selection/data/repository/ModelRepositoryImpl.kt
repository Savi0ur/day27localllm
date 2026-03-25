package ru.haraev.localllmchat.feature.model_selection.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import ru.haraev.localllmchat.feature.model_selection.data.api.HuggingFaceApi
import ru.haraev.localllmchat.feature.model_selection.data.worker.ModelDownloadWorker
import ru.haraev.localllmchat.feature.model_selection.domain.model.LlmModel
import ru.haraev.localllmchat.feature.model_selection.domain.repository.DownloadProgress
import ru.haraev.localllmchat.feature.model_selection.domain.repository.ModelRepository
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class ModelRepositoryImpl @Inject constructor(
    private val api: HuggingFaceApi,
    private val context: Context,
    @param:Named("io") private val ioDispatcher: CoroutineDispatcher
) : ModelRepository {

    private val workManager get() = WorkManager.getInstance(context)
    private var activeWorkName: String? = null

    private val modelsDir: File
        get() = File(context.filesDir, "models").also { it.mkdirs() }

    override suspend fun getAvailableModels(): List<LlmModel> = withContext(ioDispatcher) {
        val downloaded = getDownloadedModelFiles()

        // Query both mediapipe and litert-lm tagged models, merge and deduplicate
        val mediapipeDtos = runCatching {
            api.getModels(filter = "mediapipe", pipelineTag = "text-generation")
        }.getOrDefault(emptyList())

        val litertDtos = runCatching {
            api.getModels(filter = "litert-lm", pipelineTag = "text-generation")
        }.getOrDefault(emptyList())

        val dtos = (litertDtos + mediapipeDtos)
            .distinctBy { it.id }
            .sortedByDescending { it.downloads }

        dtos.map { dto ->
            val modelFile = dto.siblings.firstOrNull { sibling ->
                isModelFile(sibling.rfilename)
            }

            val localFile = if (modelFile != null) {
                downloaded[dto.id to modelFile.rfilename]
            } else {
                downloaded.entries.firstOrNull { it.key.first == dto.id }?.value
            }

            LlmModel(
                id = dto.id,
                name = dto.id.substringAfterLast("/").ifEmpty { dto.id },
                author = dto.author,
                fileName = modelFile?.rfilename,
                downloads = dto.downloads,
                fileSizeBytes = modelFile?.size ?: 0L,
                pipelineTag = dto.pipelineTag,
                tags = dto.tags,
                isDownloaded = localFile != null,
                localPath = localFile?.absolutePath
            )
        }
    }

    override fun getDownloadedModels(): List<LlmModel> {
        val dir = modelsDir
        if (!dir.exists()) return emptyList()

        return dir.listFiles()?.filter { modelDir ->
            modelDir.isDirectory && modelDir.listFiles()?.any { isModelFile(it.name) } == true
        }?.mapNotNull { modelDir ->
            val file = modelDir.listFiles()?.firstOrNull { isModelFile(it.name) }
                ?: return@mapNotNull null
            LlmModel(
                id = modelDir.name.replace("__", "/"),
                name = modelDir.name.replace("__", "/").substringAfterLast("/"),
                author = modelDir.name.replace("__", "/").substringBeforeLast("/", ""),
                fileName = file.name,
                downloads = 0,
                fileSizeBytes = file.length(),
                pipelineTag = null,
                tags = emptyList(),
                isDownloaded = true,
                localPath = file.absolutePath
            )
        } ?: emptyList()
    }

    override fun downloadModel(model: LlmModel): Flow<DownloadProgress> {
        val workName = ModelDownloadWorker.WORK_NAME_PREFIX + model.id
        activeWorkName = workName

        return flow {
            val workRequest = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
                .setInputData(
                    workDataOf(
                        ModelDownloadWorker.KEY_MODEL_ID to model.id,
                        ModelDownloadWorker.KEY_FILE_NAME to (model.fileName ?: ""),
                        ModelDownloadWorker.KEY_MODEL_NAME to model.name
                    )
                )
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()

            workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.KEEP, workRequest)

            emitAll(
                workManager.getWorkInfosForUniqueWorkFlow(workName)
                    .mapNotNull { workInfos ->
                        val workInfo = workInfos.firstOrNull() ?: return@mapNotNull null
                        when (workInfo.state) {
                            WorkInfo.State.RUNNING -> {
                                val bytesRead = workInfo.progress.getLong(ModelDownloadWorker.KEY_BYTES_READ, 0)
                                val totalBytes = workInfo.progress.getLong(ModelDownloadWorker.KEY_TOTAL_BYTES, -1)
                                DownloadProgress.Downloading(bytesRead, totalBytes)
                            }
                            WorkInfo.State.SUCCEEDED -> {
                                val path = workInfo.outputData.getString(ModelDownloadWorker.KEY_OUTPUT_PATH)
                                if (path != null) DownloadProgress.Completed(path) else null
                            }
                            WorkInfo.State.FAILED -> {
                                val error = workInfo.outputData.getString(ModelDownloadWorker.KEY_ERROR)
                                    ?: "Download failed"
                                DownloadProgress.Failed(RuntimeException(error))
                            }
                            WorkInfo.State.CANCELLED -> {
                                DownloadProgress.Failed(RuntimeException("Download cancelled"))
                            }
                            else -> null
                        }
                    }
            )
        }.flowOn(ioDispatcher)
    }

    override fun cancelDownload() {
        activeWorkName?.let { workManager.cancelUniqueWork(it) }
        activeWorkName = null
    }

    override suspend fun deleteModel(model: LlmModel) {
        withContext(ioDispatcher) {
            val safeModelId = model.id.replace("/", "__")
            val modelDir = File(modelsDir, safeModelId)
            modelDir.deleteRecursively()
        }
    }

    private fun getDownloadedModelFiles(): Map<Pair<String, String>, File> {
        val dir = modelsDir
        if (!dir.exists()) return emptyMap()

        val result = mutableMapOf<Pair<String, String>, File>()
        dir.listFiles()?.forEach { modelDir ->
            if (!modelDir.isDirectory) return@forEach
            val modelId = modelDir.name.replace("__", "/")
            modelDir.listFiles()?.forEach { file ->
                if (isModelFile(file.name)) {
                    result[modelId to file.name] = file
                }
            }
        }
        return result
    }

    companion object {
        private val MODEL_EXTENSIONS = listOf(".bin", ".task", ".tflite", ".litertlm")

        private fun isModelFile(filename: String): Boolean {
            val lower = filename.lowercase()
            return MODEL_EXTENSIONS.any { lower.endsWith(it) }
        }
    }
}
