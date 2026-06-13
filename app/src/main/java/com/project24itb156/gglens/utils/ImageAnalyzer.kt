package com.project24itb156.gglens.utils

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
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
    private val cloudVisionAnalyzer = CloudVisionAnalyzer()
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    
    // ML Kit Image Labeler: Chạy offline làm phương án dự phòng
    private val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)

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
            LensMode.SEARCH, LensMode.SHOPPING -> {
                // Ưu tiên dùng Google Cloud Vision API để có độ chính xác cao nhất
                val cloudResult = cloudVisionAnalyzer.analyze(processed, mode)
                
                // Nếu Cloud Vision gặp lỗi hoặc không tìm thấy nhãn, dùng ML Kit làm dự phòng
                if (cloudResult.error != null || cloudResult.detectedLabels.isEmpty()) {
                    android.util.Log.d("ImageAnalyzer", "Cloud Vision failed/empty, falling back to ML Kit")
                    analyzeImageWithMLKit(processed, mode)
                } else {
                    cloudResult
                }
            }
            LensMode.TRANSLATE -> analyzeTranslateWithMlKit(processed)
            LensMode.TEXT -> analyzeText(processed, mode)
        }
    }

    private suspend fun analyzeImageWithMLKit(bitmap: Bitmap, mode: LensMode): LensResult {
        return try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val labels = suspendCancellableCoroutine { cont ->
                labeler.process(inputImage)
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }

            val detectedLabels = labels.map { 
                DetectedLabel(it.text, it.confidence)
            }

            LensResult(
                originalBitmap = bitmap,
                detectedLabels = detectedLabels,
                mode = mode,
                source = "ML Kit (Offline)"
            )

        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Image Labeling error: ${e.message}")
            LensResult(originalBitmap = bitmap, mode = mode, error = e.message, source = "ML Kit Error")
        }
    }

    private suspend fun analyzeTranslateWithMlKit(bitmap: Bitmap): LensResult {
        val extractedText = runMlKitOcr(bitmap)
        if (extractedText.isBlank()) {
            return LensResult(originalBitmap = bitmap, extractedText = "", translatedText = "Không tìm thấy chữ", mode = LensMode.TRANSLATE, source = "ML Kit OCR")
        }

        val geminiJson = geminiAnalyzer.translateText(extractedText)
        var translatedText = ""
        try {
            val transMatch = Regex(""""translatedText"\s*:\s*"((?:[^"\\]|\\.)*)"""").find(geminiJson)
            translatedText = transMatch?.groupValues?.getOrNull(1)
                ?.replace("\\n", "\n")?.replace("\\\"", "\"")?.trim() ?: ""
        } catch (e: Exception) { }

        return LensResult(
            originalBitmap = bitmap,
            extractedText = extractedText,
            translatedText = translatedText.ifEmpty { "Lỗi dịch" },
            mode = LensMode.TRANSLATE,
            source = "ML Kit OCR + Gemini"
        )
    }

    private suspend fun analyzeText(bitmap: Bitmap, mode: LensMode): LensResult {
        val text = runMlKitOcr(bitmap)
        return LensResult(originalBitmap = bitmap, extractedText = text, mode = mode, source = "ML Kit OCR")
    }

    private suspend fun runMlKitOcr(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        return suspendCancellableCoroutine { cont ->
            textRecognizer.process(image)
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }

    fun close() {
        textRecognizer.close()
        labeler.close()
    }
}