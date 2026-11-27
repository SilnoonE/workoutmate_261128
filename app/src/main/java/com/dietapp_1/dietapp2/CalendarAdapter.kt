package com.dietapp_1.dietapp2

import android.graphics.Color
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dietapp_1.dietapp2.databinding.ItemCalendarDayBinding
import java.util.Calendar
import java.util.Date

class CalendarAdapter(
    private val dayList: List<Date?>,
    private val workoutDateKeys: Set<String>,
    private val bodyLogDateKeys: Set<String>,
    private val selectedDate: Calendar,
    private val onDayClick: (Date) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.ViewHolder>() {

    private val selectedKey = WorkoutDataEngine.toDateKey(selectedDate)
    private val todayKey = WorkoutDataEngine.toDateKey(Calendar.getInstance())

    inner class ViewHolder(private val binding: ItemCalendarDayBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(date: Date?) {
            if (date == null) {
                binding.tvDay.text = ""
                binding.dayContainer.background = null
                binding.viewWorkoutDot.visibility = View.GONE
                binding.viewWeightDot.visibility = View.GONE
                binding.root.isClickable = false
                return
            }

            binding.root.isClickable = true
            val cal = Calendar.getInstance().apply { time = date }
            val key = WorkoutDataEngine.toDateKey(cal)
            binding.tvDay.text = cal.get(Calendar.DAY_OF_MONTH).toString()

            val context = binding.root.context
            val isSelected = key == selectedKey
            val isToday = key == todayKey

            when {
                isSelected -> {
                    binding.dayContainer.setBackgroundResource(R.drawable.bg_calendar_selected_premium)
                    binding.tvDay.setTextColor(Color.WHITE)
                    binding.tvDay.setTypeface(null, Typeface.BOLD)
                }
                isToday -> {
                    binding.dayContainer.setBackgroundResource(R.drawable.bg_today_circle)
                    binding.tvDay.setTextColor(ContextCompat.getColor(context, R.color.primary_blue))
                    binding.tvDay.setTypeface(null, Typeface.BOLD)
                }
                else -> {
                    binding.dayContainer.background = null
                    binding.tvDay.setTypeface(null, Typeface.NORMAL)
                    when (cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.SUNDAY -> binding.tvDay.setTextColor(ContextCompat.getColor(context, R.color.sunday_red))
                        Calendar.SATURDAY -> binding.tvDay.setTextColor(ContextCompat.getColor(context, R.color.saturday_blue))
                        else -> binding.tvDay.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                    }
                }
            }

            binding.viewWorkoutDot.visibility = if (key in workoutDateKeys) View.VISIBLE else View.GONE
            binding.viewWeightDot.visibility = if (key in bodyLogDateKeys) View.VISIBLE else View.GONE

            binding.root.setOnClickListener { onDayClick(date) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(dayList[position])

    override fun getItemCount(): Int = dayList.size
}
