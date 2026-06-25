package com.mentor.fitnesstracker.data.parser

import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.opencsv.CSVReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.InputStreamReader

object CsvParser {

    /**
     * Parses a CSV of step records from the given [inputStream].
     * Runs on Dispatchers.IO to prevent blocking the UI thread.
     */
    suspend fun parseStepRecords(inputStream: InputStream): List<StepRecord> = withContext(Dispatchers.IO) {
        val records = mutableListOf<StepRecord>()
        var reader: CSVReader? = null
        try {
            reader = CSVReader(InputStreamReader(inputStream))
            val header = reader.readNext() ?: return@withContext emptyList<StepRecord>()

            // Dynamic column mapping
            var dateIndex = -1
            var stepsIndex = -1
            var caloriesIndex = -1

            for (i in header.indices) {
                val col = header[i].trim().lowercase()
                if (col.contains("date") || col.contains("day")) {
                    dateIndex = i
                } else if (col.contains("step")) {
                    stepsIndex = i
                } else if (col.contains("cal")) {
                    caloriesIndex = i
                }
            }

            // Fallbacks if headers weren't found by keyword
            if (dateIndex == -1) dateIndex = 0
            if (stepsIndex == -1) stepsIndex = if (header.size > 1) 1 else 0

            var line: Array<String>?
            while (reader.readNext().also { line = it } != null) {
                val currentLine = line ?: continue
                try {
                    // Check if current line matches header length
                    if (currentLine.size <= maxOf(dateIndex, stepsIndex)) continue

                    val date = currentLine[dateIndex].trim()
                    val stepsStr = currentLine[stepsIndex].trim()
                    val steps = stepsStr.toIntOrNull() ?: 0

                    // Graceful fallback for missing calories column
                    val calories = if (caloriesIndex != -1 && currentLine.size > caloriesIndex) {
                        currentLine[caloriesIndex].trim().toDoubleOrNull() ?: (steps * 0.04)
                    } else {
                        steps * 0.04 // Fallback estimate
                    }

                    if (date.isNotEmpty()) {
                        records.add(StepRecord(date, steps, calories))
                    }
                } catch (e: Exception) {
                    // Skip malformed rows to prevent crash
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                reader?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return@withContext records
    }

    /**
     * Parses a CSV of heart rate records from the given [inputStream].
     * Runs on Dispatchers.IO to prevent blocking the UI thread.
     */
    suspend fun parseHeartRateRecords(inputStream: InputStream): List<HeartRateRecord> = withContext(Dispatchers.IO) {
        val records = mutableListOf<HeartRateRecord>()
        var reader: CSVReader? = null
        try {
            reader = CSVReader(InputStreamReader(inputStream))
            val header = reader.readNext() ?: return@withContext emptyList<HeartRateRecord>()

            // Dynamic column mapping
            var timeIndex = -1
            var bpmIndex = -1

            for (i in header.indices) {
                val col = header[i].trim().lowercase()
                if (col.contains("time") || col.contains("date") || col.contains("timestamp")) {
                    timeIndex = i
                } else if (col.contains("bpm") || col.contains("heart") || col.contains("rate")) {
                    bpmIndex = i
                }
            }

            // Fallbacks if headers weren't found by keyword
            if (timeIndex == -1) timeIndex = 0
            if (bpmIndex == -1) bpmIndex = if (header.size > 1) 1 else 0

            var line: Array<String>?
            while (reader.readNext().also { line = it } != null) {
                val currentLine = line ?: continue
                try {
                    if (currentLine.size <= maxOf(timeIndex, bpmIndex)) continue

                    val time = currentLine[timeIndex].trim()
                    val bpmStr = currentLine[bpmIndex].trim()
                    val bpm = bpmStr.toIntOrNull() ?: 0

                    if (time.isNotEmpty() && bpm > 0) {
                        records.add(HeartRateRecord(time, bpm))
                    }
                } catch (e: Exception) {
                    // Skip malformed rows
                    e.printStackTrace()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try {
                reader?.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return@withContext records
    }
}
