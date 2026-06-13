package com.project24itb156.gglens.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

interface VisionApi {
    @POST("v1/images:annotate")
    suspend fun annotateImage(
        @Query("key") apiKey: String,
        @Body request: VisionRequest
    ): Response<VisionResponse>
}

data class VisionRequest(
    val requests: List<AnnotateImageRequest>
)

data class AnnotateImageRequest(
    val image: VisionImage,
    val features: List<Feature>
)

data class VisionImage(
    val content: String // Base64 encoded image
)

data class Feature(
    val type: String,
    val maxResults: Int = 10
)

data class VisionResponse(
    val responses: List<AnnotateImageResponse>
)

data class AnnotateImageResponse(
    val labelAnnotations: List<LabelAnnotation>?,
    val localizedObjectAnnotations: List<LocalizedObjectAnnotation>?,
    val error: VisionError?
)

data class VisionError(
    val code: Int,
    val message: String,
    val status: String
)

data class LabelAnnotation(
    val description: String,
    val score: Float
)

data class LocalizedObjectAnnotation(
    val name: String,
    val score: Float
)