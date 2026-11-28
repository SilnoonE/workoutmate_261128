package com.dietapp_1.dietapp2.fragments

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.dietapp_1.dietapp2.AddedWorkoutAdapter
import com.dietapp_1.dietapp2.DailyBodyLog
import com.dietapp_1.dietapp2.ExerciseCatalog
import com.dietapp_1.dietapp2.LanguageManager
import com.dietapp_1.dietapp2.R
import com.dietapp_1.dietapp2.UserGoals
import com.dietapp_1.dietapp2.WorkoutDataEngine
import com.dietapp_1.dietapp2.WorkoutEntry
import com.dietapp_1.dietapp2.WorkoutSet
import com.dietapp_1.dietapp2.WorkoutViewModel
import com.dietapp_1.dietapp2.databinding.DialogAddExerciseBinding
import com.dietapp_1.dietapp2.databinding.DialogBodyLogBinding
import com.dietapp_1.dietapp2.databinding.FragmentTodayBinding
import com.dietapp_1.dietapp2.databinding.ItemWorkoutSetRowBinding
import com.google.android.gms.ads.AdRequest
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class TodayFragment : Fragment() {

    private var _binding: FragmentTodayBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkoutViewModel by activityViewModels()

    private var selectedCategoryKey: String = ""
    private var selectedExerciseName: String = ""
    private var selectedCustomName: String = ""

    private val setRowBindings = mutableListOf<ItemWorkoutSetRowBinding>()
    private lateinit var workoutAdapter: AddedWorkoutAdapter

    // Rest Timer State
    private var restTimer: CountDownTimer? = null
    private var timerTotalSeconds: Int = 90
    private var timerRemainingMillis: Long = 90_000L
    private var isTimerRunning: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.adView.loadAd(AdRequest.Builder().build())

        setupRecyclerView()
        setupDateSwitcher()
        setupBodyLogCard()
        setupRestTimer()
        setupBodyPartChips()
        setupWorkoutActions()
        setupObservers()
    }

    private fun currentLangCode(): String = LanguageManager.getCurrentLanguageCode(requireContext())

    private fun setupRecyclerView() {
        workoutAdapter = AddedWorkoutAdapter(emptyList()) { entry ->
            viewModel.deleteWorkout(entry.id)
            Snackbar.make(binding.root, getString(R.string.msg_deleted), Snackbar.LENGTH_LONG)
                .setAction(R.string.undo) { viewModel.addWorkout(entry) }
                .show()
        }
        binding.rvAddedWorkouts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAddedWorkouts.adapter = workoutAdapter
    }

    private fun setupDateSwitcher() {
        binding.btnPrevDay.setOnClickListener { viewModel.shiftSelectedDate(-1) }
        binding.btnNextDay.setOnClickListener { viewModel.shiftSelectedDate(1) }
        binding.btnJumpToday.setOnClickListener { viewModel.resetSelectedDateToToday() }
    }

    private fun setupBodyLogCard() {
        val openDialog = View.OnClickListener { showBodyLogBottomSheet() }
        binding.btnEditBodyLog.setOnClickListener(openDialog)
        binding.cardBodyLog.setOnClickListener(openDialog)
    }

    private fun setupRestTimer() {
        // Restore running or paused timer seamlessly across tab switches
        timerTotalSeconds = viewModel.timerTotalSeconds
        if (viewModel.timerRunning) {
            val remaining = viewModel.timerEndAtElapsedMs - SystemClock.elapsedRealtime()
            if (remaining > 0L) {
                timerRemainingMillis = remaining
                startRestTimer(remaining)
            } else {
                viewModel.timerRunning = false
                viewModel.timerPausedRemainingMs = 0L
                timerRemainingMillis = 0L
                binding.tvTimerStatus.text = getString(R.string.rest_timer_done)
                renderTimerUI()
            }
        } else {
            timerRemainingMillis = viewModel.timerPausedRemainingMs
            renderTimerUI()
        }

        binding.btnTimer60.setOnClickListener { setTimerSeconds(60, autoStart = true) }
        binding.btnTimer90.setOnClickListener { setTimerSeconds(90, autoStart = true) }
        binding.btnTimer120.setOnClickListener { setTimerSeconds(120, autoStart = true) }
        binding.btnTimerPlus30.setOnClickListener {
            val nextSec = ((timerRemainingMillis / 1000L).toInt() + 30).coerceAtMost(600)
            timerTotalSeconds = maxOf(timerTotalSeconds, nextSec)
            viewModel.timerTotalSeconds = timerTotalSeconds
            timerRemainingMillis = nextSec * 1000L
            viewModel.timerPausedRemainingMs = timerRemainingMillis
            if (isTimerRunning) {
                startRestTimer(timerRemainingMillis)
            } else {
                renderTimerUI()
            }
        }
        binding.btnTimerStartPause.setOnClickListener {
            if (isTimerRunning) pauseRestTimer() else startRestTimer(
                if (timerRemainingMillis <= 0L) timerTotalSeconds * 1000L else timerRemainingMillis
            )
        }
        binding.btnTimerReset.setOnClickListener {
            pauseRestTimer()
            timerTotalSeconds = viewModel.userGoals.value?.defaultRestSeconds ?: 90
            timerRemainingMillis = timerTotalSeconds * 1000L
            viewModel.timerTotalSeconds = timerTotalSeconds
            viewModel.timerPausedRemainingMs = timerRemainingMillis
            binding.tvTimerStatus.text = getString(R.string.rest_timer_ready)
            renderTimerUI()
        }
    }

    private fun setTimerSeconds(seconds: Int, autoStart: Boolean) {
        pauseRestTimer()
        timerTotalSeconds = seconds
        timerRemainingMillis = seconds * 1000L
        viewModel.timerTotalSeconds = timerTotalSeconds
        viewModel.timerPausedRemainingMs = timerRemainingMillis
        if (autoStart) {
            startRestTimer(timerRemainingMillis)
        } else {
            renderTimerUI()
        }
    }

    private fun startRestTimer(durationMillis: Long) {
        restTimer?.cancel()
        isTimerRunning = true
        viewModel.timerRunning = true
        viewModel.timerTotalSeconds = timerTotalSeconds
        viewModel.timerEndAtElapsedMs = SystemClock.elapsedRealtime() + durationMillis
        binding.tvTimerStatus.text = getString(R.string.rest_timer_running)
        binding.btnTimerStartPause.text = getString(R.string.timer_pause)

        restTimer = object : CountDownTimer(durationMillis, 250L) {
            override fun onTick(millisUntilFinished: Long) {
                if (_binding == null) return
                timerRemainingMillis = millisUntilFinished
                viewModel.timerPausedRemainingMs = millisUntilFinished
                renderTimerUI()
            }

            override fun onFinish() {
                if (_binding == null) return
                isTimerRunning = false
                viewModel.timerRunning = false
                timerRemainingMillis = 0L
                viewModel.timerPausedRemainingMs = 0L
                renderTimerUI()
                binding.tvTimerStatus.text = getString(R.string.rest_timer_done)
                binding.btnTimerStartPause.text = getString(R.string.timer_start)
                vibrateRestDone()
            }
        }.start()
    }

    private fun pauseRestTimer() {
        restTimer?.cancel()
        restTimer = null
        isTimerRunning = false
        viewModel.timerRunning = false
        viewModel.timerPausedRemainingMs = timerRemainingMillis
        if (_binding != null) {
            binding.btnTimerStartPause.text = getString(R.string.timer_start)
        }
    }

    private fun renderTimerUI() {
        val totalSec = ((timerRemainingMillis + 999L) / 1000L).toInt().coerceAtLeast(0)
        val mins = totalSec / 60
        val secs = totalSec % 60
        binding.tvTimerDisplay.text = String.format(Locale.US, "%02d:%02d", mins, secs)
        val pct = if (timerTotalSeconds > 0) {
            ((timerRemainingMillis.toDouble() / (timerTotalSeconds * 1000.0)) * 100.0)
                .roundToInt().coerceIn(0, 100)
        } else 0
        binding.progressRestTimer.setProgressCompat(pct, false)
    }

    private fun vibrateRestDone() {
        runCatching {
            val ctx = requireContext()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 220), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 220), -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(300)
                }
            }
        }
    }

    private fun setupWorkoutActions() {
        binding.btnLoadLastRoutine.setOnClickListener {
            val cal = viewModel.selectedDate.value ?: Calendar.getInstance()
            val loaded = viewModel.loadLastRoutineToDate(cal)
            if (loaded > 0) {
                Snackbar.make(binding.root, getString(R.string.msg_routine_loaded, loaded), Snackbar.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), getString(R.string.msg_no_last_routine), Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnAddCustomExercise.setOnClickListener { showAddCustomExerciseDialog() }
        binding.btnAddSetRow.setOnClickListener { addSetRow(copyLast = true) }
        binding.btnAddWorkoutToList.setOnClickListener { saveStrengthWorkout() }
        binding.btnAddCardioToList.setOnClickListener { saveCardioWorkout() }
    }

    private fun setupObservers() {
        viewModel.selectedDate.observe(viewLifecycleOwner) { date ->
            val fmt = DateFormat.getDateInstance(DateFormat.FULL, LanguageManager.getActiveLocale(requireContext()))
            binding.tvTodayDate.text = fmt.format(date.time)
            val isToday = WorkoutDataEngine.toDateKey(date) == WorkoutDataEngine.toDateKey(Calendar.getInstance())
            binding.btnJumpToday.visibility = if (isToday) View.GONE else View.VISIBLE
            refreshAllUI()
        }
        viewModel.workouts.observe(viewLifecycleOwner) { refreshAllUI() }
        viewModel.bodyLogs.observe(viewLifecycleOwner) { refreshAllUI() }
        viewModel.userGoals.observe(viewLifecycleOwner) { goals ->
            if (!viewModel.timerRunning && viewModel.timerTotalSeconds != goals.defaultRestSeconds) {
                timerTotalSeconds = goals.defaultRestSeconds
                timerRemainingMillis = timerTotalSeconds * 1000L
                viewModel.timerTotalSeconds = timerTotalSeconds
                viewModel.timerPausedRemainingMs = timerRemainingMillis
                renderTimerUI()
            }
            refreshAllUI()
        }
    }

    private fun refreshAllUI() {
        val dateKey = viewModel.getSelectedDateKey()
        val goals = viewModel.userGoals.value ?: UserGoals()
        val dayWorkouts = viewModel.getWorkoutsForDate(dateKey)
        val dayBodyLog = viewModel.getBodyLogForDate(dateKey)

        // 1. Hero Card: Weekly Goal Ring, Streak, Today Metrics
        val weekDays = viewModel.getThisWeekWorkoutDays()
        val goalPct = WorkoutDataEngine.calculateWeeklyProgressPercent(weekDays, goals.weeklyWorkoutGoal)
        binding.progressWeeklyGoal.setProgressCompat(goalPct, true)
        binding.tvGoalPercent.text = "$goalPct%"
        binding.tvWeeklyGoalDetail.text = getString(R.string.weekly_goal_progress, weekDays, goals.weeklyWorkoutGoal)

        val streak = viewModel.getStreakDays()
        binding.tvStreakBadge.text = if (streak > 0) {
            "🔥 ${getString(R.string.streak_days, streak)}"
        } else {
            "⚡ ${getString(R.string.streak_start)}"
        }

        binding.tvSummaryCount.text = dayWorkouts.size.toString()
        binding.tvSummarySets.text = dayWorkouts.sumOf { it.totalSets }.toString()
        val totalVol = dayWorkouts.sumOf { it.totalVolume }
        binding.tvSummaryVolume.text = String.format(Locale.getDefault(), "%,.0fkg", totalVol)

        // 2. Weight & InBody Bento Card
        val displayWeight = dayBodyLog?.takeIf { it.hasWeight }?.weight ?: viewModel.getLatestWeight()
        if (displayWeight != null && displayWeight > 0.0) {
            binding.tvWeightValue.text = String.format(Locale.getDefault(), "%.1f kg", displayWeight)
            val prevWeight = viewModel.getPreviousWeightBefore(dateKey)
            if (prevWeight != null && prevWeight > 0.0 && dayBodyLog?.hasWeight == true) {
                val diff = displayWeight - prevWeight
                val diffStr = if (diff >= 0) "+${String.format(Locale.getDefault(), "%.1f", diff)}"
                else String.format(Locale.getDefault(), "%.1f", diff)
                binding.tvWeightDiff.visibility = View.VISIBLE
                binding.tvWeightDiff.text = getString(R.string.weight_diff_prev, diffStr)
            } else {
                binding.tvWeightDiff.visibility = View.GONE
            }

            if (goals.targetWeightKg > 0.0) {
                binding.layoutTargetWeight.visibility = View.VISIBLE
                val remaining = abs(displayWeight - goals.targetWeightKg)
                if (remaining < 0.15) {
                    binding.tvTargetWeightHint.text = getString(R.string.target_weight_reached)
                    binding.progressTargetWeight.setProgressCompat(100, true)
                } else {
                    binding.tvTargetWeightHint.text = getString(
                        R.string.target_weight_remaining,
                        String.format(Locale.getDefault(), "%.1f", remaining)
                    )
                    val pct = (100 - (remaining / maxOf(displayWeight, goals.targetWeightKg) * 200.0))
                        .roundToInt().coerceIn(10, 95)
                    binding.progressTargetWeight.setProgressCompat(pct, true)
                }
            } else {
                binding.layoutTargetWeight.visibility = View.GONE
            }
        } else {
            binding.tvWeightValue.text = getString(R.string.weight_no_record)
            binding.tvWeightDiff.visibility = View.GONE
            binding.layoutTargetWeight.visibility = View.GONE
        }

        val latestInbody = dayBodyLog?.takeIf { it.hasInbody }
            ?: viewModel.bodyLogs.value.orEmpty().firstOrNull { it.hasInbody }
        binding.tvInbodyScoreVal.text = if ((latestInbody?.inbodyScore ?: 0.0) > 0) {
            latestInbody!!.inbodyScore.toInt().toString()
        } else "-"
        binding.tvInbodyMuscleVal.text = if ((latestInbody?.skeletalMuscleMass ?: 0.0) > 0) {
            String.format(Locale.getDefault(), "%.1fkg", latestInbody!!.skeletalMuscleMass)
        } else "-"
        binding.tvInbodyFatVal.text = if ((latestInbody?.bodyFatMass ?: 0.0) > 0) {
            String.format(Locale.getDefault(), "%.1fkg", latestInbody!!.bodyFatMass)
        } else "-"

        if (dayBodyLog != null && dayBodyLog.hasMemo) {
            binding.tvDailyMemoPreview.visibility = View.VISIBLE
            binding.tvDailyMemoPreview.text = "📝 ${dayBodyLog.memo}"
        } else {
            binding.tvDailyMemoPreview.visibility = View.GONE
        }

        // 3. Today's Logged Workouts List
        val prIds = dayWorkouts.filter { viewModel.isPersonalRecord(it) }.map { it.id }.toSet()
        workoutAdapter.updateData(dayWorkouts, prIds)
        binding.tvEmptyWorkouts.visibility = if (dayWorkouts.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun setupBodyPartChips() {
        binding.cgBodyParts.removeAllViews()
        val ctx = requireContext()

        ExerciseCatalog.orderedCategories.forEach { catKey ->
            val chip = createStyledBlueChip(ExerciseCatalog.getCategoryDisplayName(ctx, catKey))
            chip.setOnClickListener {
                selectedCategoryKey = catKey
                selectedExerciseName = ""
                selectedCustomName = ""
                setupExercisePool(catKey)
                updateInputForms()
            }
            binding.cgBodyParts.addView(chip)
        }
    }

    private fun setupExercisePool(categoryKey: String) {
        binding.tvExerciseListLabel.visibility = View.VISIBLE
        binding.cgExercisePool.removeAllViews()

        val exercises = ExerciseCatalog.getExercisesForCategory(currentLangCode(), categoryKey)
        exercises.forEach { exName ->
            val chip = createStyledBlueChip(exName)
            chip.setOnClickListener {
                selectedExerciseName = exName
                selectedCustomName = ""
                updateInputForms()
            }
            binding.cgExercisePool.addView(chip)
        }
    }

    private fun createStyledBlueChip(label: String): Chip {
        val ctx = requireContext()
        return Chip(ctx).apply {
            text = label
            isCheckable = true
            checkedIcon = null
            chipCornerRadius = dpToPx(18f)
            chipMinHeight = dpToPx(38f)
            chipStrokeWidth = dpToPx(1.2f)
            chipBackgroundColor = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(
                    ContextCompat.getColor(ctx, R.color.primary_blue),
                    ContextCompat.getColor(ctx, R.color.chip_bg_unselected)
                )
            )
            setTextColor(
                ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(
                        ContextCompat.getColor(ctx, R.color.white),
                        ContextCompat.getColor(ctx, R.color.chip_text_unselected)
                    )
                )
            )
            chipStrokeColor = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(
                    ContextCompat.getColor(ctx, R.color.primary_blue),
                    ContextCompat.getColor(ctx, R.color.border_light)
                )
            )
        }
    }

    private fun updateInputForms() {
        binding.layoutStrengthForm.visibility = View.GONE
        binding.layoutCardioForm.visibility = View.GONE

        val displayTitle = selectedCustomName.ifBlank { selectedExerciseName }
        if (displayTitle.isBlank()) return

        if (selectedCategoryKey == ExerciseCatalog.CAT_CARDIO) {
            binding.layoutCardioForm.visibility = View.VISIBLE
            binding.tvSelectedCardioName.text = displayTitle
        } else {
            binding.layoutStrengthForm.visibility = View.VISIBLE
            binding.tvSelectedExerciseName.text = displayTitle
            resetSetRows(initialCount = 3)
        }
    }

    private fun resetSetRows(initialCount: Int) {
        binding.layoutSetRows.removeAllViews()
        setRowBindings.clear()
        // Pre-fill weight & reps from the last time this exercise was logged!
        val title = selectedCustomName.ifBlank { selectedExerciseName }
        val prevEntry = viewModel.workouts.value.orEmpty()
            .firstOrNull { !it.isCardio && it.displayName == title && it.sets.isNotEmpty() }

        if (prevEntry != null) {
            prevEntry.sets.forEach { prevSet ->
                addSetRow(copyLast = false, initialWeight = prevSet.weightKg, initialReps = prevSet.reps)
            }
        } else {
            repeat(initialCount) { addSetRow(copyLast = false) }
        }
    }

    private fun addSetRow(copyLast: Boolean, initialWeight: Double? = null, initialReps: Int? = null) {
        val rowBinding = ItemWorkoutSetRowBinding.inflate(layoutInflater, binding.layoutSetRows, false)
        if (copyLast && setRowBindings.isNotEmpty()) {
            val last = setRowBindings.last()
            rowBinding.etSetWeight.setText(last.etSetWeight.text.toString())
            rowBinding.etSetReps.setText(last.etSetReps.text.toString())
        } else {
            if (initialWeight != null && initialWeight > 0.0) {
                rowBinding.etSetWeight.setText(
                    if (initialWeight % 1.0 == 0.0) initialWeight.toInt().toString()
                    else initialWeight.toString()
                )
            }
            if (initialReps != null && initialReps > 0) {
                rowBinding.etSetReps.setText(initialReps.toString())
            }
        }

        rowBinding.cbSetDone.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                val defaultSec = viewModel.userGoals.value?.defaultRestSeconds ?: 90
                setTimerSeconds(defaultSec, autoStart = true)
            }
        }

        rowBinding.btnRemoveSet.setOnClickListener {
            if (setRowBindings.size <= 1) return@setOnClickListener
            binding.layoutSetRows.removeView(rowBinding.root)
            setRowBindings.remove(rowBinding)
            renumberSetRows()
        }

        setRowBindings.add(rowBinding)
        binding.layoutSetRows.addView(rowBinding.root)
        renumberSetRows()
    }

    private fun renumberSetRows() {
        setRowBindings.forEachIndexed { idx, row ->
            row.tvSetIndex.text = getString(R.string.set_number, idx + 1)
        }
    }

    private fun saveStrengthWorkout() {
        val sets = setRowBindings.mapNotNull { row ->
            val w = row.etSetWeight.text.toString().toDoubleOrNull() ?: 0.0
            val r = row.etSetReps.text.toString().toIntOrNull() ?: 0
            if (r > 0) WorkoutSet(weightKg = w, reps = r, completed = row.cbSetDone.isChecked) else null
        }

        if (sets.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.msg_input_reps_sets), Toast.LENGTH_SHORT).show()
            return
        }

        val cal = viewModel.selectedDate.value ?: Calendar.getInstance()
        val entry = WorkoutEntry(
            id = System.currentTimeMillis(),
            dateKey = WorkoutDataEngine.toDateKey(cal),
            timestamp = cal.timeInMillis,
            categoryKey = selectedCategoryKey.ifBlank { ExerciseCatalog.CAT_ETC },
            exerciseName = selectedExerciseName,
            customExerciseName = selectedCustomName,
            sets = sets
        )
        viewModel.addWorkout(entry)
        clearExerciseSelection()
        Snackbar.make(binding.root, getString(R.string.msg_save_success), Snackbar.LENGTH_SHORT).show()
    }

    private fun saveCardioWorkout() {
        val minutes = binding.etCardioMinutes.text.toString().toIntOrNull() ?: 0
        val distance = binding.etCardioDistance.text.toString().toDoubleOrNull() ?: 0.0

        if (minutes <= 0) {
            Toast.makeText(requireContext(), getString(R.string.msg_input_time), Toast.LENGTH_SHORT).show()
            return
        }

        val cal = viewModel.selectedDate.value ?: Calendar.getInstance()
        val entry = WorkoutEntry(
            id = System.currentTimeMillis(),
            dateKey = WorkoutDataEngine.toDateKey(cal),
            timestamp = cal.timeInMillis,
            categoryKey = ExerciseCatalog.CAT_CARDIO,
            exerciseName = selectedExerciseName,
            customExerciseName = selectedCustomName,
            cardioMinutes = minutes,
            cardioDistanceKm = distance
        )
        viewModel.addWorkout(entry)
        clearExerciseSelection()
        Snackbar.make(binding.root, getString(R.string.msg_save_success), Snackbar.LENGTH_SHORT).show()
    }

    private fun clearExerciseSelection() {
        binding.etCardioMinutes.text.clear()
        binding.etCardioDistance.text.clear()
        binding.cgExercisePool.clearCheck()
        selectedExerciseName = ""
        selectedCustomName = ""
        updateInputForms()
    }

    private fun showAddCustomExerciseDialog() {
        val dialogBinding = DialogAddExerciseBinding.inflate(layoutInflater)
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.add_custom_workout))
            .setView(dialogBinding.root)
            .setPositiveButton(getString(R.string.add)) { _, _ ->
                val name = dialogBinding.etName.text.toString().trim()
                if (name.isNotEmpty()) {
                    if (selectedCategoryKey.isBlank()) {
                        selectedCategoryKey = ExerciseCatalog.CAT_ETC
                    }
                    selectedExerciseName = ""
                    selectedCustomName = name
                    updateInputForms()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showBodyLogBottomSheet() {
        val cal = viewModel.selectedDate.value ?: Calendar.getInstance()
        val dateKey = WorkoutDataEngine.toDateKey(cal)
        val existing = viewModel.getBodyLogForDate(dateKey)

        val dialog = BottomSheetDialog(requireContext())
        val sheetBinding = DialogBodyLogBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        if (existing != null) {
            if (existing.weight > 0) sheetBinding.etDialogWeight.setText(existing.weight.toString())
            if (existing.inbodyScore > 0) sheetBinding.etDialogScore.setText(existing.inbodyScore.toString())
            if (existing.skeletalMuscleMass > 0) sheetBinding.etDialogMuscle.setText(existing.skeletalMuscleMass.toString())
            if (existing.bodyFatMass > 0) sheetBinding.etDialogFat.setText(existing.bodyFatMass.toString())
            if (existing.memo.isNotBlank()) sheetBinding.etDialogMemo.setText(existing.memo)
        }

        sheetBinding.btnDialogSaveBodyLog.setOnClickListener {
            val weight = sheetBinding.etDialogWeight.text.toString().toDoubleOrNull() ?: 0.0
            val score = sheetBinding.etDialogScore.text.toString().toDoubleOrNull() ?: 0.0
            val muscle = sheetBinding.etDialogMuscle.text.toString().toDoubleOrNull() ?: 0.0
            val fat = sheetBinding.etDialogFat.text.toString().toDoubleOrNull() ?: 0.0
            val memo = sheetBinding.etDialogMemo.text.toString().trim()

            viewModel.saveBodyLog(
                DailyBodyLog(
                    dateKey = dateKey,
                    timestamp = cal.timeInMillis,
                    weight = weight,
                    inbodyScore = score,
                    skeletalMuscleMass = muscle,
                    bodyFatMass = fat,
                    memo = memo
                )
            )
            dialog.dismiss()
            Snackbar.make(binding.root, getString(R.string.msg_save_success), Snackbar.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun dpToPx(dp: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics
    )

    override fun onDestroyView() {
        restTimer?.cancel()
        restTimer = null
        super.onDestroyView()
        _binding = null
    }
}
