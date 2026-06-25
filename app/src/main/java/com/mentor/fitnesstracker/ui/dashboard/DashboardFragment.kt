package com.mentor.fitnesstracker.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mentor.fitnesstracker.R
import com.mentor.fitnesstracker.data.repository.FitnessRepository
import com.mentor.fitnesstracker.databinding.FragmentDashboardBinding
import com.mentor.fitnesstracker.ui.ViewModelFactory
import com.mentor.fitnesstracker.utils.NotificationHelper
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    // Initialize ViewModel using our factory
    private val viewModel: DashboardViewModel by viewModels {
        ViewModelFactory(FitnessRepository.getInstance(requireContext()))
    }

    private lateinit var adapter: FitnessListAdapter

    // File pickers
    private var pendingCsvType: String = "steps"
    private val pickCsvLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(it)
                if (inputStream != null) {
                    viewModel.loadCsvDataset(inputStream, pendingCsvType)
                } else {
                    Toast.makeText(context, R.string.error_file_pick_failed, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private var hasTriggeredGoalNotification = false

    // Permission launcher for both sensors and notifications
    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val activityGranted = permissions[Manifest.permission.ACTIVITY_RECOGNITION] ?: true
        val notificationGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: true

        if (activityGranted) {
            viewModel.setDatasetModeActive(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationGranted) {
                Toast.makeText(context, "Goal reach notifications disabled (permission denied).", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, R.string.permission_denied_toast, Toast.LENGTH_SHORT).show()
            updateToggleButtons(true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        // Refresh preferences like daily step goal in case they changed
        viewModel.refreshStepGoal()
        // Reset the goal notification trigger flag for new session
        viewModel.isDatasetMode.value?.let { isDataset ->
            if (!isDataset) {
                hasTriggeredGoalNotification = false
                viewModel.startSensorTracking()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // UNREGISTER sensor listener to prevent battery drain
        viewModel.stopSensorTracking()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupRecyclerView() {
        adapter = FitnessListAdapter()
        binding.recyclerViewDataset.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewDataset.adapter = adapter
    }

    private fun setupClickListeners() {
        binding.btnModeDataset.setOnClickListener {
            viewModel.setDatasetModeActive(true)
        }

        binding.btnModeSensor.setOnClickListener {
            hasTriggeredGoalNotification = false
            checkSensorPermissionsAndToggle()
        }

        binding.btnPickStepsCsv.setOnClickListener {
            pendingCsvType = "steps"
            pickCsvLauncher.launch("*/*") // Support CSVs using any mime type
        }

        binding.btnPickHrCsv.setOnClickListener {
            pendingCsvType = "heart_rate"
            pickCsvLauncher.launch("*/*")
        }

        binding.btnClearData.setOnClickListener {
            viewModel.clearDataset()
        }

        binding.btnGotoCharts.setOnClickListener {
            findNavController().navigate(R.id.action_dashboardFragment_to_chartFragment)
        }

        binding.btnGotoSettings.setOnClickListener {
            findNavController().navigate(R.id.action_dashboardFragment_to_settingsFragment)
        }
    }

    private fun observeViewModel() {
        // Toggle Panel Visibility based on active Mode
        viewModel.isDatasetMode.observe(viewLifecycleOwner) { isDatasetMode ->
            updateToggleButtons(isDatasetMode)
            if (isDatasetMode) {
                binding.layoutDatasetMode.visibility = View.VISIBLE
                binding.layoutSensorMode.visibility = View.GONE
            } else {
                binding.layoutDatasetMode.visibility = View.GONE
                binding.layoutSensorMode.visibility = View.VISIBLE
            }
        }

        // Loading
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressLoader.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        // Messages
        viewModel.errorMessage.observe(viewLifecycleOwner) { errorMsg ->
            errorMsg?.let {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Import Error")
                    .setMessage(it)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

        viewModel.successMessage.observe(viewLifecycleOwner) { successMsg ->
            successMsg?.let {
                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            }
        }

        // Live steps & goal progress
        viewModel.stepGoal.observe(viewLifecycleOwner) { goal ->
            binding.progressSteps.max = goal
            updateStepProgress()
        }

        viewModel.liveStepCount.observe(viewLifecycleOwner) { steps ->
            updateStepProgress()
            
            // Check step goal achievement
            val goal = viewModel.stepGoal.value ?: 10000
            if (steps >= goal && steps > 0 && !hasTriggeredGoalNotification) {
                hasTriggeredGoalNotification = true
                NotificationHelper.showGoalReachedNotification(requireContext(), steps, goal)
            }
        }

        // Dataset values observer
        viewModel.lastLoadedType.observe(viewLifecycleOwner) { type ->
            when (type) {
                "steps" -> {
                    viewModel.stepRecords.value?.let {
                        adapter.submitList(it)
                        binding.textDatasetStatus.text = "Loaded Steps CSV (${it.size} rows)"
                    }
                }
                "heart_rate" -> {
                    viewModel.heartRateRecords.value?.let {
                        adapter.submitList(it)
                        binding.textDatasetStatus.text = "Loaded Heart Rate CSV (${it.size} rows)"
                    }
                }
                else -> {
                    adapter.submitList(emptyList())
                    binding.textDatasetStatus.text = getString(R.string.no_data_loaded)
                    binding.textCalorieInsight.text = getString(R.string.insight_empty)
                }
            }
        }

        // Weekly calories insight
        viewModel.weeklyCalorieAverage.observe(viewLifecycleOwner) { averageCalories ->
            if (viewModel.lastLoadedType.value == "steps" && averageCalories > 0.0) {
                binding.cardCalorieInsight.visibility = View.VISIBLE
                binding.textCalorieInsight.text = String.format(Locale.getDefault(), "%.1f kcal/week", averageCalories)
            } else {
                binding.cardCalorieInsight.visibility = View.GONE
            }
        }

        // Accelerometer Sensor readings
        viewModel.accelerometerData.observe(viewLifecycleOwner) { values ->
            if (viewModel.sensorTracker.isAccelerometerAvailable) {
                binding.textLiveAccelerometer.text = String.format(
                    Locale.getDefault(),
                    "X: %6.2f | Y: %6.2f | Z: %6.2f",
                    values[0], values[1], values[2]
                )
            } else {
                binding.textLiveAccelerometer.text = getString(R.string.sensor_not_available)
            }
        }

        // Gyroscope Sensor readings
        viewModel.gyroscopeData.observe(viewLifecycleOwner) { values ->
            if (viewModel.sensorTracker.isGyroscopeAvailable) {
                binding.textLiveGyroscope.text = String.format(
                    Locale.getDefault(),
                    "X: %6.2f | Y: %6.2f | Z: %6.2f",
                    values[0], values[1], values[2]
                )
            } else {
                binding.textLiveGyroscope.text = getString(R.string.sensor_not_available)
            }
        }
    }

    private fun updateStepProgress() {
        val steps = viewModel.liveStepCount.value ?: 0
        val goal = viewModel.stepGoal.value ?: 10000
        binding.textLiveSteps.text = getString(R.string.steps_count_format, steps, goal)
        binding.progressSteps.progress = steps

        val percentage = if (goal > 0) (steps * 100) / goal else 0
        binding.textGoalProgressPercent.text = "$percentage% of daily goal completed"
    }

    private fun updateToggleButtons(isDatasetActive: Boolean) {
        if (isDatasetActive) {
            binding.btnModeDataset.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.primary))
            binding.btnModeDataset.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_primary))
            binding.btnModeSensor.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.transparent))
            binding.btnModeSensor.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_background))
        } else {
            binding.btnModeSensor.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.primary))
            binding.btnModeSensor.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_primary))
            binding.btnModeDataset.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.transparent))
            binding.btnModeDataset.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_background))
        }
    }

    /**
     * Handles Android 10+ Activity Recognition and Android 13+ Notification permissions before starting Sensor Mode.
     */
    private fun checkSensorPermissionsAndToggle() {
        val permissionsNeeded = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsNeeded.isEmpty()) {
            viewModel.setDatasetModeActive(false)
        } else {
            // Check if rationales are needed
            val needsRationale = permissionsNeeded.any { shouldShowRequestPermissionRationale(it) }
            if (needsRationale) {
                val message = if (permissionsNeeded.contains(Manifest.permission.ACTIVITY_RECOGNITION)) {
                    getString(R.string.permission_rationale_recognition)
                } else {
                    getString(R.string.permission_rationale_notifications)
                }
                
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Permissions Required")
                    .setMessage(message)
                    .setPositiveButton("Grant") { _, _ ->
                        requestPermissionsLauncher.launch(permissionsNeeded.toTypedArray())
                    }
                    .setNegativeButton("Cancel") { dialog, _ ->
                        dialog.dismiss()
                        updateToggleButtons(true)
                    }
                    .show()
            } else {
                requestPermissionsLauncher.launch(permissionsNeeded.toTypedArray())
            }
        }
    }
}
