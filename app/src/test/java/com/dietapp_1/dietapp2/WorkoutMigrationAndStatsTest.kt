package com.dietapp_1.dietapp2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WorkoutMigrationAndStatsTest {

    private fun calOf(year: Int, month: Int, day: Int): Calendar = Calendar.getInstance().apply {
        set(year, month - 1, day, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun legacyMigration_deduplicatesSameDayBodyLogsAndPreservesCustomWorkouts() {
        val day1 = calOf(2026, 11, 20).timeInMillis
        val day2 = calOf(2026, 11, 21).timeInMillis

        val legacy = listOf(
            WeightRecord(
                id = 1, weight = 72.5, timestamp = day1, memo = "Good pump",
                exerciseCategory = "가슴", exerciseName = "벤치프레스",
                workoutWeightKg = 80.0, sets = 4, reps = 10,
                inbodyScore = 82.0, skeletalMuscleMass = 34.1, bodyFatMass = 13.2
            ),
            WeightRecord(
                id = 2, weight = 72.5, timestamp = day1 + 1000, memo = "Good pump",
                exerciseCategory = "기타", exerciseName = "직접 입력", customExerciseName = "케틀벨 스윙",
                workoutWeightKg = 24.0, sets = 3, reps = 15,
                inbodyScore = 82.0, skeletalMuscleMass = 34.1, bodyFatMass = 13.2
            ),
            WeightRecord(
                id = 3, weight = 72.0, timestamp = day2,
                exerciseCategory = "유산소", exerciseName = "러닝머신",
                cardioMinutes = 30, cardioDistanceKm = 5.0
            )
        )

        val (logs, entries) = WorkoutDataEngine.migrateLegacyRecords(legacy)

        assertEquals(2, logs.size)
        assertEquals(3, entries.size)

        val customEntry = entries.first { it.id == 2L }
        assertEquals("케틀벨 스윙", customEntry.displayName)
        assertEquals(3, customEntry.totalSets)
        assertEquals(1080.0, customEntry.totalVolume, 0.01)

        val cardioEntry = entries.first { it.id == 3L }
        assertTrue(cardioEntry.isCardio)
        assertEquals(30, cardioEntry.cardioMinutes)

        // Previous weight diff before day2 should be day1 (72.5), NOT day2 itself
        val prev = WorkoutDataEngine.findPreviousWeight(logs, "2026-11-21")
        assertEquals(72.5, prev!!, 0.01)
    }

    @Test
    fun streakAndPersonalRecords_areComputedAccurately() {
        val d1 = calOf(2026, 11, 26)
        val d2 = calOf(2026, 11, 27)
        val d3 = calOf(2026, 11, 28)

        val workouts = listOf(
            WorkoutEntry(
                id = 10, dateKey = WorkoutDataEngine.toDateKey(d1), timestamp = d1.timeInMillis,
                categoryKey = ExerciseCatalog.CAT_CHEST, exerciseName = "Bench Press",
                sets = listOf(WorkoutSet(70.0, 10))
            ),
            WorkoutEntry(
                id = 11, dateKey = WorkoutDataEngine.toDateKey(d2), timestamp = d2.timeInMillis,
                categoryKey = ExerciseCatalog.CAT_BACK, exerciseName = "Deadlift",
                sets = listOf(WorkoutSet(120.0, 5))
            ),
            WorkoutEntry(
                id = 12, dateKey = WorkoutDataEngine.toDateKey(d3), timestamp = d3.timeInMillis,
                categoryKey = ExerciseCatalog.CAT_CHEST, exerciseName = "Bench Press",
                sets = listOf(WorkoutSet(80.0, 8))
            )
        )

        assertEquals(3, WorkoutDataEngine.calculateStreakDays(workouts, d3))
        assertTrue(WorkoutDataEngine.isNewPersonalRecord(workouts[2], workouts))
        assertFalse(WorkoutDataEngine.isNewPersonalRecord(workouts[0], workouts))

        val prs = WorkoutDataEngine.computePersonalRecords(workouts)
        assertEquals(2, prs.size)
        assertEquals("Deadlift", prs[0].exerciseName)
        assertEquals(140.0, prs[0].estimated1RM, 0.1)
    }

    @Test
    fun backupRoundTrip_supportsV2AndLegacyV1Json() {
        val bundle = BackupBundle(
            version = 2,
            bodyLogs = listOf(DailyBodyLog(dateKey = "2026-11-28", weight = 71.8, skeletalMuscleMass = 34.5)),
            workouts = listOf(
                WorkoutEntry(
                    id = 99, dateKey = "2026-11-28",
                    categoryKey = ExerciseCatalog.CAT_LEGS, exerciseName = "Squat",
                    sets = listOf(WorkoutSet(100.0, 8))
                )
            ),
            goals = UserGoals(targetWeightKg = 70.0, weeklyWorkoutGoal = 5, defaultRestSeconds = 120)
        )
        val json = com.google.gson.Gson().toJson(bundle)
        val parsed = WorkoutDataEngine.parseBackupJson(json)
        assertNotNull(parsed)
        assertEquals(1, parsed!!.workouts.size)
        assertEquals(1, parsed.bodyLogs.size)
        assertEquals(5, parsed.goals?.weeklyWorkoutGoal)

        // Legacy v1 array JSON
        val legacyJson = """[{"id":5,"weight":73.2,"timestamp":1795700000000,"exerciseCategory":"가슴","exerciseName":"벤치프레스","workoutWeightKg":60.0,"sets":3,"reps":10}]"""
        val parsedLegacy = WorkoutDataEngine.parseBackupJson(legacyJson)
        assertNotNull(parsedLegacy)
        assertEquals(1, parsedLegacy!!.workouts.size)
        assertEquals(1, parsedLegacy.bodyLogs.size)
    }

    @Test
    fun languageManager_normalizesBcp47TagsCleanly() {
        assertEquals("ko", LanguageManager.normalizeCode("ko-KR"))
        assertEquals("en", LanguageManager.normalizeCode("en_US"))
        assertEquals("ja", LanguageManager.normalizeCode("ja-JP"))
        assertEquals("zh", LanguageManager.normalizeCode("zh-CN"))
        assertEquals("vi", LanguageManager.normalizeCode("vi-VN"))
        assertEquals("ko", LanguageManager.normalizeCode("fr-FR"))
        assertEquals("ko", LanguageManager.normalizeCode(null))
    }
}
