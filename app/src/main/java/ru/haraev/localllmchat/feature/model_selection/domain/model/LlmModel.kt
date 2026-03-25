package ru.haraev.localllmchat.feature.model_selection.domain.model

data class LlmModel(
    val id: String,
    val name: String,
    val author: String,
    val fileName: String?,
    val downloads: Long,
    val fileSizeBytes: Long,
    val pipelineTag: String?,
    val tags: List<String>,
    val isDownloaded: Boolean,
    val localPath: String?
)
