package ru.haraev.localllmchat.feature.model_selection.data.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import ru.haraev.localllmchat.feature.model_selection.data.model.HuggingFaceModelDto

interface HuggingFaceApi {

    @GET("api/models")
    suspend fun getModels(
        @Query("filter") filter: String = "mediapipe",
        @Query("pipeline_tag") pipelineTag: String? = null,
        @Query("sort") sort: String = "downloads",
        @Query("direction") direction: String = "-1",
        @Query("limit") limit: Int = 30
    ): List<HuggingFaceModelDto>

    @GET("api/models/{modelId}")
    suspend fun getModelDetails(@Path("modelId", encoded = true) modelId: String): HuggingFaceModelDto
}
