package com.mentor.fitnesstracker.data.model

/**
 * Represents a single daily step count record.
 */
data class StepRecord(
    val date: String,
    val steps: Int,
    val calories: Double
)

/**
 * Represents a single heart rate record.
 */
data class HeartRateRecord(
    val time: String,
    val bpm: Int
)
