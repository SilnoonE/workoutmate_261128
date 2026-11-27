package com.dietapp_1.dietapp2

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class WorkoutSet(
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val completed: Boolean = true
)

data class WorkoutEntry(
    val id: Long = System.currentTimeMillis(),
    val dateKey: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val categoryKey: String = ExerciseCatalog.CAT_ETC,
    val exerciseName: String = "",
    val customExerciseName: String = "",
    val sets: List<WorkoutSet> = emptyList(),
    val cardioMinutes: Int = 0,
    val cardioDistanceKm: Double = 0.0
) {
    val isCardio: Boolean
        get() = categoryKey == ExerciseCatalog.CAT_CARDIO

    val displayName: String
        get() = when {
            customExerciseName.isNotBlank() -> customExerciseName
            exerciseName.isNotBlank() && exerciseName != "직접 입력" -> exerciseName
            else -> customExerciseName.ifBlank { exerciseName }
        }

    val totalSets: Int
        get() = if (isCardio) 0 else sets.size

    val completedSets: Int
        get() = if (isCardio) 0 else sets.count { it.completed }

    val totalVolume: Double
        get() = if (isCardio) 0.0 else sets.sumOf { it.weightKg * it.reps }

    val maxWeightKg: Double
        get() = if (isCardio) 0.0 else (sets.maxOfOrNull { it.weightKg } ?: 0.0)

    val estimated1RM: Double
        get() {
            if (isCardio) return 0.0
            return sets.maxOfOrNull { set ->
                if (set.weightKg <= 0.0 || set.reps <= 0) 0.0
                else if (set.reps == 1) set.weightKg
                else set.weightKg * (1.0 + set.reps / 30.0)
            } ?: 0.0
        }
}

data class DailyBodyLog(
    val dateKey: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val weight: Double = 0.0,
    val inbodyScore: Double = 0.0,
    val skeletalMuscleMass: Double = 0.0,
    val bodyFatMass: Double = 0.0,
    val memo: String = ""
) {
    val hasWeight: Boolean get() = weight > 0.0
    val hasInbody: Boolean get() = inbodyScore > 0.0 || skeletalMuscleMass > 0.0 || bodyFatMass > 0.0
    val hasMemo: Boolean get() = memo.isNotBlank()
    val isEmpty: Boolean get() = !hasWeight && !hasInbody && !hasMemo
}

data class UserGoals(
    val targetWeightKg: Double = 0.0,
    val weeklyWorkoutGoal: Int = 4,
    val defaultRestSeconds: Int = 90
)

data class BackupBundle(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val bodyLogs: List<DailyBodyLog> = emptyList(),
    val workouts: List<WorkoutEntry> = emptyList(),
    val goals: UserGoals = UserGoals()
)

data class PersonalRecord(
    val exerciseName: String,
    val categoryKey: String,
    val bestWeightKg: Double,
    val estimated1RM: Double,
    val achievedDateKey: String
)

data class ImportResult(
    val workouts: List<WorkoutEntry>,
    val bodyLogs: List<DailyBodyLog>,
    val goals: UserGoals?
)

object WorkoutDataEngine {
    private val keyFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    fun toDateKey(timestamp: Long): String = keyFormatter.get()!!.format(Date(timestamp))

    fun toDateKey(cal: Calendar): String = keyFormatter.get()!!.format(cal.time)

