package com.dietapp_1.dietapp2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.dietapp_1.dietapp2.databinding.ItemAddedWorkoutBinding
import java.util.Locale

class AddedWorkoutAdapter(
    private var items: List<WorkoutEntry>,
    private var prIds: Set<Long> = emptySet(),
    private val onDelete: (WorkoutEntry) -> Unit
) : RecyclerView.Adapter<AddedWorkoutAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAddedWorkoutBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAddedWorkoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context
        val locale = LanguageManager.getActiveLocale(context)
        with(holder.binding) {
            tvCategoryBadge.text = ExerciseCatalog.getCategoryDisplayName(context, item.categoryKey)
            tvPrBadge.visibility = if (item.id in prIds) View.VISIBLE else View.GONE
            tvName.text = item.displayName

            if (item.isCardio) {
                val minUnit = context.getString(R.string.unit_min)
                tvDetails.text = if (item.cardioDistanceKm > 0.0) {
                    String.format(locale, "%d%s · %.1fkm", item.cardioMinutes, minUnit, item.cardioDistanceKm)
                } else {
                    String.format(locale, "%d%s", item.cardioMinutes, minUnit)
                }
            } else {
                val setUnit = context.getString(R.string.unit_sets)
                val repUnit = context.getString(R.string.unit_reps)
                val maxLabel = context.getString(R.string.label_max)
                val firstSet = item.sets.firstOrNull()
                val sameSets = item.sets.all {
                    it.weightKg == firstSet?.weightKg && it.reps == firstSet.reps
                }
                tvDetails.text = if (sameSets && firstSet != null) {
                    String.format(
                        locale,
                        "%.1fkg × %d%s × %d%s (%,.0fkg)",
                        firstSet.weightKg, firstSet.reps, repUnit, item.totalSets, setUnit, item.totalVolume
                    )
                } else {
                    String.format(
                        locale,
                        "%d%s · %s %.1fkg · %,.0fkg",
                        item.totalSets, setUnit, maxLabel, item.maxWeightKg, item.totalVolume
                    )
                }
            }

            btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<WorkoutEntry>, newPrIds: Set<Long>) {
        items = newItems
        prIds = newPrIds
        notifyDataSetChanged()
    }
}
