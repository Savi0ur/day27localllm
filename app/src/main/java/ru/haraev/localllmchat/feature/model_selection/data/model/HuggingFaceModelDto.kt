package ru.haraev.localllmchat.feature.model_selection.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HuggingFaceModelDto(
    @SerialName("id") val id: String = "",
    @SerialName("modelId") val modelId: String = "",
    @SerialName("downloads") val downloads: Long = 0,
    @SerialName("siblings") val siblings: List<SiblingDto> = emptyList(),
    @SerialName("author") val author: String = "",
    @SerialName("pipeline_tag") val pipelineTag: String? = null,
    @SerialName("lastModified") val lastModified: String = "",
    @SerialName("tags") val tags: List<String> = emptyList()
)

@Serializable
data class SiblingDto(
    @SerialName("rfilename") val rfilename: String = "",
    @SerialName("size") val size: Long? = null
)