    fun parseDateKeyToCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        return try {
            val parsed = keyFormatter.get()!!.parse(dateKey)
            if (parsed != null) {
                cal.time = parsed
            }
            cal
        } catch (_: Exception) {
            cal
        }
    }

    /**
     * Lossless migration from legacy flat List<WeightRecord> into normalized DailyBodyLog + WorkoutEntry.
     * Deduplicates same-day weight/inbody/memo that v1 duplicated across multiple workout rows.
     */
    fun migrateLegacyRecords(legacy: List<WeightRecord>): Pair<List<DailyBodyLog>, List<WorkoutEntry>> {
        val bodyByDay = linkedMapOf<String, DailyBodyLog>()
        val workouts = mutableListOf<WorkoutEntry>()

        legacy.forEachIndexed { idx, rec ->
            val dayKey = toDateKey(rec.timestamp)

            // Merge body metrics per dateKey (prefer latest non-zero values)
            val existing = bodyByDay[dayKey]
            val merged = DailyBodyLog(
                dateKey = dayKey,
                timestamp = existing?.timestamp ?: rec.timestamp,
                weight = if ((existing?.weight ?: 0.0) > 0.0) existing!!.weight else rec.weight,
                inbodyScore = if ((existing?.inbodyScore ?: 0.0) > 0.0) existing!!.inbodyScore else rec.inbodyScore,
                skeletalMuscleMass = if ((existing?.skeletalMuscleMass ?: 0.0) > 0.0) existing!!.skeletalMuscleMass else rec.skeletalMuscleMass,
                bodyFatMass = if ((existing?.bodyFatMass ?: 0.0) > 0.0) existing!!.bodyFatMass else rec.bodyFatMass,
                memo = if (!existing?.memo.isNullOrBlank()) existing!!.memo else rec.memo
            )
            if (!merged.isEmpty) {
                bodyByDay[dayKey] = merged
            }

            // Convert workout part if present
            val hasWorkout = rec.exerciseName.isNotBlank() || rec.customExerciseName.isNotBlank() ||
                rec.sets > 0 || rec.cardioMinutes > 0
            if (hasWorkout) {
                val catKey = ExerciseCatalog.normalizeCategoryKey(rec.exerciseCategory)
                val isCardio = catKey == ExerciseCatalog.CAT_CARDIO || rec.cardioMinutes > 0
                val generatedSets = if (!isCardio && rec.sets > 0) {
                    List(rec.sets) {
                        WorkoutSet(
                            weightKg = rec.workoutWeightKg,
                            reps = rec.reps,
                            completed = true
                        )
                    }
                } else emptyList()

                workouts.add(
                    WorkoutEntry(
                        id = if (rec.id > 0L) rec.id else System.currentTimeMillis() + idx,
                        dateKey = dayKey,
                        timestamp = rec.timestamp,
                        categoryKey = if (isCardio) ExerciseCatalog.CAT_CARDIO else catKey,
                        exerciseName = rec.exerciseName,
                        customExerciseName = rec.customExerciseName,
                        sets = generatedSets,
                        cardioMinutes = rec.cardioMinutes,
                        cardioDistanceKm = rec.cardioDistanceKm
                    )
                )
            }
        }

        val sortedBody = bodyByDay.values.sortedByDescending { it.dateKey }
        val sortedWorkouts = workouts.sortedByDescending { it.timestamp }
        return Pair(sortedBody, sortedWorkouts)
    }

    /**
     * Finds the most recent recorded weight strictly before [dateKey].
     */
    fun findPreviousWeight(bodyLogs: List<DailyBodyLog>, dateKey: String): Double? {
        return bodyLogs
            .filter { it.hasWeight && it.dateKey < dateKey }
            .maxByOrNull { it.dateKey }
            ?.weight
    }

    /**
     * Computes consecutive workout days ending today or yesterday.
     */
    fun calculateStreakDays(workouts: List<WorkoutEntry>, todayCal: Calendar = Calendar.getInstance()): Int {
        val activeDates = workouts.map { it.dateKey }.toSet()
        if (activeDates.isEmpty()) return 0

        val cursor = (todayCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val todayKey = toDateKey(cursor)
        if (todayKey !in activeDates) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
            if (toDateKey(cursor) !in activeDates) return 0
        }

        var streak = 0
        while (toDateKey(cursor) in activeDates) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    /**
     * Counts distinct workout days within the current week (Mon..Sun or Sun..Sat based on locale).
     */
    fun countWorkoutDaysThisWeek(workouts: List<WorkoutEntry>, nowCal: Calendar = Calendar.getInstance()): Int {
        val weekStart = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val diff = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -diff)
        }
        val startKey = toDateKey(weekStart)
        val weekEnd = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
        val endKey = toDateKey(weekEnd)
        return workouts.filter { it.dateKey in startKey..endKey }.map { it.dateKey }.distinct().size
    }

    /**
     * Computes top personal records (best weight & estimated 1RM) per strength exercise.
     */
    fun computePersonalRecords(workouts: List<WorkoutEntry>): List<PersonalRecord> {
        return workouts
            .filter { !it.isCardio && it.displayName.isNotBlank() && it.maxWeightKg > 0.0 }
            .groupBy { it.displayName }
            .map { (name, list) ->
                val bestWeightEntry = list.maxBy { it.maxWeightKg }
                val best1RM = list.maxOf { it.estimated1RM }
                PersonalRecord(
                    exerciseName = name,
                    categoryKey = bestWeightEntry.categoryKey,
                    bestWeightKg = bestWeightEntry.maxWeightKg,
                    estimated1RM = (best1RM * 10.0).roundToInt() / 10.0,
                    achievedDateKey = bestWeightEntry.dateKey
                )
            }
            .sortedByDescending { it.estimated1RM }
    }

    /**
     * Checks whether [candidate] beats the previous max weight for that exercise.
     */
    fun isNewPersonalRecord(candidate: WorkoutEntry, allWorkouts: List<WorkoutEntry>): Boolean {
        if (candidate.isCardio || candidate.maxWeightKg <= 0.0) return false
        val others = allWorkouts.filter {
            it.id != candidate.id && !it.isCardio && it.displayName == candidate.displayName && it.maxWeightKg > 0.0
        }
        if (others.isEmpty()) return false
        val prevMax = others.maxOf { it.maxWeightKg }
        return candidate.maxWeightKg > prevMax
    }

    /**
     * Parses backup JSON from either v2 BackupBundle or legacy v1 List<WeightRecord>.
     */
    fun parseBackupJson(json: String, gson: Gson = Gson()): ImportResult? {
        return try {
            val trimmed = json.trim()
            if (trimmed.isEmpty()) return null
            val element = JsonParser.parseString(trimmed)
            if (element.isJsonObject) {
                val bundle = gson.fromJson(element, BackupBundle::class.java)
                if (bundle != null && (bundle.workouts.isNotEmpty() || bundle.bodyLogs.isNotEmpty() || bundle.version >= 2)) {
                    ImportResult(
                        workouts = bundle.workouts,
                        bodyLogs = bundle.bodyLogs,
                        goals = bundle.goals
                    )
                } else null
            } else if (element.isJsonArray) {
                val type = object : TypeToken<List<WeightRecord>>() {}.type
                val legacy: List<WeightRecord> = gson.fromJson(element, type) ?: return null
                val (logs, entries) = migrateLegacyRecords(legacy)
                ImportResult(workouts = entries, bodyLogs = logs, goals = null)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun calculateWeeklyProgressPercent(completedDays: Int, goalDays: Int): Int {
        val safeGoal = max(1, goalDays)
        return ((completedDays.toDouble() / safeGoal.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }
}
