package com.project24itb156.gglens.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.project24itb156.gglens.model.LensMode
import com.project24itb156.gglens.model.LensResult
import com.project24itb156.gglens.model.LensUiState
import com.project24itb156.gglens.utils.ImageAnalyzer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LensViewModel(application: Application) : AndroidViewModel(application) {

    private val analyzer = ImageAnalyzer(application)

    private val _uiState = MutableStateFlow<LensUiState>(LensUiState.Idle)
    val uiState: StateFlow<LensUiState> = _uiState.asStateFlow()

    private val _currentMode = MutableStateFlow(LensMode.SEARCH)
    val currentMode: StateFlow<LensMode> = _currentMode.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    fun setMode(mode: LensMode) {
        _currentMode.value = mode
        // Re-analyze nếu đã có ảnh
        _capturedBitmap.value?.let { analyze(it) }
    }

    fun analyze(bitmap: Bitmap) {
        _capturedBitmap.value = bitmap
        _uiState.value = LensUiState.Loading

        viewModelScope.launch {
            try {
                val result = analyzer.analyze(bitmap, _currentMode.value)
                _uiState.value = if (result.detectedLabels.isEmpty() && result.extractedText.isEmpty()) {
                    LensUiState.Error("Không nhận diện được. Thử lại với góc chụp khác.")
                } else {
                    LensUiState.Success(result)
                }
            } catch (e: Exception) {
                _uiState.value = LensUiState.Error(
                    e.message ?: "Lỗi không xác định khi phân tích ảnh"
                )
            }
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
