package com.project24itb156.gglens.utils

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.project24itb156.gglens.model.DetectedLabel
import com.project24itb156.gglens.model.DetectedObject
import com.project24itb156.gglens.model.LensMode
import com.project24itb156.gglens.model.LensResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ImageAnalyzer {

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder()
            .setConfidenceThreshold(0.65f)
            .build()
    )

    private val objectDetector = ObjectDetection.getClient(
        ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
    )

    private val textRecognizer = TextRecognition.getClient(
        TextRecognizerOptions.DEFAULT_OPTIONS
    )

    suspend fun analyze(bitmap: Bitmap, mode: LensMode): LensResult {
        val image = InputImage.fromBitmap(bitmap, 0)

        return when (mode) {
            LensMode.SEARCH, LensMode.SHOPPING -> analyzeWithLabels(bitmap, image, mode)
            LensMode.TEXT -> analyzeText(bitmap, image)
            LensMode.TRANSLATE -> analyzeText(bitmap, image) // dùng OCR rồi translate
        }
    }

    private suspend fun analyzeWithLabels(
        bitmap: Bitmap,
        image: InputImage,
        mode: LensMode
    ): LensResult {
        val labels = suspendCancellableCoroutine<List<DetectedLabel>> { cont ->
            labeler.process(image)
                .addOnSuccessListener { results ->
                    cont.resume(results.map { label ->
                        DetectedLabel(
                            text = label.text,
                            confidence = label.confidence
                        )
                    })
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        val objects = suspendCancellableCoroutine<List<DetectedObject>> { cont ->
            objectDetector.process(image)
                .addOnSuccessListener { results ->
                    cont.resume(results.map { obj ->
                        DetectedObject(
                            labels = obj.labels.map { l ->
                                DetectedLabel(l.text, l.confidence)
                            },
                            boundingBox = obj.boundingBox?.let { r ->
                                android.graphics.RectF(r)
                            }
                        )
                    })
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        return LensResult(
            originalBitmap = bitmap,
            detectedLabels = labels,
            detectedObjects = objects,
            mode = mode
        )
    }

    private suspend fun analyzeText(bitmap: Bitmap, image: InputImage): LensResult {
        val text = suspendCancellableCoroutine<String> { cont ->
            textRecognizer.process(image)
                .addOnSuccessListener { result ->
                    cont.resume(result.text)
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        return LensResult(
            originalBitmap = bitmap,
            extractedText = text,
            mode = LensMode.TEXT
        )
    }

    fun close() {
        labeler.close()
        objectDetector.close()
        textRecognizer.close()
    }
}
