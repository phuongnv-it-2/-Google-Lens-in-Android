package com.project24itb156.gglens.model

import android.graphics.Bitmap

enum class LensMode {
    SEARCH, TRANSLATE, TEXT, SHOPPING
}

data class DetectedLabel(
    val text: String,
    val confidence: Float
)

data class DetectedObject(
    val labels: List<DetectedLabel>,
    val boundingBox: android.graphics.RectF?
)

data class LensResult(
    val originalBitmap: Bitmap? = null,
    val detectedLabels: List<DetectedLabel> = emptyList(),
    val detectedObjects: List<DetectedObject> = emptyList(),
    val extractedText: String = "",
    val mode: LensMode = LensMode.SEARCH,
    val isLoading: Boolean = false,
    val error: String? = null,
    val geminiSearchQuery: String = ""
) {
    val topLabel: String get() = detectedLabels.firstOrNull()?.text ?: "Không nhận diện được"
    val topConfidence: Float get() = detectedLabels.firstOrNull()?.confidence ?: 0f
    val searchQuery: String get() = geminiSearchQuery.ifEmpty { 
        detectedLabels.take(3).joinToString(" ") { it.text } 
    }
}

sealed class LensUiState {
    object Idle : LensUiState()
    object Loading : LensUiState()
    data class Success(val result: LensResult) : LensUiState()
    data class Error(val message: String) : LensUiState()
}
