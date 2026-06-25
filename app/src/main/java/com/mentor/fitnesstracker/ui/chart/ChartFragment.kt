package com.mentor.fitnesstracker.ui.chart

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.mentor.fitnesstracker.R
import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.mentor.fitnesstracker.data.repository.FitnessRepository
import com.mentor.fitnesstracker.databinding.FragmentChartBinding
import com.mentor.fitnesstracker.ui.ViewModelFactory
import androidx.lifecycle.asLiveData
import kotlin.math.sqrt

class ChartFragment : Fragment() {

    private var _binding: FragmentChartBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ChartViewModel by viewModels {
        ViewModelFactory(FitnessRepository.getInstance(requireContext()))
    }

    // Real-time chart values
    private val maxSensorEntries = 50
    private val lineEntries = ArrayList<Entry>()
    private var lineDataSet: LineDataSet? = null
    private var lineData: LineData? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupChartStyles()
        setupClickListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        // Start sensor tracking if in sensor mode
        viewModel.isDatasetMode.value?.let { isDataset ->
            if (!isDataset) {
                viewModel.sensorTracker.startTracking()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Stop sensor tracking to save battery
        viewModel.sensorTracker.stopTracking()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupClickListeners() {
        binding.btnBackDashboard.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupChartStyles() {
        // --- Setup Bar Chart Style (Dataset Mode) ---
        binding.barChartDataset.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            isDragEnabled = true
            isScaleXEnabled = true
            isScaleYEnabled = false
            setPinchZoom(false)
            setDrawGridBackground(false)
            legend.textColor = Color.WHITE

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = Color.WHITE
                gridColor = Color.DKGRAY
                granularity = 1f
                labelRotationAngle = -45f
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textColor = Color.WHITE
                gridColor = Color.DKGRAY
                axisMinimum = 0f
            }

            axisRight.isEnabled = false // Disable right axis for clean look
        }

        // --- Setup Line Chart Style (Sensor Mode / Live Oscilloscope) ---
        binding.lineChartSensor.apply {
            description.isEnabled = false
            setTouchEnabled(false)
            isDragEnabled = false
            isScaleXEnabled = false
            isScaleYEnabled = false
            setDrawGridBackground(false)
            legend.textColor = Color.WHITE

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = Color.WHITE
                gridColor = Color.DKGRAY
                setDrawLabels(false) // Hide indices for continuous stream
                setDrawGridLines(false)
            }

            axisLeft.apply {
                textColor = Color.WHITE
                gridColor = Color.DKGRAY
                axisMinimum = 0f
                axisMaximum = 25f // Max gravity acceleration threshold
            }

            axisRight.isEnabled = false
        }

        // Pre-fill line entries with zeroes for the scrolling oscilloscope
        lineEntries.clear()
        for (i in 0 until maxSensorEntries) {
            lineEntries.add(Entry(i.toFloat(), 0f))
        }

        val tealColor = ContextCompat.getColor(requireContext(), R.color.primary)
        lineDataSet = LineDataSet(lineEntries, "Accelerometer Magnitude (m/s²)").apply {
            color = tealColor
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2.5f
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = tealColor
            fillAlpha = 50
        }

        lineData = LineData(lineDataSet)
        binding.lineChartSensor.data = lineData
    }

