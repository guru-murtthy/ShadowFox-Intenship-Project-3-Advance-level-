package com.mentor.fitnesstracker.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.mentor.fitnesstracker.data.repository.FitnessRepository
import com.mentor.fitnesstracker.databinding.FragmentSettingsBinding
import com.mentor.fitnesstracker.ui.ViewModelFactory

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        ViewModelFactory(FitnessRepository.getInstance(requireContext()))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Observe stored goal
        viewModel.stepGoal.observe(viewLifecycleOwner) { goal ->
            binding.editStepGoal.setText(goal.toString())
        }

        // Observe validation messages
        viewModel.toastMessage.observe(viewLifecycleOwner) { msg ->
            msg?.let {
                Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                viewModel.clearToastMessage()
            }
        }

        // Save Click
        binding.btnSaveGoal.setOnClickListener {
            val input = binding.editStepGoal.text.toString()
            viewModel.saveStepGoal(input)
        }

        // Navigation Back
        binding.btnSettingsBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
