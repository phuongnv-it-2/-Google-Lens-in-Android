package com.project24itb156.gglens.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.project24itb156.gglens.BuildConfig
import com.project24itb156.gglens.api.*
import com.project24itb156.gglens.model.LensMode
import com.project24itb156.gglens.model.LensResult
import com.project24itb156.gglens.model.LensUiState
import com.project24itb156.gglens.model.SearchResult
import com.project24itb156.gglens.utils.ImageAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class LensViewModel(application: Application) : AndroidViewModel(application) {

    private val analyzer = ImageAnalyzer(application)

    private val _uiState = MutableStateFlow<LensUiState>(LensUiState.Idle)
    val uiState: StateFlow<LensUiState> = _uiState.asStateFlow()

    private val _currentMode = MutableStateFlow(LensMode.SEARCH)
    val currentMode: StateFlow<LensMode> = _currentMode.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    // Sử dụng API Key và CX từ BuildConfig (Lấy từ build.gradle.kts)
    private val SEARCH_API_KEY = BuildConfig.CLOUD_VISION_API_KEY
    private val SEARCH_CX = BuildConfig.SEARCH_CX

    private val googleRetrofit = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    private val googleSearchApi = googleRetrofit.create(GoogleSearchApi::class.java)

    private val nodeRetrofit = Retrofit.Builder()
        .baseUrl("http://10.0.2.2:3000/") 
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    private val nodeApi = nodeRetrofit.create(NodeApi::class.java)

    fun setMode(mode: LensMode) {
        _currentMode.value = mode
    }

    private fun resizeBitmap(bitmap: Bitmap, maxSize: Int = 1024): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int

        if (width > height) {
            newWidth = maxSize
            newHeight = (maxSize / ratio).toInt()
        } else {
            newHeight = maxSize
            newWidth = (maxSize * ratio).toInt()
        }

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun analyze(bitmap: Bitmap) {
        _capturedBitmap.value = bitmap
        _uiState.value = LensUiState.Loading

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resizedBitmap = resizeBitmap(bitmap, 512)
                val result = analyzer.analyze(resizedBitmap, _currentMode.value)

                if (_currentMode.value == LensMode.SEARCH || _currentMode.value == LensMode.SHOPPING) {
                    if (result.detectedLabels.isNotEmpty()) {
                        performRetrofitSearch(result.searchQuery, result)
                    } else {
                        _uiState.value = LensUiState.Error("Không tìm thấy nhãn để tìm kiếm.")
                    }
                } else {
                    _uiState.value = LensUiState.Success(result)
                }

            } catch (e: Exception) {
                _uiState.value = LensUiState.Error(e.message ?: "Lỗi hệ thống khi phân tích")
            }
        }
    }

    private suspend fun performRetrofitSearch(query: String, baseResult: LensResult) {
        try {
            if (SEARCH_CX.contains("YOUR_ACTUAL_CX_ID")) {
                Log.w("LensViewModel", "Chưa cấu hình SEARCH_CX, chỉ hiển thị kết quả Vision")
                _uiState.value = LensUiState.Success(baseResult)
                return
            }

            val response = googleSearchApi.search(SEARCH_API_KEY, SEARCH_CX, query)
            val searchResults = response.items?.map { 
                SearchResult(it.title, it.link, it.snippet ?: "") 
            } ?: emptyList()

            val finalResult = baseResult.copy(searchResults = searchResults)
            _uiState.value = LensUiState.Success(finalResult)

            saveSearchToNode(query, _currentMode.value.name, searchResults.size)

        } catch (e: Exception) {
            Log.e("LensViewModel", "Search API Error: ${e.message}")
            _uiState.value = LensUiState.Success(baseResult)
        }
    }

    private suspend fun saveSearchToNode(query: String, mode: String, count: Int) {
        try {
            val history = HistoryRequest(
                query = query,
                mode = mode,
                resultCount = count
            )
            nodeApi.saveHistory(history)
        } catch (e: Exception) {
            Log.e("LensViewModel", "Lỗi Node.js Backend: ${e.message}")
        }
    }

    fun reset() {
        _uiState.value = LensUiState.Idle
        _capturedBitmap.value = null
    }

    override fun onCleared() {
        super.onCleared()
        analyzer.close()
    }
}