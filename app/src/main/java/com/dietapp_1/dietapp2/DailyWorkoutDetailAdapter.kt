package com.dietapp_1.dietapp2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.dietapp_1.dietapp2.databinding.ItemDailyWorkoutDetailBinding
import java.util.Locale

sealed class DailyTimelineItem {
    data class WeightItem(val log: DailyBodyLog) : DailyTimelineItem()
    data class InBodyItem(val log: DailyBodyLog) : DailyTimelineItem()
    data class WorkoutItem(val entry: WorkoutEntry) : DailyTimelineItem()
    data class MemoItem(val log: DailyBodyLog) : DailyTimelineItem()
}

class DailyWorkoutDetailAdapter(
    private val onEditBodyLog: (DailyBodyLog) -> Unit,
    private val onDeleteWeight: (String) -> Unit,
    private val onDeleteInbody: (String) -> Unit,
    private val onDeleteMemo: (String) -> Unit,
    private val onDeleteWorkout: (WorkoutEntry) -> Unit
) : RecyclerView.Adapter<DailyWorkoutDetailAdapter.ViewHolder>() {

    private var rows: List<DailyTimelineItem> = emptyList()

    fun setData(bodyLog: DailyBodyLog?, workouts: List<WorkoutEntry>) {
        val list = mutableListOf<DailyTimelineItem>()
        if (bodyLog != null) {
            if (bodyLog.hasWeight) list.add(DailyTimelineItem.WeightItem(bodyLog))
            if (bodyLog.hasInbody) list.add(DailyTimelineItem.InBodyItem(bodyLog))
        }
        workouts.forEach { list.add(DailyTimelineItem.WorkoutItem(it)) }
        if (bodyLog != null && bodyLog.hasMemo) {
            list.add(DailyTimelineItem.MemoItem(bodyLog))
        }
        rows = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDailyWorkoutDetailBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        when (val row = rows[position]) {
            is DailyTimelineItem.WeightItem -> {
                holder.binding.tvTitle.text = context.getString(R.string.weight_title)
                holder.binding.tvContent.text = String.format(Locale.getDefault(), "%.1f kg", row.log.weight)
                holder.binding.btnEdit.visibility = View.VISIBLE
                holder.binding.btnEdit.setOnClickListener { onEditBodyLog(row.log) }
                holder.binding.btnDelete.visibility = View.VISIBLE
                holder.binding.btnDelete.setOnClickListener { onDeleteWeight(row.log.dateKey) }
            }
            is DailyTimelineItem.InBodyItem -> {
                holder.binding.tvTitle.text = context.getString(R.string.inbody_title)
                val parts = buildList {
                    if (row.log.inbodyScore > 0) add("${context.getString(R.string.inbody_score)} ${row.log.inbodyScore.toInt()}")
                    if (row.log.skeletalMuscleMass > 0) add("${context.getString(R.string.inbody_muscle)} ${row.log.skeletalMuscleMass}kg")
                    if (row.log.bodyFatMass > 0) add("${context.getString(R.string.inbody_fat)} ${row.log.bodyFatMass}kg")
                }
                holder.binding.tvContent.text = parts.joinToString(" · ")
                holder.binding.btnEdit.visibility = View.VISIBLE
                holder.binding.btnEdit.setOnClickListener { onEditBodyLog(row.log) }
                holder.binding.btnDelete.visibility = View.VISIBLE
                holder.binding.btnDelete.setOnClickListener { onDeleteInbody(row.log.dateKey) }
            }
            is DailyTimelineItem.WorkoutItem -> {
                val item = row.entry
                val catLabel = ExerciseCatalog.getCategoryDisplayName(context, item.categoryKey)
                holder.binding.tvTitle.text = "$catLabel · ${item.displayName}"
                if (item.isCardio) {
                    val minUnit = context.getString(R.string.unit_min)
                    holder.binding.tvContent.text = if (item.cardioDistanceKm > 0.0) {
                        String.format(Locale.getDefault(), "%d%s · %.1fkm", item.cardioMinutes, minUnit, item.cardioDistanceKm)
                    } else {
                        String.format(Locale.getDefault(), "%d%s", item.cardioMinutes, minUnit)
                    }
                } else {
                    val locale = LanguageManager.getActiveLocale(context)
                    val setUnit = context.getString(R.string.unit_sets)
                    val repUnit = context.getString(R.string.unit_reps)
                    val maxLabel = context.getString(R.string.label_max)
                    val breakdown = item.sets.joinToString(" / ") {
                        String.format(locale, "%.0fkg×%d", it.weightKg, it.reps)
                    }
                    holder.binding.tvContent.text = if (item.sets.size <= 3) {
                        breakdown
                    } else {
                        String.format(
                            locale,
                            "%d%s · %s %.1fkg · %,.0fkg (%d%s)",
                            item.totalSets, setUnit, maxLabel, item.maxWeightKg, item.totalVolume,
                            item.sets.sumOf { it.reps }, repUnit
                        )
                    }
                }
                holder.binding.btnEdit.visibility = View.GONE
                holder.binding.btnDelete.visibility = View.VISIBLE
                holder.binding.btnDelete.setOnClickListener { onDeleteWorkout(item) }
            }
            is DailyTimelineItem.MemoItem -> {
                holder.binding.tvTitle.text = context.getString(R.string.memo_title)
                holder.binding.tvContent.text = row.log.memo
                holder.binding.btnEdit.visibility = View.VISIBLE
                holder.binding.btnEdit.setOnClickListener { onEditBodyLog(row.log) }
                holder.binding.btnDelete.visibility = View.VISIBLE
                holder.binding.btnDelete.setOnClickListener { onDeleteMemo(row.log.dateKey) }
            }
        }
    }

    override fun getItemCount(): Int = rows.size

    inner class ViewHolder(val binding: ItemDailyWorkoutDetailBinding) : RecyclerView.ViewHolder(binding.root)
}
