package com.dietapp_1.dietapp2.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.dietapp_1.dietapp2.CalendarAdapter
import com.dietapp_1.dietapp2.DailyBodyLog
import com.dietapp_1.dietapp2.DailyWorkoutDetailAdapter
import com.dietapp_1.dietapp2.LanguageManager
import com.dietapp_1.dietapp2.MainActivity
import com.dietapp_1.dietapp2.R
import com.dietapp_1.dietapp2.WorkoutDataEngine
import com.dietapp_1.dietapp2.WorkoutViewModel
import com.dietapp_1.dietapp2.databinding.DialogBodyLogBinding
import com.dietapp_1.dietapp2.databinding.FragmentRecordsBinding
import com.google.android.gms.ads.AdRequest
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class RecordsFragment : Fragment() {

    private var _binding: FragmentRecordsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkoutViewModel by activityViewModels()

    private var displayMonthCal: Calendar = Calendar.getInstance()
    private var selectedDate: Calendar = Calendar.getInstance()
    private lateinit var detailAdapter: DailyWorkoutDetailAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecordsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.adView.loadAd(AdRequest.Builder().build())

        setupUI()
        setupObservers()
    }

    private fun setupUI() {
        detailAdapter = DailyWorkoutDetailAdapter(
            onEditBodyLog = { log -> showEditBodyLogDialog(log) },
            onDeleteWeight = { dateKey ->
                val prev = viewModel.getBodyLogForDate(dateKey)
                viewModel.deleteWeightForDate(dateKey)
                Snackbar.make(binding.root, getString(R.string.msg_deleted), Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) { prev?.let { viewModel.saveBodyLog(it) } }
                    .show()
            },
            onDeleteInbody = { dateKey ->
                val prev = viewModel.getBodyLogForDate(dateKey)
                viewModel.deleteInbodyForDate(dateKey)
                Snackbar.make(binding.root, getString(R.string.msg_deleted), Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) { prev?.let { viewModel.saveBodyLog(it) } }
                    .show()
            },
            onDeleteMemo = { dateKey ->
                val prev = viewModel.getBodyLogForDate(dateKey)
                viewModel.deleteMemoForDate(dateKey)
                Snackbar.make(binding.root, getString(R.string.msg_deleted), Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) { prev?.let { viewModel.saveBodyLog(it) } }
                    .show()
            },
            onDeleteWorkout = { entry ->
                viewModel.deleteWorkout(entry.id)
                Snackbar.make(binding.root, getString(R.string.msg_deleted), Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo) { viewModel.addWorkout(entry) }
                    .show()
            }
        )
        binding.rvDailyRecords.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDailyRecords.adapter = detailAdapter

        binding.rvCalendar.layoutManager = GridLayoutManager(requireContext(), 7)

        binding.btnPrevMonth.setOnClickListener {
            displayMonthCal.add(Calendar.MONTH, -1)
            updateCalendarUI()
        }

        binding.btnNextMonth.setOnClickListener {
            displayMonthCal.add(Calendar.MONTH, 1)
            updateCalendarUI()
        }

        val jumpToLog = View.OnClickListener {
            viewModel.setSelectedDate(selectedDate)
            (activity as? MainActivity)?.navigateToTab(R.id.nav_home)
        }
        binding.btnGoToday.setOnClickListener(jumpToLog)
        binding.btnLogSelectedDate.setOnClickListener(jumpToLog)

        updateCalendarUI()
        updateDetailView()
    }

    private fun setupObservers() {
        viewModel.workouts.observe(viewLifecycleOwner) {
            updateCalendarUI()
            updateDetailView()
        }
        viewModel.bodyLogs.observe(viewLifecycleOwner) {
            updateCalendarUI()
            updateDetailView()
        }
    }

    private fun updateCalendarUI() {
        val activeLocale = LanguageManager.getActiveLocale(requireContext())
        val monthFmt = SimpleDateFormat("yyyy. MM", activeLocale)
        binding.tvMonth.text = monthFmt.format(displayMonthCal.time)

        val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(displayMonthCal.time)
        val allWorkouts = viewModel.workouts.value.orEmpty()
        val monthWorkouts = allWorkouts.filter { it.dateKey.startsWith(monthPrefix) }
        val monthDays = monthWorkouts.map { it.dateKey }.distinct().size
        val monthSets = monthWorkouts.sumOf { it.totalSets }
        binding.tvMonthSummaryPill.text = getString(R.string.records_month_summary, monthDays, monthSets)

        val dayList = mutableListOf<Date?>()
        val tempCal = (displayMonthCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }

        val firstDayOffset = tempCal.get(Calendar.DAY_OF_WEEK) - 1
        repeat(firstDayOffset) { dayList.add(null) }

        val lastDay = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (i in 1..lastDay) {
            dayList.add(tempCal.time)
            tempCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val workoutDateKeys = allWorkouts.map { it.dateKey }.toSet()
        val bodyLogDateKeys = viewModel.bodyLogs.value.orEmpty()
            .filter { it.hasWeight || it.hasInbody }
            .map { it.dateKey }
            .toSet()

        val adapter = CalendarAdapter(dayList, workoutDateKeys, bodyLogDateKeys, selectedDate) { clickedDate ->
            selectedDate.time = clickedDate
            updateCalendarUI()
            updateDetailView()
        }
        binding.rvCalendar.adapter = adapter
    }

    private fun updateDetailView() {
        val activeLocale = LanguageManager.getActiveLocale(requireContext())
        val dateFmt = DateFormat.getDateInstance(DateFormat.FULL, activeLocale)
        binding.tvSelectedDate.text = dateFmt.format(selectedDate.time)

        val dateKey = WorkoutDataEngine.toDateKey(selectedDate)
        val bodyLog = viewModel.getBodyLogForDate(dateKey)
        val workouts = viewModel.getWorkoutsForDate(dateKey)

        val isEmpty = (bodyLog == null || bodyLog.isEmpty) && workouts.isEmpty()
        if (isEmpty) {
            binding.rvDailyRecords.visibility = View.GONE
            binding.layoutEmptyRecords.visibility = View.VISIBLE
        } else {
            binding.rvDailyRecords.visibility = View.VISIBLE
            binding.layoutEmptyRecords.visibility = View.GONE
            detailAdapter.setData(bodyLog, workouts)
        }
    }

    private fun showEditBodyLogDialog(log: DailyBodyLog) {
        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = DialogBodyLogBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        if (log.weight > 0) sheetBinding.etDialogWeight.setText(log.weight.toString())
        if (log.inbodyScore > 0) sheetBinding.etDialogScore.setText(log.inbodyScore.toString())
        if (log.skeletalMuscleMass > 0) sheetBinding.etDialogMuscle.setText(log.skeletalMuscleMass.toString())
        if (log.bodyFatMass > 0) sheetBinding.etDialogFat.setText(log.bodyFatMass.toString())
        if (log.memo.isNotBlank()) sheetBinding.etDialogMemo.setText(log.memo)

        sheetBinding.btnDialogSaveBodyLog.setOnClickListener {
            viewModel.saveBodyLog(
                log.copy(
                    weight = sheetBinding.etDialogWeight.text.toString().toDoubleOrNull() ?: 0.0,
                    inbodyScore = sheetBinding.etDialogScore.text.toString().toDoubleOrNull() ?: 0.0,
                    skeletalMuscleMass = sheetBinding.etDialogMuscle.text.toString().toDoubleOrNull() ?: 0.0,
                    bodyFatMass = sheetBinding.etDialogFat.text.toString().toDoubleOrNull() ?: 0.0,
                    memo = sheetBinding.etDialogMemo.text.toString().trim()
                )
            )
            dialog.dismiss()
            Snackbar.make(binding.root, getString(R.string.msg_save_success), Snackbar.LENGTH_SHORT).show()
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
