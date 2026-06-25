package com.mentor.fitnesstracker.ui.dashboard

import android.view.View
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.mentor.fitnesstracker.data.repository.FitnessRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.InputStream

class DashboardViewModel(private val repository: FitnessRepository) : ViewModel() {

    // UI state
    val isDatasetMode: LiveData<Boolean> = repository.isDatasetMode.asLiveData()
    val lastLoadedType: LiveData<String> = repository.lastLoadedType.asLiveData()

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>(null)
    val errorMessage: LiveData<String?> = _errorMessage

    private val _successMessage = MutableLiveData<String?>(null)
    val successMessage: LiveData<String?> = _successMessage

    // Data sources
    val stepRecords: LiveData<List<StepRecord>> = repository.stepRecords.asLiveData()
    val heartRateRecords: LiveData<List<HeartRateRecord>> = repository.heartRateRecords.asLiveData()

    // Sensor Live Streams
    val accelerometerData: LiveData<FloatArray> = repository.sensorTracker.accelerometerData.asLiveData()
    val gyroscopeData: LiveData<FloatArray> = repository.sensorTracker.gyroscopeData.asLiveData()
    val liveStepCount: LiveData<Int> = repository.sensorTracker.stepCountData.asLiveData()

    // Preferences
    private val _stepGoal = MutableLiveData(repository.getStepGoal())
    val stepGoal: LiveData<Int> = _stepGoal

    // Derived Insights
    val weeklyCalorieAverage: LiveData<Double> = repository.stepRecords.map { records ->
        calculateWeeklyAverage(records)
    }.asLiveData()

    val sensorTracker = repository.sensorTracker

    fun toggleMode() {
        val current = repository.isDatasetMode.value
        repository.setMode(!current)
        if (current) {
            // Switched from dataset mode to sensor mode -> start sensors
            startSensorTracking()
        } else {
            // Switched from sensor mode to dataset mode -> stop sensors
            stopSensorTracking()
        }
    }

    fun setDatasetModeActive(active: Boolean) {
        repository.setMode(active)
        if (active) {
            stopSensorTracking()
        } else {
            startSensorTracking()
        }
    }

    fun startSensorTracking() {
        if (!repository.isDatasetMode.value) {
            repository.sensorTracker.startTracking()
        }
    }

    fun stopSensorTracking() {
        repository.sensorTracker.stopTracking()
    }

    fun refreshStepGoal() {
        _stepGoal.value = repository.getStepGoal()
    }

    /**
     * Loads and parses a CSV dataset based on the specified [type] ("steps" or "heart_rate").
     */
    fun loadCsvDataset(inputStream: InputStream, type: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null

            try {
                val success = if (type == "steps") {
                    repository.parseAndCacheSteps(inputStream)
                } else {
                    repository.parseAndCacheHeartRate(inputStream)
                }

                if (success) {
                    _successMessage.value = "Successfully loaded $type CSV dataset!"
                } else {
                    _errorMessage.value = "The CSV contains no valid data or is empty."
                }
            } catch (e: Exception) {
                _errorMessage.value = "Parsing error: ${e.localizedMessage ?: "Invalid file format."}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearDataset() {
        repository.clearCache()
        _successMessage.value = "Dataset cleared."
    }

    override fun onCleared() {
        super.onCleared()
        stopSensorTracking()
    }

    /**
     * Compute weekly average calories burned.
     * Takes total calories and divides by number of unique weeks (calculated as unique days / 7).
     */
    private fun calculateWeeklyAverage(records: List<StepRecord>): Double {
        if (records.isEmpty()) return 0.0
        val totalCalories = records.sumOf { it.calories }
        val uniqueDays = records.map { it.date }.distinct().size
        val weeks = maxOf(1.0, uniqueDays / 7.0)
        return totalCalories / weeks
    }
}
