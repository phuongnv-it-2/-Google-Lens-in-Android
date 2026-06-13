package com.project24itb156.gglens.model

import android.graphics.Bitmap

enum class LensMode {
    SEARCH, TRANSLATE, TEXT, SHOPPING
}

data class DetectedLabel(
    val text: String,
    val confidence: Float
)

data class SearchResult(
    val title: String,
    val link: String,
    val snippet: String = ""
)

data class LensResult(
    val originalBitmap: Bitmap? = null,
    val detectedLabels: List<DetectedLabel> = emptyList(),
    val searchResults: List<SearchResult> = emptyList(),
    val extractedText: String = "",
    val translatedText: String = "",
    val mode: LensMode = LensMode.SEARCH,
    val error: String? = null,
    val geminiSearchQuery: String = "",
    val source: String = "" // Thêm trường thông tin nguồn nhận diện
) {
    val topLabel: String get() = detectedLabels.firstOrNull()?.text ?: "Không nhận diện được"
    val topConfidence: Float get() = detectedLabels.firstOrNull()?.confidence ?: 0f
    val searchQuery: String get() = geminiSearchQuery.ifEmpty {
        detectedLabels.take(2).joinToString(" ") { it.text }
    }
}

sealed class LensUiState {
    object Idle : LensUiState()
    object Loading : LensUiState()
    data class Success(val result: LensResult) : LensUiState()
    data class Error(val message: String) : LensUiState()
}