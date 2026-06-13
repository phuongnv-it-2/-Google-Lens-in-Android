package com.project24itb156.gglens.api

import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleSearchApi {
    @GET("customsearch/v1")
    suspend fun search(
        @Query("key") apiKey: String,
        @Query("cx") cx: String,
        @Query("q") query: String
    ): SearchResponse
}

data class SearchResponse(
    val items: List<SearchItem>?
)

data class SearchItem(
    val title: String,
    val link: String,
    val snippet: String?
)
