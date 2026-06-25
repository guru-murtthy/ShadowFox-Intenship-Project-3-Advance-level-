package com.mentor.fitnesstracker.data.repository

import android.content.Context
import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.mentor.fitnesstracker.data.parser.CsvParser
import com.mentor.fitnesstracker.sensor.SensorTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.InputStream

class FitnessRepository private constructor(context: Context) {

    private val sharedPrefs = context.getSharedPreferences("aura_fit_prefs", Context.MODE_PRIVATE)
    
    // Live Sensor Tracker
    val sensorTracker = SensorTracker(context)

    // In-memory cache of parsed data
    private val _stepRecords = MutableStateFlow<List<StepRecord>>(emptyList())
    val stepRecords: StateFlow<List<StepRecord>> = _stepRecords

    private val _heartRateRecords = MutableStateFlow<List<HeartRateRecord>>(emptyList())
    val heartRateRecords: StateFlow<List<HeartRateRecord>> = _heartRateRecords

    // Selected Ingestion Type (e.g. "steps" or "heart_rate")
    private val _lastLoadedType = MutableStateFlow("")
    val lastLoadedType: StateFlow<String> = _lastLoadedType

    // Track application mode: true = Dataset Mode, false = Sensor Mode
    private val _isDatasetMode = MutableStateFlow(true)
    val isDatasetMode: StateFlow<Boolean> = _isDatasetMode

    fun setMode(isDataset: Boolean) {
        _isDatasetMode.value = isDataset
    }

    /**
     * Parses the steps CSV stream, caches results in memory, and clears conflicting heart rate cache.
     */
    suspend fun parseAndCacheSteps(inputStream: InputStream): Boolean {
        val parsed = CsvParser.parseStepRecords(inputStream)
        _stepRecords.value = parsed
        if (parsed.isNotEmpty()) {
            _heartRateRecords.value = emptyList()
            _lastLoadedType.value = "steps"
        }
        return parsed.isNotEmpty()
    }

    /**
     * Parses the heart rate CSV stream, caches results in memory, and clears conflicting steps cache.
     */
    suspend fun parseAndCacheHeartRate(inputStream: InputStream): Boolean {
        val parsed = CsvParser.parseHeartRateRecords(inputStream)
        _heartRateRecords.value = parsed
        if (parsed.isNotEmpty()) {
            _stepRecords.value = emptyList()
            _lastLoadedType.value = "heart_rate"
        }
        return parsed.isNotEmpty()
    }

    fun clearCache() {
        _stepRecords.value = emptyList()
        _heartRateRecords.value = emptyList()
        _lastLoadedType.value = ""
    }

    // Step Goal Storage
    fun getStepGoal(): Int {
        return sharedPrefs.getInt(KEY_STEP_GOAL, DEFAULT_STEP_GOAL)
    }

    fun saveStepGoal(goal: Int) {
        sharedPrefs.edit().putInt(KEY_STEP_GOAL, goal).apply()
    }

    companion object {
        private const val KEY_STEP_GOAL = "pref_step_goal"
        private const val DEFAULT_STEP_GOAL = 10000

        @Volatile
        private var INSTANCE: FitnessRepository? = null

        fun getInstance(context: Context): FitnessRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = FitnessRepository(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
