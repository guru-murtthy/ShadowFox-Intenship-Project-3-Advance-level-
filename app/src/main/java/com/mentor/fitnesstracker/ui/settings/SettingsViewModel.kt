package com.mentor.fitnesstracker.ui.settings

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.mentor.fitnesstracker.data.repository.FitnessRepository

class SettingsViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _stepGoal = MutableLiveData<Int>()
    val stepGoal: LiveData<Int> = _stepGoal

    private val _toastMessage = MutableLiveData<String?>(null)
    val toastMessage: LiveData<String?> = _toastMessage

    init {
        loadSettings()
    }

    fun loadSettings() {
        _stepGoal.value = repository.getStepGoal()
    }

    /**
     * Validates and saves the step goal.
     * Exposes appropriate validation messages to the UI.
     */
    fun saveStepGoal(goalString: String) {
        val goal = goalString.trim().toIntOrNull()
        if (goal == null || goal <= 0) {
            _toastMessage.value = "Please enter a valid positive number."
            return
        }
        
        repository.saveStepGoal(goal)
        _stepGoal.value = goal
        _toastMessage.value = "Goal updated successfully!"
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }
}