    private fun observeViewModel() {
        viewModel.isDatasetMode.observe(viewLifecycleOwner) { isDataset ->
            if (isDataset) {
                binding.lineChartSensor.visibility = View.GONE
                binding.barChartDataset.visibility = View.VISIBLE
                binding.textChartSubtitle.text = "Visualizing CSV Ingestion Data"
            } else {
                binding.barChartDataset.visibility = View.GONE
                binding.lineChartSensor.visibility = View.VISIBLE
                binding.textChartSubtitle.text = "Real-Time Accelerometer Waveform"
                // Clear any leftover empty states since sensor mode is self-sufficient
                binding.layoutEmptyChart.visibility = View.GONE
            }
        }

        // Observe loaded dataset files
        viewModel.lastLoadedType.observe(viewLifecycleOwner) { type ->
            viewModel.isDatasetMode.value?.let { isDataset ->
                if (isDataset) {
                    if (type == "steps") {
                        val steps = viewModel.stepRecords.value ?: emptyList()
                        if (steps.isNotEmpty()) {
                            binding.layoutEmptyChart.visibility = View.GONE
                            binding.barChartDataset.visibility = View.VISIBLE
                            displayStepsChart(steps)
                        } else {
                            showEmptyState("Steps CSV is empty.")
                        }
                    } else if (type == "heart_rate") {
                        val hrs = viewModel.heartRateRecords.value ?: emptyList()
                        if (hrs.isNotEmpty()) {
                            binding.layoutEmptyChart.visibility = View.GONE
                            binding.barChartDataset.visibility = View.VISIBLE
                            displayHeartRateChart(hrs)
                        } else {
                            showEmptyState("Heart Rate CSV is empty.")
                        }
                    } else {
                        showEmptyState("Please ingest a CSV dataset in Dashboard mode to view charts.")
                    }
                }
            }
        }

        // Live accelerometer data feed for real-time Line Chart
        viewModel.sensorTracker.accelerometerData.asLiveData().observe(viewLifecycleOwner) { values ->
            viewModel.isDatasetMode.value?.let { isDataset ->
                if (!isDataset && viewModel.sensorTracker.isAccelerometerAvailable) {
                    // Compute absolute vector acceleration magnitude
                    val mag = sqrt((values[0] * values[0] + values[1] * values[1] + values[2] * values[2]).toDouble()).toFloat()
                    updateRealTimeChart(mag)
                }
            }
        }
    }

    private fun showEmptyState(message: String) {
        binding.barChartDataset.visibility = View.GONE
        binding.lineChartSensor.visibility = View.GONE
        binding.layoutEmptyChart.visibility = View.VISIBLE
        binding.textEmptyDescription.text = message
    }

    /**
     * Render steps dataset as a Bar Chart.
     */
    private fun displayStepsChart(records: List<StepRecord>) {
        val entries = ArrayList<BarEntry>()
        val dates = ArrayList<String>()

        for (i in records.indices) {
            val record = records[i]
            entries.add(BarEntry(i.toFloat(), record.steps.toFloat()))
            dates.add(record.date)
        }

        val tealColor = ContextCompat.getColor(requireContext(), R.color.primary)
        val dataSet = BarDataSet(entries, "Daily Steps").apply {
            color = tealColor
            valueTextColor = Color.WHITE
            valueTextSize = 10f
        }

        binding.barChartDataset.apply {
            xAxis.valueFormatter = DateAxisFormatter(dates)
            data = BarData(dataSet)
            animateY(800)
            invalidate()
        }
    }

    /**
     * Render heart rate dataset as a Bar Chart.
     */
    private fun displayHeartRateChart(records: List<HeartRateRecord>) {
        val entries = ArrayList<BarEntry>()
        val times = ArrayList<String>()

        for (i in records.indices) {
            val record = records[i]
            entries.add(BarEntry(i.toFloat(), record.bpm.toFloat()))
            times.add(record.time)
        }

        val purpleColor = ContextCompat.getColor(requireContext(), R.color.secondary)
        val dataSet = BarDataSet(entries, "Heart Rate (BPM)").apply {
            color = purpleColor
            valueTextColor = Color.WHITE
            valueTextSize = 10f
        }

        binding.barChartDataset.apply {
            xAxis.valueFormatter = DateAxisFormatter(times)
            data = BarData(dataSet)
            animateY(800)
            invalidate()
        }
    }

    /**
     * Shift entries left and append the new sensor magnitude reading at the end,
     * creating a scrolling oscilloscope effect.
     */
    private fun updateRealTimeChart(newReading: Float) {
        // Shift values to the left
        for (i in 0 until maxSensorEntries - 1) {
            lineEntries[i].y = lineEntries[i + 1].y
        }
        
        // Append new reading
        lineEntries[maxSensorEntries - 1].y = newReading

        lineDataSet?.notifyDataSetChanged()
        lineData?.notifyDataChanged()
        binding.lineChartSensor.apply {
            notifyDataSetChanged()
            invalidate()
        }
    }

    /**
     * Formats Float X index values back to date/time string labels.
     */
    private class DateAxisFormatter(private val labels: List<String>) : ValueFormatter() {
        override fun getFormattedValue(value: Float): String {
            val idx = value.toInt()
            return if (idx in labels.indices) labels[idx] else ""
        }
    }
}
