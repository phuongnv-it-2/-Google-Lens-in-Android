package com.project24itb156.gglens.utils

import android.graphics.Bitmap
import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.project24itb156.gglens.BuildConfig

class GeminiAnalyzer {

    private val model = GenerativeModel(
        modelName = "gemini-2.0-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    /** Dùng cho mode SEARCH và SHOPPING: nhận diện vật thể, trả JSON */
    suspend fun describe(bitmap: Bitmap, tfliteLabels: List<String>): String {
        return try {
            val labelsHint = if (tfliteLabels.isNotEmpty())
                "TFLite gợi ý đây có thể là: ${tfliteLabels.joinToString(", ")}."
            else ""

            val prompt = """
                $labelsHint
                Nhìn vào ảnh và cho biết:
                1. Đây là vật gì / sản phẩm gì? (tên tiếng Việt)
                2. Từ khóa tìm kiếm Google tốt nhất (tiếng Anh, ngắn gọn 2-4 từ)
                
                Trả lời ĐÚNG format JSON sau, KHÔNG thêm bất kỳ ký tự nào khác ngoài JSON:
                {"name":"tên vật thể","searchQuery":"best search keyword"}
            """.trimIndent()

            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            response.text?.trim()
                ?.replace("```json", "")
                ?.replace("```", "")
                ?.trim() ?: ""

        } catch (e: Exception) {
            Log.e("GeminiAnalyzer", "describe error: ${e.message}")
            ""
        }
    }

    /** 
     * Dùng cho mode TRANSLATE: Dịch văn bản từ String (tiết kiệm quota so với gửi cả ảnh) 
     */
    suspend fun translateText(textToTranslate: String): String {
        if (textToTranslate.isBlank()) return ""
        return try {
            val prompt = """
                Dịch văn bản sau đây sang tiếng Việt. 
                Giữ nguyên định dạng nếu có thể.
                
                Văn bản: $textToTranslate
                
                Trả lời ĐÚNG format JSON sau, KHÔNG thêm bất kỳ ký tự nào khác:
                {"originalText":"$textToTranslate","translatedText":"bản dịch tiếng Việt"}
            """.trimIndent()

            val response = model.generateContent(prompt)

            response.text?.trim()
                ?.replace("```json", "")
                ?.replace("```", "")
                ?.trim() ?: ""

        } catch (e: Exception) {
            Log.e("GeminiAnalyzer", "translateText error: ${e.message}")
            ""
        }
    }

    /** Fallback nếu cần dịch trực tiếp từ ảnh (nhưng tốn quota hơn) */
    suspend fun translateImage(bitmap: Bitmap): String {
        return try {
            val prompt = """
                Nhìn vào ảnh này:
                1. Đọc toàn bộ văn bản có trong ảnh (OCR)
                2. Dịch tất cả văn bản đó sang tiếng Việt
                
                Trả lời ĐÚNG format JSON sau, KHÔNG thêm bất kỳ ký tự nào khác:
                {"originalText":"toàn bộ văn bản gốc","translatedText":"bản dịch tiếng Việt"}
            """.trimIndent()

            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            response.text?.trim()
                ?.replace("```json", "")
                ?.replace("```", "")
                ?.trim() ?: ""

        } catch (e: Exception) {
            Log.e("GeminiAnalyzer", "translateImage error: ${e.message}")
            ""
        }
    }
}