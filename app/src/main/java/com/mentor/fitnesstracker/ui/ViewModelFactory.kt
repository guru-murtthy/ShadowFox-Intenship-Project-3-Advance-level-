package com.mentor.fitnesstracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mentor.fitnesstracker.data.repository.FitnessRepository
import com.mentor.fitnesstracker.ui.chart.ChartViewModel
import com.mentor.fitnesstracker.ui.dashboard.DashboardViewModel
import com.mentor.fitnesstracker.ui.settings.SettingsViewModel

class ViewModelFactory(private val repository: FitnessRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ChartViewModel::class.java) -> {
                ChartViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
