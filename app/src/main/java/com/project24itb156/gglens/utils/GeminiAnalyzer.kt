package com.project24itb156.gglens.utils

import android.graphics.Bitmap
import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.project24itb156.gglens.BuildConfig

class GeminiAnalyzer {

    private val model = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    suspend fun describe(bitmap: Bitmap, tfliteLabels: List<String>): String {
        return try {
            val labelsHint = if (tfliteLabels.isNotEmpty())
                "TFLite gợi ý đây có thể là: ${tfliteLabels.joinToString(", ")}."
            else ""

            val prompt = """
                $labelsHint
                Nhìn vào ảnh và cho biết:
                1. Đây là vật gì / sản phẩm gì?
                2. Từ khóa tìm kiếm Google tốt nhất (tiếng Anh, ngắn gọn 2-4 từ)
                
                Trả lời đúng format JSON, không thêm gì khác:
                {
                  "name": "tên vật thể/sản phẩm",
                  "searchQuery": "best search keyword"
                }
            """.trimIndent()

            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            val rawResponse = response.text?.trim() ?: ""
            // Làm sạch chuỗi JSON trả về
            rawResponse
                .replace("```json", "")
                .replace("```", "")
                .trim()

        } catch (e: Exception) {
            Log.e("GeminiAnalyzer", "Lỗi: ${e.message}")
            ""
        }
    }
}