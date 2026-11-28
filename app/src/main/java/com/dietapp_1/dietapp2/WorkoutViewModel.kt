package com.dietapp_1.dietapp2

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val PREFS_NAME = "DietAppPrefs"
        private const val KEY_LEGACY_RECORDS = "weight_records"
        private const val KEY_BODY_LOGS_V2 = "body_logs_v2"
        private const val KEY_WORKOUTS_V2 = "workouts_v2"
        private const val KEY_GOALS_V2 = "user_goals_v2"
        private const val KEY_MIGRATED_V2 = "migrated_v2"
    }

    private val gson = Gson()
    private val sharedPrefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _bodyLogs = MutableLiveData<List<DailyBodyLog>>(emptyList())
    val bodyLogs: LiveData<List<DailyBodyLog>> = _bodyLogs

    private val _workouts = MutableLiveData<List<WorkoutEntry>>(emptyList())
    val workouts: LiveData<List<WorkoutEntry>> = _workouts

    private val _userGoals = MutableLiveData(UserGoals())
    val userGoals: LiveData<UserGoals> = _userGoals

    private val _selectedDate = MutableLiveData(Calendar.getInstance())
    val selectedDate: LiveData<Calendar> = _selectedDate

    // Rest timer state survives tab switching inside the app
    var timerTotalSeconds: Int = 90
    var timerEndAtElapsedMs: Long = 0L
    var timerPausedRemainingMs: Long = 90_000L
    var timerRunning: Boolean = false

    init {
        loadAllData()
        timerTotalSeconds = _userGoals.value?.defaultRestSeconds ?: 90
        timerPausedRemainingMs = timerTotalSeconds * 1000L
    }

    private fun loadAllData() {
        val goalsJson = sharedPrefs.getString(KEY_GOALS_V2, null)
        if (goalsJson != null) {
            runCatching { gson.fromJson(goalsJson, UserGoals::class.java) }
                .getOrNull()?.let { _userGoals.value = it }
        }

        val migrated = sharedPrefs.getBoolean(KEY_MIGRATED_V2, false)
        if (!migrated) {
            val legacyJson = sharedPrefs.getString(KEY_LEGACY_RECORDS, null)
            if (!legacyJson.isNullOrBlank()) {
                val type = object : TypeToken<ArrayList<WeightRecord>>() {}.type
                val legacyList: List<WeightRecord> = runCatching {
                    gson.fromJson<ArrayList<WeightRecord>>(legacyJson, type)
                }.getOrNull().orEmpty()
                val (logs, entries) = WorkoutDataEngine.migrateLegacyRecords(legacyList)
                _bodyLogs.value = logs
                _workouts.value = entries
                persistV2()
            }
            sharedPrefs.edit().putBoolean(KEY_MIGRATED_V2, true).apply()
            return
        }

        val bodyJson = sharedPrefs.getString(KEY_BODY_LOGS_V2, null)
        if (!bodyJson.isNullOrBlank()) {
            val type = object : TypeToken<List<DailyBodyLog>>() {}.type
            _bodyLogs.value = runCatching { gson.fromJson<List<DailyBodyLog>>(bodyJson, type) }
                .getOrNull().orEmpty()
        }

        val workoutsJson = sharedPrefs.getString(KEY_WORKOUTS_V2, null)
        if (!workoutsJson.isNullOrBlank()) {
            val type = object : TypeToken<List<WorkoutEntry>>() {}.type
            _workouts.value = runCatching { gson.fromJson<List<WorkoutEntry>>(workoutsJson, type) }
                .getOrNull().orEmpty()
        }
    }

    private fun persistV2() {
        sharedPrefs.edit()
            .putString(KEY_BODY_LOGS_V2, gson.toJson(_bodyLogs.value.orEmpty()))
            .putString(KEY_WORKOUTS_V2, gson.toJson(_workouts.value.orEmpty()))
            .putString(KEY_GOALS_V2, gson.toJson(_userGoals.value ?: UserGoals()))
            .apply()
    }

    fun setSelectedDate(date: Calendar) {
        _selectedDate.value = date.clone() as Calendar
    }

    fun shiftSelectedDate(deltaDays: Int) {
        val cal = (_selectedDate.value ?: Calendar.getInstance()).clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        _selectedDate.value = cal
    }

    fun resetSelectedDateToToday() {
        _selectedDate.value = Calendar.getInstance()
    }

    fun getSelectedDateKey(): String = WorkoutDataEngine.toDateKey(_selectedDate.value ?: Calendar.getInstance())

    fun getBodyLogForDate(dateKey: String): DailyBodyLog? {
        return _bodyLogs.value.orEmpty().firstOrNull { it.dateKey == dateKey }
    }

    fun getWorkoutsForDate(dateKey: String): List<WorkoutEntry> {
        return _workouts.value.orEmpty().filter { it.dateKey == dateKey }
    }

    fun saveBodyLog(log: DailyBodyLog) {
        val current = _bodyLogs.value.orEmpty().toMutableList()
        current.removeAll { it.dateKey == log.dateKey }
        if (!log.isEmpty) {
            current.add(log)
        }
        _bodyLogs.value = current.sortedByDescending { it.dateKey }
        persistV2()
    }

    fun deleteWeightForDate(dateKey: String) {
        val existing = getBodyLogForDate(dateKey) ?: return
        saveBodyLog(existing.copy(weight = 0.0))
    }

    fun deleteInbodyForDate(dateKey: String) {
        val existing = getBodyLogForDate(dateKey) ?: return
        saveBodyLog(existing.copy(inbodyScore = 0.0, skeletalMuscleMass = 0.0, bodyFatMass = 0.0))
    }

    fun deleteMemoForDate(dateKey: String) {
        val existing = getBodyLogForDate(dateKey) ?: return
        saveBodyLog(existing.copy(memo = ""))
    }

    fun addWorkout(entry: WorkoutEntry) {
        val current = _workouts.value.orEmpty().toMutableList()
        current.add(0, entry)
        _workouts.value = current.sortedByDescending { it.timestamp }
        persistV2()
    }

    fun updateWorkout(entry: WorkoutEntry) {
        val current = _workouts.value.orEmpty().toMutableList()
        val idx = current.indexOfFirst { it.id == entry.id }
        if (idx >= 0) {
            current[idx] = entry
        } else {
            current.add(0, entry)
        }
        _workouts.value = current.sortedByDescending { it.timestamp }
        persistV2()
    }

    fun deleteWorkout(entryId: Long) {
        val current = _workouts.value.orEmpty().filterNot { it.id == entryId }
        _workouts.value = current
        persistV2()
    }

    /**
     * 1-tap recall: copies all workouts from the most recent prior workout day onto [targetDate].
     */
    fun loadLastRoutineToDate(targetDate: Calendar): Int {
        val targetKey = WorkoutDataEngine.toDateKey(targetDate)
        val all = _workouts.value.orEmpty()
        val lastDateKey = all
            .map { it.dateKey }
            .filter { it != targetKey }
            .maxOrNull() ?: return 0

        val sourceEntries = all.filter { it.dateKey == lastDateKey }
        if (sourceEntries.isEmpty()) return 0

        val baseTime = targetDate.timeInMillis
        val current = all.toMutableList()
        sourceEntries.forEachIndexed { idx, item ->
            current.add(
                0,
                item.copy(
                    id = System.currentTimeMillis() + idx + 1,
                    dateKey = targetKey,
                    timestamp = baseTime + idx,
                    sets = item.sets.map { it.copy(completed = false) }
                )
            )
        }
        _workouts.value = current.sortedByDescending { it.timestamp }
        persistV2()
        return sourceEntries.size
    }

    fun updateGoals(goals: UserGoals) {
        _userGoals.value = goals
        persistV2()
    }

    fun exportBackupJson(): String {
        val bundle = BackupBundle(
            version = 2,
            exportedAt = System.currentTimeMillis(),
            bodyLogs = _bodyLogs.value.orEmpty(),
            workouts = _workouts.value.orEmpty(),
            goals = _userGoals.value ?: UserGoals()
        )
        return gson.toJson(bundle)
    }

    fun importBackupJson(json: String): Pair<Int, Int>? {
        val parsed = WorkoutDataEngine.parseBackupJson(json, gson) ?: return null
        // Merge safely by id / dateKey without duplicating existing records
        val mergedWorkouts = (_workouts.value.orEmpty() + parsed.workouts)
            .associateBy { it.id }
            .values
            .sortedByDescending { it.timestamp }

        val mergedLogs = (_bodyLogs.value.orEmpty() + parsed.bodyLogs)
            .associateBy { it.dateKey }
            .values
            .sortedByDescending { it.dateKey }

        _workouts.value = mergedWorkouts
        _bodyLogs.value = mergedLogs
        parsed.goals?.let { _userGoals.value = it }
        persistV2()
        return Pair(parsed.workouts.size, parsed.bodyLogs.size)
    }

    fun getLatestWeight(): Double? = _bodyLogs.value.orEmpty().firstOrNull { it.hasWeight }?.weight

    fun getPreviousWeightBefore(dateKey: String): Double? =
        WorkoutDataEngine.findPreviousWeight(_bodyLogs.value.orEmpty(), dateKey)

    fun getStreakDays(): Int = WorkoutDataEngine.calculateStreakDays(_workouts.value.orEmpty())

    fun getThisWeekWorkoutDays(): Int = WorkoutDataEngine.countWorkoutDaysThisWeek(_workouts.value.orEmpty())

    fun isPersonalRecord(entry: WorkoutEntry): Boolean =
        WorkoutDataEngine.isNewPersonalRecord(entry, _workouts.value.orEmpty())
}
