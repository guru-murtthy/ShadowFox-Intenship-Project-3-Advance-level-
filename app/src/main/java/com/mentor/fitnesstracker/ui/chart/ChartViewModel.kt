package com.mentor.fitnesstracker.ui.chart

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.mentor.fitnesstracker.data.repository.FitnessRepository

class ChartViewModel(private val repository: FitnessRepository) : ViewModel() {

    // Dataset records
    val stepRecords: LiveData<List<StepRecord>> = repository.stepRecords.asLiveData()
    val heartRateRecords: LiveData<List<HeartRateRecord>> = repository.heartRateRecords.asLiveData()
    val lastLoadedType: LiveData<String> = repository.lastLoadedType.asLiveData()

    // Mode
    val isDatasetMode: LiveData<Boolean> = repository.isDatasetMode.asLiveData()

    // Sensor Tracker access
    val sensorTracker = repository.sensorTracker
}
