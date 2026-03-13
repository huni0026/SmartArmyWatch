package com.platformforge.tiger.presentation.ui.screen.health

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platformforge.tiger.data.model.fitness.FitnessStatusResponse
import com.platformforge.tiger.service.FitnessApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HealthDashboardViewModel : ViewModel() {
    companion object {
        private const val TAG = "HealthDashboardViewModel"
    }

    private val fitnessApiService = FitnessApiService()

    private val _fitnessStatus = MutableStateFlow<FitnessStatusResponse?>(null)
    val fitnessStatus: StateFlow<FitnessStatusResponse?> = _fitnessStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadFitnessStatus()
    }

    fun loadFitnessStatus() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _errorMessage.value = null
                Log.d(TAG, "Loading fitness status...")

                val response = fitnessApiService.getMyFitnessStatus()
                if (response != null) {
                    _fitnessStatus.value = response
                    Log.d(TAG, "Fitness status loaded: ${response.courses.size} courses")
                } else {
                    _errorMessage.value = "활동량 정보를 불러올 수 없습니다"
                    Log.e(TAG, "Failed to load fitness status")
                }
            } catch (e: Exception) {
                _errorMessage.value = "오류가 발생했습니다: ${e.message}"
                Log.e(TAG, "Error loading fitness status", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
