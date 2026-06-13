package com.project24itb156.gglens.api

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET

interface NodeApi {
    @POST("api/history")
    suspend fun saveHistory(@Body history: HistoryRequest): HistoryResponse

    @GET("api/history")
    suspend fun getHistory(): List<HistoryResponse>
}

data class HistoryRequest(
    val query: String,
    val mode: String,
    val resultCount: Int
)

data class HistoryResponse(
    val id: String,
    val query: String,
    val mode: String,
    val timestamp: String
)
