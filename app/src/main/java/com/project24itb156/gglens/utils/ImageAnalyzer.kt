package com.project24itb156.gglens.utils

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.project24itb156.gglens.model.DetectedLabel
import com.project24itb156.gglens.model.LensMode
import com.project24itb156.gglens.model.LensResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ImageAnalyzer(private val context: Context) {

    private val geminiAnalyzer = GeminiAnalyzer()
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private fun preprocessBitmap(bitmap: Bitmap): Bitmap {
        val maxSize = 1024
        val scale = minOf(maxSize.toFloat() / bitmap.width, maxSize.toFloat() / bitmap.height, 1f)
        return if (scale < 1f)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        else bitmap
    }

    suspend fun analyze(bitmap: Bitmap, mode: LensMode): LensResult {
        val processed = preprocessBitmap(bitmap)
        return when (mode) {
            LensMode.SEARCH, LensMode.SHOPPING -> analyzeImage(processed, mode)
            LensMode.TEXT, LensMode.TRANSLATE -> analyzeText(processed, mode)
        }
    }

    private suspend fun analyzeImage(bitmap: Bitmap, mode: LensMode): LensResult {
        val geminiJson = geminiAnalyzer.describe(bitmap, emptyList())

        var geminiName = ""
        var geminiQuery = ""
        if (geminiJson.isNotEmpty()) {
            val nameMatch = Regex(""""name"\s*:\s*"([^"]+)"""").find(geminiJson)
            val queryMatch = Regex(""""searchQuery"\s*:\s*"([^"]+)"""").find(geminiJson)
            geminiName = nameMatch?.groupValues?.get(1) ?: ""
            geminiQuery = queryMatch?.groupValues?.get(1) ?: ""
        }

        val labels = mutableListOf<DetectedLabel>()
        if (geminiName.isNotEmpty()) {
            labels.add(DetectedLabel(geminiName, 0.95f))
        }

        return LensResult(
            originalBitmap = bitmap,
            detectedLabels = labels,
            mode = mode,
            geminiSearchQuery = geminiQuery.ifEmpty { geminiName }
        )
    }

    private suspend fun analyzeText(bitmap: Bitmap, mode: LensMode): LensResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        val text = suspendCancellableCoroutine<String> { cont ->
            textRecognizer.process(image)
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
        return LensResult(
            originalBitmap = bitmap,
            extractedText = text,
            mode = mode
        )
    }

    fun close() {
        textRecognizer.close()
    }
}