package com.dietapp_1.dietapp2.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.dietapp_1.dietapp2.DailyBodyLog
import com.dietapp_1.dietapp2.ExerciseCatalog
import com.dietapp_1.dietapp2.R
import com.dietapp_1.dietapp2.WorkoutDataEngine
import com.dietapp_1.dietapp2.WorkoutEntry
import com.dietapp_1.dietapp2.WorkoutViewModel
import com.dietapp_1.dietapp2.databinding.FragmentAnalysisBinding
import com.dietapp_1.dietapp2.databinding.ItemBalanceBarBinding
import com.dietapp_1.dietapp2.databinding.ItemPrRecordBinding
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.google.android.gms.ads.AdRequest
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class AnalysisFragment : Fragment() {

    private var _binding: FragmentAnalysisBinding? = null
    private val binding get() = _binding!!

    private val viewModel: WorkoutViewModel by activityViewModels()

    private enum class PeriodFilter(val days: Int?) {
        ONE_WEEK(7),
        ONE_MONTH(30),
        THREE_MONTHS(90),
        ALL(null)
    }

    private enum class ChartMode {
        WEIGHT, MUSCLE, FAT, DUAL
    }

    private var currentPeriod = PeriodFilter.ONE_MONTH
    private var currentChartMode = ChartMode.WEIGHT

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalysisBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.adView.loadAd(AdRequest.Builder().build())

        setupFilters()
        setupObservers()
    }

    private fun setupFilters() {
        binding.cgPeriodFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentPeriod = when (checkedIds.firstOrNull()) {
                R.id.chipPeriod1W -> PeriodFilter.ONE_WEEK
                R.id.chipPeriod3M -> PeriodFilter.THREE_MONTHS
                R.id.chipPeriodAll -> PeriodFilter.ALL
                else -> PeriodFilter.ONE_MONTH
            }
            refreshAnalysis()
        }

        binding.cgChartMode.setOnCheckedStateChangeListener { _, checkedIds ->
            currentChartMode = when (checkedIds.firstOrNull()) {
                R.id.chipModeMuscle -> ChartMode.MUSCLE
                R.id.chipModeFat -> ChartMode.FAT
                R.id.chipModeDual -> ChartMode.DUAL
                else -> ChartMode.WEIGHT
            }
            refreshAnalysis()
        }

        binding.btnRunAiAnalysis.setOnClickListener {
            refreshAnalysis()
        }
    }

    private fun setupObservers() {
        viewModel.workouts.observe(viewLifecycleOwner) { refreshAnalysis() }
        viewModel.bodyLogs.observe(viewLifecycleOwner) { refreshAnalysis() }
    }

    private fun cutoffDateKey(): String? {
        val days = currentPeriod.days ?: return null
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -days) }
        return WorkoutDataEngine.toDateKey(cal)
    }

    private fun refreshAnalysis() {
        val cutoff = cutoffDateKey()
        val allWorkouts = viewModel.workouts.value.orEmpty()
        val allLogs = viewModel.bodyLogs.value.orEmpty()

        val filteredWorkouts = if (cutoff != null) allWorkouts.filter { it.dateKey >= cutoff } else allWorkouts
        val filteredLogs = if (cutoff != null) allLogs.filter { it.dateKey >= cutoff } else allLogs

        updateKpis(filteredWorkouts, allLogs)
        updateBodyChart(filteredLogs)
        updateBodyPartBalance(filteredWorkouts)
        updatePersonalRecords(allWorkouts)
        updateSmartCoach(filteredWorkouts, filteredLogs)
    }

    private fun updateKpis(workouts: List<WorkoutEntry>, allLogs: List<DailyBodyLog>) {
        val activeDays = workouts.map { it.dateKey }.distinct().size
        val totalSets = workouts.sumOf { it.totalSets }
        val latestWeight = allLogs.firstOrNull { it.hasWeight }?.weight

        binding.tvKpiWorkouts.text = "$activeDays${getString(R.string.unit_days)}"
        binding.tvKpiSets.text = "$totalSets"
        binding.tvKpiWeight.text = if (latestWeight != null) {
            String.format(Locale.getDefault(), "%.1fkg", latestWeight)
        } else "-"
    }

    private fun updateBodyChart(logs: List<DailyBodyLog>) {
        val ctx = requireContext()
        val sortedLogs = logs.sortedBy { it.dateKey }

        val primaryBlue = ContextCompat.getColor(ctx, R.color.primary_blue)
        val accentCyan = ContextCompat.getColor(ctx, R.color.accent_cyan)
        val tertiaryColor = ContextCompat.getColor(ctx, R.color.text_tertiary)
        val dividerColor = ContextCompat.getColor(ctx, R.color.divider)

        val dataSets = mutableListOf<ILineDataSet>()
        val xLabels = mutableListOf<String>()

        var startVal: Double? = null
        var currentVal: Double? = null

        when (currentChartMode) {
            ChartMode.WEIGHT -> {
                val points = sortedLogs.filter { it.weight > 0.0 }
                points.forEachIndexed { idx, log -> xLabels.add(log.dateKey.substring(5).replace("-", "/")) }
                if (points.isNotEmpty()) {
                    startVal = points.first().weight
                    currentVal = points.last().weight
                    val entries = points.mapIndexed { i, l -> Entry(i.toFloat(), l.weight.toFloat()) }
                    dataSets.add(buildLineDataSet(entries, getString(R.string.chart_mode_weight), primaryBlue, R.drawable.bg_chart_fill))
                }
            }
            ChartMode.MUSCLE -> {
                val points = sortedLogs.filter { it.skeletalMuscleMass > 0.0 }
                points.forEach { xLabels.add(it.dateKey.substring(5).replace("-", "/")) }
                if (points.isNotEmpty()) {
                    startVal = points.first().skeletalMuscleMass
                    currentVal = points.last().skeletalMuscleMass
                    val entries = points.mapIndexed { i, l -> Entry(i.toFloat(), l.skeletalMuscleMass.toFloat()) }
                    dataSets.add(buildLineDataSet(entries, getString(R.string.chart_mode_muscle), accentCyan, R.drawable.bg_chart_fill_cyan))
                }
            }
            ChartMode.FAT -> {
                val points = sortedLogs.filter { it.bodyFatMass > 0.0 }
                points.forEach { xLabels.add(it.dateKey.substring(5).replace("-", "/")) }
                if (points.isNotEmpty()) {
                    startVal = points.first().bodyFatMass
                    currentVal = points.last().bodyFatMass
                    val entries = points.mapIndexed { i, l -> Entry(i.toFloat(), l.bodyFatMass.toFloat()) }
                    dataSets.add(buildLineDataSet(entries, getString(R.string.chart_mode_fat), primaryBlue, R.drawable.bg_chart_fill))
                }
            }
            ChartMode.DUAL -> {
                val points = sortedLogs.filter { it.weight > 0.0 || it.skeletalMuscleMass > 0.0 }
                points.forEach { xLabels.add(it.dateKey.substring(5).replace("-", "/")) }
                val wEntries = mutableListOf<Entry>()
                val mEntries = mutableListOf<Entry>()
                points.forEachIndexed { i, l ->
                    if (l.weight > 0.0) wEntries.add(Entry(i.toFloat(), l.weight.toFloat()))
                    if (l.skeletalMuscleMass > 0.0) mEntries.add(Entry(i.toFloat(), l.skeletalMuscleMass.toFloat()))
                }
                if (wEntries.isNotEmpty()) {
                    startVal = wEntries.first().y.toDouble()
                    currentVal = wEntries.last().y.toDouble()
                    val dsW = buildLineDataSet(wEntries, getString(R.string.chart_mode_weight), primaryBlue, R.drawable.bg_chart_fill).apply {
                        axisDependency = YAxis.AxisDependency.LEFT
                    }
                    dataSets.add(dsW)
                }
                if (mEntries.isNotEmpty()) {
                    if (startVal == null) {
                        startVal = mEntries.first().y.toDouble()
                        currentVal = mEntries.last().y.toDouble()
                    }
                    val dsM = buildLineDataSet(mEntries, getString(R.string.chart_mode_muscle), accentCyan, R.drawable.bg_chart_fill_cyan).apply {
                        axisDependency = YAxis.AxisDependency.RIGHT
                    }
                    dataSets.add(dsM)
                }
            }
        }

        if (dataSets.isEmpty()) {
            binding.weightChart.visibility = View.INVISIBLE
            binding.tvNoChartData.visibility = View.VISIBLE
            binding.tvStartWeight.text = "-"
            binding.tvCurrentWeight.text = "-"
            binding.tvWeightChange.text = "-"
            return
        }

        binding.weightChart.visibility = View.VISIBLE
        binding.tvNoChartData.visibility = View.GONE

        if (startVal != null && currentVal != null) {
            val diff = currentVal - startVal
            binding.tvStartWeight.text = String.format(Locale.getDefault(), "%.1fkg", startVal)
            binding.tvCurrentWeight.text = String.format(Locale.getDefault(), "%.1fkg", currentVal)
            val sign = if (diff >= 0) "+" else ""
            binding.tvWeightChange.text = String.format(Locale.getDefault(), "%s%.1fkg", sign, diff)
            val isGood = if (currentChartMode == ChartMode.MUSCLE) diff >= 0 else diff <= 0
            binding.tvWeightChange.setTextColor(
                ContextCompat.getColor(ctx, if (isGood) R.color.primary_blue else R.color.error_red)
            )
        }

        binding.weightChart.apply {
            data = LineData(dataSets)
            description.isEnabled = false
            legend.isEnabled = currentChartMode == ChartMode.DUAL
            legend.textColor = ContextCompat.getColor(ctx, R.color.text_secondary)
            setTouchEnabled(true)
            setScaleEnabled(false)
            setPinchZoom(false)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = tertiaryColor
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        val idx = value.toInt()
                        return if (idx in xLabels.indices) xLabels[idx] else ""
                    }
                }
            }
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = dividerColor
                textColor = tertiaryColor
            }
            axisRight.apply {
                isEnabled = currentChartMode == ChartMode.DUAL
                setDrawGridLines(false)
                textColor = accentCyan
            }
            animateX(600)
            invalidate()
        }
    }

    private fun buildLineDataSet(
        entries: List<Entry>,
        label: String,
        lineColor: Int,
        fillResId: Int
    ): LineDataSet {
        return LineDataSet(entries, label).apply {
            color = lineColor
            setCircleColor(lineColor)
            lineWidth = 2.8f
            circleRadius = 4f
            setDrawCircleHole(true)
            circleHoleColor = Color.WHITE
            setDrawValues(false)
            setDrawFilled(true)
            fillDrawable = ContextCompat.getDrawable(requireContext(), fillResId)
            mode = if (entries.size >= 3) LineDataSet.Mode.CUBIC_BEZIER else LineDataSet.Mode.LINEAR
        }
    }

    private fun updateBodyPartBalance(workouts: List<WorkoutEntry>) {
        binding.layoutBalanceBars.removeAllViews()
        if (workouts.isEmpty()) {
            binding.tvBalanceEmpty.visibility = View.VISIBLE
            return
        }
        binding.tvBalanceEmpty.visibility = View.GONE

        val counts = workouts.groupingBy { ExerciseCatalog.normalizeCategoryKey(it.categoryKey) }.eachCount()
        val total = counts.values.sum().coerceAtLeast(1)

        counts.entries.sortedByDescending { it.value }.forEach { (catKey, count) ->
            val pct = ((count.toDouble() / total.toDouble()) * 100.0).roundToInt()
            val barBinding = ItemBalanceBarBinding.inflate(layoutInflater, binding.layoutBalanceBars, false)
            barBinding.tvPartName.text = ExerciseCatalog.getCategoryDisplayName(requireContext(), catKey)
            barBinding.tvPartPercent.text = "$pct% ($count)"
            barBinding.progressPart.setProgressCompat(pct, true)
            binding.layoutBalanceBars.addView(barBinding.root)
        }
    }

    private fun updatePersonalRecords(allWorkouts: List<WorkoutEntry>) {
        binding.layoutPrList.removeAllViews()
        val prs = WorkoutDataEngine.computePersonalRecords(allWorkouts).take(5)
        if (prs.isEmpty()) {
            binding.tvPrEmpty.visibility = View.VISIBLE
            return
        }
        binding.tvPrEmpty.visibility = View.GONE

        prs.forEach { pr ->
            val row = ItemPrRecordBinding.inflate(layoutInflater, binding.layoutPrList, false)
            row.tvPrName.text = pr.exerciseName
            row.tvPrDetail.text = getString(R.string.pr_format, pr.bestWeightKg, pr.estimated1RM)
            binding.layoutPrList.addView(row.root)
        }
    }

    private fun updateSmartCoach(workouts: List<WorkoutEntry>, logs: List<DailyBodyLog>) {
        if (workouts.isEmpty() && logs.isEmpty()) {
            binding.tvAiAnalysisText.text = getString(R.string.ai_insufficient_data)
            return
        }

        val sb = StringBuilder()

        // 1. Volume & activity summary
        if (workouts.isNotEmpty()) {
            val activeDays = workouts.map { it.dateKey }.distinct().size
            val totalVol = workouts.sumOf { it.totalVolume }
            sb.append("• ${getString(R.string.ai_volume_summary, activeDays, totalVol)}\n\n")
        }

        // 2. Weight & InBody trend
        val sortedLogs = logs.sortedBy { it.dateKey }
        val weights = sortedLogs.filter { it.weight > 0.0 }
        if (weights.size >= 2) {
            val diff = weights.last().weight - weights.first().weight
            when {
                diff < -0.1 -> sb.append("• ${getString(R.string.ai_result_down, abs(diff))}\n\n")
                diff > 0.1 -> sb.append("• ${getString(R.string.ai_result_up, diff)}\n\n")
                else -> sb.append("• ${getString(R.string.ai_result_stable)}\n\n")
            }
        }

        val muscles = sortedLogs.filter { it.skeletalMuscleMass > 0.0 }
        if (muscles.size >= 2) {
            val mDiff = muscles.last().skeletalMuscleMass - muscles.first().skeletalMuscleMass
            if (mDiff > 0.1) {
                sb.append("• ${getString(R.string.ai_muscle_up, mDiff)}\n\n")
            }
        }

        val fats = sortedLogs.filter { it.bodyFatMass > 0.0 }
        if (fats.size >= 2) {
            val fDiff = fats.last().bodyFatMass - fats.first().bodyFatMass
            if (fDiff < -0.1) {
                sb.append("• ${getString(R.string.ai_fat_down, abs(fDiff))}\n\n")
            }
        }

        // 3. Body-part skew & next target recommendation
        val strengthWorkouts = workouts.filter { !it.isCardio }
        if (strengthWorkouts.isNotEmpty()) {
            val counts = strengthWorkouts.groupingBy { ExerciseCatalog.normalizeCategoryKey(it.categoryKey) }.eachCount()
            val topEntry = counts.maxByOrNull { it.value }
            if (topEntry != null) {
                val topPct = ((topEntry.value.toDouble() / strengthWorkouts.size.toDouble()) * 100.0).roundToInt()
                val leastCat = ExerciseCatalog.strengthCategories.minByOrNull { counts[it] ?: 0 } ?: ExerciseCatalog.CAT_LEGS
                val topName = ExerciseCatalog.getCategoryDisplayName(requireContext(), topEntry.key)
                val suggestName = ExerciseCatalog.getCategoryDisplayName(requireContext(), leastCat)
                sb.append("• ${getString(R.string.ai_pattern_high, topName, topPct, suggestName)}")
            }
        }

        binding.tvAiAnalysisText.text = sb.toString().trim().ifEmpty {
            getString(R.string.today_greeting)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
