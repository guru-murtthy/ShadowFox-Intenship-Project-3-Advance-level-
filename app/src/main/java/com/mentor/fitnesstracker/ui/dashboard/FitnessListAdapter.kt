package com.mentor.fitnesstracker.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mentor.fitnesstracker.data.model.HeartRateRecord
import com.mentor.fitnesstracker.data.model.StepRecord
import com.mentor.fitnesstracker.databinding.ItemHeartRateBinding
import com.mentor.fitnesstracker.databinding.ItemStepBinding
import java.util.Locale

class FitnessListAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<Any>()

    companion object {
        private const val TYPE_STEP = 0
        private const val TYPE_HEART_RATE = 1
    }

    /**
     * Updates the adapter list and redraws the Recycler View.
     */
    fun submitList(newItems: List<Any>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is StepRecord -> TYPE_STEP
            is HeartRateRecord -> TYPE_HEART_RATE
            else -> throw IllegalArgumentException("Unknown item type at position $position: ${items[position]::class.java.simpleName}")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_STEP -> {
                val binding = ItemStepBinding.inflate(inflater, parent, false)
                StepViewHolder(binding)
            }
            TYPE_HEART_RATE -> {
                val binding = ItemHeartRateBinding.inflate(inflater, parent, false)
                HeartRateViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is StepViewHolder -> {
                val record = items[position] as StepRecord
                holder.bind(record)
            }
            is HeartRateViewHolder -> {
                val record = items[position] as HeartRateRecord
                holder.bind(record)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    class StepViewHolder(private val binding: ItemStepBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: StepRecord) {
            binding.textDate.text = record.date
            binding.textCalories.text = String.format(Locale.getDefault(), "%.1f kcal", record.calories)
            binding.textSteps.text = String.format(Locale.getDefault(), "%,d steps", record.steps)
        }
    }

    class HeartRateViewHolder(private val binding: ItemHeartRateBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(record: HeartRateRecord) {
            binding.textTime.text = record.time
            binding.textBpm.text = String.format(Locale.getDefault(), "%d bpm", record.bpm)
        }
    }
}
