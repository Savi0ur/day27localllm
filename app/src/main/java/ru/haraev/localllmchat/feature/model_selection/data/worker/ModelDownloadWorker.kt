package ru.haraev.localllmchat.feature.model_selection.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.haraev.localllmchat.R
import ru.haraev.localllmchat.feature.model_selection.data.model.HuggingFaceModelDto
import java.io.File
import java.util.concurrent.TimeUnit

class ModelDownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val modelId = inputData.getString(KEY_MODEL_ID)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Missing model ID"))
        var fileName = inputData.getString(KEY_FILE_NAME)
        val modelName = inputData.getString(KEY_MODEL_NAME) ?: modelId

        createNotificationChannel()
        setForeground(createForegroundInfo(modelName, 0))

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .build()

        if (fileName.isNullOrEmpty()) {
            fileName = resolveFileName(client, modelId)
            if (fileName == null) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "No model file found for $modelId")
                )
            }
        }

        val url = "https://huggingface.co/$modelId/resolve/main/$fileName"
        val request = Request.Builder().url(url).build()

        val response = try {
            client.newCall(request).execute()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Network error: ${e.message}")
            )
        }

        if (!response.isSuccessful) {
            response.close()
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Download failed: HTTP ${response.code}")
            )
        }

        response.use { resp ->
            val body = resp.body
                ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Empty response"))

            val totalBytes = body.contentLength()
            val modelsDir = File(applicationContext.filesDir, "models").also { it.mkdirs() }
            val safeModelId = modelId.replace("/", "__")
            val modelDir = File(modelsDir, safeModelId).also { it.mkdirs() }
            val outputFile = File(modelDir, fileName)
            val tempFile = File(modelDir, "$fileName.tmp")

            try {
                var bytesRead = 0L
                var lastProgressUpdate = 0L
                body.byteStream().use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (isStopped) {
                                tempFile.delete()
                                return@withContext Result.failure(
                                    workDataOf(KEY_ERROR to "Download cancelled")
                                )
                            }
                            output.write(buffer, 0, read)
                            bytesRead += read

                            val now = System.currentTimeMillis()
                            if (now - lastProgressUpdate > 500) {
                                lastProgressUpdate = now
                                val progress = if (totalBytes > 0) {
                                    (bytesRead * 100 / totalBytes).toInt()
                                } else 0
                                setProgress(
                                    workDataOf(
                                        KEY_BYTES_READ to bytesRead,
                                        KEY_TOTAL_BYTES to totalBytes
                                    )
                                )
                                setForeground(createForegroundInfo(modelName, progress))
                            }
                        }
                    }
                }

                if (!tempFile.renameTo(outputFile)) {
                    tempFile.delete()
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Failed to save model file")
                    )
                }

                return@withContext Result.success(
                    workDataOf(KEY_OUTPUT_PATH to outputFile.absolutePath)
                )
            } catch (e: CancellationException) {
                tempFile.delete()
                throw e
            } catch (e: Exception) {
                tempFile.delete()
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to (e.message ?: "Download failed"))
                )
            }
        }
    }

    private fun resolveFileName(client: OkHttpClient, modelId: String): String? {
        val request = Request.Builder()
            .url("https://huggingface.co/api/models/$modelId")
            .build()

        return try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                return null
            }
            val body = response.body?.string() ?: return null
            val dto = json.decodeFromString<HuggingFaceModelDto>(body)
            dto.siblings
                .map { it.rfilename }
                .firstOrNull { name ->
                    val lower = name.lowercase()
                    lower.endsWith(".bin") || lower.endsWith(".task") || lower.endsWith(".tflite") || lower.endsWith(".litertlm")
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Model Downloads",
            NotificationManager.IMPORTANCE_LOW
        )
        notificationManager.createNotificationChannel(channel)
    }

    private fun createForegroundInfo(modelName: String, progress: Int): ForegroundInfo {
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle(applicationContext.getString(R.string.downloading_model))
            .setContentText(modelName)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setSilent(true)
            .build()

        return ForegroundInfo(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
    }

    companion object {
        const val KEY_MODEL_ID = "model_id"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_MODEL_NAME = "model_name"
        const val KEY_BYTES_READ = "bytes_read"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_ERROR = "error"
        const val WORK_NAME_PREFIX = "model_download_"

        private const val CHANNEL_ID = "model_download"
        private const val NOTIFICATION_ID = 1001
    }
}
